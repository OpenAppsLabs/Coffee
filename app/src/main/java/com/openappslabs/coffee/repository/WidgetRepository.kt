package com.openappslabs.coffee.repository

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.openappslabs.coffee.di.ApplicationScope
import com.openappslabs.coffee.utils.Constants
import com.openappslabs.coffee.widgets.CoffeeWidget
import com.openappslabs.coffee.widgets.CoffeeWidgetReceiver
import com.openappslabs.coffee.widgets.WidgetConfig
import com.openappslabs.coffee.widgets.WidgetPrefKeys
import com.openappslabs.coffee.widgets.WidgetVariant
import com.openappslabs.coffee.widgets.createApiPreview
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WidgetRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    @ApplicationScope private val appScope: CoroutineScope
) {
    suspend fun loadConfig(appWidgetId: Int): WidgetConfig = withContext(Dispatchers.IO) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return@withContext WidgetConfig()
        try {
            val glanceId = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
            val prefs = getAppWidgetState<Preferences>(
                context = context,
                definition = PreferencesGlanceStateDefinition,
                glanceId = glanceId
            )
            WidgetConfig(
                shape = prefs[WidgetPrefKeys.SHAPE] ?: "Circle",
                variant = sanitizeVariant(prefs[WidgetPrefKeys.VARIANT]),
                rotationDegrees = normalizeRotation(prefs[WidgetPrefKeys.ROTATION] ?: 0),
                isFlipped = prefs[WidgetPrefKeys.FLIP] ?: false
            )
        } catch (_: Exception) {
            WidgetConfig()
        }
    }

    suspend fun saveConfig(appWidgetId: Int, config: WidgetConfig) = withContext(Dispatchers.IO) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return@withContext
        val safeConfig = config.copy(
            variant = sanitizeVariant(config.variant),
            rotationDegrees = normalizeRotation(config.rotationDegrees)
        )
        try {
            val glanceId = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
            updateAppWidgetState(context, glanceId) { prefs ->
                applyConfig(prefs, safeConfig)
            }
            CoffeeWidget().update(context, glanceId)
        } catch (_: Exception) {
            CoffeeWidget().updateAll(context)
        }
    }

    fun pinWidget(config: WidgetConfig) {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return

        val safeConfig = config.copy(
            variant = sanitizeVariant(config.variant),
            rotationDegrees = normalizeRotation(config.rotationDegrees)
        )
        val receiverClass = CoffeeWidgetReceiver::class.java
        val callbackIntent = Intent(context, receiverClass).apply {
            putExtra(Constants.Widget.KEY_SHAPE, safeConfig.shape)
            putExtra(Constants.Widget.KEY_VARIANT, safeConfig.variant)
            putExtra(Constants.Widget.KEY_ROTATION, safeConfig.rotationDegrees)
            putExtra(Constants.Widget.KEY_FLIP, safeConfig.isFlipped)
        }

        val successCallback = PendingIntent.getBroadcast(
            context,
            System.currentTimeMillis().toInt(),
            callbackIntent,
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val bundle = Bundle().apply {
            putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, createApiPreview(context, safeConfig))
        }

        manager.requestPinAppWidget(
            ComponentName(context, receiverClass),
            bundle,
            successCallback
        )
    }

    fun applyBroadcastConfig(intent: Intent) {
        val shape = intent.getStringExtra(Constants.Widget.KEY_SHAPE) ?: return
        val variant = intent.getStringExtra(Constants.Widget.KEY_VARIANT) ?: return
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return

        val config = WidgetConfig(
            shape = shape,
            variant = variant,
            rotationDegrees = intent.getIntExtra(Constants.Widget.KEY_ROTATION, 0),
            isFlipped = intent.getBooleanExtra(Constants.Widget.KEY_FLIP, false)
        )
        appScope.launch {
            saveConfig(appWidgetId, config)
        }
    }

    suspend fun updateAllWidgets() = withContext(Dispatchers.IO) {
        CoffeeWidget().updateAll(context)
    }

    private fun applyConfig(prefs: MutablePreferences, config: WidgetConfig) {
        prefs[WidgetPrefKeys.SHAPE] = config.shape
        prefs[WidgetPrefKeys.VARIANT] = config.variant
        prefs[WidgetPrefKeys.ROTATION] = config.rotationDegrees
        prefs[WidgetPrefKeys.FLIP] = config.isFlipped
    }

    private fun sanitizeVariant(rawVariant: String?): String {
        val value = rawVariant ?: WidgetVariant.DEFAULT.key
        return if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || value == "Normal") {
            WidgetVariant.DEFAULT.key
        } else {
            value
        }
    }

    private fun normalizeRotation(degrees: Int): Int = ((degrees % 360) + 360) % 360
}
