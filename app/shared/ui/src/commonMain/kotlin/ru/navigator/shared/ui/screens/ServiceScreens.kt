package ru.navigator.shared.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.navigator.shared.domain.model.NavigatorState
import ru.navigator.shared.domain.model.Scenario
import ru.navigator.shared.domain.model.SimulationSpeed
import ru.navigator.shared.domain.model.SourceState
import ru.navigator.shared.domain.session.LicenseKind
import ru.navigator.shared.ui.components.DesignStatusBar
import ru.navigator.shared.ui.components.NvAlert
import ru.navigator.shared.ui.components.NvButton
import ru.navigator.shared.ui.components.NvButtonKind
import ru.navigator.shared.ui.components.NvButtonSize
import ru.navigator.shared.ui.components.NvDivider
import ru.navigator.shared.ui.components.NvGlyph
import ru.navigator.shared.ui.components.NvIcon
import ru.navigator.shared.ui.components.NvIconButton
import ru.navigator.shared.ui.components.NvIconButtonKind
import ru.navigator.shared.ui.components.NvSegmented
import ru.navigator.shared.ui.components.NvSettingRow
import ru.navigator.shared.ui.components.NvSwitch
import ru.navigator.shared.ui.components.NvTag
import ru.navigator.shared.ui.components.NvTagTone
import ru.navigator.shared.ui.components.NvTestTags
import ru.navigator.shared.ui.theme.NavigatorColors
import ru.navigator.shared.ui.theme.NavigatorType
import ru.navigator.shared.ui.theme.PillShape

// ═══ 9. Событие ИТС (screen.event) ═══

@Composable
fun EventScreen(
    state: NavigatorState,
    onBack: () -> Unit,
    onRecalculate: () -> Unit,
    onShowOnMap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val event = state.event
    ScreenFrame(NavigatorColors.SurfaceBase, modifier) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            DesignStatusBar(time = "14:32", light = false)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NvIconButton(
                    NvIcon.ArrowLeft,
                    NavigatorColors.TextPrimary,
                    onBack,
                    modifier = Modifier.size(44.dp),
                    a11yLabel = "Назад",
                )
                BasicText("Событие ИТС", style = NavigatorType.Subtitle, modifier = Modifier.weight(1f))
                NvTag(if (event.active) "Активно" else "Завершено", tone = NvTagTone.Success)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavigatorColors.SurfaceCard)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(52.dp).background(NavigatorColors.StatusErrorBg, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    NvGlyph(NvIcon.CarBurst, NavigatorColors.StatusError, Modifier.size(24.dp))
                }
                Column(
                    modifier = Modifier.width(150.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    BasicText(event.title, style = NavigatorType.Title)
                    BasicText(event.location, style = NavigatorType.Caption)
                }
                Spacer(Modifier.weight(1f))
                NvTag(event.severity, tone = NvTagTone.Error, dotVisible = false)
            }
            CardGroup(Modifier.padding(top = 12.dp, start = 16.dp, end = 16.dp)) {
                NvSettingRow(
                    "Срок действия",
                    "с ${event.fromTime} до ${event.toTime}, истекает через 58 мин",
                    control = { NvGlyph(NvIcon.Clock, NavigatorColors.TextDisabled, Modifier.size(14.dp)) },
                )
                NvDivider()
                NvSettingRow(
                    "Обновлено",
                    "14:32, источник ИТС, поток LIVE",
                    control = { NvTag("LIVE", tone = NvTagTone.Live) },
                )
                NvDivider()
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp, horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText("Достоверность", style = NavigatorType.Body)
                        BasicText("${event.confidence}%", style = NavigatorType.Strong)
                    }
                    Box(
                        Modifier.fillMaxWidth().height(6.dp).background(NavigatorColors.DividerSubtle, PillShape),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(event.confidence / 100f)
                                .height(6.dp)
                                .background(NavigatorColors.StatusSuccess, PillShape),
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavigatorColors.SurfaceCard)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BasicText("Описание", style = NavigatorType.Caption)
                BasicText(event.description, style = NavigatorType.Body)
            }
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 16.dp, end = 16.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                NvButton(
                    "Пересчитать маршрут",
                    onRecalculate,
                    Modifier.fillMaxWidth().testTag(NvTestTags.EventRecalculate),
                    size = NvButtonSize.Large,
                )
                NvButton(
                    "Показать на карте",
                    onShowOnMap,
                    Modifier.fillMaxWidth().testTag(NvTestTags.EventOnMap),
                    kind = NvButtonKind.Secondary,
                )
            }
        }
    }
}

// ═══ 10. Настройки (screen.settings) ═══

