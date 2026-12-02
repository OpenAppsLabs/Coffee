package com.openappslabs.coffee.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.openappslabs.coffee.MainActivity
import com.openappslabs.coffee.R
import com.openappslabs.coffee.utils.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CoffeeNotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val notificationManager by lazy {
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    private val contentIntent by lazy {
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private val stopIntent by lazy {
        PendingIntent.getService(
            context,
            REQ_STOP,
            Intent(context, CoffeeService::class.java).apply { action = Constants.Service.ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private val extendIntent by lazy {
        PendingIntent.getService(
            context,
            REQ_EXTEND,
            Intent(context, CoffeeService::class.java).apply { action = Constants.Service.ACTION_EXTEND },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun ensureChannel() {
        val channel = NotificationChannel(
            Constants.Service.CHANNEL_ID,
            "Coffee Service",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps the screen awake"
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    fun buildCountdownNotification(remainingMillis: Long): Notification {
        val wallEndTime = System.currentTimeMillis() + remainingMillis.coerceAtLeast(0L)
        return NotificationCompat.Builder(context, Constants.Service.CHANNEL_ID)
            .setContentTitle("Coffee is Active")
            .setContentText("Keeping screen awake")
            .setSmallIcon(R.drawable.app_icon)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setShowWhen(true)
            .setWhen(wallEndTime)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(contentIntent)
            .addAction(0, "Stop", stopIntent)
            .addAction(0, "Extend Time", extendIntent)
            .build()
    }

    fun notifyCountdown(remainingMillis: Long) {
        notificationManager.notify(
            Constants.Service.NOTIFICATION_ID,
            buildCountdownNotification(remainingMillis)
        )
    }

    private companion object {
        const val REQ_STOP = 1
        const val REQ_EXTEND = 2
    }
}
