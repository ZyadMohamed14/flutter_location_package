package com.example.my_plugin

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.provider.Settings
import androidx.annotation.RequiresPermission
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationAvailability
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

class LocationHelper(private val context: Context) {

    private val fusedClient = LocationServices
        .getFusedLocationProviderClient(context)

    private var cancellationTokenSource = CancellationTokenSource()
    private var locationCallback: LocationCallback? = null
    private var broadcastReceiver: BroadcastReceiver? = null


    // ── One-shot ─────────────────────────────────────────────────
    fun isLocationServiceEnabled(): Boolean {

        val locationManager = context.getSystemService(Context.LOCATION_SERVICE)
                as android.location.LocationManager
        return locationManager.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER) ||
                locationManager.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER)
    }

    fun openLocationSetting() {
        val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(intent)
    }

    fun startLocationServiceMonitoring(
        onStatusChange: (Boolean) -> Unit
    ) {
        broadcastReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == LocationManager.PROVIDERS_CHANGED_ACTION) {
                    onStatusChange(isLocationServiceEnabled())
                }
            }
        }

        context.registerReceiver(
            broadcastReceiver,
            IntentFilter(LocationManager.PROVIDERS_CHANGED_ACTION)
        )

        // Emit current status immediately when stream starts
        onStatusChange(isLocationServiceEnabled())
    }

    fun stopLocationServiceMonitoring() {
        broadcastReceiver?.let {
            try {
                context.unregisterReceiver(it)
            } catch (e: IllegalArgumentException) {
                // receiver was not registered — safe to ignore
            }
        }
        broadcastReceiver = null
    }

    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    fun getCurrentPosition(
        onSuccess: (Map<String, Any?>) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isLocationServiceEnabled()) {
            onError("LOCATION_SERVICE_DISABLED")
            return
        }
        cancellationTokenSource.cancel()
        cancellationTokenSource = CancellationTokenSource()

        fusedClient.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            cancellationTokenSource.token
        ).addOnSuccessListener { location ->
            if (location == null) onError("Could not get location")
            else onSuccess(location.toMap())
        }.addOnFailureListener { e ->
            onError(e.message ?: "Unknown error")
        }
    }

    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    fun getLastKnownPosition(
        onSuccess: (Map<String, Any?>) -> Unit,
        onError: (String) -> Unit
    ) {
        fusedClient.lastLocation
            .addOnSuccessListener { location ->
                if (location == null) onError("No last known location")
                else onSuccess(location.toMap())
            }
            .addOnFailureListener { e ->
                onError(e.message ?: "Unknown error")
            }
    }

    // ── Stream ───────────────────────────────────────────────────

    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    fun startLocationUpdates(
        onLocation: (Map<String, Any?>) -> Unit,
        priority: Int,
        intervalMs: Long,
        onError: (String) -> Unit
    ) {
        try {
            val request = LocationRequest.Builder(
                priority,
                intervalMs
            ).apply {
                setMinUpdateDistanceMeters(10f)
                setGranularity(Granularity.GRANULARITY_PERMISSION_LEVEL)
                setWaitForAccurateLocation(true)
            }.build()

            locationCallback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    result.lastLocation?.let { onLocation(it.toMap()) }
                }

//            override fun onLocationAvailability(availability: LocationAvailability) {
//                if (!availability.isLocationAvailable) {
//                    onError("Location services unavailable")
//                }
//            }
            }

            fusedClient.requestLocationUpdates(
                request,
                locationCallback!!,
                Looper.getMainLooper()
            )
        } catch (e : Exception){
            onError(e.message ?: "Unknown error")
        }

    }

    fun stopLocationUpdates() {
        locationCallback?.let { fusedClient.removeLocationUpdates(it) }
        locationCallback = null
    }

    // ── Cleanup ──────────────────────────────────────────────────

    fun dispose() {
        cancellationTokenSource.cancel()
        stopLocationUpdates()
        stopLocationServiceMonitoring()
    }

    // ── Helpers ──────────────────────────────────────────────────

    private fun Location.toMap(): Map<String, Any?> = mapOf(
        "latitude" to latitude,
        "longitude" to longitude,
        "accuracy" to accuracy.toDouble(),
        "altitude" to altitude,
        "speed" to speed.toDouble(),
        "bearing" to bearing.toDouble(),
        "timestamp" to time.toDouble()
    )

}