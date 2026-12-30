package com.openappslabs.coffee.utils

object Constants {
    object Links {
        const val GITHUB_ORG = "https://github.com/OpenAppsLabs"
        const val GITHUB_REPO = "https://github.com/OpenAppsLabs/Coffee"
        const val LICENSE = "https://www.gnu.org/licenses/gpl-3.0.en.html"
        const val SUPPORT_EMAIL = "mailto:openappslabs@gmail.com"
    }

    object Timer {
        const val UNLIMITED = 0
        const val LONGEST_FINITE = 120
        val TIME_OPTIONS = listOf(5, 15, 30, 45, 60, LONGEST_FINITE)

        /** Timeout options for the picker; Unlimited takes the place of the longest preset. */
        fun timeOptions(includeUnlimited: Boolean): List<Int> =
            if (includeUnlimited) {
                TIME_OPTIONS.map { if (it == LONGEST_FINITE) UNLIMITED else it }
            } else {
                TIME_OPTIONS
            }

        fun optionLabel(minutes: Int): String =
            if (minutes == UNLIMITED) "Unlimited" else minutes.toString()

        fun durationLabel(minutes: Int): String =
            if (minutes == UNLIMITED) "∞" else "${minutes}m"
    }

    object Service {
        const val CHANNEL_ID = "coffee_service_channel"
        const val NOTIFICATION_ID = 1
        
        const val ACTION_STOP = "com.openappslabs.coffee.ACTION_STOP"
        const val ACTION_EXTEND = "com.openappslabs.coffee.ACTION_EXTEND"
        const val ACTION_REFRESH_WAKELOCK = "com.openappslabs.coffee.ACTION_REFRESH_WAKELOCK"
        const val EXTRA_DURATION_MINUTES = "DURATION_MINUTES"
    }

    object Widget {
        const val KEY_SHAPE = "widget_shape"
        const val KEY_VARIANT = "widget_variant"
        const val KEY_ROTATION = "widget_rotation"
        const val KEY_FLIPPED = "widget_flipped"
    }

    object IntentExtras {
        const val EXTRA_OPEN_WIDGET_SHEET = "open_widget_sheet"
    }
}