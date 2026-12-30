package com.openappslabs.coffee.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "coffee_settings",
    produceMigrations = { context ->
        listOf(SharedPreferencesMigration(context, "coffee_prefs"))
    }
)

@Immutable
data class CoffeeState(
    val isActive: Boolean = false,
    val duration: Int = 5,
    val endTime: Long = 0L,
    val isAlternateMode: Boolean = false,
    val allowDimming: Boolean = false,
    val hideWidgetText: Boolean = false,
    val unlimitedOption: Boolean = false
)

class CoffeeDataStore(context: Context) {

    private val appContext = context.applicationContext

    companion object {
        private val IS_ACTIVE = booleanPreferencesKey("is_active")
        private val SELECTED_DURATION = intPreferencesKey("selected_duration")
        private val END_TIME = longPreferencesKey("end_time")
        private val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        private val ALTERNATE_MODE = booleanPreferencesKey("alternate_mode")
        private val ALLOW_DIMMING = booleanPreferencesKey("allow_dimming")
        private val HIDE_WIDGET_TEXT = booleanPreferencesKey("hide_widget_text")
        private val UNLIMITED_OPTION = booleanPreferencesKey("unlimited_option")
        private val SAVED_ORIGINAL_TIMEOUT = intPreferencesKey("saved_original_timeout")
        private const val DEFAULT_DURATION = 5
    }

    private val preferencesFlow: Flow<Preferences> = appContext.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }

    val coffeeState: Flow<CoffeeState> = preferencesFlow
        .map { prefs ->
            CoffeeState(
                isActive = prefs[IS_ACTIVE] ?: false,
                duration = prefs[SELECTED_DURATION] ?: DEFAULT_DURATION,
                endTime = prefs[END_TIME] ?: 0L,
                isAlternateMode = prefs[ALTERNATE_MODE] ?: false,
                allowDimming = prefs[ALLOW_DIMMING] ?: false,
                hideWidgetText = prefs[HIDE_WIDGET_TEXT] ?: false,
                unlimitedOption = prefs[UNLIMITED_OPTION] ?: false
            )
        }
        .distinctUntilChanged()

    private val sharedScope by lazy { CoroutineScope(SupervisorJob() + Dispatchers.IO) }

    val sharedCoffeeState: StateFlow<CoffeeState> by lazy {
        coffeeState.stateIn(
            scope = sharedScope,
            started = SharingStarted.Eagerly,
            initialValue = CoffeeState()
        )
    }

    fun observeIsActive(): Flow<Boolean> = coffeeState.map { it.isActive }.distinctUntilChanged()
    fun observeDuration(): Flow<Int> = coffeeState.map { it.duration }.distinctUntilChanged()

    val alternateMode: Flow<Boolean> = preferencesFlow
        .map { it[ALTERNATE_MODE] ?: false }
        .distinctUntilChanged()

    val allowDimming: Flow<Boolean> = preferencesFlow
        .map { it[ALLOW_DIMMING] ?: false }
        .distinctUntilChanged()

    suspend fun setCoffeeStatus(active: Boolean, endTime: Long = 0L) {
        appContext.dataStore.edit { preferences ->
            preferences[IS_ACTIVE] = active
            preferences[END_TIME] = if (active) endTime else 0L
        }
    }

    suspend fun setSelectedDuration(duration: Int) {
        appContext.dataStore.edit { preferences ->
            preferences[SELECTED_DURATION] = duration
        }
    }

    suspend fun getOnboardingComplete(): Boolean = appContext.dataStore.data
        .map { it[ONBOARDING_COMPLETE] ?: false }
        .first()

    suspend fun setOnboardingComplete(complete: Boolean) {
        appContext.dataStore.edit { prefs ->
            prefs[ONBOARDING_COMPLETE] = complete
        }
    }
    suspend fun setAlternateMode(enabled: Boolean) {
        appContext.dataStore.edit { preferences ->
            preferences[ALTERNATE_MODE] = enabled
        }
    }

    suspend fun setAllowDimming(enabled: Boolean) {
        appContext.dataStore.edit { preferences ->
            preferences[ALLOW_DIMMING] = enabled
        }
    }

    suspend fun setHideWidgetText(hide: Boolean) {
        appContext.dataStore.edit { preferences ->
            preferences[HIDE_WIDGET_TEXT] = hide
        }
    }

    suspend fun setUnlimitedOption(enabled: Boolean) {
        appContext.dataStore.edit { preferences ->
            preferences[UNLIMITED_OPTION] = enabled
        }
    }

    suspend fun getSavedOriginalTimeout(): Int? = appContext.dataStore.data
        .map { it[SAVED_ORIGINAL_TIMEOUT] }
        .first()

    suspend fun setSavedOriginalTimeout(timeout: Int?) {
        appContext.dataStore.edit { preferences ->
            if (timeout != null) {
                preferences[SAVED_ORIGINAL_TIMEOUT] = timeout
            } else {
                preferences.remove(SAVED_ORIGINAL_TIMEOUT)
            }
        }
    }
}