package ru.navigator.shared.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import ru.navigator.shared.domain.fake.InMemoryRouteRepository
import ru.navigator.shared.domain.model.DemoData
import ru.navigator.shared.domain.model.Settings

class RouteGeometryTest {

    private val repository = InMemoryRouteRepository()

    @Test
    fun routesConnectOriginAndDestination() {
        val routes = repository.build(DemoData.currentLocation, DemoData.gorkyPark, Settings(), avoidEvent = false)
        routes.forEach { route ->
            assertTrue(route.points.size >= 2, "route ${route.id} has geometry")
            assertEquals(DemoData.currentLocation.point, route.points.first())
            assertEquals(DemoData.gorkyPark.point, route.points.last())
        }
    }

    @Test
    fun variantsHaveDistinctGeometry() {
        val routes = repository.build(DemoData.currentLocation, DemoData.gorkyPark, Settings(), avoidEvent = false)
        val middles = routes.map { it.points[it.points.size / 2] }
        assertEquals(middles.size, middles.distinct().size, "each variant bends differently")
    }

    @Test
    fun geometryIsDeterministic() {
        val first = repository.build(DemoData.currentLocation, DemoData.work, Settings(), avoidEvent = false)
        val second = repository.build(DemoData.currentLocation, DemoData.work, Settings(), avoidEvent = false)
        assertEquals(first, second)
    }

    @Test
    fun avoidEventKeepsGeometry() {
        val plain = repository.build(DemoData.currentLocation, DemoData.home, Settings(), avoidEvent = false)
        val avoiding = repository.build(DemoData.currentLocation, DemoData.home, Settings(), avoidEvent = true)
        assertEquals(plain.map { it.points }, avoiding.map { it.points })
        assertNotEquals(plain.first().tag, avoiding.first().tag)
    }
}
