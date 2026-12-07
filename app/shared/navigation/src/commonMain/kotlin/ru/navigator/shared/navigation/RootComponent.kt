package ru.navigator.shared.navigation

import com.arkivanov.decompose.ComponentContext
import com.arkivanov.decompose.router.stack.ChildStack
import com.arkivanov.decompose.router.stack.StackNavigation
import com.arkivanov.decompose.router.stack.childStack
import com.arkivanov.decompose.router.stack.pop
import com.arkivanov.decompose.router.stack.replaceAll
import com.arkivanov.decompose.router.stack.replaceCurrent
import com.arkivanov.decompose.value.Value
import kotlinx.serialization.Serializable
import ru.navigator.shared.domain.model.DemoData
import ru.navigator.shared.domain.model.LocationMode
import ru.navigator.shared.domain.model.Place
import ru.navigator.shared.domain.session.LicenseKind
import ru.navigator.shared.domain.session.NavigatorSession

private const val NAVIGATOR_STATE_KEY = "navigator_state"

/** Экраны мобильного макета (mobile.uipage, screen.*). */
@Serializable
sealed interface ScreenConfig {
    @Serializable data object Welcome : ScreenConfig

    @Serializable data object Map : ScreenConfig

    @Serializable data object Search : ScreenConfig

    @Serializable data object Point : ScreenConfig

    @Serializable data object Build : ScreenConfig

    @Serializable data object Preview : ScreenConfig

    @Serializable data object Guidance : ScreenConfig

    @Serializable data object Arrival : ScreenConfig

    @Serializable data object Event : ScreenConfig

    @Serializable data object Settings : ScreenConfig

    @Serializable data object OfflineMaps : ScreenConfig

    @Serializable data object Status : ScreenConfig

    @Serializable data object About : ScreenConfig
}

/**
 * Корневой компонент: владеет стеком экранов и единственным state holder —
 * [NavigatorSession]. Экраны остаются stateless и получают состояние + колбэки.
 */
