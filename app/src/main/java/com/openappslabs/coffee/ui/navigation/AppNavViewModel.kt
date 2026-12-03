package com.openappslabs.coffee.ui.navigation

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.openappslabs.coffee.data.CoffeeDataStore
import com.openappslabs.coffee.utils.hasNotificationPermission
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppNavViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dataStore: CoffeeDataStore
) : ViewModel() {

    private val _startDestination = MutableStateFlow<Screen?>(null)
    val startDestination = _startDestination.asStateFlow()

    init {
        dataStore.sharedCoffeeState
        viewModelScope.launch {
            val isComplete = dataStore.getOnboardingComplete()
            _startDestination.value = if (isComplete && context.hasNotificationPermission()) {
                Screen.Home
            } else {
                Screen.Onboarding
            }
        }
    }
}