package ru.navigator.shared.map

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.value.LineCap
import org.maplibre.compose.expressions.value.LineJoin
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.map.DefaultMapRuntime
import org.maplibre.compose.offline.DownloadProgress
import org.maplibre.compose.offline.DownloadStatus
import org.maplibre.compose.offline.OfflineStorageState
import org.maplibre.compose.offline.offlineStorage
import org.maplibre.compose.overlay.MapOverlayScope
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Position
import ru.navigator.shared.domain.model.GeoPoint

/**
 * Реализация карты на MapLibre Compose. Жесты — стандартные (pan/zoom/rotate),
 * маркеры размещаются через `placedAt`, маршруты — GeoJSON-линии.
 */
class AndroidNvMapRenderer : NvMapRenderer {

    @Composable
    @Suppress("LongMethod")
    override fun Map(
        modifier: Modifier,
        styleUri: String,
        camera: NvMapCamera,
        routes: List<NvRouteLine>,
        onMapTap: ((GeoPoint) -> Unit)?,
        onUserPan: (() -> Unit)?,
        onCameraChange: ((NvMapCamera) -> Unit)?,
        fallback: @Composable () -> Unit,
        markers: @Composable NvMapScope.() -> Unit,
    ) {
        val context = LocalContext.current
        val online by rememberValidatedNetwork(context)
        val retryCount = remember(styleUri) { mutableIntStateOf(0) }
        val offlineStorage = remember { DefaultMapRuntime.instance.offlineStorage }
        val offlineState by offlineStorage.state.collectAsState()
        val hasOfflinePack = (offlineState as? OfflineStorageState.Ready)?.packs.orEmpty().any { pack ->
            val progress = pack.downloadProgress.value as? DownloadProgress.Healthy
            pack.definition.styleUrl == styleUri && progress?.status == DownloadStatus.Complete
        }
        // Пока доступность стиля не проверена, показываем экран загрузки, а не
        // canvas-заглушку: так пользователь видит понятное состояние.
        val styleReachable by produceState<Boolean?>(
            initialValue = if (online) StyleReachability.cached(styleUri) else false,
            styleUri,
            online,
            retryCount.intValue,
        ) {
            if (!online) {
                value = false
            } else {
                val result = isStyleReachable(styleUri)
                StyleReachability.remember(styleUri, result)
                value = result
            }
        }
        if (!hasOfflinePack && styleReachable != true) {
            if (styleReachable == null) {
                MapLoadingScreen(modifier)
            } else {
                MapUnavailableScreen(onRetry = { retryCount.intValue += 1 }, modifier = modifier)
            }
            return
        }
        OnlineMapContent(
            modifier = modifier,
            styleUri = styleUri,
            camera = camera,
            routes = routes,
            onMapTap = onMapTap,
            onUserPan = onUserPan,
            onCameraChange = onCameraChange,
            markers = markers,
        )
    }
}

/**
 * Короткий кеш результата проверки стиля: при переходе между экранами карта
 * не перепроверяет URL и не мигает заглушкой.
 */
private object StyleReachability {
    private const val TTL_MS = 60_000L
    private data class Entry(val reachable: Boolean, val expiresAt: Long)
    private val cache = java.util.concurrent.ConcurrentHashMap<String, Entry>()

    fun cached(styleUri: String): Boolean? {
        val entry = cache[styleUri] ?: return null
        return if (entry.expiresAt > System.currentTimeMillis()) entry.reachable else null
    }

    fun remember(styleUri: String, reachable: Boolean) {
        cache[styleUri] = Entry(reachable, System.currentTimeMillis() + TTL_MS)
    }
}

private suspend fun isStyleReachable(styleUri: String): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        val connection = URL(styleUri).openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 2_000
        connection.readTimeout = 2_000
        connection.setRequestProperty("Range", "bytes=0-0")
        connection.connect()
        val reachable = connection.responseCode in 200..299
        connection.disconnect()
        reachable
    }.getOrDefault(false)
}

/**
 * Состояние валидированного интернета как [State]: чтение значения обязано
 * происходить в области вызывающего composable, иначе смена сети не
 * перерисовывает карту (важно для динамического офлайн-режима).
 */
@Composable
private fun rememberValidatedNetwork(context: Context): State<Boolean> {
    val connectivity = remember(context) { context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager }
    val online = remember(connectivity) {
        mutableStateOf(
            connectivity.activeNetwork?.let(connectivity::getNetworkCapabilities)
                ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        )
    }
    DisposableEffect(connectivity) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            private fun refresh() {
                online.value = connectivity.activeNetwork?.let(connectivity::getNetworkCapabilities)
                    ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
            }
            override fun onAvailable(network: Network) = refresh()
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) = refresh()
            override fun onLost(network: Network) = refresh()
        }
        connectivity.registerDefaultNetworkCallback(callback)
        onDispose { connectivity.unregisterNetworkCallback(callback) }
    }
    return online
}

/** Компактная attribution-подпись; полный текст лицензии — в диалоге «Данные карты». */
@Composable
internal fun MapOverlayScope.MapAttribution() {
    BasicText(
        text = "© OpenStreetMap",
        style = TextStyle(fontSize = 10.sp, color = Color(0x99FFFFFF)),
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 8.dp, bottom = 8.dp),
    )
}

/** Линии маршрутов в style-content карты: кейсинг под основной линией. */
@Composable
internal fun RouteLayers(routes: List<NvRouteLine>) {
    routes.filter { it.points.size >= 2 }.forEach { line ->
        key(line.id) {
            val source = rememberGeoJsonSource(GeoJsonData.JsonString(line.toGeoJson()))
            line.casingColor?.let { casing ->
                LineLayer(
                    id = "${line.id}-casing",
                    source = source,
                    color = const(casing),
                    width = const(line.casingWidth),
                    cap = const(LineCap.Round),
                    join = const(LineJoin.Round),
                )
            }
            LineLayer(
                id = line.id,
                source = source,
                color = const(line.color),
                width = const(line.width),
                cap = const(LineCap.Round),
                join = const(LineJoin.Round),
            )
        }
    }
}

internal class AndroidMapScope(private val overlay: MapOverlayScope) : NvMapScope {
    @Composable
    override fun Marker(
        point: GeoPoint,
        alignment: Alignment,
        content: @Composable () -> Unit,
    ) {
        val placement = with(overlay) {
            Modifier.placedAt(
                position = Position(longitude = point.lon, latitude = point.lat),
                alignment = alignment,
            )
        }
        Box(placement) { content() }
    }
}

internal fun NvMapCamera.toCameraPosition(): CameraPosition = CameraPosition(
    center = Position(longitude = center.lon, latitude = center.lat),
    zoom = zoom,
    bearing = bearing,
)

internal fun NvMapCamera.toCameraUpdate(): CameraUpdate = CameraUpdate(
    center = Position(longitude = center.lon, latitude = center.lat),
    zoom = zoom,
    bearing = bearing,
)

internal fun List<GeoPoint>.toBoundingBox(): BoundingBox = BoundingBox(
    west = minOf { it.lon },
    south = minOf { it.lat },
    east = maxOf { it.lon },
    north = maxOf { it.lat },
)

private fun NvRouteLine.toGeoJson(): String = buildString {
    append("""{"type":"Feature","properties":{},"geometry":{"type":"LineString","coordinates":[""")
    points.forEachIndexed { index, point ->
        if (index > 0) append(',')
        append('[').append(point.lon).append(',').append(point.lat).append(']')
    }
    append("]}}")
}
