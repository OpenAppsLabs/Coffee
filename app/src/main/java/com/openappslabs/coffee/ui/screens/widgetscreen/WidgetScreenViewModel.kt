package com.openappslabs.coffee.ui.screens.widgetscreen

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.openappslabs.coffee.ui.navigation.Screen
import com.openappslabs.coffee.widgets.CoffeeWidget
import com.openappslabs.coffee.widgets.FLIPPED_KEY
import com.openappslabs.coffee.widgets.ROTATION_KEY
import com.openappslabs.coffee.widgets.SHAPE_KEY
import com.openappslabs.coffee.widgets.VARIANT_KEY
import com.openappslabs.coffee.widgets.WidgetVariant
import com.openappslabs.coffee.widgets.handleWidgetPinning
import com.openappslabs.coffee.widgets.normalizeWidgetRotation
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@Immutable
data class WidgetUiState(
    val selectedShapeName: String = "Circle",
    val selectedVariant: String = WidgetVariant.DEFAULT.key,
    val rotation: Int = 0,
    val isFlipped: Boolean = false,
    val isLoaded: Boolean = false,
    val isSaving: Boolean = false
)

@HiltViewModel
class WidgetScreenViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val appWidgetId: Int = savedStateHandle.toRoute<Screen.Widget>().appWidgetId
    val isEditing: Boolean = appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID

    private val _uiState = MutableStateFlow(WidgetUiState(isLoaded = !isEditing))
    val uiState: StateFlow<WidgetUiState> = _uiState.asStateFlow()

    init {
        if (isEditing) {
            loadWidgetConfig()
        }
    }

    private fun loadWidgetConfig() {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                try {
                    val glanceId = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
                    val prefs = getAppWidgetState<Preferences>(
                        context = context,
                        definition = PreferencesGlanceStateDefinition,
                        glanceId = glanceId
                    )
                    WidgetUiState(
                        selectedShapeName = prefs[SHAPE_KEY] ?: "Circle",
                        selectedVariant = sanitizeVariant(prefs[VARIANT_KEY]),
                        rotation = normalizeWidgetRotation(prefs[ROTATION_KEY] ?: 0),
                        isFlipped = prefs[FLIPPED_KEY] ?: false,
                        isLoaded = true
                    )
                } catch (_: Exception) {
                    WidgetUiState(
                        selectedShapeName = "Circle",
                        selectedVariant = sanitizeVariant(null),
                        rotation = 0,
                        isFlipped = false,
                        isLoaded = true
                    )
                }
            }
            _uiState.update { loaded }
        }
    }

    fun selectShape(shape: String) {
        _uiState.update { it.copy(selectedShapeName = shape) }
    }

    fun selectVariant(variant: String) {
        _uiState.update { it.copy(selectedVariant = sanitizeVariant(variant)) }
    }

    fun rotateShape() {
        _uiState.update { it.copy(rotation = (it.rotation + 90) % 360) }
    }

    fun toggleFlip() {
        _uiState.update { it.copy(isFlipped = !it.isFlipped) }
    }

    fun saveOrPinWidget(activity: Activity?, onDone: () -> Unit) {
        val current = _uiState.value
        if (current.isSaving) return
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            try {
                if (isEditing) {
                    withContext(Dispatchers.IO) {
                        try {
                            val glanceId = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
                            updateAppWidgetState<Preferences>(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                                prefs.toMutablePreferences().apply {
                                    this[SHAPE_KEY] = current.selectedShapeName
                                    this[VARIANT_KEY] = current.selectedVariant
                                    this[ROTATION_KEY] = current.rotation
                                    this[FLIPPED_KEY] = current.isFlipped
                                }
                            }
                            CoffeeWidget().update(context, glanceId)
                        } catch (_: Exception) {
                            CoffeeWidget().updateAll(context)
                        }
                    }
                } else {
                    handleWidgetPinning(
                        context = context,
                        shape = current.selectedShapeName,
                        variant = current.selectedVariant,
                        rotation = current.rotation,
                        isFlipped = current.isFlipped,
                        manager = AppWidgetManager.getInstance(context),
                        activity = activity
                    )
                }
                onDone()
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    private fun sanitizeVariant(rawVariant: String?): String {
        val value = rawVariant ?: WidgetVariant.DEFAULT.key
        return if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || value == "Normal") {
            WidgetVariant.DEFAULT.key
        } else {
            value
        }
    }
}
