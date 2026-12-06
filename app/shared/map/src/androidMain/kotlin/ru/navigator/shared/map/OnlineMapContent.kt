package ru.navigator.shared.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.maplibre.compose.camera.CameraMoveReason
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.interaction.ClickResult
import org.maplibre.compose.interaction.MapInteractions
import org.maplibre.compose.map.MapState
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.StyleLoadState
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.style.BaseStyle
import ru.navigator.shared.domain.model.GeoPoint

@Composable
internal fun OnlineMapContent(
    styleUri: String,
    camera: NvMapCamera,
    routes: List<NvRouteLine>,
    onMapTap: ((GeoPoint) -> Unit)?,
    onUserPan: (() -> Unit)?,
    onCameraChange: ((NvMapCamera) -> Unit)?,
    modifier: Modifier = Modifier,
    markers: @Composable NvMapScope.() -> Unit,
) {
    // Последняя камера переживает перезагрузку стиля (день/ночь).
    val lastCamera = remember { mutableStateOf<CameraPosition?>(null) }
    val retryCount = remember(styleUri) { mutableIntStateOf(0) }
    // Смена стиля обновляет baseStyle у существующего MapState (внутри
    // rememberMapState это SideEffect). Пересоздание через key(styleUri)
    // иногда теряло surface: старый render session закрывался
    // («Host surface lost»), новый не успевал привязаться, и карта
    // оставалась пустой до перезапуска (NVG-TYYF).
    val mapState = key(retryCount.intValue) {
        rememberMapState(
            baseStyle = BaseStyle.Uri(styleUri),
            initialCameraPosition = lastCamera.value ?: camera.toCameraPosition(),
        ) {
            RouteLayers(routes)
        }
    }
    ObserveMapCamera(mapState, onCameraChange) { lastCamera.value = it }
    ObserveUserPan(mapState, onUserPan)
    ApplyRequestedCamera(mapState, camera)

    OnlineMapSurface(
        mapState = mapState,
        interactions = rememberMapInteractions(onMapTap),
        onRetry = { retryCount.intValue += 1 },
        modifier = modifier,
        markers = markers,
    )
}

@Composable
private fun ObserveMapCamera(
    mapState: MapState,
    onCameraChange: ((NvMapCamera) -> Unit)?,
    onCameraPositionChange: (CameraPosition) -> Unit,
) {
    val currentCameraChange by rememberUpdatedState(onCameraChange)
    val currentCameraPositionChange by rememberUpdatedState(onCameraPositionChange)
    LaunchedEffect(mapState) {
        snapshotFlow { mapState.cameraPosition }.collect { position ->
            currentCameraPositionChange(position)
            currentCameraChange?.invoke(NvMapCamera(GeoPoint(position.center.latitude, position.center.longitude), position.zoom))
        }
    }
}

@Composable
private fun ObserveUserPan(mapState: MapState, onUserPan: (() -> Unit)?) {
    val currentUserPan by rememberUpdatedState(onUserPan)
    LaunchedEffect(mapState) {
        snapshotFlow { mapState.cameraMoveReason }.collect { reason ->
            if (reason is CameraMoveReason.Gesture) currentUserPan?.invoke()
        }
    }
}

@Composable
private fun ApplyRequestedCamera(mapState: MapState, camera: NvMapCamera) {
    LaunchedEffect(camera) {
        val bounds = camera.fitBounds
        if (bounds.size >= 2) mapState.fitCameraToBounds(bounds.toBoundingBox()) else mapState.animateCamera(camera.toCameraUpdate())
    }
}

@Composable
private fun rememberMapInteractions(onMapTap: ((GeoPoint) -> Unit)?): MapInteractions {
    val currentTap by rememberUpdatedState(onMapTap)
    return remember {
        MapInteractions {
            callbacks {
                click {
                    onEvent { event ->
                        event.position?.let { position -> currentTap?.invoke(GeoPoint(position.latitude, position.longitude)) }
                        ClickResult.Consume
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineMapSurface(
    mapState: MapState,
    interactions: MapInteractions,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    markers: @Composable NvMapScope.() -> Unit,
) {
    Box(modifier.fillMaxSize()) {
        if (mapState.style.loadState is StyleLoadState.Failed) {
            MapUnavailableScreen(onRetry = onRetry)
        } else {
            MaplibreMap(
                modifier = Modifier.fillMaxSize().testTag("map_surface"),
                state = mapState,
                interactions = interactions,
                overlay = {
                    markers(AndroidMapScope(this))
                    MapAttribution()
                },
            )
        }
    }
}
