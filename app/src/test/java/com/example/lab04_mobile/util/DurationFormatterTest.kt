package com.example.lab04_mobile.util

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationFormatterTest {

    @Test
    fun formatMinutesSeconds_formatsMinutesAndSeconds() {
        assertEquals("00m 00s", DurationFormatter.formatMinutesSeconds(0L))
        assertEquals("00m 05s", DurationFormatter.formatMinutesSeconds(5_000L))
        assertEquals("01m 05s", DurationFormatter.formatMinutesSeconds(65_000L))
        assertEquals("10m 00s", DurationFormatter.formatMinutesSeconds(600_000L))
    }
}
