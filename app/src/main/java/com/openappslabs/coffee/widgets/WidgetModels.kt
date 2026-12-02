package com.openappslabs.coffee.widgets

import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.openappslabs.coffee.utils.Constants

object WidgetPrefKeys {
    val SHAPE = stringPreferencesKey(Constants.Widget.KEY_SHAPE)
    val VARIANT = stringPreferencesKey(Constants.Widget.KEY_VARIANT)
    val ROTATION = intPreferencesKey(Constants.Widget.KEY_ROTATION)
    val FLIP = booleanPreferencesKey(Constants.Widget.KEY_FLIP)
}

@Immutable
data class WidgetConfig(
    val shape: String = "Circle",
    val variant: String = WidgetVariant.DEFAULT.key,
    val rotationDegrees: Int = 0,
    val isFlipped: Boolean = false
)

enum class WidgetVariant(val key: String) {
    DEFAULT("Default"),
    MATERIAL("Material")
}
