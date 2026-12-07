package ru.navigator.shared.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.arkivanov.decompose.FaultyDecomposeApi
import com.arkivanov.decompose.extensions.compose.stack.Children
import com.arkivanov.decompose.extensions.compose.stack.animation.fade
import com.arkivanov.decompose.extensions.compose.stack.animation.slide
import com.arkivanov.decompose.extensions.compose.stack.animation.stackAnimation
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlinx.coroutines.delay
import ru.navigator.shared.domain.model.ChoiceKind
import ru.navigator.shared.domain.model.DemoData
import ru.navigator.shared.domain.model.DialogState
import ru.navigator.shared.domain.model.GeoPoint
import ru.navigator.shared.domain.model.LocationMode
import ru.navigator.shared.domain.model.NavigatorState
import ru.navigator.shared.domain.model.RouteOption
import ru.navigator.shared.map.LocalNvLocationSource
import ru.navigator.shared.map.LocalNvMapRenderer
import ru.navigator.shared.map.NvLocationPermission
import ru.navigator.shared.map.NvMapCamera
import ru.navigator.shared.map.NvMapConfig
import ru.navigator.shared.map.NvMapScope
import ru.navigator.shared.map.NvMapSurface
import ru.navigator.shared.map.NvRouteLine
import ru.navigator.shared.map.NvUserLocation
import ru.navigator.shared.map.shouldRequestLocationPermission
import ru.navigator.shared.ui.components.DESIGN_HEIGHT
import ru.navigator.shared.ui.components.DESIGN_WIDTH
import ru.navigator.shared.ui.components.DesignViewport
import ru.navigator.shared.ui.components.NvCanvasMap
import ru.navigator.shared.ui.components.NvChoiceDialog
import ru.navigator.shared.ui.components.NvConfirmDialog
import ru.navigator.shared.ui.components.NvRatingDialog
import ru.navigator.shared.ui.components.NvSnackbar
import ru.navigator.shared.ui.components.NvTextDialog
import ru.navigator.shared.ui.screens.AboutScreen
import ru.navigator.shared.ui.screens.ArrivalScreen
import ru.navigator.shared.ui.screens.BuildScreen
import ru.navigator.shared.ui.screens.DestinationPinMarker
import ru.navigator.shared.ui.screens.EventMarkerBadge
import ru.navigator.shared.ui.screens.EventScreen
import ru.navigator.shared.ui.screens.GuidanceScreen
import ru.navigator.shared.ui.screens.MapScreen
import ru.navigator.shared.ui.screens.OfflineMapsScreen
import ru.navigator.shared.ui.screens.PointScreen
import ru.navigator.shared.ui.screens.PositionMarkerDot
import ru.navigator.shared.ui.screens.PreviewScreen
import ru.navigator.shared.ui.screens.SearchScreen
import ru.navigator.shared.ui.screens.SettingsScreen
import ru.navigator.shared.ui.screens.StatusScreen
import ru.navigator.shared.ui.screens.WelcomeScreen
import ru.navigator.shared.ui.theme.NavigatorColors

