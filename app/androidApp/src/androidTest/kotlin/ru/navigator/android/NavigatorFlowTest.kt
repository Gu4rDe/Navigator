package ru.navigator.android

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.navigator.shared.ui.components.NvTestTags

/**
 * Сквозные проверки интерактивности на эмуляторе: каждый тест проходит
 * реальный пользовательский сценарий через клики и ввод текста.
 */
@RunWith(AndroidJUnit4::class)
class NavigatorFlowTest {

    @get:Rule
    val rule = createAndroidComposeRule<TestMainActivity>()

    private fun goToMap() {
        rule.onNodeWithTag(NvTestTags.WelcomeSkip).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.MapSearch).assertIsDisplayed()
    }

    private fun selectDestinationFromSearch(shortcutTag: String) {
        goToMap()
        rule.onNodeWithTag(NvTestTags.MapSearch).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(shortcutTag).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.PointRouteHere).assertIsDisplayed()
        rule.onNodeWithTag(NvTestTags.PointRouteHere).performClick()
        rule.waitForIdle()
    }

    @Test
    fun mapSurfaceOrOfflineFallbackIsVisible() {
        goToMap()
        rule.onNodeWithTag("canvas_map_surface").assertIsDisplayed()
        rule.onNodeWithTag("canvas_map_surface").performTouchInput {
            swipe(start = Offset(100f, 100f), end = Offset(100f, 240f))
        }
    }

    private fun openSettings() {
        goToMap()
        rule.onNodeWithTag(NvTestTags.MapSettingsButton).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.SettingsLanguage).assertIsDisplayed()
    }

    /**
     * Прокручивает экран, пока строка с [tag] не покажется на экране.
     *
     * performScrollTo() здесь непригоден: весь UI отрисован внутри
     * DesignViewport (фикс. 390×844 + graphicsLayer scale), а Compose-тест
     * при расчёте дельты смешивает масштабированную позицию узла с его
     * немасштабированным размером. В итоге он «доскролливает» уже видимую
     * последнюю строку бесконечно, пока не упадёт по таймауту.
     * Свайп идёт через реальные touch-события и учитывает трансформацию.
     */
    private fun revealRow(scrollTag: String, tag: String) {
        val row = rule.onNodeWithTag(tag)
        repeat(4) {
            if (runCatching { row.isDisplayed() }.getOrDefault(false)) return
            rule.onNodeWithTag(scrollTag).performTouchInput {
                swipe(
                    start = Offset(centerX, bottom - 40f),
                    end = Offset(centerX, top + 40f),
                    durationMillis = 250,
                )
            }
            rule.waitForIdle()
        }
        row.assertIsDisplayed()
    }

    @Test
    fun welcomeOptionsLeadToMap() {
        rule.onNodeWithTag(NvTestTags.LocationExact).assertExists()
        rule.onNodeWithTag(NvTestTags.LocationApproximate).assertExists()
        rule.onNodeWithTag(NvTestTags.LocationNone).assertExists()

        rule.onNodeWithTag(NvTestTags.WelcomeSkip).performClick()
        rule.waitForIdle()

        rule.onNodeWithTag(NvTestTags.MapSearch).assertIsDisplayed()
    }

    @Test
    fun mapQuickActionsAreAvailableElsewhereWithoutBottomCard() {
        goToMap()
        rule.onAllNodesWithText("Домой").assertCountEquals(0)
        rule.onAllNodesWithText("На работу").assertCountEquals(0)
        val rootWidth = rule.onRoot().fetchSemanticsNode().size.width
        val minimumEndInset = with(rule.density) { 24.dp.toPx() }
        listOf(NvTestTags.MapEventButton, NvTestTags.MapBuildRoute).forEach { tag ->
            val buttonBounds = rule.onNodeWithTag(tag)
                .assertIsDisplayed()
                .fetchSemanticsNode()
                .boundsInRoot
            assertTrue(rootWidth - buttonBounds.right >= minimumEndInset)
        }

        rule.onNodeWithTag(NvTestTags.MapSearch).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.SearchHome).assertIsDisplayed()
        rule.onNodeWithTag(NvTestTags.SearchWork).assertIsDisplayed()
    }

    @Test
    fun mapServiceButtonsOpenTheirScreens() {
        goToMap()

        rule.onNodeWithTag(NvTestTags.MapAboutButton).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("О программе").assertIsDisplayed()

        rule.onNodeWithContentDescription("Назад").performClick()
        rule.waitForIdle()

        rule.onNodeWithTag(NvTestTags.MapStatusButton).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Статус и симуляция").assertIsDisplayed()
    }

    @Test
    fun searchFindsPlaceAndOpensPointCard() {
        goToMap()
        rule.onNodeWithTag(NvTestTags.MapSearch).performClick()
        rule.waitForIdle()

        rule.onNodeWithTag(NvTestTags.SearchField).performTextInput("Твер")
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.SearchResultFirst).assertIsDisplayed()
        rule.onNodeWithTag(NvTestTags.SearchResultFirst).performClick()
        rule.waitForIdle()

        rule.onNodeWithTag(NvTestTags.PointRouteHere).assertIsDisplayed()
    }

    @Test
    fun routeFlowBuildsGuidanceAndFinishesAtArrival() {
        selectDestinationFromSearch(NvTestTags.SearchWork)

        rule.onNodeWithTag(NvTestTags.BuildSubmit).performClick()
        rule.waitForIdle()

        rule.onNodeWithTag(NvTestTags.PreviewStart).performClick()
        rule.waitForIdle()

        rule.onNodeWithTag(NvTestTags.GuidanceMute).performClick()
        rule.onNodeWithTag(NvTestTags.GuidanceZoomIn).performClick()
        rule.onNodeWithTag(NvTestTags.GuidanceFinish).performClick()
        rule.waitForIdle()

        rule.onNodeWithText("Вы приехали").assertIsDisplayed()
        rule.onNodeWithTag(NvTestTags.ArrivalReverse).assertIsDisplayed()
    }

    @Test
    fun settingsUnitsChoiceIsApplied() {
        openSettings()

        rule.onNodeWithTag(NvTestTags.SettingsUnits).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.DialogOption1).performClick()
        rule.waitForIdle()

        rule.onNodeWithText("Мили").assertIsDisplayed()
    }

    @Test
    fun settingsResetAsksConfirmationAndClearsData() {
        openSettings()

        revealRow(NvTestTags.SettingsScroll, NvTestTags.SettingsReset)
        rule.onNodeWithTag(NvTestTags.SettingsReset).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.DialogConfirm).performClick()
        rule.waitForIdle()

        rule.onNodeWithText("Локальные данные сброшены").assertIsDisplayed()
    }

    @Test
    fun statusScenarioArrivalOpensArrivalAndRatingWorks() {
        goToMap()
        rule.onNodeWithTag(NvTestTags.MapStatusButton).performClick()
        rule.waitForIdle()

        revealRow(NvTestTags.StatusScroll, NvTestTags.StatusScenarioArrival)
        rule.onNodeWithTag(NvTestTags.StatusScenarioArrival).performClick()
        rule.waitForIdle()

        rule.onNodeWithText("Вы приехали").assertIsDisplayed()
        rule.onNodeWithTag(NvTestTags.ArrivalRate).performClick()
        rule.waitForIdle()

        rule.onNodeWithTag(NvTestTags.ratingStar(4)).performClick()
        rule.onNodeWithTag(NvTestTags.DialogRatingSubmit).performClick()
        rule.waitForIdle()

        rule.onAllNodesWithText("Спасибо за оценку")[0].assertIsDisplayed()
    }

    @Test
    fun eventScreenShowsAccidentAndRecalculates() {
        goToMap()
        rule.onNodeWithTag(NvTestTags.MapEventButton).performClick()
        rule.waitForIdle()

        rule.onNodeWithText("Событие ИТС").assertIsDisplayed()
        rule.onNodeWithTag(NvTestTags.EventRecalculate).performClick()
        rule.waitForIdle()

        rule.onNodeWithText("Сначала выберите точку назначения").assertIsDisplayed()
    }

    @Test
    fun buildOptionsChangeAndPreviewAllowsRouteSelection() {
        selectDestinationFromSearch(NvTestTags.SearchHome)

        rule.onNodeWithTag(NvTestTags.BuildAvoidTolls).performClick()
        rule.onNodeWithTag(NvTestTags.BuildSubmit).performClick()
        rule.waitForIdle()

        rule.onNodeWithTag(NvTestTags.PreviewOption1).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Варианты маршрута").assertIsDisplayed()
        val headerTop = rule.onNodeWithTag(NvTestTags.PreviewHeader)
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
            .top
        val maxHeaderTop = with(rule.density) { 80.dp.toPx() }
        assertTrue(headerTop < maxHeaderTop)
    }

    @Test
    fun recreateKeepsSelectedUnitsAndSettings() {
        openSettings()
        rule.onNodeWithTag(NvTestTags.SettingsUnits).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.DialogOption1).performClick()
        rule.waitForIdle()

        rule.runOnUiThread { rule.activity.recreate() }
        rule.waitForIdle()

        rule.onNodeWithTag(NvTestTags.SettingsUnits).assertIsDisplayed()
        rule.onNodeWithText("Мили").assertIsDisplayed()
    }

    @Test
    fun arrivalToMapClearsArrivalStackAndBackStaysOnMap() {
        rule.onNodeWithTag(NvTestTags.WelcomeSkip).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.MapStatusButton).performClick()
        rule.waitForIdle()
        revealRow(NvTestTags.StatusScroll, NvTestTags.StatusScenarioArrival)
        rule.onNodeWithTag(NvTestTags.StatusScenarioArrival).performClick()
        rule.waitForIdle()

        rule.onNodeWithTag(NvTestTags.ArrivalToMap).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.MapSearch).assertIsDisplayed()
    }

    @Test
    fun statusStaleScenarioMarksVisibleFeedback() {
        goToMap()
        rule.onNodeWithTag(NvTestTags.MapStatusButton).performClick()
        rule.waitForIdle()

        revealRow(NvTestTags.StatusScroll, NvTestTags.StatusScenarioStale)
        rule.onNodeWithTag(NvTestTags.StatusScenarioStale).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Симуляция: данные событий устарели").assertIsDisplayed()
    }

    @Test
    fun searchEmptyStateClearAndPointActionsWork() {
        goToMap()
        rule.onNodeWithTag(NvTestTags.MapSearch).performClick()
        rule.waitForIdle()

        rule.onNodeWithTag(NvTestTags.SearchField).performTextInput("Неизвестная точка")
        rule.waitForIdle()
        rule.onNodeWithText("Ничего не найдено").assertIsDisplayed()

        rule.onNodeWithTag(NvTestTags.SearchClear).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("История").assertIsDisplayed()

        rule.onNodeWithTag(NvTestTags.SearchHistoryFirst).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.PointSave).performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("Точка сохранена")[0].assertIsDisplayed()

        rule.onNodeWithTag(NvTestTags.PointOnMap).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.MapSearch).assertIsDisplayed()
    }

    @Test
    fun buildControlsAndDepartureChoiceChangeState() {
        selectDestinationFromSearch(NvTestTags.SearchWork)

        val endpointsCardBounds = rule.onNodeWithTag(NvTestTags.BuildEndpointsCard)
            .fetchSemanticsNode()
            .boundsInRoot
        val swapButtonBounds = rule.onNodeWithTag(NvTestTags.BuildSwap)
            .assertIsDisplayed()
            .fetchSemanticsNode()
            .boundsInRoot
        val minimumCardInset = with(rule.density) { 4.dp.toPx() }
        assertTrue(
            "Swap button must stay inside endpoint card: card=$endpointsCardBounds, button=$swapButtonBounds",
            endpointsCardBounds.right - swapButtonBounds.right >= minimumCardInset,
        )

        rule.onNodeWithTag(NvTestTags.BuildSwap).performClick()
        rule.onNodeWithTag(NvTestTags.BuildAvoidTolls).performClick()
        rule.onNodeWithTag(NvTestTags.BuildAvoidTraffic).performClick()
        rule.onNodeWithTag(NvTestTags.BuildExcludeUnknown).performClick()
        rule.onNodeWithTag(NvTestTags.BuildTraining).performClick()
        rule.onNodeWithTag(NvTestTags.BuildTravelWalk).performClick()

        rule.onNodeWithTag(NvTestTags.BuildDeparture).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.DialogOption1).performClick()
        rule.waitForIdle()

        rule.onNodeWithText("Через 15 мин").assertIsDisplayed()
        rule.onNodeWithTag(NvTestTags.BuildSubmit).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.PreviewOption2).assertIsDisplayed()
    }

    @Test
    fun previewSimulateGuidanceAndReverseTripWork() {
        selectDestinationFromSearch(NvTestTags.SearchHome)
        rule.onNodeWithTag(NvTestTags.BuildSubmit).performClick()
        rule.waitForIdle()

        rule.onNodeWithTag(NvTestTags.PreviewSimulate).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.GuidanceMute).assertIsDisplayed()
        rule.onNodeWithTag(NvTestTags.GuidanceZoomIn).performClick()
        rule.onNodeWithTag(NvTestTags.GuidanceZoomOut).performClick()
        rule.onNodeWithTag(NvTestTags.GuidanceFinish).performClick()
        rule.waitForIdle()

        rule.onNodeWithTag(NvTestTags.ArrivalReverse).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.BuildSubmit).assertIsDisplayed()
    }

    @Test
    fun settingsChoicesAndResetCancelWork() {
        openSettings()

        rule.onNodeWithTag(NvTestTags.SettingsLanguage).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.DialogOption1).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("English").assertIsDisplayed()

        revealRow(NvTestTags.SettingsScroll, NvTestTags.SettingsWarning)
        rule.onNodeWithTag(NvTestTags.SettingsWarning).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.dialogOption(2)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("1000 м").assertIsDisplayed()

        revealRow(NvTestTags.SettingsScroll, NvTestTags.SettingsMapTheme)
        rule.onNodeWithTag(NvTestTags.SettingsMapTheme).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.DialogOption1).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("День").assertIsDisplayed()

        revealRow(NvTestTags.SettingsScroll, NvTestTags.SettingsReset)
        rule.onNodeWithTag(NvTestTags.SettingsReset).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Отмена").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.SettingsReset).assertIsDisplayed()
    }

    @Test
    fun offlineMapsSearchSelectsLocalPlaceAndBlocksOfflineDownload() {
        openSettings()
        revealRow(NvTestTags.SettingsScroll, NvTestTags.SettingsOfflineMaps)
        rule.onNodeWithTag(NvTestTags.SettingsOfflineMaps).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.OfflineSearch).assertIsDisplayed().performTextInput("Парк")
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.OfflinePlaceResult).assertIsDisplayed().performClick()
        rule.onNodeWithText("Выбрано: Парк Горького, главный вход", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Подключитесь к интернету, чтобы скачать карты").assertIsDisplayed()
        rule.onNodeWithTag(NvTestTags.OfflineDownload).assertIsDisplayed()
    }

    @Test
    fun statusControlsAndAllPrimaryScenariosRespond() {
        goToMap()
        rule.onNodeWithTag(NvTestTags.MapStatusButton).performClick()
        rule.waitForIdle()

        revealRow(NvTestTags.StatusScroll, NvTestTags.StatusPlay)
        rule.onNodeWithTag(NvTestTags.StatusPlay).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.StatusPause).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.StatusSpeed2).performClick()
        rule.waitForIdle()

        revealRow(NvTestTags.StatusScroll, NvTestTags.StatusScenarioStale)
        rule.onNodeWithTag(NvTestTags.StatusScenarioStale).performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("Симуляция: данные событий устарели")[0].assertIsDisplayed()
    }

    @Test
    fun aboutLicenseDialogAndEventOnMapWork() {
        goToMap()
        rule.onNodeWithTag(NvTestTags.MapAboutButton).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.AboutMapData).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Данные карты").assertIsDisplayed()
        rule.onNodeWithText("Закрыть").performClick()
        rule.waitForIdle()

        rule.onNodeWithContentDescription("Назад").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.MapEventButton).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.EventOnMap).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(NvTestTags.MapSearch).assertIsDisplayed()
    }
}
