package com.lumenote.app.data.preferences

enum class ThemeMode(val wireValue: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromWireValue(value: String?): ThemeMode =
            entries.firstOrNull { it.wireValue == value } ?: SYSTEM
    }
}

enum class AppLanguage(val languageTag: String?) {
    SYSTEM(null),
    SIMPLIFIED_CHINESE("zh-Hans"),
    TRADITIONAL_CHINESE("zh-Hant"),
    ENGLISH("en");

    companion object {
        fun fromLanguageTag(value: String?): AppLanguage = when (value) {
            "system" -> SYSTEM
            null, "" -> SIMPLIFIED_CHINESE
            else -> entries.firstOrNull { it.languageTag == value } ?: SIMPLIFIED_CHINESE
        }
    }
}

enum class ReminderSound(val wireValue: String) {
    SYSTEM_NOTIFICATION("systemNotification"),
    SYSTEM_RINGTONE("systemRingtone"),
    SYSTEM_ALARM("systemAlarm"),
    SILENT("silent");

    companion object {
        fun fromWireValue(value: String?): ReminderSound = when (value) {
            "systemDefault", "alert", "gentle", "systemNotification" -> SYSTEM_NOTIFICATION
            "bell", "systemRingtone" -> SYSTEM_RINGTONE
            "chime", "systemAlarm" -> SYSTEM_ALARM
            "silent" -> SILENT
            else -> SYSTEM_NOTIFICATION
        }
    }
}

data class AppSettings(
    val notificationsEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.SIMPLIFIED_CHINESE,
    val sound: ReminderSound = ReminderSound.SYSTEM_NOTIFICATION,
    val vibrationEnabled: Boolean = true,
    val snoozeMinutes: Int = 10,
    val normalNagCount: Int = 1,
    val normalNagIntervalMinutes: Int = 5,
    val importantNagCount: Int = 5,
    val importantNagIntervalMinutes: Int = 5,
) {
    fun normalized(): AppSettings = copy(
        snoozeMinutes = snoozeMinutes.coerceIn(1, 60),
        normalNagCount = normalNagCount.coerceIn(1, 5),
        normalNagIntervalMinutes = normalNagIntervalMinutes.coerceIn(1, 60),
        importantNagCount = importantNagCount.coerceIn(1, 5),
        importantNagIntervalMinutes = importantNagIntervalMinutes.coerceIn(1, 60),
    )
}
