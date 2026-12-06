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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.navigator.shared.domain.format.formatDistance
import ru.navigator.shared.domain.model.LocationMode
import ru.navigator.shared.domain.model.NavigatorState
import ru.navigator.shared.domain.model.Place
import ru.navigator.shared.ui.components.DesignStatusBar
import ru.navigator.shared.ui.components.LocalNavigatorAndroid
import ru.navigator.shared.ui.components.NvButton
import ru.navigator.shared.ui.components.NvButtonKind
import ru.navigator.shared.ui.components.NvButtonSize
import ru.navigator.shared.ui.components.NvDivider
import ru.navigator.shared.ui.components.NvGlyph
import ru.navigator.shared.ui.components.NvIcon
import ru.navigator.shared.ui.components.NvIconButton
import ru.navigator.shared.ui.components.NvIconButtonKind
import ru.navigator.shared.ui.components.NvListItem
import ru.navigator.shared.ui.components.NvTag
import ru.navigator.shared.ui.components.NvTagTone
import ru.navigator.shared.ui.components.NvTestTags
import ru.navigator.shared.ui.components.NvTextField
import ru.navigator.shared.ui.theme.HairlineBorder
import ru.navigator.shared.ui.theme.NavigatorColors
import ru.navigator.shared.ui.theme.NavigatorType
import ru.navigator.shared.ui.theme.PillShape
import ru.navigator.shared.ui.theme.cardShadow

// ═══ 1. Первый запуск (screen.welcome) ═══

@Composable
fun WelcomeScreen(
    state: NavigatorState,
    onSelectLocationMode: (LocationMode) -> Unit,
    onAllow: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ScreenFrame(NavigatorColors.SurfaceBase, modifier) {
        Column(Modifier.fillMaxSize()) {
            DesignStatusBar(time = "14:32", light = false)
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp, start = 24.dp, end = 24.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(88.dp).background(NavigatorColors.BrandBg, PillShape),
                    contentAlignment = Alignment.Center,
                ) {
                    NvGlyph(NvIcon.Route, NavigatorColors.BrandPrimary, Modifier.size(36.dp))
                }
                BasicText("Навигатор", style = NavigatorType.H1)
                BasicText(
                    "Маршруты, пробки и события на дороге",
                    style = NavigatorType.Body.copy(color = NavigatorColors.TextSecondary, textAlign = TextAlign.Center),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 20.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavigatorColors.SurfaceCard)
                    .border(HairlineBorder, RoundedCornerShape(12.dp))
                    .padding(top = 16.dp, start = 16.dp, end = 16.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                BasicText("Геолокация", style = NavigatorType.Subtitle)
                BasicText("Для позиции на карте, ведения и пересчёта", style = NavigatorType.Caption)
                LocationMode.entries.forEach { mode ->
                    LocationOption(
                        mode = mode,
                        selected = state.locationMode == mode,
                        onClick = { onSelectLocationMode(mode) },
                    )
                }
            }
            BasicText(
                "Позиция обрабатывается на устройстве",
                style = NavigatorType.Caption.copy(textAlign = TextAlign.Center),
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, start = 24.dp, end = 24.dp),
            )
            Spacer(Modifier.weight(1f))
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 16.dp, end = 16.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                NvButton(
                    label = "Разрешить геолокацию",
                    onClick = onAllow,
                    modifier = Modifier.fillMaxWidth().testTag(NvTestTags.WelcomeAllow),
                    size = NvButtonSize.Large,
                )
                NvButton(
                    label = "Продолжить без геолокации",
                    onClick = onSkip,
                    modifier = Modifier.fillMaxWidth().testTag(NvTestTags.WelcomeSkip),
                    kind = NvButtonKind.Ghost,
                )
            }
        }
    }
}

@Composable
private fun LocationOption(mode: LocationMode, selected: Boolean, onClick: () -> Unit) {
    val tag = when (mode) {
        LocationMode.Exact -> NvTestTags.LocationExact
        LocationMode.Approximate -> NvTestTags.LocationApproximate
        LocationMode.None -> NvTestTags.LocationNone
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Box(
                Modifier
                    .size(22.dp)
                    .border(2.dp, NavigatorColors.BrandPrimary, PillShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(12.dp).background(NavigatorColors.BrandPrimary, PillShape))
            }
        } else {
            Box(Modifier.size(22.dp).border(2.dp, NavigatorColors.BorderDefault, PillShape))
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BasicText(mode.title, style = NavigatorType.Strong)
            BasicText(mode.subtitle, style = NavigatorType.Caption)
        }
    }
}

// ═══ 2. Основная карта (screen.map) ═══

