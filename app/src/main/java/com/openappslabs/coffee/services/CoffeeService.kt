package com.openappslabs.coffee.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.glance.appwidget.updateAll
import com.openappslabs.coffee.MainActivity
import com.openappslabs.coffee.R
import com.openappslabs.coffee.data.CoffeeDataStore
import com.openappslabs.coffee.repository.CoffeeRepository
import com.openappslabs.coffee.utils.Constants
import com.openappslabs.coffee.widgets.CoffeeWidget
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class CoffeeService : Service() {

    @Inject lateinit var coffeeRepository: CoffeeRepository
    @Inject lateinit var dataStore: CoffeeDataStore
    
    private var wakeLock: PowerManager.WakeLock? = null
    private val handler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private val notificationManager by lazy {
        getSystemService(NOTIFICATION_SERVICE) as NotificationManager
    }
    private lateinit var notificationBuilder: NotificationCompat.Builder
    private var endTimeMillis: Long = 0
    private val timerRunnable = object : Runnable {
        override fun run() {
            if (endTimeMillis == UNLIMITED_END_TIME) {
                val notification = buildNotification("Staying on indefinitely")
                notificationManager.notify(Constants.Service.NOTIFICATION_ID, notification)
                return
            }

            val remainingMillis = endTimeMillis - SystemClock.elapsedRealtime()

            if (remainingMillis <= 0) {
                stopCoffee()
                return
            }

            val totalSeconds = remainingMillis / 1000
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            val timeString = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)

            val notification = buildNotification("Time remaining $timeString")
            notificationManager.notify(Constants.Service.NOTIFICATION_ID, notification)

            handler.postDelayed(this, 1000)
        }
    }

    companion object {
        private const val REQ_OPEN = 0
        private const val REQ_STOP = 1
        private const val REQ_EXTEND = 2
        private const val UNLIMITED_END_TIME = Long.MAX_VALUE

        @Volatile
        var isRunning = false
            private set
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        createNotificationChannel()
        initNotificationBuilder()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(screenStateReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(screenStateReceiver, filter)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            Constants.Service.ACTION_STOP -> stopCoffee()
            Constants.Service.ACTION_EXTEND -> handleExtend()
            Constants.Service.ACTION_REFRESH_WAKELOCK -> refreshWakeLock()
            else -> {
                val durationMinutes = intent?.getIntExtra(Constants.Service.EXTRA_DURATION_MINUTES, -1)
                    ?.takeIf { it != -1 }

                if (durationMinutes != null) {
                    startCoffee(durationMinutes)
                } else {
                    serviceScope.launch {
                        val savedDuration = dataStore.observeDuration().first()
                        startCoffee(savedDuration)
                    }
                }
            }
        }
        return START_STICKY
    }

    private fun handleExtend() {
        serviceScope.launch {
            if (endTimeMillis == 0L || endTimeMillis == UNLIMITED_END_TIME) return@launch

            val selectedDuration = dataStore.observeDuration().first()
            if (selectedDuration == Constants.Timer.UNLIMITED) return@launch

            val extendMillis = selectedDuration * 60_000L
            endTimeMillis = endTimeMillis.coerceAtLeast(SystemClock.elapsedRealtime()) + extendMillis

            dataStore.setCoffeeStatus(active = true, endTime = endTimeMillis)
            updateScreenRetention()

            handler.removeCallbacks(timerRunnable)
            handler.post(timerRunnable)

            updateTileAndWidgets()
        }
    }

    private fun refreshWakeLock() {
        serviceScope.launch {
            if (endTimeMillis == 0L) {
                stopSelf()
                return@launch
            }
            updateScreenRetention()
        }
    }

    private fun startCoffee(durationMinutes: Int) {
        val startTime = SystemClock.elapsedRealtime()
        val isUnlimited = durationMinutes == Constants.Timer.UNLIMITED
        val endTime = if (isUnlimited) UNLIMITED_END_TIME else startTime + (durationMinutes * 60 * 1000L)

        endTimeMillis = endTime

        serviceScope.launch {
            dataStore.setCoffeeStatus(active = true, endTime = endTime)
            updateTileAndWidgets()
            updateScreenRetention()
        }

        val initialText = if (isUnlimited) {
            "Staying on indefinitely"
        } else {
            String.format(Locale.getDefault(), "Time remaining %02d:00", durationMinutes)
        }

        val notification = buildNotification(initialText)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(Constants.Service.NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(Constants.Service.NOTIFICATION_ID, notification)
        }

        handler.removeCallbacks(timerRunnable)
        handler.post(timerRunnable)
    }

    private suspend fun updateScreenRetention() {
        val isAlternateMode = dataStore.alternateMode.first()
        if (isAlternateMode && Settings.System.canWrite(applicationContext)) {
            var timeout = dataStore.getSavedOriginalTimeout()
            if (timeout == null) {
                try {
                    timeout = Settings.System.getInt(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT)
                    dataStore.setSavedOriginalTimeout(timeout)
                } catch (ignored: Exception) {
                    timeout = null
                }
            }
            if (timeout != null) {
                try {
                    Settings.System.putInt(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, Int.MAX_VALUE)
                } catch (ignored: Exception) {
                    dataStore.setSavedOriginalTimeout(null)
                    manageWakeLock()
                }
            } else {
                manageWakeLock()
            }
            try { if (wakeLock?.isHeld == true) wakeLock?.release() } catch (ignored: Exception) {}
        } else {
            restoreTimeout()
            manageWakeLock()
        }
    }

    private fun stopCoffee() {
        serviceScope.launch {
            restoreTimeoutSuspend()
            dataStore.setCoffeeStatus(false)
            updateTileAndWidgets()
            stopSelf()
        }
    }

    private fun restoreTimeout() {
        serviceScope.launch(Dispatchers.IO) {
            restoreTimeoutSuspend()
        }
    }

    private suspend fun restoreTimeoutSuspend() {
        val timeout = dataStore.getSavedOriginalTimeout()
        if (timeout != null) {
            if (Settings.System.canWrite(applicationContext)) {
                try {
                    Settings.System.putInt(contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, timeout)
                } catch (ignored: Exception) {}
            }
            dataStore.setSavedOriginalTimeout(null)
        }
    }

    private suspend fun manageWakeLock() {
        wakeLock?.let { lock ->
            try {
                if (lock.isHeld) lock.release()
            } catch (ignored: Exception) {}
        }

        val allowDimming = dataStore.allowDimming.first()
        @Suppress("DEPRECATION")
        val wakeLockLevel = if (allowDimming) {
            PowerManager.SCREEN_DIM_WAKE_LOCK
        } else {
            PowerManager.SCREEN_BRIGHT_WAKE_LOCK
        }

        val powerManager = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            wakeLockLevel or PowerManager.ON_AFTER_RELEASE,
            "Coffee::ScreenAwakeLock"
        ).apply { setReferenceCounted(false) }

        if (endTimeMillis == UNLIMITED_END_TIME) {
            wakeLock?.acquire()
        } else {
            val remainingMillis = endTimeMillis - SystemClock.elapsedRealtime()
            val timeout = remainingMillis.coerceAtLeast(0L) + 2000L
            wakeLock?.acquire(timeout)
        }
    }

    private fun initNotificationBuilder() {
        val pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        val openAppIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            pendingIntentFlags
        )

        val stopIntent = PendingIntent.getService(this, REQ_STOP,
            Intent(this, CoffeeService::class.java).apply { action = Constants.Service.ACTION_STOP }, pendingIntentFlags)

        notificationBuilder = NotificationCompat.Builder(this, Constants.Service.CHANNEL_ID)
            .setContentTitle("Coffee is Active")
            .setSmallIcon(R.drawable.app_icon)
            .setContentIntent(openAppIntent)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .addAction(0, "Stop", stopIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
    }

    private fun buildNotification(contentText: String): Notification {
        notificationBuilder.clearActions()

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val stopIntent = PendingIntent.getService(this, REQ_STOP,
            Intent(this, CoffeeService::class.java).apply { action = Constants.Service.ACTION_STOP }, flags)
        notificationBuilder.addAction(0, "Stop", stopIntent)
        if (endTimeMillis > 0 && endTimeMillis != UNLIMITED_END_TIME) {
            val extendIntent = PendingIntent.getService(this, REQ_EXTEND,
                Intent(this, CoffeeService::class.java).apply { action = Constants.Service.ACTION_EXTEND }, flags)
            notificationBuilder.addAction(0, "Extend Time", extendIntent)
        }

        return notificationBuilder
            .setContentText(contentText)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        isRunning = false
        handler.removeCallbacksAndMessages(null)

        wakeLock?.let {
            if (it.isHeld) {
                try { it.release() } catch (ignored: Exception) {}
            }
        }

        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            restoreTimeoutSuspend()
            dataStore.setCoffeeStatus(false)
            updateAllWidgets()
        }

        serviceScope.cancel()

        try { unregisterReceiver(screenStateReceiver) } catch (ignored: Exception) {}

        super.onDestroy()
    }

    private suspend fun updateAllWidgets() {
        withContext(Dispatchers.IO) {
            CoffeeWidget().updateAll(applicationContext)
        }
    }

    private fun updateTileAndWidgets() {
        coffeeRepository.requestTileUpdate()
        serviceScope.launch { updateAllWidgets() }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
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

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> stopCoffee()
            }
        }
    }
}