package ru.navigator.shared.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import ru.navigator.shared.ui.theme.HairlineBorder
import ru.navigator.shared.ui.theme.NavigatorColors
import ru.navigator.shared.ui.theme.NavigatorType
import ru.navigator.shared.ui.theme.PillShape

/** Базовая карточка диалога в стиле дизайн-системы. */
@Composable
fun NvDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(NavigatorColors.SurfaceCard)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
    }
}

/** Диалог подтверждения действия. */
@Composable
fun NvConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
) {
    NvDialog(onDismiss, modifier) {
        BasicText(title, style = NavigatorType.Title)
        BasicText(message, style = NavigatorType.Body.copy(color = NavigatorColors.TextSecondary))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NvButton(
                label = "Отмена",
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                kind = NvButtonKind.Ghost,
            )
            NvButton(
                label = confirmLabel,
                onClick = onConfirm,
                modifier = Modifier.weight(1f).testTag(NvTestTags.DialogConfirm),
                kind = if (destructive) NvButtonKind.Danger else NvButtonKind.Primary,
            )
        }
    }
}

/** Диалог выбора одного значения из списка. */
@Composable
fun NvChoiceDialog(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    NvDialog(onDismiss, modifier) {
        BasicText(title, style = NavigatorType.Title)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEachIndexed { index, option ->
                val selected = index == selectedIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) NavigatorColors.BrandBg else NavigatorColors.SurfaceCard)
                        .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(index) })
                        .testTag(NvTestTags.dialogOption(index))
                        .padding(vertical = 10.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .border(2.dp, if (selected) NavigatorColors.BrandPrimary else NavigatorColors.BorderDefault, PillShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Box(Modifier.size(8.dp).background(NavigatorColors.BrandPrimary, PillShape))
                        }
                    }
                    BasicText(option, style = NavigatorType.Body)
                }
            }
        }
        if (onConfirm != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NvButton(
                    label = "Отмена",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    kind = NvButtonKind.Ghost,
                )
                NvButton(
                    label = "Применить",
                    onClick = { onConfirm(selectedIndex) },
                    modifier = Modifier.weight(1f).testTag(NvTestTags.DialogConfirm),
                    kind = NvButtonKind.Primary,
                )
            }
        } else {
            NvButton(
                label = "Отмена",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                kind = NvButtonKind.Ghost,
            )
        }
    }
}

/** Диалог оценки поездки: 1–5 звёзд. */
@Composable
fun NvRatingDialog(
    rating: Int,
    onRate: (Int) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NvDialog(onDismiss, modifier) {
        BasicText("Оцените поездку", style = NavigatorType.Title)
        BasicText(
            "Оценка помогает проверить качество маршрута и подсказок",
            style = NavigatorType.Caption,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (star in 1..5) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clickable { onRate(star) }
                        .testTag(NvTestTags.ratingStar(star)),
                    contentAlignment = Alignment.Center,
                ) {
                    NvGlyph(
                        icon = NvIcon.Star,
                        tint = if (star <= rating) NavigatorColors.StatusWarning else NavigatorColors.TextDisabled,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NvButton(
                label = "Позже",
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                kind = NvButtonKind.Ghost,
            )
            NvButton(
                label = "Отправить",
                onClick = onSubmit,
                modifier = Modifier.weight(1f).testTag(NvTestTags.DialogRatingSubmit),
                enabled = rating > 0,
            )
        }
    }
}

/** Текстовый диалог для лицензий и правовой информации. */
@Composable
fun NvTextDialog(
    title: String,
    body: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NvDialog(onDismiss, modifier) {
        BasicText(title, style = NavigatorType.Title)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 340.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            BasicText(body, style = NavigatorType.Body.copy(color = NavigatorColors.TextSecondary))
        }
        NvButton(
            label = "Закрыть",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Всплывающее подтверждение действия поверх текущего экрана. */
@Composable
fun NvSnackbar(
    text: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(NavigatorColors.MapCanvas)
            .border(HairlineBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = text,
            style = NavigatorType.Strong.copy(color = NavigatorColors.TextInverse),
            modifier = Modifier.weight(1f),
        )
        if (actionLabel != null) {
            BasicText(
                text = actionLabel,
                style = NavigatorType.Strong.copy(color = NavigatorColors.BrandPrimary),
                modifier = Modifier.padding(start = 12.dp).clickable(onClick = onAction),
            )
        }
    }
}
