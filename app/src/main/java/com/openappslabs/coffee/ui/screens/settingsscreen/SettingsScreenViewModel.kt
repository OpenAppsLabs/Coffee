package com.openappslabs.coffee.ui.screens.settingsscreen

import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.openappslabs.coffee.data.CoffeeDataStore
import com.openappslabs.coffee.services.CoffeeService
import com.openappslabs.coffee.utils.Constants
import com.openappslabs.coffee.widgets.CoffeeWidget
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsScreenViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dataStore: CoffeeDataStore
) : ViewModel() {

    val coffeeState = dataStore.sharedCoffeeState

    fun setAlternateMode(enabled: Boolean) {
        viewModelScope.launch {
            dataStore.setAlternateMode(enabled)
        }
    }

    fun setAllowDimming(enabled: Boolean) {
        viewModelScope.launch {
            dataStore.setAllowDimming(enabled)
            if (CoffeeService.isRunning) {
                context.startService(
                    Intent(context, CoffeeService::class.java).apply {
                        action = Constants.Service.ACTION_REFRESH_WAKELOCK
                    }
                )
            }
        }
    }

    fun setUnlimitedOption(enabled: Boolean) {
        viewModelScope.launch {
            if (!enabled && dataStore.sharedCoffeeState.value.duration == Constants.Timer.UNLIMITED) {
                dataStore.setSelectedDuration(Constants.Timer.LONGEST_FINITE)
            }
            dataStore.setUnlimitedOption(enabled)
        }
    }

    fun setHideWidgetText(hide: Boolean) {
        viewModelScope.launch {
            dataStore.setHideWidgetText(hide)
            CoffeeWidget().updateAll(context)
        }
    }
}
