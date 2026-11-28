package com.stopscroll.app

import com.stopscroll.app.utils.AppUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class StopScrollUnitTest {

    @Test
    fun testFormatDurationSeconds() {
        val formatted = AppUtils.formatDuration(45)
        assertEquals("45s", formatted)
    }

    @Test
    fun testFormatDurationMinutesAndSeconds() {
        val formatted = AppUtils.formatDuration(125)
        assertEquals("2m 5s", formatted)
    }

    @Test
    fun testFormatDurationHoursAndMinutes() {
        val formatted = AppUtils.formatDuration(3665)
        assertEquals("1h 1m", formatted)
    }

    @Test
    fun testFormatDurationCompact() {
        val formattedMinutes = AppUtils.formatDurationCompact(1800)
        assertEquals("30m", formattedMinutes)

        val formattedHours = AppUtils.formatDurationCompact(7500)
        assertEquals("2h 5m", formattedHours)
    }

    @Test
    fun testFormatMinutesToHours() {
        val formatted = AppUtils.formatMinutesToHours(90)
        assertEquals("1h 30m", formatted)
    }
}
