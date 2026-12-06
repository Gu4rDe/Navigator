package ru.navigator.shared.map

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import ru.navigator.shared.domain.model.GeoPoint

/** Размер тайла web-меркатора в «мировых» пикселях при zoom 0. */
private const val TILE_SIZE = 256.0

/**
 * Детерминированная проекция гео-координат в плоские координаты canvas-фолбэка
 * (web-меркатор, как у MapLibre). Используется фолбэком для маркеров и маршрутов
 * и покрыта unit-тестами.
 */
object NvMapProjection {

    /** Проецирует [point] в координаты области [width]×[height] при камере [camera]. */
    fun project(point: GeoPoint, camera: NvMapCamera, width: Float, height: Float): Offset {
        val world = TILE_SIZE * 2.0.pow(camera.zoom)
        val x = worldX(point.lon, world) - worldX(camera.center.lon, world) + width / 2.0
        val y = worldY(point.lat, world) - worldY(camera.center.lat, world) + height / 2.0
        return Offset(x.toFloat(), y.toFloat())
    }

    private fun worldX(lon: Double, world: Double): Double = (lon + 180.0) / 360.0 * world

    private fun worldY(lat: Double, world: Double): Double {
        val clamped = lat.coerceIn(-MAX_LATITUDE, MAX_LATITUDE)
        val sinLat = sin(clamped * PI / 180.0)
        return (0.5 - ln((1 + sinLat) / (1 - sinLat)) / (4 * PI)) * world
    }

    private const val MAX_LATITUDE = 85.05112878
}
