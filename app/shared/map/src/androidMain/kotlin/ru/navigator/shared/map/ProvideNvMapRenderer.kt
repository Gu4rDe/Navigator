package ru.navigator.shared.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember

/** Подключает настоящую карту MapLibre и источник геопозиции на Android. Вызывается из entry point приложения. */
@Composable
fun ProvideNvMapRenderer(content: @Composable () -> Unit) {
    val renderer = remember { AndroidNvMapRenderer() }
    val locationSource = rememberAndroidNvLocationSource()
    val context = androidx.compose.ui.platform.LocalContext.current
    val offlineMaps = remember(context) { AndroidNvOfflineMaps(context) }
    DisposableEffect(offlineMaps) {
        onDispose { offlineMaps.dispose() }
    }
    CompositionLocalProvider(
        LocalNvMapRenderer provides renderer,
        LocalNvLocationSource provides locationSource,
        LocalNvOfflineMaps provides offlineMaps,
        content = content,
    )
}
