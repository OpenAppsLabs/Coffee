package com.openappslabs.coffee.ui.navigation

import kotlinx.serialization.Serializable

sealed interface Screen {

    @Serializable
    data object Home : Screen

    @Serializable
    data object Settings : Screen

    @Serializable
    data object About : Screen
    @Serializable
    data object Onboarding : Screen

    @Serializable
    data class Widget(val appWidgetId: Int) : Screen
}