package ru.navigator.shared.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import ru.navigator.shared.domain.format.formatDistance
import ru.navigator.shared.domain.format.formatShortDistance
import ru.navigator.shared.domain.format.formatSpeed
import ru.navigator.shared.domain.model.NavigatorState
import ru.navigator.shared.domain.model.RouteOption
import ru.navigator.shared.domain.model.RouteSource
import ru.navigator.shared.domain.model.RouteTone
import ru.navigator.shared.domain.model.Settings
import ru.navigator.shared.domain.model.TravelMode
import ru.navigator.shared.domain.model.Units
import ru.navigator.shared.ui.components.DesignStatusBar
import ru.navigator.shared.ui.components.LocalNavigatorAndroid
import ru.navigator.shared.ui.components.NvButton
import ru.navigator.shared.ui.components.NvButtonKind
import ru.navigator.shared.ui.components.NvButtonSize
import ru.navigator.shared.ui.components.NvDivider
import ru.navigator.shared.ui.components.NvGlyph
import ru.navigator.shared.ui.components.NvIcon
import ru.navigator.shared.ui.components.NvIconButton
import ru.navigator.shared.ui.components.NvSegmented
import ru.navigator.shared.ui.components.NvSettingRow
import ru.navigator.shared.ui.components.NvSwitch
import ru.navigator.shared.ui.components.NvTag
import ru.navigator.shared.ui.components.NvTagTone
import ru.navigator.shared.ui.components.NvTestTags
import ru.navigator.shared.ui.theme.HairlineBorder
import ru.navigator.shared.ui.theme.NavigatorColors
import ru.navigator.shared.ui.theme.NavigatorType
import ru.navigator.shared.ui.theme.PillShape
import ru.navigator.shared.ui.theme.cardShadow
import ru.navigator.shared.ui.theme.overlayShadow

// ═══ 5. Построение маршрута (screen.build) ═══

