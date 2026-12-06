package ru.navigator.shared.map

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.navigator.shared.domain.model.GeoPoint
import ru.navigator.shared.domain.model.MapTheme

/**
 * Источник стиля карты. По умолчанию — OpenFreeMap: публичные тайлы без API-ключа,
 * пригодные для разработки. Для production нужен собственный style/tile-сервер.
 */
@Immutable
data class NvMapConfig(
    val dayStyleUri: String = DAY_STYLE_URI,
    val nightStyleUri: String = NIGHT_STYLE_URI,
) {
    companion object {
        const val DAY_STYLE_URI: String = "https://tiles.openfreemap.org/styles/liberty"
        const val NIGHT_STYLE_URI: String = "https://tiles.openfreemap.org/styles/dark"
    }
}

/** Положение камеры карты. Непустой [fitBounds] вписывает камеру в эти точки вместо [center]/[zoom]. [requestId] форсирует повторное применение той же камеры (кнопка «к центру»). */
@Immutable
data class NvMapCamera(
    val center: GeoPoint,
    val zoom: Double = 14.0,
    val bearing: Double = 0.0,
    val fitBounds: List<GeoPoint> = emptyList(),
    val requestId: Int = 0,
)

/** Линия маршрута в гео-координатах. */
@Immutable
data class NvRouteLine(
    val id: String,
    val points: List<GeoPoint>,
    val color: Color,
    val width: Dp = 6.dp,
    val casingColor: Color? = null,
    val casingWidth: Dp = 8.dp,
)

/** Текущая позиция пользователя (используется геолокацией). */
@Immutable
data class NvUserLocation(
    val point: GeoPoint,
    val accuracyM: Double = 0.0,
    val bearing: Double = 0.0,
)

/** Слоты оверлеев карты: маркеры размещаются по гео-координатам. */
@Stable
interface NvMapScope {
    @Composable
    fun Marker(
        point: GeoPoint,
        alignment: Alignment = Alignment.Center,
        content: @Composable () -> Unit,
    )
}

/** Платформенная реализация карты. Если её нет в композиции — рисуется canvas-фолбэк. */
@Stable
interface NvMapRenderer {
    @Composable
    fun Map(
        modifier: Modifier,
        styleUri: String,
        camera: NvMapCamera,
        routes: List<NvRouteLine>,
        onMapTap: ((GeoPoint) -> Unit)?,
        onUserPan: (() -> Unit)?,
        onCameraChange: ((NvMapCamera) -> Unit)?,
        fallback: @Composable () -> Unit,
        markers: @Composable NvMapScope.() -> Unit,
    )
}

val LocalNvMapRenderer = staticCompositionLocalOf<NvMapRenderer?> { null }

/** Выбор style URI по теме карты: Auto следует системной теме. */
fun NvMapConfig.styleUriFor(theme: MapTheme, systemDark: Boolean): String = when (theme) {
    MapTheme.Day -> dayStyleUri
    MapTheme.Night -> nightStyleUri
    MapTheme.Auto -> if (systemDark) nightStyleUri else dayStyleUri
}

/**
 * Единая точка входа карты: платформенный рендерер (Android — MapLibre) или
 * детерминированный canvas-фолбэк для остальных таргетов.
 */
@Composable
fun NvMapSurface(
    config: NvMapConfig,
    theme: MapTheme,
    camera: NvMapCamera,
    modifier: Modifier = Modifier,
    routes: List<NvRouteLine> = emptyList(),
    onMapTap: ((GeoPoint) -> Unit)? = null,
    onUserPan: (() -> Unit)? = null,
    onCameraChange: ((NvMapCamera) -> Unit)? = null,
    fallback: @Composable () -> Unit = {},
    markers: @Composable NvMapScope.() -> Unit = {},
) {
    val renderer = LocalNvMapRenderer.current
    if (renderer == null) {
        fallback()
        return
    }
    renderer.Map(
        modifier = modifier,
        styleUri = config.styleUriFor(theme, isSystemInDarkTheme()),
        camera = camera,
        routes = routes,
        onMapTap = onMapTap,
        onUserPan = onUserPan,
        onCameraChange = onCameraChange,
        fallback = fallback,
        markers = markers,
    )
}
