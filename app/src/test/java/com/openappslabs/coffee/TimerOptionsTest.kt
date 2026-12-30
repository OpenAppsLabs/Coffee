package com.openappslabs.coffee

import com.openappslabs.coffee.utils.Constants
import org.junit.Assert.assertEquals
import org.junit.Test

class TimerOptionsTest {

    @Test
    fun timeoutOptionsAreUnchangedByDefault() {
        assertEquals(listOf(5, 15, 30, 45, 60, 120), Constants.Timer.timeOptions(includeUnlimited = false))
    }

    @Test
    fun unlimitedReplacesTheLongestPreset() {
        assertEquals(listOf(5, 15, 30, 45, 60, 0), Constants.Timer.timeOptions(includeUnlimited = true))
    }

    @Test
    fun unlimitedLabelsDescribeUnlimited() {
        assertEquals("Unlimited", Constants.Timer.optionLabel(Constants.Timer.UNLIMITED))
        assertEquals("∞", Constants.Timer.durationLabel(Constants.Timer.UNLIMITED))
    }

    @Test
    fun finiteDurationsKeepMinuteLabels() {
        assertEquals("30", Constants.Timer.optionLabel(30))
        assertEquals("30m", Constants.Timer.durationLabel(30))
    }
}
