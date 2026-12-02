package com.openappslabs.coffee.ui.screens.widgetscreen

import android.appwidget.AppWidgetManager
import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.openappslabs.coffee.repository.WidgetRepository
import com.openappslabs.coffee.ui.navigation.Screen
import com.openappslabs.coffee.widgets.WidgetConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class WidgetUiState(
    val config: WidgetConfig = WidgetConfig(),
    val isLoaded: Boolean = false,
    val isSaving: Boolean = false
)

@HiltViewModel
class WidgetScreenViewModel @Inject constructor(
    private val widgetRepository: WidgetRepository,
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
            val loaded = widgetRepository.loadConfig(appWidgetId)
            _uiState.update { it.copy(config = loaded, isLoaded = true) }
        }
    }

    fun selectShape(shape: String) {
        _uiState.update { it.copy(config = it.config.copy(shape = shape)) }
    }

    fun selectVariant(variant: String) {
        _uiState.update { it.copy(config = it.config.copy(variant = variant)) }
    }

    fun rotateShape() {
        _uiState.update {
            it.copy(config = it.config.copy(rotationDegrees = (it.config.rotationDegrees + 90) % 360))
        }
    }

    fun toggleFlip() {
        _uiState.update {
            it.copy(config = it.config.copy(isFlipped = !it.config.isFlipped))
        }
    }

    fun saveWidget(onSaved: () -> Unit) {
        val current = _uiState.value
        if (current.isSaving) return
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            try {
                if (isEditing) {
                    widgetRepository.saveConfig(appWidgetId, current.config)
                } else {
                    widgetRepository.pinWidget(current.config)
                }
                onSaved()
            } finally {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }
}
