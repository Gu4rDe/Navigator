package ru.navigator.android

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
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
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.arkivanov.decompose.defaultComponentContext
import ru.navigator.shared.domain.model.MapTheme
import ru.navigator.shared.map.ProvideNvMapRenderer
import ru.navigator.shared.navigation.NavigatorApp
import ru.navigator.shared.navigation.RootComponent
import ru.navigator.shared.ui.components.LocalNavigatorAndroid
import ru.navigator.shared.ui.components.LocalNavigatorSystemBarPadding

open class MainActivity : ComponentActivity() {
    protected open val useNativeMapRenderer: Boolean = true
    private var root: RootComponent? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(applySavedLocale(newBase))
    }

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
        requestLocationPermissionIfNeeded()

        val root = RootComponent(defaultComponentContext(), loadSavedMapTheme()).also { this.root = it }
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
                val onLanguageSelected: (Int) -> Unit = { index ->
                    saveAndApplyLanguage(index)
                }
                val onMapThemeSelected: (Int) -> Unit = { index ->
                    MapTheme.entries.getOrNull(index)?.let(::saveMapTheme)
                }
                if (useNativeMapRenderer) {
                    ProvideNvMapRenderer {
                        NavigatorApp(
                            root,
                            onSelectDialogOption = onLanguageSelected,
                            onSelectMapTheme = onMapThemeSelected,
                        )
                    }
                } else {
                    NavigatorApp(
                        root,
                        onSelectDialogOption = onLanguageSelected,
                        onSelectMapTheme = onMapThemeSelected,
                    )
                }
            }
        }
    }

    private fun requestLocationPermissionIfNeeded() {
        val notGranted = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ).filter { permission ->
            ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED
        }
        if (notGranted.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, notGranted.toTypedArray(), LOCATION_PERMISSION_REQUEST)
        }
    }

    override fun onStop() {
        super.onStop()
        saveMapTheme(root?.session?.state?.value?.settings?.mapTheme)
    }

    private fun loadSavedMapTheme(): MapTheme? {
        val ordinal = getSharedPreferences(MAP_THEME_PREFERENCES, MODE_PRIVATE)
            .getInt(MAP_THEME_KEY, -1)
        return MapTheme.entries.getOrNull(ordinal)
    }

    private fun saveMapTheme(theme: MapTheme?) {
        if (theme == null) return
        getSharedPreferences(MAP_THEME_PREFERENCES, MODE_PRIVATE)
            .edit()
            .putInt(MAP_THEME_KEY, theme.ordinal)
            .apply()
    }

    private fun saveAndApplyLanguage(index: Int) {
        val localeTag = when (index) {
            1 -> "ru"
            2 -> "en"
            else -> ""
        }
        val preferences = getSharedPreferences(LOCALE_PREFERENCES, MODE_PRIVATE)
        if (preferences.getString(LOCALE_KEY, "") == localeTag) return
        preferences.edit().putString(LOCALE_KEY, localeTag).apply()
        window.decorView.post { recreate() }
    }

    companion object {
        private const val LOCATION_PERMISSION_REQUEST = 1001
        private const val MAP_THEME_PREFERENCES = "navigator_map_theme"
        private const val MAP_THEME_KEY = "map_theme"
        private const val LOCALE_PREFERENCES = "navigator_locale"
        private const val LOCALE_KEY = "locale_tag"

        private fun applySavedLocale(context: Context): Context {
            val localeTag = context.getSharedPreferences(LOCALE_PREFERENCES, MODE_PRIVATE)
                .getString(LOCALE_KEY, "")
                .orEmpty()
            if (localeTag.isBlank()) return context
            val locale = java.util.Locale.forLanguageTag(localeTag)
            val locales = android.os.LocaleList(locale)
            val configuration = Configuration(context.resources.configuration)
            configuration.setLocales(locales)
            return context.createConfigurationContext(configuration)
        }
    }
}
