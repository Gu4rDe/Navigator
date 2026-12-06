package ru.navigator.shared.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import ru.navigator.shared.domain.format.formatDistance
import ru.navigator.shared.domain.format.formatShortDistance
import ru.navigator.shared.domain.format.formatSpeed
import ru.navigator.shared.domain.model.Units

class FormatTest {
    @Test
    fun distanceUsesMetricByDefault() {
        assertEquals("18,4 км", formatDistance(18.4, Units.Kilometers))
    }

    @Test
    fun distanceConvertsToMiles() {
        assertEquals("11,4 миль", formatDistance(18.4, Units.Miles))
    }

    @Test
    fun speedConvertsToMilesPerHour() {
        assertEquals("36 км/ч", formatSpeed(36, Units.Kilometers))
        assertEquals("22 миль/ч", formatSpeed(36, Units.Miles))
    }

    @Test
    fun shortDistanceSwitchesToKilometersAboveThousandMeters() {
        assertEquals("300 м", formatShortDistance(300, Units.Kilometers))
        assertEquals("1,2 км", formatShortDistance(1200, Units.Kilometers))
        assertEquals("0,2 мили", formatShortDistance(300, Units.Miles))
    }
}