@Composable
fun BuildScreen(
    state: NavigatorState,
    onBack: () -> Unit,
    onBuild: () -> Unit,
    onSwap: () -> Unit,
    onToggleTolls: (Boolean) -> Unit,
    onToggleTraffic: (Boolean) -> Unit,
    onToggleUnknown: (Boolean) -> Unit,
    onToggleTraining: (Boolean) -> Unit,
    onTravelMode: (TravelMode) -> Unit,
    onDeparture: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = state.settings
    ScreenFrame(NavigatorColors.SurfaceBase, modifier) {
        Column(Modifier.fillMaxSize()) {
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
                BasicText("Маршрут", style = NavigatorType.Subtitle, modifier = Modifier.weight(1f))
                NvTag("LIVE", tone = NvTagTone.Live)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavigatorColors.SurfaceCard)
                    .testTag(NvTestTags.BuildEndpointsCard)
                    .border(HairlineBorder, RoundedCornerShape(12.dp)),
            ) {
                Column(Modifier.fillMaxWidth().padding(4.dp).padding(end = 48.dp)) {
                    RouteEndpoint(
                        dot = { Box(Modifier.size(12.dp).background(NavigatorColors.StatusSuccess, PillShape)) },
                        caption = "Откуда",
                        value = state.origin.title,
                    )
                    NvDivider()
                    RouteEndpoint(
                        dot = { NvGlyph(NvIcon.LocationDot, NavigatorColors.StatusError, Modifier.size(13.dp)) },
                        caption = "Куда",
                        value = state.destination?.title ?: "Выберите точку назначения",
                    )
                }
                NvIconButton(
                    NvIcon.ArrowRightArrowLeft,
                    NavigatorColors.BrandPrimary,
                    onSwap,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 8.dp)
                        .size(40.dp)
                        .clip(PillShape)
                        .border(HairlineBorder, PillShape)
                        .background(NavigatorColors.SurfaceCard)
                        .testTag(NvTestTags.BuildSwap),
                    large = false,
                    iconRotation = 90f,
                    a11yLabel = "Поменять точки местами",
                )
            }
            CardGroup(Modifier.padding(top = 12.dp, start = 16.dp, end = 16.dp)) {
                NvSettingRow(
                    "Избегать платных",
                    "Платные участки и туннели",
                    onClick = { onToggleTolls(!settings.avoidTolls) },
                    control = {
                        NvSwitch(
                            checked = settings.avoidTolls,
                            onCheckedChange = onToggleTolls,
                            modifier = Modifier.testTag(NvTestTags.BuildAvoidTolls),
                        )
                    },
                )
                NvDivider()
                NvSettingRow(
                    "Избегать пробок",
                    "Пересчёт по LIVE-трафику",
                    onClick = { onToggleTraffic(!settings.avoidTraffic) },
                    control = {
                        NvSwitch(
                            checked = settings.avoidTraffic,
                            onCheckedChange = onToggleTraffic,
                            modifier = Modifier.testTag(NvTestTags.BuildAvoidTraffic),
                        )
                    },
                )
                NvDivider()
                NvSettingRow(
                    "Исключить дороги без данных",
                    "Участки с покрытием unknown",
                    onClick = { onToggleUnknown(!settings.excludeUnknown) },
                    control = {
                        NvSwitch(
                            checked = settings.excludeUnknown,
                            onCheckedChange = onToggleUnknown,
                            modifier = Modifier.testTag(NvTestTags.BuildExcludeUnknown),
                        )
                    },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, start = 16.dp, end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText("Транспорт", style = NavigatorType.Caption, modifier = Modifier.weight(1f))
                NvSegmented(
                    labels = TravelMode.entries.map { it.label },
                    selectedIndex = TravelMode.entries.indexOf(settings.travelMode),
                    onSelect = { index -> TravelMode.entries.getOrNull(index)?.let(onTravelMode) },
                    modifier = Modifier.testTag(NvTestTags.BuildTravelWalk),
                )
            }
            NvSettingRow(
                title = "Отправление",
                subtitle = departureLabel(settings),
                onClick = onDeparture,
                control = { NvGlyph(NvIcon.ChevronRight, NavigatorColors.TextDisabled, Modifier.size(14.dp)) },
                modifier = Modifier
                    .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .testTag(NvTestTags.BuildDeparture),
            )
            NvSettingRow(
                title = "Учебный сценарий",
                subtitle = "Симуляция без GNSS, будет помечена",
                onClick = { onToggleTraining(!settings.trainingScenario) },
                control = {
                    NvSwitch(
                        checked = settings.trainingScenario,
                        onCheckedChange = onToggleTraining,
                        modifier = Modifier.testTag(NvTestTags.BuildTraining),
                    )
                },
                modifier = Modifier.padding(top = 12.dp, start = 16.dp, end = 16.dp).clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.weight(1f))
            Column(Modifier.fillMaxWidth().padding(top = 8.dp, start = 16.dp, end = 16.dp, bottom = 40.dp)) {
                NvButton(
                    label = "Построить маршрут",
                    onClick = onBuild,
                    modifier = Modifier.fillMaxWidth().testTag(NvTestTags.BuildSubmit),
                    size = NvButtonSize.Large,
                    enabled = state.destination != null,
                )
            }
        }
    }
}

private fun departureLabel(settings: Settings): String = if (settings.departureDelayMin == 0) "Сейчас" else "Через ${settings.departureDelayMin} мин"

@Composable
private fun RouteEndpoint(dot: @Composable () -> Unit, caption: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        dot()
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText(caption, style = NavigatorType.Caption)
            BasicText(value, style = NavigatorType.Strong)
        }
    }
}

// ═══ 6. Предпросмотр маршрута (screen.preview) ═══

