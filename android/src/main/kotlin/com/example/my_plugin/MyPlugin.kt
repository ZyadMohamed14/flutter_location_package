package com.example.my_plugin

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.annotation.RequiresPermission
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.location.Priority.*
import com.google.android.gms.tasks.CancellationTokenSource
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.embedding.engine.plugins.activity.ActivityAware
import io.flutter.embedding.engine.plugins.activity.ActivityPluginBinding
import io.flutter.plugin.common.EventChannel
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugin.common.MethodChannel.MethodCallHandler
import io.flutter.plugin.common.MethodChannel.Result
import io.flutter.plugin.common.PluginRegistry

/** MyPlugin */
class MyPlugin : FlutterPlugin, MethodCallHandler, ActivityAware,
    PluginRegistry.RequestPermissionsResultListener {

    private lateinit var channel: MethodChannel
    private lateinit var eventChannel: EventChannel
    private var eventSink: EventChannel.EventSink? = null

    private var activity: Activity? = null
    private var pendingResult: Result? = null
    private var pendingLocationRequest: String? = null

    private var locationHelper: LocationHelper? = null
    private var permissionHelper: PermissionHelper? = null

    private lateinit var locationServiceEventChannel: EventChannel
    private var locationServiceEventSink: EventChannel.EventSink? = null

    // ── FlutterPlugin ────────────────────────────────────────────

    override fun onAttachedToEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        channel = MethodChannel(binding.binaryMessenger, "my_plugin")
        channel.setMethodCallHandler(this)

        eventChannel = EventChannel(binding.binaryMessenger, "my_plugin/location_stream")
        eventChannel.setStreamHandler(locationStreamHandler)
        locationServiceEventChannel = EventChannel(
            binding.binaryMessenger,
            "my_plugin/location_service_stream"  // different name from location stream
        )
        locationServiceEventChannel.setStreamHandler(locationServiceStreamHandler)
        locationHelper = LocationHelper(binding.applicationContext)
        permissionHelper = PermissionHelper(binding.applicationContext)
    }

    override fun onDetachedFromEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        channel.setMethodCallHandler(null)
        eventChannel.setStreamHandler(null)
        locationServiceEventChannel.setStreamHandler(null)  // ← correct place
        locationHelper?.dispose()
        locationHelper = null
        permissionHelper = null
    }

    // ── ActivityAware ────────────────────────────────────────────

    override fun onAttachedToActivity(binding: ActivityPluginBinding) {
        activity = binding.activity
        binding.addRequestPermissionsResultListener(this)
    }

    override fun onDetachedFromActivity() {
        pendingResult?.error("ACTIVITY_DESTROYED", "Activity was destroyed", null)
        pendingResult = null
        pendingLocationRequest = null
        activity = null

    }

    override fun onReattachedToActivityForConfigChanges(binding: ActivityPluginBinding) {
        onAttachedToActivity(binding)
    }

    override fun onDetachedFromActivityForConfigChanges() {
        onDetachedFromActivity()
    }

    // ── Method Call Handler ──────────────────────────────────────

    override fun onMethodCall(call: MethodCall, result: Result) {
        when (call.method) {
            "checkPermission" -> {
                val act = activity ?: run {
                    result.error("NO_ACTIVITY", "Activity not available", null)
                    return
                }
                result.success(permissionHelper?.checkPermission(act))
            }
            "requestPermission" -> handleRequestPermission(result)
            "getCurrentPosition" -> handleLocationRequest("getCurrentPosition", result)
            "getLastKnownPosition" -> handleLocationRequest("getLastKnownPosition", result)
            "isLocationServiceEnabled" -> result.success(locationHelper?.isLocationServiceEnabled())
            "openLocationSettings" -> {
                locationHelper?.openLocationSetting()
                result.success(null)
            }

            else -> result.notImplemented()
        }
    }

    // ── Permission ───────────────────────────────────────────────

    private fun handleRequestPermission(result: Result) {
        val act = activity ?: run {
            result.error("NO_ACTIVITY", "Activity not available", null)
            return
        }
        if (permissionHelper?.hasPermission() == true) {
            result.success("granted")
            return
        }
        pendingResult = result
        permissionHelper?.requestPermission(act)
    }

    // ── Location Request ─────────────────────────────────────────

    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    private fun handleLocationRequest(type: String, result: Result) {
        if (permissionHelper?.hasPermission() == true) {
            fetchLocation(type, result)
            return
        }
        val act = activity ?: run {
            result.error("NO_ACTIVITY", "Activity not available", null)
            return
        }
        pendingResult = result
        pendingLocationRequest = type
        permissionHelper?.requestPermission(act)
    }

    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    private fun fetchLocation(type: String, result: Result) {
        when (type) {
            "getCurrentPosition" -> locationHelper?.getCurrentPosition(
                onSuccess = { result.success(it) },
                onError = { result.error("LOCATION_ERROR", it, null) }
            )

            "getLastKnownPosition" -> locationHelper?.getLastKnownPosition(
                onSuccess = { result.success(it) },
                onError = { result.error("LOCATION_ERROR", it, null) }
            )
        }
    }

    // ── Permission Result ────────────────────────────────────────
    @androidx.annotation.RequiresPermission(allOf = [android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION])
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ): Boolean {
        if (requestCode != PermissionHelper.REQUEST_CODE) return false

        val granted = grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED

        val deniedForever = !granted && activity?.let {
            !ActivityCompat.shouldShowRequestPermissionRationale(
                it, Manifest.permission.ACCESS_FINE_LOCATION
            )
        } ?: false

        // Standalone requestPermission() call
        if (pendingLocationRequest == null) {
            val status = when {
                granted -> "granted"
                deniedForever -> "deniedForever"
                else -> "denied"
            }
            pendingResult?.success(status)
            pendingResult = null
            return true
        }

        // Location request waiting on permission
        if (!granted) {
            val reason = if (deniedForever) "deniedForever" else "denied"
            pendingResult?.error("PERMISSION_DENIED", reason, null)
            pendingResult = null
            pendingLocationRequest = null
            return true
        }

        val savedResult = pendingResult
        val savedRequest = pendingLocationRequest
        pendingResult = null
        pendingLocationRequest = null
        savedResult?.let { savedRequest?.let { req -> fetchLocation(req, savedResult) } }

        return true
    }

    // ── Stream Handler ───────────────────────────────────────────

    private val locationStreamHandler = object : EventChannel.StreamHandler {
        @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
        override fun onListen(arguments: Any?, sink: EventChannel.EventSink) {
            eventSink = sink
            if (permissionHelper?.hasPermission() != true) {
                sink.error("PERMISSION_DENIED", "Location permission not granted", null)
                return
            }
            val argumentsMap = arguments as? Map<*, *>
            val accuracy = argumentsMap?.get("accuracy") as? String ?: "best"
            val priority = when (accuracy) {
                "lowest" -> Priority.PRIORITY_PASSIVE
                "low" -> Priority.PRIORITY_LOW_POWER
                "medium" -> Priority.PRIORITY_BALANCED_POWER_ACCURACY
                "high", "best" -> Priority.PRIORITY_HIGH_ACCURACY
                else -> Priority.PRIORITY_HIGH_ACCURACY
            }
            val intervalMs = (argumentsMap?.get("intervalMs") as? Int)?.toLong() ?: 5000L


            locationHelper?.startLocationUpdates(

                onLocation = { eventSink?.success(it) },
                priority = priority,
                intervalMs = intervalMs,
                onError = { eventSink?.error("LOCATION_ERROR", it, null) }
            )
        }

        override fun onCancel(arguments: Any?) {
            locationHelper?.stopLocationUpdates()
            eventSink = null
        }
    }

    private val locationServiceStreamHandler = object : EventChannel.StreamHandler {
        override fun onListen(arguments: Any?, sink: EventChannel.EventSink) {


            locationServiceEventSink = sink
            locationHelper?.startLocationServiceMonitoring { isEnabled ->
                locationServiceEventSink?.success(isEnabled)
            }
        }

        override fun onCancel(arguments: Any?) {
            locationHelper?.stopLocationServiceMonitoring()
            locationServiceEventSink = null
        }
    }
}


