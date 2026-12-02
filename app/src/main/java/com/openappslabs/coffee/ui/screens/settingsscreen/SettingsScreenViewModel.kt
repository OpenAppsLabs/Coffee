package com.openappslabs.coffee.ui.screens.settingsscreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.openappslabs.coffee.data.CoffeeDataStore
import com.openappslabs.coffee.data.CoffeeState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsScreenViewModel @Inject constructor(
    private val dataStore: CoffeeDataStore
) : ViewModel() {

    val coffeeState: StateFlow<CoffeeState> = dataStore.sharedCoffeeState

    fun setAlternateMode(enabled: Boolean) {
        viewModelScope.launch {
            dataStore.setAlternateMode(enabled)
        }
    }
}
