package com.openappslabs.coffee.services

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
import android.os.SystemClock
import com.openappslabs.coffee.data.CoffeeDataStore
import com.openappslabs.coffee.di.ApplicationScope
import com.openappslabs.coffee.repository.CoffeeRepository
import com.openappslabs.coffee.utils.Constants
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class CoffeeService : Service() {

    @Inject lateinit var coffeeRepository: CoffeeRepository
    @Inject lateinit var dataStore: CoffeeDataStore
    @Inject lateinit var screenRetentionManager: ScreenRetentionManager
    @Inject lateinit var notificationHelper: CoffeeNotificationHelper
    @Inject @ApplicationScope lateinit var appScope: CoroutineScope

    private val handler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())
    private var stateJob: Job? = null
    private var startLookupJob: Job? = null
    private var hasCleanedUp = false
    private var endTimeMillis: Long = 0

    private val stopRunnable = object : Runnable {
        override fun run() {
            val remainingMillis = endTimeMillis - SystemClock.elapsedRealtime()
            if (remainingMillis <= 50L) {
                stopCoffee()
            } else {
                handler.postDelayed(this, remainingMillis)
            }
        }
    }

    companion object {
        @Volatile
        var isRunning = false
            private set
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        notificationHelper.ensureChannel()

        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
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
            else -> {
                val durationMinutes = intent?.getIntExtra(Constants.Service.EXTRA_DURATION_MINUTES, -1)
                    ?.takeIf { it != -1 }

                startLookupJob?.cancel()
                if (durationMinutes != null) {
                    startCoffee(durationMinutes)
                } else {
                    startLookupJob = serviceScope.launch {
                        val savedDuration = dataStore.observeDuration().first()
                        startCoffee(savedDuration)
                    }
                }
            }
        }
        return START_STICKY
    }

    private fun startCoffee(durationMinutes: Int) {
        hasCleanedUp = false
        val durationMillis = durationMinutes * 60_000L
        endTimeMillis = SystemClock.elapsedRealtime() + durationMillis

        val notification = notificationHelper.buildCountdownNotification(durationMillis)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                Constants.Service.NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(Constants.Service.NOTIFICATION_ID, notification)
        }

        scheduleTimeout(durationMillis)

        stateJob?.cancel()
        stateJob = serviceScope.launch {
            dataStore.setCoffeeStatus(active = true, endTime = endTimeMillis)
            screenRetentionManager.enable(durationMillis)
            coffeeRepository.syncExternalSurfaces()
        }
    }

    private fun handleExtend() {
        stateJob?.cancel()
        stateJob = serviceScope.launch {
            if (endTimeMillis == 0L) return@launch
            hasCleanedUp = false

            val extendMillis = dataStore.observeDuration().first() * 60_000L
            endTimeMillis = endTimeMillis.coerceAtLeast(SystemClock.elapsedRealtime()) + extendMillis
            val remainingMillis = (endTimeMillis - SystemClock.elapsedRealtime()).coerceAtLeast(0L)

            scheduleTimeout(remainingMillis)
            notificationHelper.notifyCountdown(remainingMillis)

            dataStore.setCoffeeStatus(active = true, endTime = endTimeMillis)
            screenRetentionManager.enable(remainingMillis)
            coffeeRepository.syncExternalSurfaces()
        }
    }

    private fun stopCoffee() {
        if (hasCleanedUp) return
        hasCleanedUp = true
        startLookupJob?.cancel()
        handler.removeCallbacksAndMessages(null)
        screenRetentionManager.releaseWakeLockImmediate()

        stateJob?.cancel()
        stateJob = serviceScope.launch {
            screenRetentionManager.restore()
            dataStore.setCoffeeStatus(false)
            coffeeRepository.syncExternalSurfaces()
            stopSelf()
        }
    }

    private fun scheduleTimeout(delayMillis: Long) {
        handler.removeCallbacks(stopRunnable)
        handler.postDelayed(stopRunnable, delayMillis.coerceAtLeast(0L))
    }

    override fun onDestroy() {
        isRunning = false
        handler.removeCallbacksAndMessages(null)

        if (!hasCleanedUp) {
            hasCleanedUp = true
            screenRetentionManager.releaseWakeLockImmediate()
            val retention = screenRetentionManager
            val store = dataStore
            val repo = coffeeRepository
            appScope.launch {
                retention.restore()
                store.setCoffeeStatus(false)
                repo.syncExternalSurfaces()
            }
        }

        serviceScope.cancel()
        try {
            unregisterReceiver(screenStateReceiver)
        } catch (_: Exception) {
        }

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_SCREEN_OFF) {
                stopCoffee()
            }
        }
    }
}
