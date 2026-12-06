package ru.navigator.android

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import ru.navigator.shared.domain.model.DemoData
import ru.navigator.shared.domain.model.GuidanceState
import ru.navigator.shared.domain.model.NavigatorState
import ru.navigator.shared.domain.model.TripStats
import ru.navigator.shared.domain.session.LicenseKind
import ru.navigator.shared.ui.screens.AboutScreen
import ru.navigator.shared.ui.screens.ArrivalScreen
import ru.navigator.shared.ui.screens.BuildScreen
import ru.navigator.shared.ui.screens.EventScreen
import ru.navigator.shared.ui.screens.GuidanceScreen
import ru.navigator.shared.ui.screens.MapScreen
import ru.navigator.shared.ui.screens.PointScreen
import ru.navigator.shared.ui.screens.PreviewScreen
import ru.navigator.shared.ui.screens.SearchScreen
import ru.navigator.shared.ui.screens.SettingsScreen
import ru.navigator.shared.ui.screens.StatusScreen
import ru.navigator.shared.ui.screens.WelcomeScreen

private fun previewState() = NavigatorState(
    destination = DemoData.tverskaya15,
    history = DemoData.history,
    routes = ru.navigator.shared.domain.fake.InMemoryRouteRepository()
        .build(DemoData.currentLocation, DemoData.tverskaya15, ru.navigator.shared.domain.model.Settings(), false),
    selectedRouteId = "fast",
)

private val previewGuidance = previewState().copy(
    guidance = GuidanceState(active = true, playing = false, elapsedSec = 620),
)

private val previewArrival = previewState().copy(
    arrival = TripStats(distanceKm = 18.4, durationMin = 31, avgSpeedKph = 36, deviationMin = 3),
)

@Preview(name = "1 Welcome", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PreviewWelcome() = WelcomeScreen(
    state = previewState(),
    onSelectLocationMode = {},
    onAllow = {},
    onSkip = {},
)

@Preview(name = "2 Map", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PreviewMap() = MapScreen(
    state = previewState(),
    onSearch = {},
    onBuildRoute = {},
    onEvent = {},
    onStatus = {},
    onSettings = {},
    onAbout = {},
    onRecenter = {},
)

@Preview(name = "3 Search", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PreviewSearch() = SearchScreen(
    state = previewState(),
    onBack = {},
    onQueryChange = {},
    onClearQuery = {},
    onSelectHistory = {},
    onSelectResult = {},
    onSelectHome = {},
    onSelectWork = {},
)

@Preview(name = "4 Point", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PreviewPoint() = PointScreen(
    state = previewState(),
    onBack = {},
    onRouteHere = {},
    onRouteFrom = {},
    onRecalc = {},
    onSave = {},
    onShowOnMap = {},
)

@Preview(name = "5 Build", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PreviewBuild() = BuildScreen(
    state = previewState(),
    onBack = {},
    onBuild = {},
    onSwap = {},
    onToggleTolls = {},
    onToggleTraffic = {},
    onToggleUnknown = {},
    onToggleTraining = {},
    onTravelMode = {},
    onDeparture = {},
)

@Preview(name = "6 PreviewRoutes", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PreviewRoutes() = PreviewScreen(
    state = previewState(),
    onBack = {},
    onSelectRoute = {},
    onStart = {},
    onSimulate = {},
)

@Preview(name = "7 Guidance", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PreviewGuidance() = GuidanceScreen(
    state = previewGuidance,
    onFinish = {},
    onToggleMute = {},
    onZoomIn = {},
    onZoomOut = {},
)

@Preview(name = "8 Arrival", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PreviewArrival() = ArrivalScreen(
    state = previewArrival,
    onToMap = {},
    onReverse = {},
    onRate = {},
)

@Preview(name = "9 Event", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PreviewEvent() = EventScreen(
    state = previewState(),
    onBack = {},
    onRecalculate = {},
    onShowOnMap = {},
)

@Preview(name = "10 Settings", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PreviewSettings() = SettingsScreen(
    state = previewState(),
    onBack = {},
    onOpenLanguage = {},
    onOpenVoice = {},
    onOpenUnits = {},
    onOpenWarning = {},
    onOpenMapTheme = {},
    onAutoRecalculate = {},
    onSimulationMode = {},
    onReset = {},
)

@Preview(name = "11 Status", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PreviewStatus() = StatusScreen(
    state = previewGuidance,
    onBack = {},
    onPlay = {},
    onPause = {},
    onSpeed = {},
    onScenario = {},
)

@Preview(name = "12 About", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun PreviewAbout() = AboutScreen(
    onBack = {},
    onLicense = { _: LicenseKind -> },
)
