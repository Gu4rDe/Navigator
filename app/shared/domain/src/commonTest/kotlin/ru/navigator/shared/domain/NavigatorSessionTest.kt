package ru.navigator.shared.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import ru.navigator.shared.domain.fake.InMemorySearchRepository
import ru.navigator.shared.domain.model.DemoData
import ru.navigator.shared.domain.model.LocationMode
import ru.navigator.shared.domain.model.Settings
import ru.navigator.shared.domain.model.Units
import ru.navigator.shared.domain.session.NavigatorSession

class NavigatorSessionTest {
    private fun session() = NavigatorSession()

    @Test
    fun continuingWelcomePreservesSelectedLocationMode() {
        val exact = session()
        exact.setLocationMode(LocationMode.Exact)
        exact.allowLocation(LocationMode.Exact)
        assertEquals(LocationMode.Exact, exact.state.value.locationMode)

        val approximate = session()
        approximate.setLocationMode(LocationMode.Approximate)
        approximate.allowLocation(LocationMode.Approximate)
        assertEquals(LocationMode.Approximate, approximate.state.value.locationMode)

        val none = session()
        none.setLocationMode(LocationMode.None)
        none.allowLocation(LocationMode.None)
        assertEquals(LocationMode.None, none.state.value.locationMode)
    }

    @Test
    fun searchFindsPlacesByPrefix() {
        val repository = InMemorySearchRepository()
        val result = repository.search("Твер")
        assertTrue(result.any { it.title == "Тверская улица" })
        assertTrue(repository.search("").isEmpty())
    }

    @Test
    fun selectingPlaceStoresDestinationAndHistory() {
        val session = session()
        session.selectPlace(DemoData.tverskaya15)

        assertEquals(DemoData.tverskaya15, session.state.value.destination)
        assertEquals(DemoData.tverskaya15, session.state.value.history.first())
    }

    @Test
    fun buildRoutesCreatesThreeVariants() {
        val session = session()
        session.selectPlace(DemoData.work)
        session.buildRoutes()

        val state = session.state.value
        assertEquals(3, state.routes.size)
        assertEquals(state.routes.first().id, state.selectedRouteId)
        assertNull(state.routeError)
    }

    @Test
    fun buildWithoutDestinationShowsSnackbar() {
        val session = session()
        session.buildRoutes()

        assertTrue(session.state.value.routes.isEmpty())
        assertNotNull(session.state.value.snackbar)
    }

    @Test
    fun unitsChangeRouteFormattingInput() {
        val session = session()
        session.selectPlace(DemoData.work)
        session.openDialog(ru.navigator.shared.domain.model.ChoiceKind.Units)
        session.selectDialogOption(Units.Miles.ordinal)

        assertEquals(Units.Miles, session.state.value.settings.units)
        assertNull(session.state.value.dialog)
    }

    @Test
    fun warningDistanceCanBeChanged() {
        val session = session()
        session.openDialog(ru.navigator.shared.domain.model.ChoiceKind.WarningDistance)
        session.selectDialogOption(2)

        assertEquals(1000, session.state.value.settings.warningDistanceM)
    }

    @Test
    fun travelModeAffectsEta() {
        val car = session()
        car.selectPlace(DemoData.work)
        car.buildRoutes()
        val carEta = car.state.value.routes.first().etaMin

        val walk = session()
        walk.selectPlace(DemoData.work)
        walk.setTravelMode(ru.navigator.shared.domain.model.TravelMode.Walk)
        walk.buildRoutes()
        val walkEta = walk.state.value.routes.first().etaMin

        assertTrue(walkEta > carEta)
    }

    @Test
    fun guidanceFinishesIntoTripStats() {
        val session = session()
        session.selectPlace(DemoData.work)
        session.buildRoutes()
        session.startGuidance(simulated = false)
        assertTrue(session.state.value.guidance.active)

        session.finishGuidance()
        val stats = session.state.value.arrival
        assertNotNull(stats)
        assertTrue(stats.distanceKm > 0)
        assertTrue(stats.durationMin > 0)
        assertTrue(!session.state.value.guidance.active)
    }

    @Test
    fun ratingFlowMarksTripRated() {
        val session = session()
        session.openRating()
        session.rateTrip(4)
        session.submitRating()

        assertEquals(4, session.state.value.rating)
        assertTrue(session.state.value.tripRated)
        assertNull(session.state.value.dialog)
    }

    @Test
    fun resetClearsHistoryAndSettings() {
        val session = session()
        session.selectPlace(DemoData.work)
        session.setAvoidTolls(true)
        session.confirmReset()

        val state = session.state.value
        assertTrue(state.history.isEmpty())
        assertEquals(Settings(), state.settings)
        assertNull(state.destination)
    }

    @Test
    fun offlineScenarioMarksAllSources() {
        val session = session()
        session.triggerScenario(ru.navigator.shared.domain.model.Scenario.Offline)

        val state = session.state.value
        assertTrue(state.offline)
        assertTrue(state.sources.all { it.state == ru.navigator.shared.domain.model.SourceState.Offline })
    }

    @Test
    fun swapEndpointsRequiresDestination() {
        val session = session()
        session.swapEndpoints()

        assertNotNull(session.state.value.snackbar)
    }

    @Test
    fun reverseTripSwapsOriginAndDestination() {
        val session = session()
        session.selectPlace(DemoData.work)
        session.buildRoutes()
        session.finishGuidance()
        session.reverseTrip()

        val state = session.state.value
        assertEquals(DemoData.work, state.origin)
        assertEquals(DemoData.currentLocation, state.destination)
        assertTrue(state.routes.isEmpty())
    }

    @Test
    fun staleScenarioMarksEventSourceStale() {
        val session = session()
        session.triggerScenario(ru.navigator.shared.domain.model.Scenario.Stale)

        val source = session.state.value.sources.first { it.id == "events" }
        assertEquals(ru.navigator.shared.domain.model.SourceState.Stale, source.state)
    }

    @Test
    fun noCoverageScenarioRemovesCoverage() {
        val session = session()
        session.triggerScenario(ru.navigator.shared.domain.model.Scenario.NoCoverage)

        val state = session.state.value
        assertTrue(state.noCoverage)
        assertEquals(0, state.coveragePercent)
    }

    @Test
    fun tickStopsAtRouteEnd() {
        val session = session()
        session.selectPlace(DemoData.work)
        session.buildRoutes()
        session.startGuidance(simulated = true)
        session.setSpeed(ru.navigator.shared.domain.model.SimulationSpeed.X4)

        repeat(500) { session.tick() }

        val guidance = session.state.value.guidance
        assertEquals(guidance.totalSec, guidance.elapsedSec)
        assertTrue(!guidance.playing)
    }
}
