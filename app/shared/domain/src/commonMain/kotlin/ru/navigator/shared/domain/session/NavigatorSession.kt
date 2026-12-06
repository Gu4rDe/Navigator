package ru.navigator.shared.domain.session

import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.navigator.shared.domain.fake.InMemoryEventRepository
import ru.navigator.shared.domain.fake.InMemoryRouteRepository
import ru.navigator.shared.domain.fake.InMemorySearchRepository
import ru.navigator.shared.domain.model.ChoiceKind
import ru.navigator.shared.domain.model.DemoData
import ru.navigator.shared.domain.model.DialogState
import ru.navigator.shared.domain.model.GuidanceState
import ru.navigator.shared.domain.model.Language
import ru.navigator.shared.domain.model.LocationMode
import ru.navigator.shared.domain.model.MapTheme
import ru.navigator.shared.domain.model.NavigatorState
import ru.navigator.shared.domain.model.Place
import ru.navigator.shared.domain.model.RouteSource
import ru.navigator.shared.domain.model.Scenario
import ru.navigator.shared.domain.model.Settings
import ru.navigator.shared.domain.model.SimulationSpeed
import ru.navigator.shared.domain.model.SnackbarMessage
import ru.navigator.shared.domain.model.SourceState
import ru.navigator.shared.domain.model.TravelMode
import ru.navigator.shared.domain.model.TripStats
import ru.navigator.shared.domain.model.Units
import ru.navigator.shared.domain.model.VoiceOption
import ru.navigator.shared.domain.repo.EventRepository
import ru.navigator.shared.domain.repo.RouteRepository
import ru.navigator.shared.domain.repo.SearchRepository

/**
 * Единый state holder приложения. Не зависит от Compose и Decompose, поэтому
 * проверяется обычными unit-тестами. Все действия синхронные, данные — демо.
 */