@Composable
fun PreviewScreen(
    state: NavigatorState,
    onBack: () -> Unit,
    onSelectRoute: (String) -> Unit,
    onStart: () -> Unit,
    onSimulate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val routes = state.routes
    val topChrome = if (LocalNavigatorAndroid.current) 16.dp else 64.dp
    ScreenFrame(null, modifier) {
        DesignStatusBar(time = "14:32", light = true)
        NvIconButton(
            NvIcon.ArrowLeft,
            NavigatorColors.TextPrimary,
            onBack,
            modifier = Modifier.offset(16.dp, topChrome),
            a11yLabel = "Назад",
        )
        Row(
            modifier = Modifier
                .offset(72.dp, topChrome)
                .cardShadow(PillShape)
                .clip(PillShape)
                .background(NavigatorColors.SurfaceCard)
                .padding(horizontal = 16.dp)
                .height(44.dp)
                .testTag(NvTestTags.PreviewHeader),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText("Варианты маршрута", style = NavigatorType.Strong)
            NvTag("LIVE", tone = NvTagTone.Live)
        }
        Box(Modifier.align(Alignment.BottomStart)) {
            SheetColumn(height = 416, gap = 10) {
                if (routes.isEmpty()) {
                    BasicText("Маршрут не найден", style = NavigatorType.Title)
                    BasicText(
                        "Вернитесь и измените параметры построения",
                        style = NavigatorType.Caption,
                    )
                    NvButton(
                        label = "Вернуться",
                        onClick = onBack,
                        modifier = Modifier.fillMaxWidth(),
                        kind = NvButtonKind.Secondary,
                    )
                } else {
                    BasicText("${routes.size} варианта, данные на 14:32", style = NavigatorType.Caption)
                    routes.forEachIndexed { index, route ->
                        RouteOptionRow(
                            route = route,
                            units = state.settings.units,
                            settings = state.settings,
                            selected = route.id == state.selectedRouteId,
                            onClick = { onSelectRoute(route.id) },
                            modifier = Modifier.testTag(
                                when (index) {
                                    0 -> NvTestTags.PreviewOption0
                                    1 -> NvTestTags.PreviewOption1
                                    else -> NvTestTags.PreviewOption2
                                },
                            ),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NvButton(
                            label = "Начать ведение",
                            onClick = onStart,
                            modifier = Modifier.weight(1f).testTag(NvTestTags.PreviewStart),
                            size = NvButtonSize.Large,
                            icon = NvIcon.Play,
                            enabled = state.selectedRoute != null,
                        )
                        NvButton(
                            label = "Симуляция",
                            onClick = onSimulate,
                            modifier = Modifier.testTag(NvTestTags.PreviewSimulate),
                            size = NvButtonSize.Large,
                            kind = NvButtonKind.Secondary,
                            enabled = state.selectedRoute != null,
                        )
                    }
                }
            }
        }
    }
}

private fun routeMeta(route: RouteOption, units: Units, settings: Settings): String {
    val travel = (route.etaMin - route.trafficMin).coerceAtLeast(0)
    val traffic = if (route.trafficMin > 0) "пробка ${route.trafficMin} мин" else "без пробок"
    val extras = buildList {
        if (settings.avoidTolls) add("без платных")
        if (settings.excludeUnknown) add("без участков unknown")
    }.joinToString(" и ")
    val suffix = if (extras.isEmpty()) "" else ", $extras"
    return "${formatDistance(route.distanceKm, units)}, в пути $travel мин, $traffic$suffix"
}

@Composable
private fun RouteOptionRow(
    route: RouteOption,
    units: Units,
    settings: Settings,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(NavigatorColors.SurfaceCard)
            .then(
                if (selected) {
                    Modifier.border(2.dp, NavigatorColors.BrandPrimary, RoundedCornerShape(12.dp))
                } else {
                    Modifier.border(HairlineBorder, RoundedCornerShape(12.dp))
                },
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            BasicText("${route.etaMin} мин", style = NavigatorType.Title)
            BasicText(routeMeta(route, units, settings), style = NavigatorType.Caption)
        }
        NvTag(route.tag, tone = routeTagTone(route.tone), dotVisible = false)
    }
}

private fun routeTagTone(tone: RouteTone): NvTagTone = when (tone) {
    RouteTone.Success -> NvTagTone.Success
    RouteTone.Info -> NvTagTone.Info
    RouteTone.Warning -> NvTagTone.Warning
}

// ═══ 7. Активное ведение (screen.guidance) ═══

