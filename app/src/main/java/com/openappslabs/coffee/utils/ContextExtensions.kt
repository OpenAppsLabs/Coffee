package com.openappslabs.coffee.utils

import android.Manifest
import android.app.Activity
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import android.os.PowerManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.openappslabs.coffee.R
import com.openappslabs.coffee.services.CoffeeTileService

fun Context.findActivity(): Activity? {
    var context = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}

fun Context.hasNotificationPermission(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            this, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else true
}

fun Context.isBatteryOptimizationIgnored(): Boolean {
    val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(packageName)
}

fun Context.requestAddCoffeeTile() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val statusBarManager = getSystemService(StatusBarManager::class.java)
        statusBarManager?.requestAddTileService(
            ComponentName(this, CoffeeTileService::class.java),
            "Coffee",
            Icon.createWithResource(this, R.drawable.app_icon),
            { it.run() },
            {}
        )
    } else {
        Toast.makeText(this, "Add tile manually via status bar", Toast.LENGTH_SHORT).show()
    }
}
