package ru.navigator.shared.domain.format

import kotlin.math.roundToInt
import ru.navigator.shared.domain.model.Units

private const val KM_PER_MILE = 0.621371

private fun oneDecimal(value: Double): String {
    val scaled = (value * 10).roundToInt()
    val whole = scaled / 10
    val fraction = scaled % 10
    return "$whole,$fraction"
}

/** Дистанция в километрах с учётом выбранных единиц: «18,4 км» / «11,4 миль». */
fun formatDistance(km: Double, units: Units): String {
    val value = if (units == Units.Miles) km * KM_PER_MILE else km
    return "${oneDecimal(value)} ${units.distanceSuffix}"
}

/** Скорость в км/ч с учётом выбранных единиц. */
fun formatSpeed(kph: Int, units: Units): String {
    val value = if (units == Units.Miles) (kph * KM_PER_MILE).roundToInt() else kph
    return if (units == Units.Miles) "$value миль/ч" else "$value км/ч"
}

fun formatDuration(minutes: Int): String = "$minutes мин"

/** Короткая дистанция для подсказок манёвров: «300 м» или «0,2 мили». */
fun formatShortDistance(meters: Int, units: Units): String {
    if (units == Units.Miles) {
        return "${oneDecimal(meters / 1000.0 * KM_PER_MILE)} мили"
    }
    return if (meters >= 1000) "${oneDecimal(meters / 1000.0)} км" else "$meters м"
}
