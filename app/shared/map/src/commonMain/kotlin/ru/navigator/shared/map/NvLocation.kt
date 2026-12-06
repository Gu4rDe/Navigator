package ru.navigator.shared.map

import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import ru.navigator.shared.domain.model.LocationMode

/** Статус разрешения геолокации, независимый от платформы. */
enum class NvLocationPermission {
    NotDetermined,
    Denied,
    DeniedWithRationale,
    PermanentlyDenied,
    Granted,
}

/**
 * Платформенный источник геопозиции. На Android реализован поверх location-модуля
 * MapLibre; на остальных платформах отсутствует — приложение живёт на демо-позиции.
 */
@Stable
interface NvLocationSource {
    /** Текущий статус разрешения (snapshot-состояние). */
    val permission: NvLocationPermission

    /** Последняя известная позиция или null, если фикса ещё не было. */
    val lastLocation: NvUserLocation?

    /** Enables updates only while a map screen is visible. */
    fun setTrackingEnabled(enabled: Boolean)

    /** Запускает системный запрос разрешения. Вызывается только по явному действию пользователя. */
    fun requestPermission()

    /** Открывает страницу разрешений приложения после постоянного отказа. */
    fun openAppSettings()
}

val LocalNvLocationSource = staticCompositionLocalOf<NvLocationSource?> { null }

/**
 * Системный запрос разрешения — только по явному действию («Разрешить» на
 * Welcome) и только если выбранный режим предполагает геолокацию. Повторно
 * автоматически не запрашиваем.
 */
fun shouldRequestLocationPermission(mode: LocationMode, permission: NvLocationPermission): Boolean = mode != LocationMode.None && (permission == NvLocationPermission.NotDetermined || permission == NvLocationPermission.DeniedWithRationale)
