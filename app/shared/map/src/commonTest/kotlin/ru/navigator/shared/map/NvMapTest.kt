package ru.navigator.shared.map

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import ru.navigator.shared.domain.model.GeoPoint
import ru.navigator.shared.domain.model.LocationMode
import ru.navigator.shared.domain.model.MapTheme

class NvMapStyleTest {

    private val config = NvMapConfig(dayStyleUri = "day", nightStyleUri = "night")

    @Test
    fun dayThemeUsesDayStyle() {
        assertEquals("day", config.styleUriFor(MapTheme.Day, systemDark = true))
    }

    @Test
    fun nightThemeUsesNightStyle() {
        assertEquals("night", config.styleUriFor(MapTheme.Night, systemDark = false))
    }

    @Test
    fun autoThemeFollowsSystem() {
        assertEquals("day", config.styleUriFor(MapTheme.Auto, systemDark = false))
        assertEquals("night", config.styleUriFor(MapTheme.Auto, systemDark = true))
    }
}

class NvLocationPermissionTest {

    @Test
    fun requestsOnlyForLocationModes() {
        assertTrue(shouldRequestLocationPermission(LocationMode.Exact, NvLocationPermission.NotDetermined))
        assertTrue(shouldRequestLocationPermission(LocationMode.Approximate, NvLocationPermission.NotDetermined))
        assertTrue(shouldRequestLocationPermission(LocationMode.Exact, NvLocationPermission.DeniedWithRationale))
        assertFalse(shouldRequestLocationPermission(LocationMode.None, NvLocationPermission.NotDetermined))
    }

    @Test
    fun neverRequestsTwice() {
        assertFalse(shouldRequestLocationPermission(LocationMode.Exact, NvLocationPermission.Granted))
        assertFalse(shouldRequestLocationPermission(LocationMode.Exact, NvLocationPermission.Denied))
        assertFalse(shouldRequestLocationPermission(LocationMode.Exact, NvLocationPermission.PermanentlyDenied))
    }
}

class NvMapProjectionTest {

    private val camera = NvMapCamera(center = GeoPoint(lat = 55.7558, lon = 37.6173), zoom = 14.0)

    @Test
    fun cameraCenterProjectsToViewportCenter() {
        val offset = NvMapProjection.project(camera.center, camera, width = 390f, height = 844f)
        assertEquals(195f, offset.x, absoluteTolerance = 0.001f)
        assertEquals(422f, offset.y, absoluteTolerance = 0.001f)
    }

    @Test
    fun eastPointProjectsRightOfCenter() {
        val east = GeoPoint(lat = camera.center.lat, lon = camera.center.lon + 0.01)
        val offset = NvMapProjection.project(east, camera, width = 390f, height = 844f)
        assertTrue(offset.x > 195f)
        assertEquals(422f, offset.y, absoluteTolerance = 0.5f)
    }

    @Test
    fun northPointProjectsAboveCenter() {
        val north = GeoPoint(lat = camera.center.lat + 0.01, lon = camera.center.lon)
        val offset = NvMapProjection.project(north, camera, width = 390f, height = 844f)
        assertTrue(offset.y < 422f)
        assertEquals(195f, offset.x, absoluteTolerance = 0.5f)
    }

    @Test
    fun higherZoomSpreadsPoints() {
        val point = GeoPoint(lat = camera.center.lat + 0.01, lon = camera.center.lon + 0.01)
        val near = NvMapProjection.project(point, camera, width = 390f, height = 844f)
        val far = NvMapProjection.project(point, camera.copy(zoom = camera.zoom + 1), width = 390f, height = 844f)
        assertTrue(far.x - 195f > near.x - 195f)
        assertTrue(422f - far.y > 422f - near.y)
    }
}
