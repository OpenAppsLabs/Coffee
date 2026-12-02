package com.openappslabs.coffee.services

import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import com.openappslabs.coffee.data.CoffeeDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScreenRetentionManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dataStore: CoffeeDataStore
) {
    private val powerManager by lazy {
        context.getSystemService(Context.POWER_SERVICE) as PowerManager
    }
    private val wakeLockLock = Any()
    private var wakeLock: PowerManager.WakeLock? = null

    suspend fun enable(remainingMillis: Long) = withContext(Dispatchers.IO) {
        val isAlternateMode = dataStore.alternateMode.first()
        if (isAlternateMode && Settings.System.canWrite(context)) {
            var timeout = dataStore.getSavedOriginalTimeout()
            if (timeout == null) {
                timeout = try {
                    Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT).also {
                        dataStore.setSavedOriginalTimeout(it)
                    }
                } catch (_: Exception) {
                    null
                }
            }
            if (timeout != null) {
                try {
                    Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, Int.MAX_VALUE)
                    releaseWakeLock(clearRef = false)
                    return@withContext
                } catch (_: Exception) {
                    dataStore.setSavedOriginalTimeout(null)
                }
            }
        } else {
            restoreSystemTimeout()
        }
        acquireWakeLock(remainingMillis)
    }

    suspend fun restore() = withContext(Dispatchers.IO) {
        releaseWakeLock(clearRef = true)
        restoreSystemTimeout()
    }

    fun releaseWakeLockImmediate() {
        releaseWakeLock(clearRef = true)
    }

    private suspend fun restoreSystemTimeout() {
        val timeout = dataStore.getSavedOriginalTimeout() ?: return
        if (Settings.System.canWrite(context)) {
            try {
                Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT, timeout)
            } catch (_: Exception) {
            }
        }
        dataStore.setSavedOriginalTimeout(null)
    }

    private fun acquireWakeLock(remainingMillis: Long) {
        val timeout = remainingMillis.coerceAtLeast(0L) + 2000L
        synchronized(wakeLockLock) {
            val lock = wakeLock ?: powerManager.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "Coffee::ScreenAwakeLock"
            ).apply {
                setReferenceCounted(false)
                wakeLock = this
            }
            if (lock.isHeld) {
                try {
                    lock.release()
                } catch (_: Exception) {
                }
            }
            lock.acquire(timeout)
        }
    }

    private fun releaseWakeLock(clearRef: Boolean) {
        synchronized(wakeLockLock) {
            wakeLock?.let { lock ->
                try {
                    if (lock.isHeld) lock.release()
                } catch (_: Exception) {
                }
            }
            if (clearRef) {
                wakeLock = null
            }
        }
    }
}