@Suppress("TooManyFunctions")
class NavigatorSession(
    private val searchRepository: SearchRepository = InMemorySearchRepository(),
    private val routeRepository: RouteRepository = InMemoryRouteRepository(),
    private val eventRepository: EventRepository = InMemoryEventRepository(),
    initialState: NavigatorState = NavigatorState(history = DemoData.history),
) {
    private val mutableState = MutableStateFlow(initialState)
    val state: StateFlow<NavigatorState> = mutableState.asStateFlow()

    private var snackbarSequence = 0L

    private fun update(transform: (NavigatorState) -> NavigatorState) {
        mutableState.value = transform(mutableState.value)
    }

    fun showSnackbar(text: String) {
        snackbarSequence += 1
        update { it.copy(snackbar = SnackbarMessage(snackbarSequence, text)) }
    }

    fun dismissSnackbar(id: Long) {
        update { if (it.snackbar?.id == id) it.copy(snackbar = null) else it }
    }

    // ── Первый запуск ─────────────────────────────────────────────────────

    fun setLocationMode(mode: LocationMode) {
        update { it.copy(locationMode = mode) }
    }

    fun allowLocation(mode: LocationMode) {
        update { it.copy(locationMode = mode) }
        showSnackbar(
            if (mode == LocationMode.None) "Продолжаем без геолокации" else "Геолокация включена",
        )
    }

    fun skipLocation() {
        update { it.copy(locationMode = LocationMode.None) }
        showSnackbar("Продолжаем без геолокации")
    }

    // ── Поиск и точки ─────────────────────────────────────────────────────

    fun updateQuery(query: String) {
        update { it.copy(query = query, results = searchRepository.search(query)) }
    }

    fun clearQuery() {
        update { it.copy(query = "", results = emptyList()) }
    }

    fun selectPlace(place: Place) {
        update {
            it.copy(
                destination = place,
                query = place.title,
                results = emptyList(),
                history = (listOf(place) + it.history.filterNot { item -> item.id == place.id }).take(5),
            )
        }
    }

    fun focusOnMap(place: Place) {
        update { it.copy(focusedPlace = place) }
    }

    /** Точка старта из карточки точки: «Отсюда» строит маршрут к прежней позиции. */
    fun setOrigin(place: Place) {
        update {
            it.copy(
                origin = place,
                destination = if (it.origin.id == place.id) it.destination else it.origin,
                routes = emptyList(),
                selectedRouteId = null,
            )
        }
    }

    fun toggleSaved() {
        val destination = state.value.destination
        if (destination == null) {
            showSnackbar("Сначала выберите точку")
            return
        }
        val nowSaved = destination.id !in state.value.savedIds
        update {
            it.copy(
                savedIds = if (nowSaved) it.savedIds + destination.id else it.savedIds - destination.id,
            )
        }
        showSnackbar(if (nowSaved) "Точка сохранена" else "Точка удалена из сохранённых")
    }

    fun swapEndpoints() {
        val current = state.value
        val destination = current.destination
        if (destination == null) {
            showSnackbar("Сначала выберите точку назначения")
            return
        }
        update { it.copy(origin = destination, destination = it.origin) }
    }

    // ── Параметры маршрута ────────────────────────────────────────────────

    private fun updateSettings(transform: (Settings) -> Settings) {
        update { it.copy(settings = transform(it.settings)) }
    }

    fun setAvoidTolls(value: Boolean) = updateSettings { it.copy(avoidTolls = value) }

    fun setAvoidTraffic(value: Boolean) = updateSettings { it.copy(avoidTraffic = value) }

    fun setExcludeUnknown(value: Boolean) = updateSettings { it.copy(excludeUnknown = value) }

    fun setTrainingScenario(value: Boolean) = updateSettings { it.copy(trainingScenario = value) }

    fun setAutoRecalculate(value: Boolean) = updateSettings { it.copy(autoRecalculate = value) }

    fun setSimulationMode(value: Boolean) = updateSettings { it.copy(simulationMode = value) }

    fun setTravelMode(mode: TravelMode) = updateSettings { it.copy(travelMode = mode) }

    fun buildRoutes() {
        val current = state.value
        val destination = current.destination
        if (destination == null) {
            showSnackbar("Выберите точку назначения")
            return
        }
        val routes = routeRepository.build(current.origin, destination, current.settings, avoidEvent = false)
        update {
            it.copy(
                routes = routes,
                selectedRouteId = routes.firstOrNull()?.id,
                routeError = if (routes.isEmpty()) "Маршрут не найден" else null,
            )
        }
    }

    fun requestRecalculate() {
        if (state.value.routes.isEmpty()) {
            showSnackbar("Сначала постройте маршрут")
            return
        }
        buildRoutes()
        showSnackbar("Маршрут пересчитан")
    }

    fun recalculateAvoidingEvent() {
        val current = state.value
        val destination = current.destination
        if (destination == null) {
            showSnackbar("Сначала выберите точку назначения")
            return
        }
        val routes = routeRepository.build(current.origin, destination, current.settings, avoidEvent = true)
        update { it.copy(routes = routes, selectedRouteId = routes.firstOrNull()?.id) }
        showSnackbar("Маршрут пересчитан в объезд ДТП")
    }

    fun selectRoute(id: String) {
        update { it.copy(selectedRouteId = id) }
    }

    // ── Ведение ───────────────────────────────────────────────────────────

    fun startGuidance(simulated: Boolean) {
        val route = state.value.selectedRoute
        if (route == null) {
            showSnackbar("Сначала постройте маршрут")
            return
        }
        val total = (route.etaMin * 60).coerceAtLeast(60)
        update {
            it.copy(
                guidance = GuidanceState(
                    active = true,
                    source = if (simulated || it.settings.trainingScenario) RouteSource.Replay else RouteSource.Live,
                    playing = true,
                    totalSec = total,
                    elapsedSec = total / 3,
                ),
            )
        }
    }

    fun togglePlay() {
        update {
            if (!it.guidance.active) it else it.copy(guidance = it.guidance.copy(playing = !it.guidance.playing))
        }
    }

    fun resume() {
        update {
            if (!it.guidance.active) it else it.copy(guidance = it.guidance.copy(playing = true))
        }
    }

    fun pause() {
        update {
            if (!it.guidance.active) it else it.copy(guidance = it.guidance.copy(playing = false))
        }
    }

    fun setSpeed(speed: SimulationSpeed) {
        update { it.copy(guidance = it.guidance.copy(speed = speed)) }
    }

    /** Один шаг симуляции; вызывается из UI, пока идёт воспроизведение. */
    fun tick() {
        val guidance = state.value.guidance
        if (!guidance.active || !guidance.playing) return
        val next = (guidance.elapsedSec + guidance.speed.factor).coerceAtMost(guidance.totalSec)
        update {
            it.copy(
                guidance = it.guidance.copy(
                    elapsedSec = next,
                    playing = next < guidance.totalSec,
                ),
            )
        }
    }

    fun toggleMute() {
        update { it.copy(guidance = it.guidance.copy(muted = !it.guidance.muted)) }
    }

    fun zoomIn() {
        update { it.copy(guidance = it.guidance.copy(zoom = (it.guidance.zoom + 1).coerceAtMost(3))) }
    }

    fun zoomOut() {
        update { it.copy(guidance = it.guidance.copy(zoom = (it.guidance.zoom - 1).coerceAtLeast(1))) }
    }

    fun finishGuidance() {
        val current = state.value
        val route = current.selectedRoute
        val stats = route?.let {
            TripStats(
                distanceKm = it.distanceKm,
                durationMin = it.etaMin,
                avgSpeedKph = (it.distanceKm / it.etaMin * 60).roundToInt(),
                deviationMin = 3,
            )
        }
        update {
            it.copy(
                arrival = stats,
                guidance = it.guidance.copy(active = false, playing = false),
            )
        }
    }

    // ── Прибытие и оценка ─────────────────────────────────────────────────

    /** Сброс состояния после поездки: карта снова в исходном режиме. */
    fun completeTrip() {
        update {
            it.copy(
                guidance = GuidanceState(),
                arrival = null,
                tripRated = false,
                rating = 0,
                selectedRouteId = null,
            )
        }
    }

    /** Обратный маршрут: точки меняются местами, маршрут строится заново. */
    fun reverseTrip() {
        update {
            it.copy(
                origin = it.destination ?: it.origin,
                destination = it.origin,
                routes = emptyList(),
                selectedRouteId = null,
                guidance = GuidanceState(),
                arrival = null,
                tripRated = false,
                rating = 0,
            )
        }
    }

    fun openRating() {
        update { it.copy(dialog = DialogState.Rating) }
    }

    fun rateTrip(stars: Int) {
        update { it.copy(rating = stars.coerceIn(1, 5)) }
    }

    fun submitRating() {
        update { it.copy(dialog = null, tripRated = true) }
        showSnackbar("Спасибо за оценку")
    }

    // ── Сценарии симуляции ────────────────────────────────────────────────

    fun triggerScenario(scenario: Scenario) {
        when (scenario) {
            Scenario.OffRoute -> {
                update { it.copy(guidance = it.guidance.copy(offRoute = true)) }
                showSnackbar("Симуляция: сход с маршрута")
            }

            Scenario.Stale -> {
                update {
                    it.copy(
                        sources = it.sources.map { source ->
                            if (source.id == "events") {
                                source.copy(state = SourceState.Stale, note = "данные устарели")
                            } else {
                                source
                            }
                        },
                    )
                }
                showSnackbar("Симуляция: данные событий устарели")
            }

            Scenario.Accident -> {
                update {
                    it.copy(
                        event = eventRepository.activeEvent(),
                        sources = it.sources.map { source ->
                            if (source.id == "events") {
                                source.copy(state = SourceState.Stale, note = "поток задерживается")
                            } else {
                                source
                            }
                        },
                    )
                }
                showSnackbar("Симуляция: ДТП на маршруте")
            }

            Scenario.Offline -> {
                update {
                    it.copy(
                        offline = true,
                        sources = it.sources.map { source ->
                            source.copy(state = SourceState.Offline, note = "нет сети")
                        },
                    )
                }
                showSnackbar("Симуляция: нет сети")
            }

            Scenario.Arrival -> {
                finishGuidance()
                showSnackbar("Симуляция: прибытие")
            }

            Scenario.NoCoverage -> {
                update { it.copy(noCoverage = true, coveragePercent = 0) }
                showSnackbar("Симуляция: районы без покрытия")
            }
        }
    }

    // ── Настройки и диалоги ───────────────────────────────────────────────

    @Suppress("CyclomaticComplexMethod")
    fun openDialog(kind: ChoiceKind) {
        val current = state.value
        val options = when (kind) {
            ChoiceKind.Language -> Language.entries.map { it.label }
            ChoiceKind.Voice -> VoiceOption.entries.map { it.label }
            ChoiceKind.Units -> Units.entries.map { it.label }
            ChoiceKind.WarningDistance -> listOf("300 м", "500 м", "1000 м")
            ChoiceKind.MapTheme -> MapTheme.entries.map { it.label }
            ChoiceKind.Departure -> listOf("Сейчас", "Через 15 мин", "Через 30 мин", "Через час")
        }
        val selectedIndex = when (kind) {
            ChoiceKind.Language -> Language.entries.indexOf(current.settings.language)
            ChoiceKind.Voice -> VoiceOption.entries.indexOf(current.settings.voice)
            ChoiceKind.Units -> Units.entries.indexOf(current.settings.units)
            ChoiceKind.WarningDistance -> warningDistances.indexOf(current.settings.warningDistanceM).coerceAtLeast(0)
            ChoiceKind.MapTheme -> MapTheme.entries.indexOf(current.settings.mapTheme)
            ChoiceKind.Departure -> departureMinutes.indexOf(current.settings.departureDelayMin).coerceAtLeast(0)
        }
        val title = when (kind) {
            ChoiceKind.Language -> "Язык"
            ChoiceKind.Voice -> "Голос подсказок"
            ChoiceKind.Units -> "Единицы измерения"
            ChoiceKind.WarningDistance -> "Порог предупреждений"
            ChoiceKind.MapTheme -> "Режим карты"
            ChoiceKind.Departure -> "Отправление"
        }
        update { it.copy(dialog = DialogState.Choice(kind, title, options, selectedIndex)) }
    }

    @Suppress("CyclomaticComplexMethod", "ReturnCount")
    fun selectDialogOption(index: Int) {
        val choice = state.value.dialog as? DialogState.Choice ?: return
        when (choice.kind) {
            ChoiceKind.Language -> {
                val value = Language.entries.getOrNull(index) ?: return
                update { it.copy(settings = it.settings.copy(language = value), dialog = null) }
                showSnackbar("Язык: ${value.label} (демо)")
            }

            ChoiceKind.Voice -> {
                val value = VoiceOption.entries.getOrNull(index) ?: return
                update { it.copy(settings = it.settings.copy(voice = value), dialog = null) }
                showSnackbar("Голос: ${value.label}")
            }

            ChoiceKind.Units -> {
                val value = Units.entries.getOrNull(index) ?: return
                update { it.copy(settings = it.settings.copy(units = value), dialog = null) }
                showSnackbar("Единицы: ${value.label}")
            }

            ChoiceKind.WarningDistance -> {
                val value = warningDistances.getOrNull(index) ?: return
                update { it.copy(settings = it.settings.copy(warningDistanceM = value), dialog = null) }
                showSnackbar("Порог: $value м")
            }

            ChoiceKind.MapTheme -> {
                val value = MapTheme.entries.getOrNull(index) ?: return
                update { it.copy(settings = it.settings.copy(mapTheme = value), dialog = null) }
                showSnackbar("Режим карты: ${value.label}")
            }

            ChoiceKind.Departure -> {
                val value = departureMinutes.getOrNull(index) ?: return
                update { it.copy(settings = it.settings.copy(departureDelayMin = value), dialog = null) }
                showSnackbar(if (value == 0) "Отправление: сейчас" else "Отправление через $value мин")
            }
        }
    }

    fun openResetDialog() {
        update { it.copy(dialog = DialogState.ResetData) }
    }

    fun confirmReset() {
        update {
            it.copy(
                dialog = null,
                history = emptyList(),
                savedIds = emptySet(),
                settings = Settings(),
                routes = emptyList(),
                selectedRouteId = null,
                destination = null,
                focusedPlace = null,
            )
        }
        showSnackbar("Локальные данные сброшены")
    }

    fun openLicense(kind: LicenseKind) {
        update { it.copy(dialog = DialogState.Text(kind.title, kind.body)) }
    }

    fun dismissDialog() {
        update { it.copy(dialog = null) }
    }

    private companion object {
        val warningDistances = listOf(300, 500, 1000)
        val departureMinutes = listOf(0, 15, 30, 60)
    }
}

