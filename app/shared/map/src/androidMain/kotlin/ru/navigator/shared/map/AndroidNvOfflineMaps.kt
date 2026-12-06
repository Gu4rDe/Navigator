package ru.navigator.shared.map

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.maplibre.compose.map.DefaultMapRuntime
import org.maplibre.compose.offline.DownloadProgress
import org.maplibre.compose.offline.DownloadStatus
import org.maplibre.compose.offline.OfflinePack
import org.maplibre.compose.offline.OfflinePackDefinition
import org.maplibre.compose.offline.OfflineStorageState
import org.maplibre.compose.offline.offlineStorage
import org.maplibre.spatialk.geojson.BoundingBox
import org.maplibre.spatialk.geojson.Position
import ru.navigator.shared.domain.model.GeoPoint

internal class AndroidNvOfflineMaps(context: Context) : NvOfflineMaps {
    private val appContext = context.applicationContext
    private val storage = DefaultMapRuntime.instance.offlineStorage
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutableAreas = MutableStateFlow<List<OfflineArea>>(emptyList())
    private val mutableOnline = MutableStateFlow(isValidated(appContext))
    private val creationErrors = ConcurrentHashMap<String, OfflineArea>()
    override val areas: StateFlow<List<OfflineArea>> = mutableAreas
    override val isOnline: StateFlow<Boolean> = mutableOnline
    private val connectivity = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        private fun update() {
            mutableOnline.value = isValidated(appContext)
        }
        override fun onAvailable(network: Network) = update()
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) = update()
        override fun onLost(network: Network) = update()
    }

    init {
        connectivity.registerDefaultNetworkCallback(networkCallback)
        mutableOnline.value = isValidated(appContext)
        scope.launch {
            while (true) {
                val state = storage.state.value
                if (state is OfflineStorageState.Ready) {
                    val persisted = state.packs.mapNotNull(::decodeArea).groupBy { it.first }
                        .mapNotNull { (_, pair) -> summarizeOfflineArea(pair.map { it.second }) }
                    val persistedIds = persisted.map { it.id }.toSet()
                    mutableAreas.value = (persisted + creationErrors.values.filterNot { it.id in persistedIds })
                        .sortedBy { it.name }
                }
                delay(700)
            }
        }
    }

    override fun download(name: String, southWest: GeoPoint, northEast: GeoPoint) {
        if (!mutableOnline.value) return
        val id = UUID.randomUUID().toString()
        scope.launch {
            val bounds = BoundingBox(Position(southWest.lon, southWest.lat), Position(northEast.lon, northEast.lat))
            var created = 0
            var error: String? = null
            listOf(NvMapConfig.DAY_STYLE_URI, NvMapConfig.NIGHT_STYLE_URI).forEach { style ->
                val metadata = "$id|$name|${southWest.lon}|${southWest.lat}|${northEast.lon}|${northEast.lat}|$style".encodeToByteArray()
                val result = runCatching {
                    storage.create(
                        OfflinePackDefinition.TilePyramid(style, bounds, 1f, 8.0, 16.0),
                        metadata,
                    )
                }
                if (result.isSuccess) created++ else error = result.exceptionOrNull()?.message ?: "Не удалось начать загрузку"
            }
            if (created < 2) {
                creationErrors[id] = OfflineArea(
                    id, name, southWest.lon, southWest.lat, northEast.lon, northEast.lat,
                    0f, OfflineAreaStatus.Error, error ?: "Не удалось создать оба стиля",
                )
            }
        }
    }

    override fun pause(areaId: String) = operate(areaId) { storage.pause(it) }
    override fun resume(areaId: String) = operate(areaId) { storage.resume(it) }
    override fun delete(areaId: String) {
        operate(areaId) { pack -> scope.launch { storage.delete(pack) } }
    }

    override fun dispose() {
        runCatching { connectivity.unregisterNetworkCallback(networkCallback) }
        scope.cancel()
    }

    private fun operate(id: String, action: (OfflinePack) -> Unit) {
        val state = storage.state.value as? OfflineStorageState.Ready ?: return
        state.packs.filter { decodeArea(it)?.first == id }.forEach(action)
    }

    private fun decodeArea(pack: OfflinePack): Pair<String, OfflineArea>? {
        val fields = (pack.metadata.value ?: byteArrayOf()).decodeToString().split('|')
        if (fields.size != 7) return null
        val progress = pack.downloadProgress.value
        val healthy = progress as? DownloadProgress.Healthy
        val status = when {
            progress is DownloadProgress.Error -> OfflineAreaStatus.Error
            healthy?.status == DownloadStatus.Complete -> OfflineAreaStatus.Complete
            healthy?.status == DownloadStatus.Paused -> OfflineAreaStatus.Paused
            else -> OfflineAreaStatus.Downloading
        }
        val fraction = healthy?.let { if (it.requiredResourceCount > 0) it.completedResourceCount.toFloat() / it.requiredResourceCount else 0f } ?: 0f
        val area = OfflineArea(fields[0], fields[1], fields[2].toDouble(), fields[3].toDouble(), fields[4].toDouble(), fields[5].toDouble(), fraction, status, (progress as? DownloadProgress.Error)?.message)
        return fields[0] to area
    }

    private fun isValidated(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return cm.activeNetwork?.let(cm::getNetworkCapabilities)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    }
}
