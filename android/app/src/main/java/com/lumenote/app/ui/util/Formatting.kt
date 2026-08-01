package com.lumenote.app.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.lumenote.app.R
import com.lumenote.app.core.model.ReminderCategory
import com.lumenote.app.core.model.ReminderStatus
import com.lumenote.app.core.model.RepeatRule
import com.lumenote.app.data.preferences.AppLanguage
import java.time.Instant
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.TemporalAdjusters

@Composable
private fun currentLocale() = LocalConfiguration.current.locales[0]

@Composable
fun formatTime(instant: Instant, zoneId: ZoneId = ZoneId.systemDefault()): String =
    DateTimeFormatter.ofPattern("HH:mm", currentLocale()).format(instant.atZone(zoneId))

@Composable
fun formatDate(instant: Instant, zoneId: ZoneId = ZoneId.systemDefault()): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        .withLocale(currentLocale())
        .format(instant.atZone(zoneId))

@Composable
fun formatDateTime(instant: Instant, zoneId: ZoneId = ZoneId.systemDefault()): String =
    "${formatDate(instant, zoneId)} · ${formatTime(instant, zoneId)}"

@Composable
fun formatHeaderDate(
    instant: Instant,
    language: AppLanguage? = null,
    zoneId: ZoneId = ZoneId.systemDefault(),
): String {
    val locale = when (language) {
        AppLanguage.ENGLISH -> java.util.Locale.ENGLISH
        AppLanguage.SIMPLIFIED_CHINESE -> java.util.Locale.SIMPLIFIED_CHINESE
        AppLanguage.TRADITIONAL_CHINESE -> java.util.Locale.TRADITIONAL_CHINESE
        AppLanguage.SYSTEM, null -> currentLocale()
    }
    val pattern = if (locale.language == "en") "EEEE, MMMM d" else "M月d日 EEEE"
    return DateTimeFormatter.ofPattern(pattern, locale).format(instant.atZone(zoneId))
}

@Composable
fun formatFullDate(date: LocalDate): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
        .withLocale(currentLocale())
        .format(date)

@Composable
fun formatMonthTitle(month: YearMonth): String {
    val locale = currentLocale()
    val pattern = if (locale.language == "en") "MMMM yyyy" else "yyyy年M月"
    return DateTimeFormatter.ofPattern(pattern, locale).format(month)
}

@Composable
fun formatReminderDay(
    instant: Instant,
    zoneId: ZoneId = ZoneId.systemDefault(),
    today: LocalDate = LocalDate.now(zoneId),
): String {
    val date = instant.atZone(zoneId).toLocalDate()
    return when (date) {
        today -> stringResource(R.string.date_today)
        today.plusDays(1) -> stringResource(R.string.date_tomorrow)
        today.minusDays(1) -> stringResource(R.string.date_yesterday)
        else -> {
            val locale = currentLocale()
            val pattern = if (locale.language == "en") "EEEE, MMMM d" else "M月d日 EEEE"
            DateTimeFormatter.ofPattern(pattern, locale).format(date)
        }
    }
}

@Composable
fun dateSectionTitle(date: LocalDate, today: LocalDate): String =
    formatScheduleDay(date, today)

@Composable
fun formatScheduleDay(date: LocalDate, today: LocalDate = LocalDate.now()): String {
    if (date == today) return stringResource(R.string.date_today)
    if (date == today.plusDays(1)) return stringResource(R.string.date_tomorrow)
    if (date == today.plusDays(2)) return stringResource(R.string.date_day_after_tomorrow)

    val nextMonday = today.with(TemporalAdjusters.next(DayOfWeek.MONDAY))
    if (!date.isBefore(nextMonday) && date.isBefore(nextMonday.plusDays(7))) {
        return stringResource(
            when (date.dayOfWeek) {
                DayOfWeek.MONDAY -> R.string.date_next_monday
                DayOfWeek.TUESDAY -> R.string.date_next_tuesday
                DayOfWeek.WEDNESDAY -> R.string.date_next_wednesday
                DayOfWeek.THURSDAY -> R.string.date_next_thursday
                DayOfWeek.FRIDAY -> R.string.date_next_friday
                DayOfWeek.SATURDAY -> R.string.date_next_saturday
                DayOfWeek.SUNDAY -> R.string.date_next_sunday
            },
        )
    }
    return DateTimeFormatter.ofPattern("EEE", currentLocale()).format(date)
}

@Composable
fun statusLabel(status: ReminderStatus): String = stringResource(
    when (status) {
        ReminderStatus.PENDING -> R.string.status_pending
        ReminderStatus.READY -> R.string.status_ready
        ReminderStatus.TRIGGERED -> R.string.status_triggered
        ReminderStatus.OVERDUE -> R.string.status_overdue
        ReminderStatus.ACKNOWLEDGED -> R.string.status_acknowledged
        ReminderStatus.COMPLETED -> R.string.status_completed
        ReminderStatus.CANCELLED -> R.string.status_cancelled
    },
)

@Composable
fun categoryLabel(category: ReminderCategory): String = stringResource(
    when (category) {
        ReminderCategory.MEETING -> R.string.category_meeting
        ReminderCategory.WORK -> R.string.category_work
        ReminderCategory.BUSINESS_TRIP -> R.string.category_business_trip
        ReminderCategory.TRAVEL -> R.string.category_travel
        ReminderCategory.APPOINTMENT -> R.string.category_appointment
        ReminderCategory.FINANCE -> R.string.category_finance
        ReminderCategory.HEALTH -> R.string.category_health
        ReminderCategory.LEARNING -> R.string.category_learning
        ReminderCategory.SHOPPING -> R.string.category_shopping
        ReminderCategory.HOUSEHOLD -> R.string.category_household
        ReminderCategory.PERSONAL -> R.string.category_personal
        ReminderCategory.OTHER -> R.string.category_other
    },
)

@Composable
fun repeatLabel(rule: RepeatRule): String = stringResource(
    when (rule) {
        RepeatRule.NONE -> R.string.repeat_none
        RepeatRule.DAILY -> R.string.repeat_daily
        RepeatRule.WEEKLY -> R.string.repeat_weekly
        RepeatRule.MONTHLY -> R.string.repeat_monthly
        RepeatRule.WEEKDAYS -> R.string.repeat_weekdays
        RepeatRule.SMART_SKIP_HOLIDAYS -> R.string.repeat_smart_skip_holidays
        RepeatRule.WEEKENDS -> R.string.repeat_weekends
        RepeatRule.BIWEEKLY -> R.string.repeat_biweekly
        RepeatRule.YEARLY -> R.string.repeat_yearly
    },
)
