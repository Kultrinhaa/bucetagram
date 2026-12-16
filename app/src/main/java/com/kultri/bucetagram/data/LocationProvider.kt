package com.kultri.bucetagram.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.kultri.bucetagram.R

data class CurrentLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Double,
)

object LocationProvider {
    fun hasPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun requestCurrentLocation(
        context: Context,
        onResult: (CurrentLocation) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (!hasPermission(context)) {
            onError(context.getString(R.string.chat_location_permission_denied))
            return
        }
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (manager == null) {
            onError(context.getString(R.string.chat_location_failed))
            return
        }
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
        )
        val lastKnown = providers
            .mapNotNull { provider ->
                runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
            }
            .maxByOrNull { it.time }
        if (lastKnown != null) {
            onResult(lastKnown.toCurrentLocation())
            return
        }
        val provider = providers.firstOrNull { candidate ->
            runCatching { manager.isProviderEnabled(candidate) }.getOrDefault(false)
        }
        if (provider == null) {
            onError(context.getString(R.string.chat_location_failed))
            return
        }

        val handler = Handler(Looper.getMainLooper())
        var completed = false
        var listener: LocationListener? = null

        fun finishWithResult(location: Location) {
            if (completed) {
                return
            }
            completed = true
            handler.removeCallbacksAndMessages(null)
            listener?.let { manager.removeUpdates(it) }
            onResult(location.toCurrentLocation())
        }

        fun finishWithError(message: String) {
            if (completed) {
                return
            }
            completed = true
            handler.removeCallbacksAndMessages(null)
            listener?.let { manager.removeUpdates(it) }
            onError(message)
        }

        val timeout = Runnable {
            finishWithError(context.getString(R.string.chat_location_failed))
        }
        val locationListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                finishWithResult(location)
            }

            override fun onProviderDisabled(provider: String) {
                finishWithError(context.getString(R.string.chat_location_failed))
            }

            override fun onProviderEnabled(provider: String) = Unit

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        }
        listener = locationListener
        handler.postDelayed(timeout, 15_000L)
        try {
            @Suppress("DEPRECATION")
            manager.requestSingleUpdate(provider, locationListener, Looper.getMainLooper())
        } catch (securityException: SecurityException) {
            finishWithError(context.getString(R.string.chat_location_permission_denied))
        } catch (exception: Exception) {
            finishWithError(context.getString(R.string.chat_location_failed))
        }
    }

    private fun Location.toCurrentLocation(): CurrentLocation {
        return CurrentLocation(
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = accuracy.toDouble(),
        )
    }
}
