package com.openappslabs.coffee.ui.screens.homescreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.openappslabs.coffee.data.CoffeeDataStore
import com.openappslabs.coffee.data.CoffeeState
import com.openappslabs.coffee.repository.CoffeeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeScreenViewModel @Inject constructor(
    private val dataStore: CoffeeDataStore,
    private val coffeeRepository: CoffeeRepository
) : ViewModel() {

    val coffeeState: StateFlow<CoffeeState> = dataStore.sharedCoffeeState

    fun toggleCoffee(isActive: Boolean, duration: Int) {
        viewModelScope.launch {
            coffeeRepository.toggleCoffee(isActive, duration)
        }
    }

    fun setSelectedDuration(duration: Int) {
        viewModelScope.launch {
            dataStore.setSelectedDuration(duration)
        }
    }
}