/** Локальные тексты лицензий: доступны полностью offline. */
enum class LicenseKind(val title: String, val body: String) {
    MapData(
        title = "Данные карты",
        body = "© OpenStreetMap contributors.\n\n" +
            "Данные карты доступны по лицензии Open Database License (ODbL) 1.0. " +
            "Вы можете свободно использовать, изменять и распространять данные при " +
            "сохранении указания авторства и распространении производных данных " +
            "на тех же условиях.",
    ),
    Cartography(
        title = "Лицензии картографии",
        body = "ODbL 1.0 — база данных OpenStreetMap.\n\n" +
            "Стили предоставляет OpenFreeMap. Рендеринг карты — MapLibre. " +
            "Условия использования стилей и тайлов приведены на сайтах поставщиков.\n\n" +
            "Иконки: Font Awesome Free 7.3.1, лицензия CC BY 4.0.",
    ),
    Legal(
        title = "Правовая информация",
        body = "Приложение «Навигатор», версия 1.4.2.\n\n" +
            "Демонстрационные данные не отражают реальную дорожную обстановку. " +
            "Позиция обрабатывается на устройстве. История поиска и сохранённые " +
            "точки хранятся локально и не передаются на сервер.\n\n" +
            "© 2025 Навигатор",
    ),
}