/** Корень приложения: дизайн-вьюпорт 390×844, стек экранов и общие оверлеи. */
@OptIn(FaultyDecomposeApi::class)
@Composable
@Suppress("LongMethod", "CyclomaticComplexMethod", "ModifierMissing")
fun NavigatorApp(
    root: RootComponent,
    modifier: Modifier = Modifier,
    onSelectDialogOption: ((Int) -> Unit)? = null,
    onSelectMapTheme: ((Int) -> Unit)? = null,
) {
    val state by root.session.state.collectAsState()

    // Шаг симуляции ведения, пока воспроизведение активно.
    LaunchedEffect(state.guidance.active, state.guidance.playing, state.guidance.speed) {
        while (state.guidance.active && state.guidance.playing) {
            delay(1000)
            root.tick()
        }
    }

    LaunchedEffect(state.snackbar?.id) {
        val id = state.snackbar?.id ?: return@LaunchedEffect
        delay(2800)
        root.dismissSnackbar(id)
    }

    // Настоящая карта (Android) рисуется под прозрачным вьюпортом на мап-экранах;
    // без платформенного рендерера вьюпорт рисует canvas-фолбэк с той же геометрией.
    val childStack by root.stack.subscribeAsState()
    val screenConfig = childStack.active.configuration
    val isMapScreen = screenConfig.isMapScreen()
    val hasMapRenderer = LocalNvMapRenderer.current != null

    // Живая геопозиция (Android); без фикса/разрешения — демо-позиция из state.
    val locationSource = LocalNvLocationSource.current
    val liveLocation = locationSource?.lastLocation
    DisposableEffect(locationSource, isMapScreen) {
        locationSource?.setTrackingEnabled(isMapScreen)
        onDispose { locationSource?.setTrackingEnabled(false) }
    }

    LaunchedEffect(locationSource, isMapScreen, state.locationMode) {
        if (isMapScreen && state.locationMode != LocationMode.None) {
            val permission = locationSource?.permission
                ?: NvLocationPermission.NotDetermined
            if (shouldRequestLocationPermission(state.locationMode, permission)) {
                locationSource?.requestPermission()
            }
        }
    }

    // Follow-камера на карте: жест пользователя ставит следование на паузу,
    // кнопка «к центру» возобновляет. При смене экрана следование сбрасывается.
    var followUser by remember { mutableStateOf(true) }
    var recenterTick by remember { mutableIntStateOf(0) }
    var frozenCamera by remember { mutableStateOf<NvMapCamera?>(null) }
    var mapZoomOverride by remember { mutableStateOf<Double?>(null) }
    LaunchedEffect(screenConfig) {
        followUser = true
        frozenCamera = null
        mapZoomOverride = null
    }

    val computedCamera = mapCameraFor(screenConfig, state, liveLocation, recenterTick)
    var camera = if (screenConfig == ScreenConfig.Map && !followUser && frozenCamera != null) {
        frozenCamera ?: computedCamera
    } else {
        computedCamera
    }
    if (screenConfig == ScreenConfig.Map && mapZoomOverride != null) {
        camera = camera.copy(zoom = mapZoomOverride!!, requestId = camera.requestId + 1)
    }
    val routes = mapRoutesFor(screenConfig, state)

    // Отказ в разрешении — понятное состояние, сценарий не блокируется.
    LaunchedEffect(locationSource, state.locationMode) {
        var previous: NvLocationPermission? = null
        var missingFixReported = false
        val deniedPermissions = setOf(
            NvLocationPermission.Denied,
            NvLocationPermission.DeniedWithRationale,
            NvLocationPermission.PermanentlyDenied,
        )
        snapshotFlow { locationSource?.permission to locationSource?.lastLocation }.collect { (current, location) ->
            if (
                current in deniedPermissions &&
                previous !in deniedPermissions &&
                state.locationMode != LocationMode.None
            ) {
                root.notifyLocationDenied(current == NvLocationPermission.PermanentlyDenied)
            }
            previous = current
            if (current == NvLocationPermission.Granted && location == null && !missingFixReported) {
                delay(8_000)
                if (locationSource?.permission == NvLocationPermission.Granted && locationSource.lastLocation == null) {
                    root.notifyLocationUnavailable()
                    missingFixReported = true
                }
            }
            if (location != null) missingFixReported = true
        }
    }

    Box(modifier.fillMaxSize()) {
        // Карта остаётся смонтированной и на не-map экранах (невидимо), чтобы при
        // возврате не перезагружать стиль и не мигать заглушкой.
        if (hasMapRenderer) {
            NvMapSurface(
                config = NvMapConfig(),
                theme = state.settings.mapTheme,
                camera = camera,
                routes = routes,
                fallback = {
                    DesignViewport(background = Color.Transparent) {
                        NvCanvasMap(
                            theme = state.settings.mapTheme,
                            camera = camera,
                            routes = routes,
                            markers = { navigatorMarkers(screenConfig, state, root, liveLocation) },
                            modifier = Modifier.size(DESIGN_WIDTH.dp, DESIGN_HEIGHT.dp),
                        )
                    }
                },
                onUserPan = {
                    if (screenConfig == ScreenConfig.Map && followUser) {
                        frozenCamera = computedCamera
                        followUser = false
                    }
                },
                markers = { navigatorMarkers(screenConfig, state, root, liveLocation) },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = if (isMapScreen) 1f else 0f },
            )
        }
        // Невидимая карта не должна перехватывать жесты других экранов.
        if (hasMapRenderer && !isMapScreen) {
            Box(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent().changes.forEach { it.consume() }
                        }
                    }
                },
            )
        }

        DesignViewport(
            modifier = Modifier.fillMaxSize(),
            background = if (isMapScreen && hasMapRenderer) Color.Transparent else NavigatorColors.SurfaceBase,
        ) {
            Box(Modifier.fillMaxSize()) {
                if (isMapScreen && !hasMapRenderer) {
                    NvCanvasMap(
                        theme = state.settings.mapTheme,
                        camera = camera,
                        routes = routes,
                        markers = { navigatorMarkers(screenConfig, state, root, liveLocation) },
                        modifier = Modifier.size(DESIGN_WIDTH.dp, DESIGN_HEIGHT.dp),
                    )
                }
                Children(
                    stack = root.stack,
                    animation = stackAnimation { _, to, _ ->
                        if (to.configuration is ScreenConfig.Arrival) fade() else slide()
                    },
                ) { child ->
                    when (child.instance.config) {
                        ScreenConfig.Welcome -> WelcomeScreen(
                            state = state,
                            onSelectLocationMode = root::selectLocationMode,
                            onAllow = {
                                val permission = locationSource?.permission
                                    ?: NvLocationPermission.NotDetermined
                                if (shouldRequestLocationPermission(state.locationMode, permission)) {
                                    locationSource?.requestPermission()
                                }
                                root.allowLocation(state.locationMode)
                            },
                            onSkip = root::skipLocation,
                        )

                        ScreenConfig.Map -> MapScreen(
                            state = state,
                            onSearch = root::openSearch,
                            onEvent = root::openEvent,
                            onSettings = root::openSettings,
                            onRecenter = {
                                followUser = true
                                frozenCamera = null
                                mapZoomOverride = null
                                recenterTick += 1
                            },
                            onZoomIn = {
                                val current = mapZoomOverride ?: camera.zoom
                                mapZoomOverride = (current + 1.0).coerceAtMost(18.0)
                                frozenCamera = camera.copy(zoom = mapZoomOverride!!, requestId = camera.requestId + 1)
                                followUser = false
                            },
                            onZoomOut = {
                                val current = mapZoomOverride ?: camera.zoom
                                mapZoomOverride = (current - 1.0).coerceAtLeast(10.0)
                                frozenCamera = camera.copy(zoom = mapZoomOverride!!, requestId = camera.requestId + 1)
                                followUser = false
                            },
                            onNorthUp = {
                                frozenCamera = camera.copy(bearing = 0.0, requestId = camera.requestId + 1)
                                followUser = false
                            },
                        )

                        ScreenConfig.Search -> SearchScreen(
                            state = state,
                            onBack = root::back,
                            onQueryChange = root::updateQuery,
                            onClearQuery = root::clearQuery,
                            onSelectHistory = root::selectPlace,
                            onSelectResult = root::selectPlace,
                            onSelectHome = root::selectHome,
                            onSelectWork = root::selectWork,
                        )

                        ScreenConfig.Point -> PointScreen(
                            state = state,
                            onBack = root::back,
                            onRouteHere = root::routeHere,
                            onRouteFrom = root::routeFrom,
                            onRecalc = root::recalculateFromPoint,
                            onSave = root::toggleSaved,
                            onShowOnMap = root::showPointOnMap,
                        )

                        ScreenConfig.Build -> BuildScreen(
                            state = state,
                            onBack = root::back,
                            onBuild = root::submitRoute,
                            onSwap = root::swapEndpoints,
                            onToggleTolls = root::setAvoidTolls,
                            onToggleTraffic = root::setAvoidTraffic,
                            onToggleUnknown = root::setExcludeUnknown,
                            onToggleTraining = root::setTrainingScenario,
                            onTravelMode = { mode ->
                                root.setTravelMode(
                                    ru.navigator.shared.domain.model.TravelMode.entries.indexOf(mode),
                                )
                            },
                            onDeparture = root::openDeparture,
                        )

                        ScreenConfig.Preview -> PreviewScreen(
                            state = state,
                            onBack = root::back,
                            onSelectRoute = root::selectRoute,
                            onStart = root::startGuidance,
                            onSimulate = root::simulateGuidance,
                        )

                        ScreenConfig.Guidance -> GuidanceScreen(
                            state = state,
                            onFinish = root::finishGuidance,
                            onToggleMute = root::toggleMute,
                            onZoomIn = root::zoomIn,
                            onZoomOut = root::zoomOut,
                        )

                        ScreenConfig.Arrival -> ArrivalScreen(
                            state = state,
                            onToMap = root::backToMapAfterTrip,
                            onReverse = root::reverseRoute,
                            onRate = root::openRating,
                        )

                        ScreenConfig.Event -> EventScreen(
                            state = state,
                            onBack = root::back,
                            onRecalculate = root::recalculateAvoidingEvent,
                            onShowOnMap = root::openDestinationOnMap,
                        )

                        ScreenConfig.Settings -> SettingsScreen(
                            state = state,
                            onBack = root::back,
                            onOpenLanguage = root::openLanguage,
                            onOpenVoice = root::openVoice,
                            onOpenUnits = root::openUnits,
                            onOpenWarning = root::openWarningDistance,
                            onOpenMapTheme = root::openMapTheme,
                            onOpenOfflineMaps = root::openOfflineMaps,
                            onOpenAbout = root::openAbout,
                            onAutoRecalculate = root::setAutoRecalculate,
                            onSimulationMode = root::setSimulationMode,
                            onReset = root::requestReset,
                        )

                        ScreenConfig.OfflineMaps -> OfflineMapsScreen(onBack = root::back, initialCamera = camera)

                        ScreenConfig.Status -> StatusScreen(
                            state = state,
                            onBack = root::back,
                            onPlay = root::playSimulation,
                            onPause = root::pauseSimulation,
                            onSpeed = { speed ->
                                root.setSimulationSpeed(
                                    ru.navigator.shared.domain.model.SimulationSpeed.entries.indexOf(speed),
                                )
                            },
                            onScenario = root::triggerScenario,
                        )

                        ScreenConfig.About -> AboutScreen(
                            onBack = root::back,
                            onLicense = root::openLicense,
                        )
                    }
                }

                state.snackbar?.let { message ->
                    val denied = message.text.contains("геолокацию") && message.text.contains("разреш")
                    val actionPermission = locationSource?.permission
                    val actionLabel = if (denied) {
                        when (actionPermission) {
                            NvLocationPermission.DeniedWithRationale -> "Повторить"
                            NvLocationPermission.PermanentlyDenied -> "Настройки"
                            else -> null
                        }
                    } else {
                        null
                    }
                    NvSnackbar(
                        text = message.text,
                        actionLabel = actionLabel,
                        onAction = {
                            when (actionPermission) {
                                NvLocationPermission.DeniedWithRationale -> locationSource?.requestPermission()
                                NvLocationPermission.PermanentlyDenied -> locationSource?.openAppSettings()
                                else -> Unit
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    )
                }
            }
        }
    }

    when (val dialog = state.dialog) {
        null -> Unit

        DialogState.ResetData -> NvConfirmDialog(
            title = "Сбросить локальные данные?",
            message = "История, сохранённые точки и настройки будут удалены. Действие необратимо.",
            confirmLabel = "Сбросить",
            onConfirm = root::confirmReset,
            onDismiss = root::dismissDialog,
            destructive = true,
        )

        DialogState.Rating -> NvRatingDialog(
            rating = state.rating,
            onRate = root::rateTrip,
            onSubmit = root::submitRating,
            onDismiss = root::dismissDialog,
        )

        is DialogState.Choice -> {
            var draftIndex by remember(dialog.kind, dialog.selectedIndex) {
                mutableIntStateOf(dialog.selectedIndex)
            }
            NvChoiceDialog(
                title = dialog.title,
                options = dialog.options,
                selectedIndex = if (dialog.kind == ChoiceKind.MapTheme) draftIndex else dialog.selectedIndex,
                onSelect = { index ->
                    if (dialog.kind == ChoiceKind.MapTheme) {
                        draftIndex = index
                    } else {
                        root.selectDialogOption(index)
                        if (dialog.kind == ChoiceKind.Language) {
                            onSelectDialogOption?.invoke(index)
                        }
                    }
                },
                onConfirm = if (dialog.kind == ChoiceKind.MapTheme) {
                    { index ->
                        root.selectDialogOption(index)
                        onSelectMapTheme?.invoke(index)
                    }
                } else {
                    null
                },
                onDismiss = root::dismissDialog,
            )
        }

        is DialogState.Text -> NvTextDialog(
            title = dialog.title,
            body = dialog.body,
            onDismiss = root::dismissDialog,
        )
    }
}

