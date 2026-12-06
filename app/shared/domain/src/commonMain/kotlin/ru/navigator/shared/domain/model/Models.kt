package ru.navigator.shared.domain.model

import kotlinx.serialization.Serializable

/** Режим геолокации, выбранный на экране первого запуска. */
enum class LocationMode(val title: String, val subtitle: String) {
    Exact("Точная геолокация", "Ведение и голосовые подсказки"),
    Approximate("Приблизительная", "Позиция с погрешностью до 500 м"),
    None("Без геолокации", "Ручной выбор точки старта"),
}

/** Способ передвижения: влияет на скорость и ETA демо-маршрутов. */
enum class TravelMode(val label: String, val speedKph: Double) {
    Car("Авто", 34.5),
    Walk("Пешком", 4.8),
    Bike("Вело", 15.0),
}

enum class Units(val label: String, val distanceSuffix: String) {
    Kilometers("Километры", "км"),
    Miles("Мили", "миль"),
}

enum class MapTheme(val label: String) {
    Auto("Авто"),
    Day("День"),
    Night("Ночь"),
}

enum class VoiceOption(val label: String) {
    Alena("Алёна, женский"),
    Dmitry("Дмитрий, мужской"),
    Off("Без голоса"),
}

enum class Language(val label: String) {
    System("Системный"),
    Russian("Русский"),
    English("English"),
}

enum class RouteSource {
    Live,
    Replay,
}

enum class SimulationSpeed(val factor: Int, val label: String) {
    X1(1, "1×"),
    X2(2, "2×"),
    X4(4, "4×"),
}

/** Учебные сценарии панели симуляции. */
enum class Scenario(val label: String) {
    OffRoute("Off-route"),
    Stale("Stale"),
    Accident("ДТП"),
    Offline("Offline"),
    Arrival("Прибытие"),
    NoCoverage("Нет покрытия"),
}

enum class SourceState {
    Ok,
    Stale,
    Offline,
    Unknown,
}

enum class RouteTone {
    Success,
    Info,
    Warning,
}

enum class ManeuverIcon {
    Right,
    Left,
    Finish,
}

@Serializable
data class GeoPoint(
    val lat: Double,
    val lon: Double,
)

@Serializable
data class Place(
    val id: String,
    val title: String,
    val subtitle: String,
    val point: GeoPoint,
)

@Serializable
data class Settings(
    val language: Language = Language.System,
    val voice: VoiceOption = VoiceOption.Alena,
    val units: Units = Units.Kilometers,
    val autoRecalculate: Boolean = true,
    val warningDistanceM: Int = 300,
    val mapTheme: MapTheme = MapTheme.Auto,
    val simulationMode: Boolean = false,
    val avoidTolls: Boolean = false,
    val avoidTraffic: Boolean = true,
    val excludeUnknown: Boolean = true,
    val travelMode: TravelMode = TravelMode.Car,
    val trainingScenario: Boolean = false,
    val departureDelayMin: Int = 0,
)

@Serializable
data class Maneuver(
    val icon: ManeuverIcon,
    val distanceM: Int,
    val text: String,
)

@Serializable
data class RouteOption(
    val id: String,
    val etaMin: Int,
    val distanceKm: Double,
    val trafficMin: Int,
    val tag: String,
    val tone: RouteTone,
    val avoidsEvent: Boolean = false,
    val points: List<GeoPoint> = emptyList(),
)

@Serializable
data class RoadEvent(
    val id: String,
    val title: String,
    val description: String,
    val location: String,
    val severity: String,
    val fromTime: String,
    val toTime: String,
    val confidence: Int,
    val point: GeoPoint,
    val active: Boolean = true,
    val distanceM: Int = 300,
)

@Serializable
data class SourceStatus(
    val id: String,
    val title: String,
    val updated: String,
    val state: SourceState,
    val note: String,
)

@Serializable
data class TripStats(
    val distanceKm: Double,
    val durationMin: Int,
    val avgSpeedKph: Int,
    val deviationMin: Int,
)

@Serializable
data class GuidanceState(
    val active: Boolean = false,
    val source: RouteSource = RouteSource.Live,
    val muted: Boolean = false,
    val zoom: Int = 2,
    val elapsedSec: Int = 0,
    val totalSec: Int = 31 * 60,
    val offRoute: Boolean = false,
    val playing: Boolean = false,
    val speed: SimulationSpeed = SimulationSpeed.X1,
    val maneuverIndex: Int = 0,
)

@Serializable
data class SnackbarMessage(
    val id: Long,
    val text: String,
)

@Serializable
enum class ChoiceKind {
    Language,
    Voice,
    Units,
    WarningDistance,
    MapTheme,
    Departure,
}

@Serializable
sealed interface DialogState {
    @Serializable
    data object ResetData : DialogState

    @Serializable
    data object Rating : DialogState

    @Serializable
    data class Choice(
        val kind: ChoiceKind,
        val title: String,
        val options: List<String>,
        val selectedIndex: Int,
    ) : DialogState

    @Serializable
    data class Text(
        val title: String,
        val body: String,
    ) : DialogState
}

/** Полное состояние приложения: живёт в RootComponent и переживает переходы. */
@Serializable
data class NavigatorState(
    val locationMode: LocationMode = LocationMode.Exact,
    val settings: Settings = Settings(),
    val query: String = "",
    val results: List<Place> = emptyList(),
    val history: List<Place> = emptyList(),
    val savedIds: Set<String> = emptySet(),
    val origin: Place = DemoData.currentLocation,
    val destination: Place? = null,
    val focusedPlace: Place? = null,
    val routes: List<RouteOption> = emptyList(),
    val selectedRouteId: String? = null,
    val routeError: String? = null,
    val guidance: GuidanceState = GuidanceState(),
    val event: RoadEvent = DemoData.accident,
    val sources: List<SourceStatus> = DemoData.sources,
    val arrival: TripStats? = null,
    val rating: Int = 0,
    val tripRated: Boolean = false,
    val snackbar: SnackbarMessage? = null,
    val dialog: DialogState? = null,
    val coveragePercent: Int = 82,
    val offline: Boolean = false,
    val noCoverage: Boolean = false,
) {
    val selectedRoute: RouteOption?
        get() = routes.firstOrNull { it.id == selectedRouteId }
}
