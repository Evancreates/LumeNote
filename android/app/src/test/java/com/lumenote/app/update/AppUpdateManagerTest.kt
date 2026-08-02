package com.lumenote.app.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUpdateManagerTest {
    @Test
    fun acceptsHttpsUpdateUrl() {
        assertTrue(isHttpsUrl("https://updates.example.com/lumenote.apk"))
    }

    @Test
    fun rejectsInsecureOrMalformedUpdateUrl() {
        assertFalse(isHttpsUrl("http://example.com/app.apk"))
        assertFalse(isHttpsUrl("not a url"))
    }

    @Test
    fun dismissedUpdatePromptReturnsAfterOneDay() {
        val dismissal = DismissedUpdatePrompt(
            versionCode = 29,
            dismissedAtEpochMillis = 1_000L,
        )

        assertFalse(
            shouldShowUpdatePrompt(
                updateVersionCode = 29,
                dismissal = dismissal,
                nowEpochMillis = 1_000L + UPDATE_PROMPT_REPEAT_INTERVAL_MILLIS - 1L,
            ),
        )
        assertTrue(
            shouldShowUpdatePrompt(
                updateVersionCode = 29,
                dismissal = dismissal,
                nowEpochMillis = 1_000L + UPDATE_PROMPT_REPEAT_INTERVAL_MILLIS,
            ),
        )
        assertTrue(
            shouldShowUpdatePrompt(
                updateVersionCode = 30,
                dismissal = dismissal,
                nowEpochMillis = 2_000L,
            ),
        )
    }

    @Test
    fun legacyDismissalWithoutTimestampDoesNotSuppressPromptForever() {
        assertTrue(
            shouldShowUpdatePrompt(
                updateVersionCode = 29,
                dismissal = DismissedUpdatePrompt(29, 0L),
                nowEpochMillis = 10_000L,
            ),
        )
    }

    @Test
    fun automaticChecksAreThrottledButResumeAfterInterval() {
        assertTrue(isAutomaticUpdateCheckDue(null, nowElapsedRealtime = 1_000L))
        assertFalse(
            isAutomaticUpdateCheckDue(
                lastCheckElapsedRealtime = 1_000L,
                nowElapsedRealtime = 1_000L + AUTOMATIC_UPDATE_CHECK_INTERVAL_MILLIS - 1L,
            ),
        )
        assertTrue(
            isAutomaticUpdateCheckDue(
                lastCheckElapsedRealtime = 1_000L,
                nowElapsedRealtime = 1_000L + AUTOMATIC_UPDATE_CHECK_INTERVAL_MILLIS,
            ),
        )
    }
}