@Composable
fun GuidanceScreen(
    state: NavigatorState,
    onFinish: () -> Unit,
    onToggleMute: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val guidance = state.guidance
    val route = state.selectedRoute
    val totalSec = guidance.totalSec.coerceAtLeast(1)
    val fraction = (guidance.elapsedSec.toFloat() / totalSec).coerceIn(0f, 1f)
    val remainingMin = ((totalSec - guidance.elapsedSec + 59) / 60).coerceAtLeast(0)
    val aheadKm = (route?.distanceKm ?: 0.0) * (1.0 - fraction)
    ScreenFrame(null, modifier) {
        DesignStatusBar(time = "14:32", light = true)
        Row(
            modifier = Modifier
                .offset(16.dp, 72.dp)
                .width(358.dp)
                .overlayShadow(RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(NavigatorColors.SurfaceCard)
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(52.dp).background(NavigatorColors.BrandPrimary, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                NvGlyph(NvIcon.ArrowRight, NavigatorColors.TextInverse, Modifier.size(26.dp))
            }
            Column(Modifier.width(196.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BasicText(
                    "Через ${formatShortDistance(state.settings.warningDistanceM, state.settings.units)}",
                    style = NavigatorType.Caption.copy(
                        color = NavigatorColors.BrandPrimary,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    ),
                )
                BasicText("Поверните направо", style = NavigatorType.Maneuver)
                BasicText("ул. Охотный Ряд", style = NavigatorType.Body.copy(color = NavigatorColors.TextSecondary))
            }
            NvIconButton(
                if (guidance.muted) NvIcon.VolumeXmark else NvIcon.VolumeHigh,
                NavigatorColors.TextSecondary,
                onToggleMute,
                modifier = Modifier.size(44.dp).testTag(NvTestTags.GuidanceMute),
                elevated = false,
                a11yLabel = if (guidance.muted) "Включить звук" else "Выключить звук",
            )
        }
        if (guidance.source == RouteSource.Replay) {
            NvTag(
                "СИМУЛЯЦИЯ",
                tone = NvTagTone.Replay,
                modifier = Modifier.offset(16.dp, 156.dp),
            )
        }
        if (guidance.offRoute) {
            Row(
                modifier = Modifier
                    .offset(16.dp, 190.dp)
                    .width(358.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavigatorColors.StatusWarningBg)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NvGlyph(NvIcon.TriangleExclamation, NavigatorColors.StatusWarning, Modifier.size(16.dp))
                BasicText(
                    "Вы сошли с маршрута, пересчёт через 5 с",
                    style = NavigatorType.Strong.copy(color = NavigatorColors.StatusWarning),
                )
            }
        }
        Column(
            modifier = Modifier
                .offset(330.dp, 280.dp)
                .width(44.dp)
                .cardShadow(PillShape)
                .clip(PillShape)
                .background(NavigatorColors.SurfaceCard),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clickable(onClick = onZoomIn)
                    .testTag(NvTestTags.GuidanceZoomIn),
                contentAlignment = Alignment.Center,
            ) {
                BasicText("+", style = NavigatorType.Title.copy(color = NavigatorColors.TextSecondary))
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp).height(1.dp).background(NavigatorColors.DividerSubtle))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clickable(onClick = onZoomOut)
                    .testTag(NvTestTags.GuidanceZoomOut),
                contentAlignment = Alignment.Center,
            ) {
                BasicText("−", style = NavigatorType.Title.copy(color = NavigatorColors.TextSecondary))
            }
        }
        Box(Modifier.align(Alignment.BottomStart)) {
            SheetColumn(height = 284) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        BasicText("14:58", style = NavigatorType.Eta)
                        BasicText("прибытие", style = NavigatorType.Caption)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        BasicText("$remainingMin мин", style = NavigatorType.Title)
                        BasicText("осталось", style = NavigatorType.Caption)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        BasicText(formatDistance(aheadKm, state.settings.units), style = NavigatorType.Title)
                        BasicText("впереди", style = NavigatorType.Caption)
                    }
                }
                Box(
                    Modifier.fillMaxWidth().height(6.dp).background(NavigatorColors.DividerSubtle, PillShape),
                ) {
                    Box(Modifier.fillMaxWidth(fraction).height(6.dp).background(NavigatorColors.BrandPrimary, PillShape))
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BasicText("Далее", style = NavigatorType.Caption)
                    NextManeuverRow(
                        NvIcon.ArrowLeft,
                        "Через ${formatShortDistance(1200, state.settings.units)}, налево на ул. Тверская",
                    )
                    NextManeuverRow(
                        NvIcon.FlagCheckered,
                        "Через ${formatShortDistance(3800, state.settings.units)}, прибытие справа",
                    )
                }
                NvButton(
                    label = "Завершить маршрут",
                    onClick = onFinish,
                    modifier = Modifier.fillMaxWidth().testTag(NvTestTags.GuidanceFinish),
                    kind = NvButtonKind.Secondary,
                )
            }
        }
    }
}