/** Экраны, где под chrome показывается полноэкранная карта. */
private fun ScreenConfig.isMapScreen(): Boolean = when (this) {
    ScreenConfig.Map, ScreenConfig.Point, ScreenConfig.Preview, ScreenConfig.Guidance -> true
    else -> false
}

/**
 * Камера по экрану: карта — на фокусной точке или живой позиции, точка — ближе,
 * Preview — вписать выбранный маршрут, Guidance — follow за позицией на маршруте
 * с зумом из state. [recenterTick] форсирует повторное применение камеры карты.
 */
private fun mapCameraFor(
    config: ScreenConfig,
    state: NavigatorState,
    liveLocation: NvUserLocation?,
    recenterTick: Int,
): NvMapCamera {
    val selected = state.selectedRoute
    val userPoint = liveLocation?.point ?: state.origin.point
    return when (config) {
        ScreenConfig.Point -> NvMapCamera(
            center = (state.destination ?: state.origin).point,
            zoom = 15.0,
        )

        ScreenConfig.Preview -> NvMapCamera(
            center = userPoint,
            fitBounds = selected?.points.orEmpty(),
        )

        ScreenConfig.Guidance -> NvMapCamera(
            center = liveLocation?.point ?: guidancePosition(state),
            zoom = when (state.guidance.zoom) {
                1 -> 13.5
                3 -> 16.5
                else -> 15.0
            },
        )

        else -> NvMapCamera(
            center = state.focusedPlace?.point ?: liveLocation?.point ?: state.destination?.point ?: userPoint,
            requestId = recenterTick,
        )
    }
}

