package ru.navigator.shared.map

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.StateFlow
import ru.navigator.shared.domain.model.GeoPoint

data class OfflineArea(
    val id: String,
    val name: String,
    val west: Double,
    val south: Double,
    val east: Double,
    val north: Double,
    val progress: Float,
    val status: OfflineAreaStatus,
    val error: String? = null,
)

enum class OfflineAreaStatus { Downloading, Paused, Complete, Error }

fun summarizeOfflineArea(entries: List<OfflineArea>): OfflineArea? {
    val first = entries.firstOrNull() ?: return null
    val completePair = entries.size == 2
    val progress = entries.sumOf { it.progress.toDouble() }.toFloat() / 2f
    val status = when {
        !completePair || entries.any { it.status == OfflineAreaStatus.Error } -> OfflineAreaStatus.Error
        entries.all { it.status == OfflineAreaStatus.Complete } -> OfflineAreaStatus.Complete
        entries.any { it.status == OfflineAreaStatus.Paused } -> OfflineAreaStatus.Paused
        else -> OfflineAreaStatus.Downloading
    }
    return first.copy(
        progress = progress,
        status = status,
        error = entries.firstNotNullOfOrNull { it.error } ?: if (!completePair) "Не удалось создать оба стиля" else null,
    )
}

interface NvOfflineMaps {
    val areas: StateFlow<List<OfflineArea>>
    val isOnline: StateFlow<Boolean>
    fun download(name: String, southWest: GeoPoint, northEast: GeoPoint)
    fun pause(areaId: String)
    fun resume(areaId: String)
    fun delete(areaId: String)
    fun dispose() = Unit
}

val LocalNvOfflineMaps = staticCompositionLocalOf<NvOfflineMaps?> { null }