@Composable
private fun NextManeuverRow(icon: NvIcon, text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NvGlyph(icon, NavigatorColors.TextSecondary, Modifier.size(14.dp))
        BasicText(text, style = NavigatorType.Caption.copy(color = NavigatorColors.TextPrimary), modifier = Modifier.width(300.dp))
    }
}

// ═══ 8. Прибытие (screen.arrival) ═══

@Composable
fun ArrivalScreen(
    state: NavigatorState,
    onToMap: () -> Unit,
    onReverse: () -> Unit,
    onRate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stats = state.arrival
    ScreenFrame(NavigatorColors.SurfaceBase, modifier) {
        Column(Modifier.fillMaxSize()) {
            DesignStatusBar(time = "14:58", light = false)
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 36.dp, start = 24.dp, end = 24.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(88.dp).background(NavigatorColors.StatusSuccessBg, PillShape),
                    contentAlignment = Alignment.Center,
                ) {
                    NvGlyph(NvIcon.Check, NavigatorColors.StatusSuccess, Modifier.size(40.dp))
                }
                BasicText("Вы приехали", style = NavigatorType.H1)
                BasicText(
                    "${state.destination?.title ?: "Тверская ул., 15"}, прибытие 14:58",
                    style = NavigatorType.Body.copy(color = NavigatorColors.TextSecondary),
                )
                NvTag("LIVE, обновления остановлены", tone = NvTagTone.Live)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, start = 16.dp, end = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavigatorColors.SurfaceCard)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ArrivalStat(
                        formatDistance(stats?.distanceKm ?: 18.4, state.settings.units),
                        "расстояние",
                        Modifier.weight(1f),
                    )
                    ArrivalStat(
                        "${stats?.durationMin ?: 31} мин",
                        "время в пути",
                        Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ArrivalStat(
                        formatSpeed(stats?.avgSpeedKph ?: 36, state.settings.units),
                        "средняя скорость",
                        Modifier.weight(1f),
                    )
                    ArrivalStat(
                        "+${stats?.deviationMin ?: 3} мин",
                        "отклонение от плана",
                        Modifier.weight(1f),
                        valueColor = NavigatorColors.StatusWarning,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 16.dp, end = 16.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                NvButton(
                    "Вернуться на карту",
                    onToMap,
                    Modifier.fillMaxWidth().testTag(NvTestTags.ArrivalToMap),
                    size = NvButtonSize.Large,
                )
                NvButton(
                    "Обратный маршрут",
                    onReverse,
                    Modifier.fillMaxWidth().testTag(NvTestTags.ArrivalReverse),
                    kind = NvButtonKind.Secondary,
                )
                NvButton(
                    if (state.tripRated) "Спасибо за оценку" else "Оценить поездку",
                    onRate,
                    Modifier.fillMaxWidth().testTag(NvTestTags.ArrivalRate),
                    kind = NvButtonKind.Ghost,
                    enabled = !state.tripRated,
                )
            }
        }
    }
}

@Composable
private fun ArrivalStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    valueColor: Color = NavigatorColors.TextPrimary,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        BasicText(value, style = NavigatorType.Title.copy(color = valueColor))
        BasicText(label, style = NavigatorType.Caption)
    }
}