@Suppress("TooManyFunctions")
class RootComponent(
    context: ComponentContext,
    initialMapTheme: ru.navigator.shared.domain.model.MapTheme? = null,
) : ComponentContext by context {

    val session = NavigatorSession(
        initialState = (
            stateKeeper
                .consume(
                    key = NAVIGATOR_STATE_KEY,
                    strategy = ru.navigator.shared.domain.model.NavigatorState.serializer(),
                )
                ?: ru.navigator.shared.domain.model.NavigatorState(history = DemoData.history)
            )
            .let { state ->
                if (initialMapTheme == null) {
                    state
                } else {
                    state.copy(settings = state.settings.copy(mapTheme = initialMapTheme))
                }
            },
    )

    init {
        stateKeeper.register(
            key = NAVIGATOR_STATE_KEY,
            strategy = ru.navigator.shared.domain.model.NavigatorState.serializer(),
            supplier = { session.state.value },
        )
    }

    private val navigation = StackNavigation<ScreenConfig>()

    val stack: Value<ChildStack<ScreenConfig, ScreenComponent>> = childStack(
        source = navigation,
        serializer = ScreenConfig.serializer(),
        initialConfiguration = ScreenConfig.Map,
        handleBackButton = true,
        childFactory = ::createChild,
    )

    private fun createChild(config: ScreenConfig, componentContext: ComponentContext): ScreenComponent = ScreenComponent(config, componentContext)

    // ── Навигация ─────────────────────────────────────────────────────────

    /** Открывает экран, не создавая дубликат в стеке. */
    private fun open(config: ScreenConfig) {
        navigation.navigate(
            transformer = { stack ->
                when {
                    stack.last() == config -> stack
                    stack.contains(config) -> stack.take(stack.indexOfLast { it == config } + 1)
                    else -> stack + config
                }
            },
            onComplete = { _, _ -> },
        )
    }

    /** Возвращает на карту (если её нет в стеке — создаёт корнем) и опционально открывает экран сверху. */
    private fun toMapThen(config: ScreenConfig? = null) {
        navigation.navigate(
            transformer = { stack ->
                val index = stack.indexOfLast { it == ScreenConfig.Map }
                val base = if (index >= 0) stack.take(index + 1) else listOf(ScreenConfig.Map)
                if (config == null || base.last() == config) base else base + config
            },
            onComplete = { _, _ -> },
        )
    }

    fun back() {
        navigation.pop()
    }

    fun onBack() = back()

    // ── Первый запуск ─────────────────────────────────────────────────────

    fun selectLocationMode(mode: LocationMode) = session.setLocationMode(mode)

    fun allowLocation(mode: LocationMode) {
        session.allowLocation(mode)
        navigation.replaceAll(ScreenConfig.Map)
    }

    fun skipLocation() {
        session.skipLocation()
        navigation.replaceAll(ScreenConfig.Map)
    }

    // ── Карта ─────────────────────────────────────────────────────────────

    fun openSearch() = open(ScreenConfig.Search)

    fun openEvent() = open(ScreenConfig.Event)

    fun openStatus() = open(ScreenConfig.Status)

    fun openSettings() = open(ScreenConfig.Settings)

    fun openOfflineMaps() = open(ScreenConfig.OfflineMaps)

    fun openAbout() = open(ScreenConfig.About)

    /** Отказ в разрешении геолокации: сообщаем и продолжаем на демо-позиции. */
    fun notifyLocationDenied(permanent: Boolean) {
        session.showSnackbar(
            if (permanent) {
                "Разрешение на геолокацию отключено, показана демо-позиция"
            } else {
                "Нет разрешения на геолокацию, показана демо-позиция"
            },
        )
    }

    fun notifyLocationUnavailable() {
        session.showSnackbar("Геопозиция не найдена, показана демо-позиция")
    }

    fun openDestinationOnMap() {
        session.state.value.destination?.let(session::focusOnMap)
        toMapThen()
    }

    fun buildRouteFromMap() = open(ScreenConfig.Build)

    // ── Поиск и точка ─────────────────────────────────────────────────────

    fun updateQuery(value: String) = session.updateQuery(value)

    fun clearQuery() = session.clearQuery()

    fun selectPlace(place: Place) {
        session.selectPlace(place)
        open(ScreenConfig.Point)
    }

    fun selectHome() = selectPlace(DemoData.home)

    fun selectWork() = selectPlace(DemoData.work)

    fun routeHere() {
        if (session.state.value.destination == null) {
            session.showSnackbar("Сначала выберите точку")
            return
        }
        toMapThen(ScreenConfig.Build)
    }

    fun routeFrom() {
        val current = session.state.value
        val place = current.destination ?: current.origin
        session.setOrigin(place)
        toMapThen(ScreenConfig.Build)
    }

    fun recalculateFromPoint() = session.requestRecalculate()

    fun toggleSaved() = session.toggleSaved()

    fun showPointOnMap() {
        session.state.value.destination?.let(session::focusOnMap)
        toMapThen()
    }

    // ── Построение и предпросмотр ─────────────────────────────────────────

    fun swapEndpoints() = session.swapEndpoints()

    fun setAvoidTolls(value: Boolean) = session.setAvoidTolls(value)

    fun setAvoidTraffic(value: Boolean) = session.setAvoidTraffic(value)

    fun setExcludeUnknown(value: Boolean) = session.setExcludeUnknown(value)

    fun setTrainingScenario(value: Boolean) = session.setTrainingScenario(value)

    fun setTravelMode(index: Int) {
        ru.navigator.shared.domain.model.TravelMode.entries.getOrNull(index)?.let(session::setTravelMode)
    }

    fun openDeparture() = session.openDialog(ru.navigator.shared.domain.model.ChoiceKind.Departure)

    fun submitRoute() {
        val destination = session.state.value.destination
        if (destination == null) {
            session.showSnackbar("Выберите точку назначения")
            return
        }
        session.buildRoutes()
        open(ScreenConfig.Preview)
    }

    fun selectRoute(id: String) = session.selectRoute(id)

    fun startGuidance() {
        session.startGuidance(simulated = false)
        navigation.replaceCurrent(ScreenConfig.Guidance)
    }

    fun simulateGuidance() {
        session.startGuidance(simulated = true)
        navigation.replaceCurrent(ScreenConfig.Guidance)
    }

    // ── Ведение и прибытие ────────────────────────────────────────────────

    fun toggleMute() = session.toggleMute()

    fun zoomIn() = session.zoomIn()

    fun zoomOut() = session.zoomOut()

    fun finishGuidance() {
        session.finishGuidance()
        open(ScreenConfig.Arrival)
    }

    fun backToMapAfterTrip() {
        session.completeTrip()
        toMapThen()
    }

    fun reverseRoute() {
        session.reverseTrip()
        toMapThen(ScreenConfig.Build)
    }

    fun openRating() = session.openRating()

    // ── Событие ───────────────────────────────────────────────────────────

    fun recalculateAvoidingEvent() {
        if (session.state.value.destination == null) {
            session.showSnackbar("Сначала выберите точку назначения")
            return
        }
        session.recalculateAvoidingEvent()
        toMapThen(ScreenConfig.Preview)
    }

    // ── Настройки ─────────────────────────────────────────────────────────

    fun openLanguage() = session.openDialog(ru.navigator.shared.domain.model.ChoiceKind.Language)

    fun openVoice() = session.openDialog(ru.navigator.shared.domain.model.ChoiceKind.Voice)

    fun openUnits() = session.openDialog(ru.navigator.shared.domain.model.ChoiceKind.Units)

    fun openWarningDistance() = session.openDialog(ru.navigator.shared.domain.model.ChoiceKind.WarningDistance)

    fun openMapTheme() = session.openDialog(ru.navigator.shared.domain.model.ChoiceKind.MapTheme)

    fun setAutoRecalculate(value: Boolean) = session.setAutoRecalculate(value)

    fun setSimulationMode(value: Boolean) = session.setSimulationMode(value)

    fun requestReset() = session.openResetDialog()

    fun confirmReset() = session.confirmReset()

    // ── Статус и симуляция ────────────────────────────────────────────────

    fun playSimulation() {
        if (!session.state.value.guidance.active) {
            session.startGuidance(simulated = true)
        }
        session.resume()
    }

    fun pauseSimulation() = session.pause()

    fun setSimulationSpeed(index: Int) {
        ru.navigator.shared.domain.model.SimulationSpeed.entries.getOrNull(index)?.let(session::setSpeed)
    }

    fun triggerScenario(scenario: ru.navigator.shared.domain.model.Scenario) {
        session.triggerScenario(scenario)
        if (scenario == ru.navigator.shared.domain.model.Scenario.Arrival) {
            open(ScreenConfig.Arrival)
        }
    }

    // ── О программе и диалоги ─────────────────────────────────────────────

    fun openLicense(kind: LicenseKind) = session.openLicense(kind)

    fun selectDialogOption(index: Int) = session.selectDialogOption(index)

    fun dismissDialog() = session.dismissDialog()

    fun submitRating() = session.submitRating()

    fun rateTrip(stars: Int) = session.rateTrip(stars)

    fun tick() = session.tick()

    fun dismissSnackbar(id: Long) = session.dismissSnackbar(id)
}

class ScreenComponent(
    val config: ScreenConfig,
    context: ComponentContext,
) : ComponentContext by context
