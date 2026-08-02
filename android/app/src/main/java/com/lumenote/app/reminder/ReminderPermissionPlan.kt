package com.lumenote.app.reminder

internal enum class ReminderPermissionStep {
    NOTIFICATIONS,
    NOTIFICATION_CHANNEL,
    EXACT_ALARMS,
    FULL_SCREEN,
    BACKGROUND_STARTUP,
}

/** Returns every currently relevant step in a stable, user-friendly order. */
internal fun reminderPermissionSteps(
    notificationsAvailable: Boolean,
    notificationChannelAvailable: Boolean,
    exactAlarmsAvailable: Boolean,
    fullScreenAvailable: Boolean,
    manualBackgroundSetupRequired: Boolean,
    backgroundSetupConfirmed: Boolean,
): List<ReminderPermissionStep> = buildList {
    if (!notificationsAvailable) add(ReminderPermissionStep.NOTIFICATIONS)
    // Do not send the user through both global notification settings and a
    // channel page in the same pass. The channel is checked precisely after
    // global notification access is available.
    if (notificationsAvailable && !notificationChannelAvailable) {
        add(ReminderPermissionStep.NOTIFICATION_CHANNEL)
    }
    if (!exactAlarmsAvailable) add(ReminderPermissionStep.EXACT_ALARMS)
    if (!fullScreenAvailable) add(ReminderPermissionStep.FULL_SCREEN)
    if (manualBackgroundSetupRequired && !backgroundSetupConfirmed) {
        add(ReminderPermissionStep.BACKGROUND_STARTUP)
    }
}

internal fun nextReminderPermissionStep(
    notificationsAvailable: Boolean,
    notificationChannelAvailable: Boolean,
    exactAlarmsAvailable: Boolean,
    fullScreenAvailable: Boolean,
    manualBackgroundSetupRequired: Boolean,
    backgroundSetupConfirmed: Boolean,
): ReminderPermissionStep? = reminderPermissionSteps(
    notificationsAvailable = notificationsAvailable,
    notificationChannelAvailable = notificationChannelAvailable,
    exactAlarmsAvailable = exactAlarmsAvailable,
    fullScreenAvailable = fullScreenAvailable,
    manualBackgroundSetupRequired = manualBackgroundSetupRequired,
    backgroundSetupConfirmed = backgroundSetupConfirmed,
).firstOrNull()
