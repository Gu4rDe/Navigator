package ru.navigator.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.arkivanov.decompose.defaultComponentContext
import ru.navigator.shared.map.ProvideNvMapRenderer
import ru.navigator.shared.navigation.NavigatorApp
import ru.navigator.shared.navigation.RootComponent
import ru.navigator.shared.ui.components.LocalNavigatorAndroid
import ru.navigator.shared.ui.components.LocalNavigatorSystemBarPadding

open class MainActivity : ComponentActivity() {
    protected open val useNativeMapRenderer: Boolean = true
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                scrim = android.graphics.Color.TRANSPARENT,
                darkScrim = android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                scrim = android.graphics.Color.TRANSPARENT,
                darkScrim = android.graphics.Color.TRANSPARENT,
            ),
        )
        val root = RootComponent(defaultComponentContext())
        setContent {
            val density = LocalDensity.current
            val systemBarPadding = remember { mutableStateOf(PaddingValues()) }
            DisposableEffect(density) {
                val decorView = window.decorView
                ViewCompat.setOnApplyWindowInsetsListener(decorView) { _, insets ->
                    val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
                    systemBarPadding.value = PaddingValues(
                        top = with(density) { bars.top.toDp() },
                        bottom = with(density) { bars.bottom.toDp() },
                    )
                    insets
                }
                ViewCompat.requestApplyInsets(decorView)
                onDispose {
                    ViewCompat.setOnApplyWindowInsetsListener(decorView, null)
                }
            }
            CompositionLocalProvider(
                LocalNavigatorAndroid provides true,
                LocalNavigatorSystemBarPadding provides systemBarPadding.value,
            ) {
                if (useNativeMapRenderer) {
                    ProvideNvMapRenderer { NavigatorApp(root) }
                } else {
                    NavigatorApp(root)
                }
            }
        }
    }
}
