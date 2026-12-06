package ru.navigator.shared.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.navigator.shared.ui.components.DesignHomeIndicator
import ru.navigator.shared.ui.components.LocalNavigatorAndroid
import ru.navigator.shared.ui.components.LocalNavigatorSystemBarPadding
import ru.navigator.shared.ui.components.NvGlyph
import ru.navigator.shared.ui.components.NvIcon
import ru.navigator.shared.ui.components.NvTestTags
import ru.navigator.shared.ui.theme.NavigatorColors
import ru.navigator.shared.ui.theme.NavigatorType
import ru.navigator.shared.ui.theme.PillShape
import ru.navigator.shared.ui.theme.overlayShadow

/** Корень экрана макета 390×844 с домашним индикатором поверх. [background] = null — без заливки (мап-экраны поверх полноэкранной карты). */
@Composable
fun ScreenFrame(
    background: Color?,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit,
) {
    val baseModifier = modifier.fillMaxSize()
        .then(if (background != null) Modifier.background(background) else Modifier)
    val frameModifier = if (LocalNavigatorAndroid.current) {
        baseModifier.padding(LocalNavigatorSystemBarPadding.current)
    } else {
        baseModifier
    }
    Box(frameModifier) {
        content()
        DesignHomeIndicator(light = false, modifier = Modifier.offset(128.dp, 827.dp))
    }
}

/** Нижний bottom-sheet из макета: белая карта с верхним скруглением 20 и тенью overlay. */
@Composable
fun SheetColumn(
    height: Int,
    modifier: Modifier = Modifier,
    gap: Int = 12,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(height.dp)
            .overlayShadow(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(NavigatorColors.SurfaceCard)
            .padding(top = 10.dp, start = 16.dp, end = 16.dp, bottom = 34.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(gap.dp),
    ) {
        SheetGrabber()
        content()
    }
}

@Composable
private fun SheetGrabber() {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(36.dp, 4.dp)
                .background(NavigatorColors.BorderDefault, PillShape),
        )
    }
}

/** Маркер текущей позиции: круг точности + точка. Контент для гео-слоя карты. */
@Composable
fun PositionMarkerDot(
    modifier: Modifier = Modifier,
    accuracy: Boolean = true,
    accuracyRadius: Dp = 64.dp,
) {
    val size = if (accuracy) accuracyRadius.coerceAtLeast(22.dp) else 22.dp
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        if (accuracy) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color(0x261677FF), PillShape),
            )
        }
        Box(
            Modifier
                .size(22.dp)
                .background(NavigatorColors.BrandPrimary, PillShape)
                .border(3.dp, NavigatorColors.SurfaceCard, PillShape),
        )
    }
}

/** Красный пин назначения (fas:location-dot). Контент для гео-слоя карты. */
@Composable
fun DestinationPinMarker(
    modifier: Modifier = Modifier,
    width: Int = 26,
    height: Int = 34,
    onClick: (() -> Unit)? = null,
) {
    Box(
        modifier
            .size(width.dp, height.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        NvGlyph(NvIcon.LocationDot, NavigatorColors.StatusError, Modifier.fillMaxSize())
    }
}

/** Маркер события ИТС на карте (кружок с car-burst). Контент для гео-слоя карты. */
@Composable
fun EventMarkerBadge(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Box(
        modifier
            .size(28.dp)
            .background(NavigatorColors.StatusWarning, PillShape)
            .border(2.dp, NavigatorColors.SurfaceCard, PillShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .testTag(NvTestTags.MapEventMarker),
        contentAlignment = Alignment.Center,
    ) {
        NvGlyph(NvIcon.CarBurst, NavigatorColors.TextInverse, Modifier.size(14.dp))
    }
}

/** Подпись секции с полями из макета. */
@Composable
fun SectionCaption(text: String, modifier: Modifier = Modifier) {
    BasicText(
        text = text,
        style = NavigatorType.Caption,
        modifier = modifier.fillMaxWidth(),
    )
}

/** Белая карта-группа списка со скруглением lg. */
@Composable
fun CardGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(NavigatorColors.SurfaceCard),
        content = content,
    )
}