/** Линии карты по экрану: карта — выбранный маршрут, Preview — все варианты, Guidance — остаток пути. */
private fun mapRoutesFor(config: ScreenConfig, state: NavigatorState): List<NvRouteLine> {
    val selected = state.selectedRoute
    return when (config) {
        ScreenConfig.Map -> listOfNotNull(selected?.toLine(NavigatorColors.BrandPrimary))

        ScreenConfig.Preview -> state.routes.map { route ->
            route.toLine(
                color = if (route.id == state.selectedRouteId) {
                    NavigatorColors.BrandPrimary
                } else {
                    NavigatorColors.MapRoadMajor
                },
            )
        }

        ScreenConfig.Guidance -> {
            if (selected == null || selected.points.size < 2) {
                emptyList()
            } else {
                val passed = (guidanceFraction(state) * (selected.points.size - 1)).toInt()
                    .coerceIn(0, selected.points.size - 2)
                listOf(
                    NvRouteLine(
                        id = "guided-full",
                        points = selected.points,
                        color = NavigatorColors.StatusUnknown,
                    ),
                    selected.toLine(NavigatorColors.BrandPrimary).copy(
                        id = "guided-left",
                        points = selected.points.drop(passed),
                    ),
                )
            }
        }

        else -> emptyList()
    }
}

