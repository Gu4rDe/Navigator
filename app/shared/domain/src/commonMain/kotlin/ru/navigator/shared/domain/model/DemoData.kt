package ru.navigator.shared.domain.model

/** Демонстрационные данные: без сети, детерминированные, одинаковые на всех платформах. */
object DemoData {
    val currentLocation = Place(
        id = "current",
        title = "Текущая позиция",
        subtitle = "Москва, центр",
        point = GeoPoint(55.7558, 37.6173),
    )

    val home = Place(
        id = "home",
        title = "Дом",
        subtitle = "Тверская ул., 15",
        point = GeoPoint(55.7602, 37.6185),
    )

    val work = Place(
        id = "work",
        title = "Работа",
        subtitle = "Москва-Сити, башня Федерация",
        point = GeoPoint(55.7495, 37.5393),
    )

    val tverskaya15 = Place(
        id = "tverskaya-15",
        title = "Тверская ул., 15",
        subtitle = "Москва, 2,4 км",
        point = GeoPoint(55.7602, 37.6185),
    )

    val gorkyPark = Place(
        id = "gorky-park",
        title = "Парк Горького, главный вход",
        subtitle = "Москва, 5,1 км",
        point = GeoPoint(55.7311, 37.6036),
    )

    val tverskayaStreet = Place(
        id = "tverskaya-street",
        title = "Тверская улица",
        subtitle = "Москва, 1,1 км",
        point = GeoPoint(55.7649, 37.6055),
    )

    val tverskayaSquare = Place(
        id = "tverskaya-square",
        title = "Тверская площадь",
        subtitle = "Москва, 1,4 км",
        point = GeoPoint(55.7576, 37.6050),
    )

    val tverskoyBoulevard = Place(
        id = "tverskoy-boulevard",
        title = "Тверской бульвар",
        subtitle = "Москва, 1,8 км",
        point = GeoPoint(55.7619, 37.6021),
    )

    /** Кандидаты для поиска: порядок совпадает с макетом. */
    val searchablePlaces = listOf(tverskayaStreet, tverskayaSquare, tverskoyBoulevard, gorkyPark, work)

    val history = listOf(tverskaya15, gorkyPark)

    val accident = RoadEvent(
        id = "event-accident",
        title = "ДТП",
        description = "Столкновение двух автомобилей, занята правая полоса. " +
            "Объезд по левой полосе, скорость потока 12 км/ч.",
        location = "Тверская ул., 300 м впереди по маршруту",
        severity = "Серьёзное",
        fromTime = "14:10",
        toTime = "15:30",
        confidence = 87,
        point = GeoPoint(55.7580, 37.6178),
    )

    val sources = listOf(
        SourceStatus("routes", "Маршруты", "обновлено 14:32:10, 12 с назад", SourceState.Ok, "API отвечает стабильно"),
        SourceStatus("traffic", "Пробки", "обновлено 14:31:58, 24 с назад", SourceState.Ok, "LIVE-поток"),
        SourceStatus("events", "События", "данные на 14:20, задержка потока", SourceState.Stale, "поток задерживается"),
    )
}
