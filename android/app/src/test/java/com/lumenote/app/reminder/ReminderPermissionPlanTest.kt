package com.lumenote.app.reminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderPermissionPlanTest {
    @Test
    fun notificationAccessAlwaysComesFirst() {
        assertEquals(
            ReminderPermissionStep.NOTIFICATIONS,
            nextReminderPermissionStep(
                notificationsAvailable = false,
                notificationChannelAvailable = false,
                exactAlarmsAvailable = false,
                fullScreenAvailable = false,
                manualBackgroundSetupRequired = true,
                backgroundSetupConfirmed = false,
            ),
        )
    }

    @Test
    fun systemAccessPrecedesManualOemEducation() {
        assertEquals(
            ReminderPermissionStep.EXACT_ALARMS,
            nextReminderPermissionStep(true, true, false, false, true, false),
        )
        assertEquals(
            ReminderPermissionStep.FULL_SCREEN,
            nextReminderPermissionStep(true, true, true, false, true, false),
        )
        assertEquals(
            ReminderPermissionStep.BACKGROUND_STARTUP,
            nextReminderPermissionStep(true, true, true, true, true, false),
        )
    }

    @Test
    fun opensOnlyTheConfiguredNotificationChannelAfterGlobalAccess() {
        assertEquals(
            ReminderPermissionStep.NOTIFICATION_CHANNEL,
            nextReminderPermissionStep(true, false, true, true, true, true),
        )
        assertEquals(
            listOf(ReminderPermissionStep.NOTIFICATIONS),
            reminderPermissionSteps(false, false, true, true, false, true),
        )
    }

    @Test
    fun returnsEveryMissingInstallStepInOrder() {
        assertEquals(
            listOf(
                ReminderPermissionStep.NOTIFICATIONS,
                ReminderPermissionStep.EXACT_ALARMS,
                ReminderPermissionStep.FULL_SCREEN,
                ReminderPermissionStep.BACKGROUND_STARTUP,
            ),
            reminderPermissionSteps(false, false, false, false, true, false),
        )
    }

    @Test
    fun completeOrStandardDevicesNeedNoPrompt() {
        assertNull(nextReminderPermissionStep(true, true, true, true, false, false))
        assertNull(nextReminderPermissionStep(true, true, true, true, true, true))
    }
}