@Composable
fun MapScreen(
    state: NavigatorState,
    onSearch: () -> Unit,
    onEvent: () -> Unit,
    onSettings: () -> Unit,
    onRecenter: () -> Unit,
    onZoomIn: () -> Unit = {},
    onZoomOut: () -> Unit = {},
    onNorthUp: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    ScreenFrame(null, modifier) {
        DesignStatusBar(time = "14:32", light = true)
        val topChrome = if (LocalNavigatorAndroid.current) 16.dp else 64.dp
        Row(
            modifier = Modifier
                .offset(16.dp, topChrome)
                .fillMaxWidth()
                .padding(end = 32.dp)
                .height(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(NavigatorColors.SurfaceCard)
                .border(HairlineBorder, RoundedCornerShape(12.dp))
                .clickable(onClick = onSearch)
                .testTag(NvTestTags.MapSearch)
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NvGlyph(NvIcon.MagnifyingGlass, NavigatorColors.TextDisabled, Modifier.size(18.dp))
            BasicText(
                state.destination?.title ?: "Куда поедем?",
                style = NavigatorType.Body.copy(color = NavigatorColors.TextSecondary),
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onSettings)
                    .testTag(NvTestTags.MapSettingsButton),
                contentAlignment = Alignment.Center,
            ) {
                NvGlyph(NvIcon.Bars, NavigatorColors.TextPrimary, Modifier.size(18.dp))
            }
        }
        Row(
            modifier = Modifier
                .offset(16.dp, topChrome + 52.dp)
                .fillMaxWidth()
                .padding(end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                NvIcon.House to "Дом",
                NvIcon.Briefcase to "Работа",
                NvIcon.CarBurst to "Заправки",
            ).forEach { (icon, label) ->
                Row(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(NavigatorColors.SurfaceCard)
                        .border(HairlineBorder, PillShape)
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NvGlyph(icon, NavigatorColors.TextSecondary, Modifier.size(14.dp))
                    BasicText(label, style = NavigatorType.Caption.copy(fontWeight = FontWeight.SemiBold))
                }
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(y = 200.dp)
                .padding(end = 16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(PillShape)
                    .background(NavigatorColors.SurfaceCard)
                    .border(HairlineBorder, PillShape)
                    .cardShadow(PillShape)
                    .clickable(onClick = onNorthUp)
                    .testTag(NvTestTags.MapNorthUp),
                contentAlignment = Alignment.Center,
            ) {
                NvGlyph(NvIcon.Compass, NavigatorColors.BrandPrimary, Modifier.size(29.dp))
            }
            Column(
                modifier = Modifier
                    .width(58.dp)
                    .height(116.dp)
                    .clip(RoundedCornerShape(29.dp))
                    .background(NavigatorColors.SurfaceCard)
                    .border(HairlineBorder, RoundedCornerShape(29.dp))
                    .cardShadow(RoundedCornerShape(29.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.fillMaxWidth().weight(1f)
                        .clickable(onClick = onZoomIn)
                        .testTag(NvTestTags.MapZoomIn),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText("+", style = NavigatorType.Subtitle.copy(fontSize = 32.sp, fontWeight = FontWeight.Bold))
                }
                NvDivider()
                Box(
                    Modifier.fillMaxWidth().weight(1f)
                        .clickable(onClick = onZoomOut)
                        .testTag(NvTestTags.MapZoomOut),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText("−", style = NavigatorType.Subtitle.copy(fontSize = 32.sp, fontWeight = FontWeight.Bold))
                }
            }
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(PillShape)
                    .background(NavigatorColors.SurfaceCard)
                    .border(HairlineBorder, PillShape)
                    .cardShadow(PillShape)
                    .clickable(onClick = onEvent)
                    .testTag(NvTestTags.MapEventButton),
                contentAlignment = Alignment.Center,
            ) {
                NvGlyph(NvIcon.TriangleExclamation, NavigatorColors.StatusWarning, Modifier.size(29.dp))
            }
        }
        NvIconButton(
            NvIcon.LocationArrow,
            NavigatorColors.BrandPrimary,
            onRecenter,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-16).dp, y = (-24).dp)
                .size(64.dp)
                .testTag(NvTestTags.MapRecenter),
            a11yLabel = "Моё местоположение",
        )
    }
}

// ═══ 3. Поиск (screen.search) ═══

