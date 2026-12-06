package ru.navigator.shared.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Палитра дублирует экономный набор NavigatorColors: модуль карты не зависит
// от UI-модуля, чтобы не тянуть его в iOS/общий код.
private val ScreenBackground = Color(0xFFF5F5F5)
private val BrandPrimary = Color(0xFF1677FF)
private val TextPrimary = Color(0xFF262626)
private val TextSecondary = Color(0xFF595959)

/**
 * Экран загрузки карты: показывается, пока идёт проверка доступности стиля.
 * Заменяет canvas-заглушку, чтобы пользователь видел понятное состояние
 * вместо статичной «карты-пустышки».
 */
@Composable
internal fun MapLoadingScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize().background(ScreenBackground).testTag("map_loading"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            MapLoadingIndicator()
            BasicText(
                text = "Загружаем карту…",
                style = TextStyle(color = TextSecondary, fontSize = 14.sp, textAlign = TextAlign.Center),
                modifier = Modifier.padding(top = 14.dp),
            )
        }
    }
}

/**
 * Экран ошибки загрузки карты: стиль не удалось получить (нет сети или
 * истёк таймаут запроса). Кнопка «Обновить» повторяет проверку.
 */
@Composable
internal fun MapUnavailableScreen(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize().background(ScreenBackground).testTag("map_unavailable"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            BasicText(
                text = "Не удалось загрузить карту",
                style = TextStyle(
                    color = TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                ),
            )
            BasicText(
                text = "Проверьте подключение к интернету и попробуйте ещё раз",
                style = TextStyle(color = TextSecondary, fontSize = 14.sp, textAlign = TextAlign.Center),
                modifier = Modifier.padding(top = 8.dp),
            )
            Box(
                modifier = Modifier
                    .padding(top = 20.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BrandPrimary)
                    .clickable(onClick = onRetry)
                    .testTag("map_retry")
                    .padding(horizontal = 22.dp, vertical = 12.dp),
            ) {
                BasicText(
                    text = "Обновить",
                    style = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                )
            }
        }
    }
}

/** Индикатор загрузки: дуга, вращающаяся по кадрам. */
@Composable
private fun MapLoadingIndicator() {
    var rotation by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var previous = withFrameNanos { it }
        while (true) {
            val frame = withFrameNanos { it }
            rotation = (rotation + (frame - previous) / 1_000_000f * 0.18f) % 360f
            previous = frame
        }
    }
    Canvas(Modifier.size(36.dp)) {
        drawArc(
            color = BrandPrimary,
            startAngle = rotation,
            sweepAngle = 280f,
            useCenter = false,
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}
