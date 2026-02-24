package com.example.my_plugin

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import io.flutter.plugin.common.PluginRegistry

class PermissionHelper(
    private val context: Context
)  {

    companion object {
        const val REQUEST_CODE = 109
        val PERMISSIONS = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    }



    fun checkPermission(activity: Activity): String {
        val status = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        )

        return when ( status) {
            // Case 1 — already granted
            PackageManager.PERMISSION_GRANTED -> "granted"

            // Case 2 — denied forever (never ask again was ticked)
            // shouldShowRequestPermissionRationale returns false in two cases:
            // 1. User never been asked yet
            // 2. User ticked "never ask again"
            // We can tell which one by checking if status is DENIED first
            PackageManager.PERMISSION_DENIED if !ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) -> "deniedForever"

            // Case 3 — denied but can ask again
            else -> "denied"
        }
    }

    fun hasPermission(): Boolean {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return hasFine || hasCoarse
    }

    fun requestPermission(activity: Activity) {
        ActivityCompat.requestPermissions(
            activity,
            PERMISSIONS,
            REQUEST_CODE
        )
    }


}