/** Маркеры карты по экрану; тапы по пину назначения и событию открывают те же экраны, что и раньше. */
@Composable
@Suppress("CyclomaticComplexMethod")
private fun NvMapScope.navigatorMarkers(
    config: ScreenConfig,
    state: NavigatorState,
    root: RootComponent,
    liveLocation: NvUserLocation?,
) {
    val userPoint = liveLocation?.point ?: state.origin.point
    when (config) {
        ScreenConfig.Map -> {
            Marker(userPoint) {
                PositionMarkerDot(accuracy = liveLocation != null, accuracyRadius = liveLocation.accuracyRadius(cameraZoom = 14.0))
            }
            val destination = state.focusedPlace ?: state.destination ?: DemoData.home
            Marker(destination.point, alignment = Alignment.BottomCenter) {
                DestinationPinMarker(onClick = root::openDestinationOnMap)
            }
            if (state.event.active) {
                Marker(state.event.point, alignment = Alignment.BottomCenter) {
                    EventMarkerBadge(onClick = root::openEvent)
                }
            }
        }

        ScreenConfig.Point -> {
            Marker(state.origin.point) { PositionMarkerDot() }
            val destination = state.destination ?: state.focusedPlace
            if (destination != null) {
                Marker(destination.point, alignment = Alignment.BottomCenter) {
                    DestinationPinMarker(width = 30, height = 40)
                }
            }
        }

        ScreenConfig.Preview -> {
            Marker(state.origin.point) { PositionMarkerDot(accuracy = false) }
            state.destination?.let { destination ->
                Marker(destination.point, alignment = Alignment.BottomCenter) { DestinationPinMarker() }
            }
        }

        ScreenConfig.Guidance -> {
            Marker(liveLocation?.point ?: guidancePosition(state)) {
                PositionMarkerDot(
                    accuracy = liveLocation != null,
                    accuracyRadius = liveLocation.accuracyRadius(cameraZoom = mapCameraFor(config, state, liveLocation, 0).zoom),
                )
            }
            state.destination?.let { destination ->
                Marker(destination.point, alignment = Alignment.BottomCenter) { DestinationPinMarker() }
            }
        }

        else -> Unit
    }
}

