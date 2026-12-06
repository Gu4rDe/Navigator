package ru.navigator.shared.map

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.time.Duration.Companion.seconds
import org.maplibre.compose.location.LocationAccuracy
import org.maplibre.compose.location.LocationEvent
import org.maplibre.compose.location.LocationPermission
import org.maplibre.compose.location.LocationProvider
import org.maplibre.compose.location.LocationRequest
import org.maplibre.compose.location.createDefaultLocationProvider
import org.maplibre.spatialk.units.International
import ru.navigator.shared.domain.model.GeoPoint

private val LOCATION_REQUEST = LocationRequest {
    accuracy = LocationAccuracy.Balanced
    minimumInterval = 5.seconds
}

/**
 * Источник геопозиции на MapLibre location-провайдере. Обновления собираются
 * только при выданном разрешении; провайдер закрывается вместе с композицией.
 */
@Composable
fun rememberAndroidNvLocationSource(): NvLocationSource {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val provider = remember { createDefaultLocationProvider(context) }
    DisposableEffect(provider) {
        onDispose { provider.close() }
    }

    val source = remember(provider, context) { AndroidNvLocationSource(provider, context) }

    DisposableEffect(lifecycleOwner, source) {
        val lifecycle = lifecycleOwner.lifecycle
        source.setLifecycleActive(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
        val observer = LifecycleEventObserver { _, _ ->
            source.setLifecycleActive(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            source.setLifecycleActive(false)
        }
    }

    val permission by provider.permission.collectAsState()
    LaunchedEffect(permission) {
        source.permissionState.value = permission.toNvPermission()
    }
    LaunchedEffect(provider, permission, source.updatesEnabled) {
        if (permission !is LocationPermission.Granted || !source.updatesEnabled) return@LaunchedEffect
        provider.updates(LOCATION_REQUEST).collect { event ->
            when (event) {
                is LocationEvent.Update -> {
                    val measurement = event.measurement
                    source.locationState.value = NvUserLocation(
                        point = GeoPoint(
                            lat = measurement.position.latitude,
                            lon = measurement.position.longitude,
                        ),
                        accuracyM = measurement.horizontalAccuracy?.toDouble(International.Meters) ?: 0.0,
                    )
                }

                is LocationEvent.Unavailable -> source.locationState.value = null
                else -> source.locationState.value = null
            }
        }
    }
    return source
}

private class AndroidNvLocationSource(
    private val provider: LocationProvider,
    private val context: Context,
) : NvLocationSource {
    val permissionState = mutableStateOf(NvLocationPermission.NotDetermined)
    val locationState = mutableStateOf<NvUserLocation?>(null)
    private val trackingEnabledState = mutableStateOf(false)
    private val lifecycleActiveState = mutableStateOf(false)

    val updatesEnabled: Boolean
        get() = trackingEnabledState.value && lifecycleActiveState.value

    override val permission: NvLocationPermission
        get() = permissionState.value

    override val lastLocation: NvUserLocation?
        get() = locationState.value

    override fun requestPermission() = provider.requestPermission()

    override fun setTrackingEnabled(enabled: Boolean) {
        trackingEnabledState.value = enabled
    }

    override fun openAppSettings() {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            },
        )
    }

    fun setLifecycleActive(active: Boolean) {
        lifecycleActiveState.value = active
    }
}

private fun LocationPermission.toNvPermission(): NvLocationPermission = when (this) {
    is LocationPermission.Granted -> NvLocationPermission.Granted
    is LocationPermission.NotDetermined -> NvLocationPermission.NotDetermined
    is LocationPermission.NotGranted -> when {
        shouldShowRationale -> NvLocationPermission.DeniedWithRationale
        canRequest == false -> NvLocationPermission.PermanentlyDenied
        else -> NvLocationPermission.Denied
    }
    else -> NvLocationPermission.Denied
}