@Composable
fun SettingsScreen(
    state: NavigatorState,
    onBack: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenUnits: () -> Unit,
    onOpenWarning: () -> Unit,
    onOpenMapTheme: () -> Unit,
    onOpenOfflineMaps: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onAutoRecalculate: (Boolean) -> Unit,
    onSimulationMode: (Boolean) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = state.settings
    ScreenFrame(NavigatorColors.SurfaceBase, modifier) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .testTag(NvTestTags.SettingsScroll),
        ) {
            DesignStatusBar(time = "14:32", light = false)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NvIconButton(
                    NvIcon.ArrowLeft,
                    NavigatorColors.TextPrimary,
                    onBack,
                    modifier = Modifier.size(44.dp),
                    a11yLabel = "Назад",
                )
                BasicText("Настройки", style = NavigatorType.Subtitle, modifier = Modifier.weight(1f))
            }
            SectionCaption("Голос и язык", Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp))
            CardGroup(Modifier.padding(horizontal = 16.dp)) {
                NvSettingRow(
                    "Язык",
                    settings.language.label,
                    onClick = onOpenLanguage,
                    control = { NvGlyph(NvIcon.ChevronRight, NavigatorColors.TextDisabled, Modifier.size(14.dp)) },
                    modifier = Modifier.testTag(NvTestTags.SettingsLanguage),
                )
                NvDivider()
                NvSettingRow(
                    "Голос подсказок",
                    settings.voice.label,
                    onClick = onOpenVoice,
                    control = { NvGlyph(NvIcon.ChevronRight, NavigatorColors.TextDisabled, Modifier.size(14.dp)) },
                )
            }
            SectionCaption("Навигация", Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp))
            CardGroup(Modifier.padding(horizontal = 16.dp)) {
                NvSettingRow(
                    "Единицы измерения",
                    settings.units.label,
                    onClick = onOpenUnits,
                    control = { NvGlyph(NvIcon.ChevronRight, NavigatorColors.TextDisabled, Modifier.size(14.dp)) },
                    modifier = Modifier.testTag(NvTestTags.SettingsUnits),
                )
                NvDivider()
                NvSettingRow(
                    "Авто-пересчёт маршрута",
                    "При сходе или изменении трафика",
                    onClick = { onAutoRecalculate(!settings.autoRecalculate) },
                    control = {
                        NvSwitch(
                            checked = settings.autoRecalculate,
                            onCheckedChange = onAutoRecalculate,
                            modifier = Modifier.testTag(NvTestTags.SettingsAutoRecalculate),
                        )
                    },
                )
                NvDivider()
                NvSettingRow(
                    "Порог предупреждений",
                    "${settings.warningDistanceM} м",
                    onClick = onOpenWarning,
                    control = { NvGlyph(NvIcon.ChevronRight, NavigatorColors.TextDisabled, Modifier.size(14.dp)) },
                    modifier = Modifier.testTag(NvTestTags.SettingsWarning),
                )
            }
            SectionCaption("Карта и данные", Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp))
            CardGroup(Modifier.padding(horizontal = 16.dp)) {
                NvSettingRow(
                    "Режим карты",
                    settings.mapTheme.label,
                    onClick = onOpenMapTheme,
                    control = { NvGlyph(NvIcon.ChevronRight, NavigatorColors.TextDisabled, Modifier.size(14.dp)) },
                    modifier = Modifier.testTag(NvTestTags.SettingsMapTheme),
                )
                NvDivider()
                NvSettingRow(
                    "Офлайн-карты",
                    "Загрузка и управление сохранёнными областями",
                    onClick = onOpenOfflineMaps,
                    control = { NvGlyph(NvIcon.ChevronRight, NavigatorColors.TextDisabled, Modifier.size(14.dp)) },
                    modifier = Modifier.testTag(NvTestTags.SettingsOfflineMaps),
                )
                NvDivider()
                NvSettingRow(
                    "Режим симуляции",
                    "Для ручной проверки маршрутов без GNSS",
                    onClick = { onSimulationMode(!settings.simulationMode) },
                    control = {
                        NvSwitch(
                            checked = settings.simulationMode,
                            onCheckedChange = onSimulationMode,
                            modifier = Modifier.testTag(NvTestTags.SettingsSimulation),
                        )
                    },
                )
                NvDivider()
                NvSettingRow(
                    title = "Сбросить локальные данные",
                    subtitle = "История, сохранённые точки, DataStore",
                    titleColor = NavigatorColors.StatusError,
                    onClick = onReset,
                    control = { NvGlyph(NvIcon.TrashCan, NavigatorColors.StatusError, Modifier.size(16.dp)) },
                    modifier = Modifier.testTag(NvTestTags.SettingsReset),
                )
            }
            SectionCaption("О приложении", Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp))
            CardGroup(Modifier.padding(horizontal = 16.dp)) {
                NvSettingRow(
                    "О программе",
                    "Версия и лицензии",
                    onClick = onOpenAbout,
                    control = { NvGlyph(NvIcon.ChevronRight, NavigatorColors.TextDisabled, Modifier.size(14.dp)) },
                )
            }
            BasicText(
                "Настройки хранятся локально, DataStore",
                style = NavigatorType.Caption.copy(textAlign = TextAlign.Center),
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp, start = 24.dp, end = 24.dp),
            )
        }
    }
}

