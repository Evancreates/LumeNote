package com.lumenote.app.analytics

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstallAnalyticsPolicyTest {
    @Test
    fun reportsOnFirstLaunch() {
        assertTrue(InstallAnalyticsPolicy.shouldReport(0L, 1_000L))
    }

    @Test
    fun reportsAtMostOncePerDay() {
        val lastSuccess = 1_000L
        assertFalse(
            InstallAnalyticsPolicy.shouldReport(
                lastSuccess,
                lastSuccess + InstallAnalyticsPolicy.REPORT_INTERVAL_MILLIS - 1L,
            ),
        )
        assertTrue(
            InstallAnalyticsPolicy.shouldReport(
                lastSuccess,
                lastSuccess + InstallAnalyticsPolicy.REPORT_INTERVAL_MILLIS,
            ),
        )
    }

    @Test
    fun acceptsOnlyAnonymousUuidInstallIds() {
        assertTrue(
            InstallAnalyticsPolicy.isValidInstallId(
                "f47ac10b-58cc-4372-a567-0e02b2c3d479",
            ),
        )
        assertFalse(InstallAnalyticsPolicy.isValidInstallId("device-imei"))
    }
}
