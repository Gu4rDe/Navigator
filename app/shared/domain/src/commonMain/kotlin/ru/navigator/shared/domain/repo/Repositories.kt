package ru.navigator.shared.domain.repo

import ru.navigator.shared.domain.model.Place
import ru.navigator.shared.domain.model.RoadEvent
import ru.navigator.shared.domain.model.RouteOption
import ru.navigator.shared.domain.model.Settings

interface SearchRepository {
    fun search(query: String): List<Place>
}

interface RouteRepository {
    fun build(
        origin: Place,
        destination: Place,
        settings: Settings,
        avoidEvent: Boolean,
    ): List<RouteOption>
}

interface EventRepository {
    fun activeEvent(): RoadEvent
}
