package com.lumenote.app.data.preferences

import org.junit.Assert.assertEquals
import org.junit.Test

class AppSettingsTest {
    @Test
    fun normalizesAllMinuteLimitsToSixty() {
        val settings = AppSettings(
            snoozeMinutes = 120,
            normalNagIntervalMinutes = 120,
            importantNagIntervalMinutes = 120,
        ).normalized()

        assertEquals(60, settings.snoozeMinutes)
        assertEquals(60, settings.normalNagIntervalMinutes)
        assertEquals(60, settings.importantNagIntervalMinutes)
    }
}