@Composable
fun SearchScreen(
    state: NavigatorState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onSelectHistory: (Place) -> Unit,
    onSelectResult: (Place) -> Unit,
    onSelectHome: () -> Unit,
    onSelectWork: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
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
                NvTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.weight(1f),
                    placeholder = "Куда поедем?",
                    onClear = onClearQuery,
                    tag = NvTestTags.SearchField,
                    clearTag = NvTestTags.SearchClear,
                    focusRequester = focusRequester,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NvButton(
                    "Дом",
                    onSelectHome,
                    kind = NvButtonKind.Secondary,
                    icon = NvIcon.House,
                    iconTint = NavigatorColors.TextSecondary,
                    modifier = Modifier.testTag(NvTestTags.SearchHome),
                )
                NvButton(
                    "Работа",
                    onSelectWork,
                    kind = NvButtonKind.Secondary,
                    icon = NvIcon.Briefcase,
                    iconTint = NavigatorColors.TextSecondary,
                    modifier = Modifier.testTag(NvTestTags.SearchWork),
                )
                NvButton("Недавние", onClearQuery, kind = NvButtonKind.Secondary, icon = NvIcon.ClockRotateLeft, iconTint = NavigatorColors.TextSecondary)
            }
            SectionCaption(
                "История",
                Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
            )
            CardGroup(Modifier.padding(horizontal = 16.dp)) {
                if (state.history.isEmpty()) {
                    BasicText(
                        "История пуста",
                        style = NavigatorType.Caption,
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                    )
                } else {
                    state.history.forEachIndexed { index, place ->
                        if (index > 0) NvDivider()
                        NvListItem(
                            place.title,
                            place.subtitle,
                            { onSelectHistory(place) },
                            leadingIcon = NvIcon.ClockRotateLeft,
                            modifier = if (index == 0) Modifier.testTag(NvTestTags.SearchHistoryFirst) else Modifier,
                        )
                    }
                }
            }
            SectionCaption(
                "Результаты, API обновлено 14:32",
                Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
            )
            CardGroup(Modifier.padding(horizontal = 16.dp)) {
                if (state.results.isEmpty()) {
                    BasicText(
                        if (state.query.isBlank()) "Начните вводить адрес" else "Ничего не найдено",
                        style = NavigatorType.Caption,
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                    )
                } else {
                    state.results.forEachIndexed { index, place ->
                        if (index > 0) NvDivider()
                        NvListItem(
                            place.title,
                            place.subtitle,
                            { onSelectResult(place) },
                            leadingIcon = NvIcon.LocationDot,
                            trailingIcon = NvIcon.ChevronRight,
                            modifier = if (index == 0) Modifier.testTag(NvTestTags.SearchResultFirst) else Modifier,
                        )
                    }
                }
            }
        }
    }
}

// ═══ 4. Карточка точки (screen.point) ═══

@Composable
fun PointScreen(
    state: NavigatorState,
    onBack: () -> Unit,
    onRouteHere: () -> Unit,
    onRouteFrom: () -> Unit,
    onRecalc: () -> Unit,
    onSave: () -> Unit,
    onShowOnMap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val place = state.destination ?: state.origin
    val saved = place.id in state.savedIds
    val route = state.selectedRoute
    ScreenFrame(null, modifier) {
        DesignStatusBar(time = "14:32", light = true)
        NvIconButton(
            NvIcon.ArrowLeft,
            NavigatorColors.TextPrimary,
            onBack,
            modifier = Modifier.offset(16.dp, 72.dp),
            a11yLabel = "Назад",
        )
        NvTag("LIVE", tone = NvTagTone.Live, modifier = Modifier.offset(330.dp, 80.dp))
        Box(Modifier.align(Alignment.BottomStart)) {
            SheetColumn(height = 434) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BasicText(place.title, style = NavigatorType.Title)
                    BasicText(
                        "${place.point.lat}, ${place.point.lon}, reverse-geocoding, обновлено 14:32",
                        style = NavigatorType.Caption,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NvTag("LIVE", tone = NvTagTone.Live)
                    NvTag("ДТП в 400 м", tone = NvTagTone.Warning)
                    NvTag(
                        if (saved) "Сохранено" else "Не сохранено",
                        tone = if (saved) NvTagTone.Success else NvTagTone.Unknown,
                        dotVisible = false,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(NavigatorColors.StatusWarningBg)
                        .padding(vertical = 10.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NvGlyph(NvIcon.CarBurst, NavigatorColors.StatusWarning, Modifier.size(18.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        BasicText("ДТП, занята правая полоса", style = NavigatorType.Strong.copy(fontSize = 14.sp))
                        BasicText("Действует до 15:30, достоверность 87%", style = NavigatorType.Caption)
                    }
                }
                if (route != null) {
                    BasicText(
                        "Маршрут: ${route.etaMin} мин, ${formatDistance(route.distanceKm, state.settings.units)}",
                        style = NavigatorType.Caption,
                    )
                }
                NvButton(
                    label = "Сюда",
                    onClick = onRouteHere,
                    modifier = Modifier.fillMaxWidth().testTag(NvTestTags.PointRouteHere),
                    size = NvButtonSize.Large,
                    icon = NvIcon.LocationArrow,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NvButton(
                            "Отсюда",
                            onRouteFrom,
                            Modifier.weight(1f).height(40.dp),
                            kind = NvButtonKind.Secondary,
                        )
                        NvButton(
                            "Сохранить",
                            onSave,
                            Modifier.weight(1f).height(40.dp).testTag(NvTestTags.PointSave),
                            kind = NvButtonKind.Secondary,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NvButton(
                            "На карте",
                            onShowOnMap,
                            Modifier.weight(1f).height(40.dp).testTag(NvTestTags.PointOnMap),
                            kind = NvButtonKind.Secondary,
                        )
                        NvButton(
                            "Пересчитать",
                            onRecalc,
                            Modifier.weight(1f).height(40.dp).testTag(NvTestTags.PointRecalculate),
                            kind = NvButtonKind.Secondary,
                        )
                    }
                }
            }
        }
    }
}
