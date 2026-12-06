package ru.navigator.shared.map

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NvOfflineMapsTest {
    private fun area(progress: Float, status: OfflineAreaStatus) = OfflineArea(
        id = "area",
        name = "Москва",
        west = 37.0,
        south = 55.0,
        east = 38.0,
        north = 56.0,
        progress = progress,
        status = status,
    )

    @Test
    fun pairProgressIsTheAverageOfBothStyles() {
        val summary = summarizeOfflineArea(listOf(area(0.8f, OfflineAreaStatus.Downloading), area(0.4f, OfflineAreaStatus.Downloading)))
        assertTrue(kotlin.math.abs((summary?.progress ?: 0f) - 0.6f) < 0.001f)
        assertEquals(OfflineAreaStatus.Downloading, summary?.status)
    }

    @Test
    fun pairControlsReflectPausedAndCompleteStates() {
        assertEquals(OfflineAreaStatus.Paused, summarizeOfflineArea(listOf(area(0.5f, OfflineAreaStatus.Paused), area(0.5f, OfflineAreaStatus.Downloading)))?.status)
        assertEquals(OfflineAreaStatus.Complete, summarizeOfflineArea(listOf(area(1f, OfflineAreaStatus.Complete), area(1f, OfflineAreaStatus.Complete)))?.status)
    }

    @Test
    fun incompleteStylePairIsShownAsError() {
        val summary = summarizeOfflineArea(listOf(area(0.7f, OfflineAreaStatus.Complete)))
        assertEquals(OfflineAreaStatus.Error, summary?.status)
        assertEquals("Не удалось создать оба стиля", summary?.error)
        assertNull(summarizeOfflineArea(emptyList()))
    }
}
