package ru.navigator.shared.domain.fake

import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import ru.navigator.shared.domain.model.DemoData
import ru.navigator.shared.domain.model.GeoPoint
import ru.navigator.shared.domain.model.Place
import ru.navigator.shared.domain.model.RoadEvent
import ru.navigator.shared.domain.model.RouteOption
import ru.navigator.shared.domain.model.RouteTone
import ru.navigator.shared.domain.model.Settings
import ru.navigator.shared.domain.model.TravelMode
import ru.navigator.shared.domain.repo.EventRepository
import ru.navigator.shared.domain.repo.RouteRepository
import ru.navigator.shared.domain.repo.SearchRepository

/** Поиск по демо-точкам: префикс первых пяти символов, как в макете. */
class InMemorySearchRepository(
    private val places: List<Place> = DemoData.searchablePlaces,
) : SearchRepository {
    override fun search(query: String): List<Place> {
        val needle = query.trim()
        if (needle.isEmpty()) return emptyList()
        val prefix = needle.take(5).lowercase()
        val full = needle.lowercase()
        return places.filter {
            it.title.lowercase().startsWith(prefix) || it.subtitle.lowercase().contains(full)
        }
    }
}

/**
 * Детерминированный построитель демо-маршрутов. Учитывает транспорт, избегание
 * платных/пробок, время отправления, учебный сценарий и объезд события.
 * Геометрия — дуга origin → destination с изгибом, у каждого варианта свой;
 * реальный роутинг — отдельная задача.
 */
class InMemoryRouteRepository : RouteRepository {
    override fun build(
        origin: Place,
        destination: Place,
        settings: Settings,
        avoidEvent: Boolean,
    ): List<RouteOption> {
        val baseDistance = 18.4 + (destination.id.hashCode() and 0x7) * 0.4
        val modeSpeed = if (settings.travelMode == TravelMode.Car) 34.5 else settings.travelMode.speedKph
        val traffic = if (settings.avoidTraffic) 0 else 4
        val tollExtra = if (settings.avoidTolls) 1.2 else 0.0
        val eventExtra = if (avoidEvent) 0.9 else 0.0

        fun eta(distance: Double, extraMin: Int): Int = (distance / modeSpeed * 60).roundToInt() + traffic + extraMin + settings.departureDelayMin

        val prefix = if (settings.trainingScenario) "Учебный" else null
        fun tag(value: String): String = if (prefix == null) value else "$prefix, $value"

        val fastDistance = baseDistance + tollExtra + eventExtra
        val fast = RouteOption(
            id = "fast",
            etaMin = eta(fastDistance, 0),
            distanceKm = fastDistance,
            trafficMin = traffic,
            tag = if (avoidEvent) "Объезд" else tag("Быстрый"),
            tone = if (avoidEvent) RouteTone.Warning else RouteTone.Success,
            avoidsEvent = avoidEvent,
            points = routeGeometry(origin.point, destination.point, bend = 0.06),
        )
        val calmDistance = baseDistance + 0.8 + tollExtra + eventExtra
        val calm = RouteOption(
            id = "calm",
            etaMin = eta(calmDistance, 6),
            distanceKm = calmDistance,
            trafficMin = 0,
            tag = tag("Спокойный"),
            tone = RouteTone.Info,
            avoidsEvent = avoidEvent,
            points = routeGeometry(origin.point, destination.point, bend = 0.18),
        )
        val eventDistance = (baseDistance - 1.3).coerceAtLeast(1.0) + tollExtra
        val events = RouteOption(
            id = "events",
            etaMin = eta(eventDistance, 9),
            distanceKm = eventDistance,
            trafficMin = traffic + 3,
            tag = tag("События"),
            tone = RouteTone.Warning,
            avoidsEvent = avoidEvent,
            points = routeGeometry(origin.point, destination.point, bend = -0.12),
        )
        return listOf(fast, calm, events)
    }

    private companion object {
        const val GEOMETRY_STEPS = 32

        /**
         * Дуга из [GEOMETRY_STEPS] + 1 точки от [origin] к [destination] со
         * смещением середины перпендикулярно хорде на [bend] от её длины.
         */
        fun routeGeometry(origin: GeoPoint, destination: GeoPoint, bend: Double): List<GeoPoint> {
            val dLat = destination.lat - origin.lat
            val dLon = destination.lon - origin.lon
            return (0..GEOMETRY_STEPS).map { step ->
                val t = step / GEOMETRY_STEPS.toDouble()
                val arc = sin(t * PI) * bend
                GeoPoint(
                    lat = origin.lat + dLat * t - dLon * arc,
                    lon = origin.lon + dLon * t + dLat * arc,
                )
            }
        }
    }
}

class InMemoryEventRepository : EventRepository {
    override fun activeEvent(): RoadEvent = DemoData.accident
}