// ═══ 11. Статус и симуляция (screen.status) ═══

@Composable
fun StatusScreen(
    state: NavigatorState,
    onBack: () -> Unit,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onSpeed: (SimulationSpeed) -> Unit,
    onScenario: (Scenario) -> Unit,
    modifier: Modifier = Modifier,
) {
    val guidance = state.guidance
    val totalSec = guidance.totalSec.coerceAtLeast(1)
    val fraction = (guidance.elapsedSec.toFloat() / totalSec).coerceIn(0f, 1f)
    ScreenFrame(NavigatorColors.SurfaceBase, modifier) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .testTag(NvTestTags.StatusScroll),
        ) {
            DesignStatusBar(time = "14:32", light = false)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NvIconButton(
                    NvIcon.ArrowLeft,
                    NavigatorColors.TextPrimary,
                    onBack,
                    modifier = Modifier.size(44.dp),
                    a11yLabel = "Назад",
                )
                BasicText("Статус и симуляция", style = NavigatorType.Subtitle, modifier = Modifier.weight(1f))
                NvTag(if (state.offline) "OFFLINE" else "LIVE", tone = if (state.offline) NvTagTone.Warning else NvTagTone.Live)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavigatorColors.SurfaceCard),
            ) {
                BasicText(
                    "Потоки данных",
                    style = NavigatorType.Strong,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp, start = 16.dp, end = 16.dp, bottom = 4.dp),
                )
                state.sources.forEachIndexed { index, source ->
                    if (index > 0) NvDivider()
                    NvSettingRow(
                        source.title,
                        source.updated,
                        control = {
                            NvTag(
                                sourceLabel(source.state),
                                tone = sourceTone(source.state),
                                dotVisible = false,
                            )
                        },
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavigatorColors.SurfaceCard)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText("Покрытие картой", style = NavigatorType.Strong)
                    BasicText("${state.coveragePercent}%", style = NavigatorType.Strong)
                }
                Box(Modifier.fillMaxWidth().height(6.dp).background(NavigatorColors.DividerSubtle, PillShape)) {
                    Box(
                        Modifier
                            .fillMaxWidth(state.coveragePercent / 100f)
                            .height(6.dp)
                            .background(NavigatorColors.BrandPrimary, PillShape),
                    )
                }
                BasicText(
                    if (state.noCoverage) {
                        "Районы Север и Восток без данных показаны серым"
                    } else {
                        "Районы Север и Восток без данных показаны серым, а не зелёным"
                    },
                    style = NavigatorType.Caption,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavigatorColors.SurfaceCard)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NvGlyph(
                    if (state.offline) NvIcon.CircleExclamation else NvIcon.CircleCheck,
                    if (state.offline) NavigatorColors.StatusWarning else NavigatorColors.StatusSuccess,
                    Modifier.size(18.dp),
                )
                Column(
                    modifier = Modifier.width(280.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    BasicText(if (state.offline) "Нет сети" else "Ошибок нет", style = NavigatorType.Strong)
                    BasicText(
                        if (state.offline) "Показаны последние сохранённые данные" else "За последний час, API отвечает стабильно",
                        style = NavigatorType.Caption,
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp, bottom = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavigatorColors.SurfaceCard)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BasicText("Панель симуляции", style = NavigatorType.Strong)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NvIconButton(
                        NvIcon.Play,
                        NavigatorColors.TextInverse,
                        onPlay,
                        modifier = Modifier.testTag(NvTestTags.StatusPlay),
                        kind = NvIconButtonKind.Primary,
                        a11yLabel = "Запустить симуляцию",
                    )
                    NvIconButton(
                        NvIcon.Pause,
                        NavigatorColors.TextSecondary,
                        onPause,
                        modifier = Modifier.testTag(NvTestTags.StatusPause),
                        elevated = false,
                        a11yLabel = "Пауза",
                    )
                    NvSegmented(
                        labels = SimulationSpeed.entries.map { it.label },
                        selectedIndex = SimulationSpeed.entries.indexOf(guidance.speed),
                        onSelect = { index ->
                            SimulationSpeed.entries.getOrNull(index)?.let(onSpeed)
                        },
                        modifier = Modifier.testTag(NvTestTags.StatusSpeed2),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.fillMaxWidth().height(6.dp).background(NavigatorColors.DividerSubtle, PillShape)) {
                        Box(
                            Modifier
                                .fillMaxWidth(fraction)
                                .height(6.dp)
                                .background(NavigatorColors.BrandPrimary, PillShape),
                        )
                    }
                    BasicText(
                        "${clock(guidance.elapsedSec)} / ${clock(guidance.totalSec)}",
                        style = NavigatorType.Caption,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScenarioButton(Scenario.OffRoute, onScenario, Modifier.weight(1f))
                    ScenarioButton(Scenario.Stale, onScenario, Modifier.weight(1f).testTag(NvTestTags.StatusScenarioStale))
                    ScenarioButton(Scenario.Accident, onScenario, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScenarioButton(Scenario.Offline, onScenario, Modifier.weight(1f))
                    ScenarioButton(Scenario.Arrival, onScenario, Modifier.weight(1f).testTag(NvTestTags.StatusScenarioArrival))
                    ScenarioButton(Scenario.NoCoverage, onScenario, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ScenarioButton(scenario: Scenario, onScenario: (Scenario) -> Unit, modifier: Modifier = Modifier) {
    NvButton(
        scenario.label,
        { onScenario(scenario) },
        modifier,
        kind = NvButtonKind.Secondary,
    )
}

private fun clock(seconds: Int): String {
    val minutes = (seconds / 60).toString().padStart(2, '0')
    val rest = (seconds % 60).toString().padStart(2, '0')
    return "$minutes:$rest"
}

private fun sourceLabel(state: SourceState): String = when (state) {
    SourceState.Ok -> "OK"
    SourceState.Stale -> "Stale"
    SourceState.Offline -> "Offline"
    SourceState.Unknown -> "Unknown"
}

private fun sourceTone(state: SourceState): NvTagTone = when (state) {
    SourceState.Ok -> NvTagTone.Success
    SourceState.Stale -> NvTagTone.Warning
    SourceState.Offline -> NvTagTone.Error
    SourceState.Unknown -> NvTagTone.Unknown
}

// ═══ 12. О программе (screen.about) ═══

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onLicense: (LicenseKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenFrame(NavigatorColors.SurfaceBase, modifier) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            DesignStatusBar(time = "14:32", light = false)
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NvIconButton(
                    NvIcon.ArrowLeft,
                    NavigatorColors.TextPrimary,
                    onBack,
                    modifier = Modifier.size(44.dp),
                    a11yLabel = "Назад",
                )
                BasicText("О программе", style = NavigatorType.Subtitle, modifier = Modifier.weight(1f))
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp, start = 24.dp, end = 24.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(NavigatorColors.BrandPrimary),
                    contentAlignment = Alignment.Center,
                ) {
                    NvGlyph(NvIcon.Route, NavigatorColors.TextInverse, Modifier.size(32.dp))
                }
                BasicText("Навигатор", style = NavigatorType.Title)
                BasicText("Версия 1.4.2 (104), Compose Multiplatform", style = NavigatorType.Caption)
                NvTag("Режим данных: LIVE", tone = NvTagTone.Live, dotVisible = false)
            }
            CardGroup(Modifier.padding(top = 16.dp, start = 16.dp, end = 16.dp)) {
                NvSettingRow(
                    "Картографические данные",
                    "© OpenStreetMap contributors",
                    onClick = { onLicense(LicenseKind.MapData) },
                    control = { NvGlyph(NvIcon.ChevronRight, NavigatorColors.TextDisabled, Modifier.size(14.dp)) },
                    modifier = Modifier.testTag(NvTestTags.AboutMapData),
                )
                NvDivider()
                NvSettingRow(
                    "Лицензии картографии",
                    "ODbL 1.0, CC BY-SA 2.0",
                    onClick = { onLicense(LicenseKind.Cartography) },
                    control = { NvGlyph(NvIcon.ChevronRight, NavigatorColors.TextDisabled, Modifier.size(14.dp)) },
                )
                NvDivider()
                NvSettingRow(
                    "Правовая информация",
                    "Условия использования и приватность",
                    onClick = { onLicense(LicenseKind.Legal) },
                    control = { NvGlyph(NvIcon.ChevronRight, NavigatorColors.TextDisabled, Modifier.size(14.dp)) },
                )
            }
            NvAlert(
                title = "Работает без сети",
                message = "Экран доступен полностью offline, все тексты встроены в приложение",
                modifier = Modifier.padding(top = 12.dp, start = 16.dp, end = 16.dp),
            )
            Spacer(Modifier.weight(1f))
            BasicText(
                "© 2025 Навигатор",
                style = NavigatorType.Caption.copy(textAlign = TextAlign.Center),
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
            )
        }
    }
}