private fun NvUserLocation?.accuracyRadius(cameraZoom: Double): androidx.compose.ui.unit.Dp {
    if (this == null || accuracyM <= 0.0) return 64.dp
    val metersPerDp = cos(point.lat * PI / 180.0) * 40_075_016.686 / (256.0 * 2.0.pow(cameraZoom))
    return ((accuracyM * 2.0 / metersPerDp).coerceIn(22.0, 160.0)).dp
}

private fun RouteOption.toLine(color: Color): NvRouteLine = NvRouteLine(
    id = id,
    points = points,
    color = color,
    width = 6.dp,
    casingColor = Color.White,
    casingWidth = 8.dp,
)

private fun guidanceFraction(state: NavigatorState): Float {
    val total = state.guidance.totalSec.coerceAtLeast(1)
    return (state.guidance.elapsedSec.toFloat() / total).coerceIn(0f, 1f)
}

/** Позиция на маршруте по прогрессу ведения (линейная интерполяция между точками). */
private fun guidancePosition(state: NavigatorState): GeoPoint {
    val points = state.selectedRoute?.points.orEmpty()
    if (points.size < 2) return state.origin.point
    val position = guidanceFraction(state) * (points.size - 1)
    val index = position.toInt().coerceIn(0, points.size - 2)
    val t = (position - index).toDouble()
    val from = points[index]
    val to = points[index + 1]
    return GeoPoint(
        lat = from.lat + (to.lat - from.lat) * t,
        lon = from.lon + (to.lon - from.lon) * t,
    )
}
