package com.lumenote.app.core.parser

import com.lumenote.app.core.model.ReminderCategory
import com.lumenote.app.core.model.ReminderImportance
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.max

data class ReminderParseResult(
    val rawText: String,
    val title: String,
    val triggerTime: ZonedDateTime,
    val eventTime: ZonedDateTime?,
    val deadlineTime: ZonedDateTime?,
    val category: ReminderCategory,
    val importance: ReminderImportance,
    val remindBeforeMinutes: Int,
    val location: String?,
)

/**
 * Pure Kotlin port of the iOS reminder parser.
 *
 * Keeping this class free of Android APIs makes its date rules fast to unit test and safe to
 * reuse from widgets, workers, receivers, or a future confirmation screen.
 */
object ReminderParser {
    fun parse(
        rawText: String,
        referenceTime: ZonedDateTime = ZonedDateTime.now(),
    ): ReminderParseResult {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            return ReminderParseResult(
                rawText = rawText,
                title = "新的提醒",
                triggerTime = referenceTime.plusHours(1),
                eventTime = null,
                deadlineTime = null,
                category = ReminderCategory.OTHER,
                importance = ReminderImportance.NORMAL,
                remindBeforeMinutes = 0,
                location = null,
            )
        }

        val candidates = timeCandidates(trimmed, referenceTime)
        val category = classifyCategory(trimmed)
        val importance = if (containsAny(trimmed, "重要", "紧急", "急", "必须", "务必")) {
            ReminderImportance.IMPORTANT
        } else {
            ReminderImportance.NORMAL
        }
        val leadRule = leadRule(trimmed)
        val reminderCandidate = candidates.firstOrNull { it.isReminderContext }
        val deadlineCandidate = candidates.firstOrNull { it.isDeadlineContext }
        val eventCandidate = candidates.firstOrNull { !it.isReminderContext } ?: candidates.firstOrNull()

        val triggerTime: ZonedDateTime
        val eventTime: ZonedDateTime?
        val deadlineTime: ZonedDateTime?

        when {
            leadRule != null && eventCandidate != null -> {
                val eventDate = normalizedFutureDate(eventCandidate.date, referenceTime)
                triggerTime = leadRule.triggerDate(eventDate, referenceTime)
                eventTime = eventDate
                deadlineTime = eventDate.takeIf { eventCandidate.isDeadlineContext }
            }

            reminderCandidate != null -> {
                val reminderDate = normalizedFutureDate(reminderCandidate.date, referenceTime)
                val deadlineDate = deadlineCandidate?.date?.let {
                    normalizedFutureDate(it, referenceTime)
                }
                triggerTime = reminderDate
                deadlineTime = deadlineDate?.takeUnless { it == reminderDate }
                eventTime = reminderDate.takeIf {
                    deadlineCandidate == null && !reminderCandidate.isDeadlineContext
                }
            }

            deadlineCandidate != null -> {
                val deadlineDate = normalizedFutureDate(deadlineCandidate.date, referenceTime)
                triggerTime = deadlineDate
                eventTime = null
                deadlineTime = deadlineDate
            }

            eventCandidate != null -> {
                triggerTime = normalizedFutureDate(eventCandidate.date, referenceTime)
                eventTime = null
                deadlineTime = null
            }

            else -> {
                triggerTime = referenceTime.plusHours(1)
                eventTime = null
                deadlineTime = null
            }
        }

        val normalizedTriggerTime = normalizedTriggerDate(
            triggerTime = triggerTime,
            eventTime = eventTime,
            referenceTime = referenceTime,
        )
        val remindBeforeMinutes = if (leadRule != null && eventTime != null) {
            max(Duration.between(normalizedTriggerTime, eventTime).toMinutes().toInt(), 0)
        } else {
            max((leadRule?.offsetSeconds ?: 0) / 60, 0)
        }

        return ReminderParseResult(
            rawText = trimmed,
            title = title(trimmed, category),
            triggerTime = normalizedTriggerTime,
            eventTime = eventTime,
            deadlineTime = deadlineTime,
            category = category,
            importance = importance,
            remindBeforeMinutes = remindBeforeMinutes,
            location = location(trimmed),
        )
    }

    fun title(rawText: String): String = title(rawText, classifyCategory(rawText))

    private data class TimeCandidate(
        val date: ZonedDateTime,
        val range: IntRange,
        val text: String,
        val context: String,
    ) {
        val isReminderContext: Boolean
            get() = ReminderParser.containsAny(
                context,
                "提醒", "通知", "叫我", "喊我", "记得", "記得", "remind",
            )

        val isDeadlineContext: Boolean
            get() = ReminderParser.containsAny(
                context,
                "之前", "以前", "前要", "前交", "截止", "期限", "到期", "due",
            )
    }

    private data class LeadRule(
        val offsetSeconds: Int,
        val preferredHour: Int? = null,
        val preferredMinute: Int? = null,
    ) {
        fun triggerDate(
            eventDate: ZonedDateTime,
            referenceTime: ZonedDateTime,
        ): ZonedDateTime {
            val shifted = eventDate.minusSeconds(offsetSeconds.toLong())
            val hour = preferredHour ?: return if (shifted.isAfter(referenceTime)) {
                shifted
            } else {
                referenceTime
            }
            return shifted.withHour(hour).withMinute(preferredMinute ?: 0).withSecond(0).withNano(0)
        }
    }

    private fun timeCandidates(
        text: String,
        referenceTime: ZonedDateTime,
    ): List<TimeCandidate> {
        val candidates = buildList {
            addAll(relativeDurationTimes(text, referenceTime))
            addAll(numericColonTimes(text, referenceTime))
            addAll(chineseClockTimes(text, referenceTime))
            addAll(periodTimes(text, referenceTime))
            addAll(dateOnlyTimes(text, referenceTime))
        }.sortedBy { it.range.first }

        return candidates.fold(mutableListOf()) { result, candidate ->
            val duplicate = result.any {
                kotlin.math.abs(Duration.between(it.date, candidate.date).seconds) < 60 &&
                    it.range.intersects(candidate.range)
            }
            if (!duplicate) result += candidate
            result
        }
    }

    private fun relativeDurationTimes(
        text: String,
        referenceTime: ZonedDateTime,
    ): List<TimeCandidate> {
        val chinesePattern = Regex(
            """([零〇一二两兩三四五六七八九十\d]{1,4})\s*(?:个|個)?\s*(分钟|分鐘|分)\s*(?:以后|以後|之后|之後|后|後)""",
            RegexOption.IGNORE_CASE,
        )
        val englishPattern = Regex(
            """\bin\s+(\d{1,4})\s*(?:minutes?|mins?)\b""",
            RegexOption.IGNORE_CASE,
        )
        return (chinesePattern.findAll(text) + englishPattern.findAll(text))
            .mapNotNull { match ->
                val minutes = chineseNumber(match.groupValues[1]) ?: return@mapNotNull null
                if (minutes !in 1..1_440) return@mapNotNull null
                TimeCandidate(
                    date = referenceTime.plusMinutes(minutes.toLong()),
                    range = match.range,
                    text = match.value,
                    context = contextAround(match.range, text),
                )
            }
            .toList()
    }

    private fun numericColonTimes(
        text: String,
        referenceTime: ZonedDateTime,
    ): List<TimeCandidate> = Regex("""(\d{1,2}):(\d{2})""", RegexOption.IGNORE_CASE)
        .findAll(text)
        .mapNotNull { match ->
            val hour = match.groupValues[1].toIntOrNull() ?: return@mapNotNull null
            val minute = match.groupValues[2].toIntOrNull() ?: return@mapNotNull null
            if (hour !in 0..23 || minute !in 0..59) return@mapNotNull null
            val context = contextAround(match.range, text)
            candidate(
                hour = hourWithPeriod(hour, context),
                minute = minute,
                match = match,
                text = text,
                referenceTime = referenceTime,
            )
        }.toList()

    private fun chineseClockTimes(
        text: String,
        referenceTime: ZonedDateTime,
    ): List<TimeCandidate> {
        val pattern = Regex(
            """([零〇一二两兩三四五六七八九十\d]{1,3})\s*(?:点|點|时|時)(?:钟|鐘)?\s*(半|一刻|三刻|[零〇一二两兩三四五六七八九十\d]{1,3}\s*分?)?""",
            RegexOption.IGNORE_CASE,
        )
        return pattern.findAll(text).mapNotNull { match ->
            var hour = chineseNumber(match.groupValues[1]) ?: return@mapNotNull null
            val minuteText = match.groupValues.getOrNull(2).orEmpty().replace("分", "")
            val minute = when (minuteText) {
                "半" -> 30
                "一刻" -> 15
                "三刻" -> 45
                "" -> 0
                else -> chineseNumber(minuteText) ?: 0
            }
            val context = contextAround(match.range, text)
            hour = hourWithPeriod(hour, context)
            if (hour !in 0..23 || minute !in 0..59) return@mapNotNull null
            candidate(hour, minute, match, text, referenceTime)
        }.toList()
    }

    private fun periodTimes(
        text: String,
        referenceTime: ZonedDateTime,
    ): List<TimeCandidate> {
        val pattern = Regex(
            """(早上|上午|中午|午前|下午|晚上|今晚|明早|明晚|傍晚|晚间|晚間)(?:之前|以前|前|左右)?""",
        )
        return pattern.findAll(text).mapNotNull { match ->
            if (hasExplicitClockImmediatelyAfter(match.range, text)) return@mapNotNull null
            val context = contextAround(match.range, text)
            val hasRelevantContext = containsAny(
                context,
                "之前", "以前", "截止", "前要", "前交", "提醒", "通知", "叫我", "喊我", "记得", "記得",
            ) || hasDateExpression(context, referenceTime) || hasDateExpression(text, referenceTime)
            if (!hasRelevantContext) return@mapNotNull null
            candidate(
                hour = defaultHour(match.groupValues[1]),
                minute = 0,
                match = match,
                text = text,
                referenceTime = referenceTime,
            )
        }.toList()
    }

    private fun dateOnlyTimes(
        text: String,
        referenceTime: ZonedDateTime,
    ): List<TimeCandidate> =
        explicitDateOnlyTimes(text, referenceTime) +
            relativeMonthDayOnlyTimes(text, referenceTime) +
            weekdayOnlyTimes(text, referenceTime) +
            relativeDayOnlyTimes(text, referenceTime)

    private fun explicitDateOnlyTimes(
        text: String,
        referenceTime: ZonedDateTime,
    ): List<TimeCandidate> = explicitDateRegex.findAll(text).mapNotNull { match ->
        if (hasExplicitClockOrPeriodImmediatelyAfter(match.range, text)) return@mapNotNull null
        val date = explicitDate(match, referenceTime.toLocalDate()) ?: return@mapNotNull null
        TimeCandidate(
            date = atTime(date, 9, 0, referenceTime.zone),
            range = match.range,
            text = match.value,
            context = contextAround(match.range, text),
        )
    }.toList()

    private fun weekdayOnlyTimes(
        text: String,
        referenceTime: ZonedDateTime,
    ): List<TimeCandidate> = weekdayMatches(text, referenceTime.toLocalDate()).mapNotNull { expression ->
        if (hasExplicitClockOrPeriodImmediatelyAfter(expression.range, text)) return@mapNotNull null
        val date = referenceTime.toLocalDate().plusDays(expression.offset.toLong())
        TimeCandidate(
            date = atTime(date, 9, 0, referenceTime.zone),
            range = expression.range,
            text = text.substring(expression.range),
            context = contextAround(expression.range, text),
        )
    }.toList()

    private fun relativeMonthDayOnlyTimes(
        text: String,
        referenceTime: ZonedDateTime,
    ): List<TimeCandidate> = relativeMonthDayRegex.findAll(text).mapNotNull { match ->
        if (hasExplicitClockOrPeriodImmediatelyAfter(match.range, text)) return@mapNotNull null
        val date = relativeMonthDate(match, referenceTime.toLocalDate()) ?: return@mapNotNull null
        TimeCandidate(
            date = atTime(date, 9, 0, referenceTime.zone),
            range = match.range,
            text = match.value,
            context = contextAround(match.range, text),
        )
    }.toList()

    private fun relativeDayOnlyTimes(
        text: String,
        referenceTime: ZonedDateTime,
    ): List<TimeCandidate> {
        val pattern = Regex("""(大后天|大後天|后天|後天|明天|今天|今晚|今早|今日)""")
        return pattern.findAll(text).mapNotNull { match ->
            if (hasExplicitClockOrPeriodImmediatelyAfter(match.range, text)) return@mapNotNull null
            val date = baseDay(contextAround(match.range, text), text, referenceTime)
            TimeCandidate(
                date = atTime(date, 9, 0, referenceTime.zone),
                range = match.range,
                text = match.value,
            context = contextAround(match.range, text),
        )
    }.toList()
    }

    private fun candidate(
        hour: Int,
        minute: Int,
        match: MatchResult,
        text: String,
        referenceTime: ZonedDateTime,
    ): TimeCandidate {
        val context = contextAround(match.range, text)
        val day = baseDay(context, text, referenceTime)
        return TimeCandidate(
            date = atTime(day, hour, minute, referenceTime.zone),
            range = match.range,
            text = match.value,
            context = context,
        )
    }

    private fun hasExplicitClockImmediatelyAfter(range: IntRange, text: String): Boolean {
        val tail = tailAfter(range, text, 12)
        return Regex(
            """^\s*(?:\d{1,2}:\d{2}|[零〇一二两兩三四五六七八九十\d]{1,3}\s*(?:点|點|时|時))""",
        ).containsMatchIn(tail)
    }

    private fun hasExplicitClockOrPeriodImmediatelyAfter(range: IntRange, text: String): Boolean {
        val tail = tailAfter(range, text, 16)
        return Regex(
            """^\s*(?:的|在)?\s*(?:\d{1,2}:\d{2}|[零〇一二两兩三四五六七八九十\d]{1,3}\s*(?:点|點|时|時)|早上|上午|中午|午前|下午|晚上|今晚|明早|明晚|傍晚|晚间|晚間)""",
        ).containsMatchIn(tail)
    }

    private fun tailAfter(range: IntRange, text: String, maxLength: Int): String {
        val start = range.last + 1
        if (start >= text.length) return ""
        return text.substring(start, minOf(text.length, start + maxLength))
    }

    private fun defaultHour(period: String): Int = when (period) {
        "早上", "上午", "明早" -> 6
        "中午", "午前" -> 12
        "下午" -> 15
        "晚上", "今晚", "明晚", "傍晚", "晚间", "晚間" -> 18
        else -> 9
    }

    private fun hasDateExpression(text: String, referenceTime: ZonedDateTime): Boolean =
        explicitDate(text, referenceTime.toLocalDate()) != null ||
            relativeMonthDate(text, referenceTime.toLocalDate()) != null ||
            weekdayOffset(text, referenceTime.toLocalDate()) != null ||
            containsAny(text, "大后天", "大後天", "后天", "後天", "明天", "今天", "今晚", "今早", "今日")

    private fun baseDay(
        context: String,
        fallbackText: String,
        referenceTime: ZonedDateTime,
    ): LocalDate {
        val today = referenceTime.toLocalDate()
        relativeMonthDate(context, today)?.let { return it }
        relativeMonthDate(fallbackText, today)?.let { return it }
        explicitDate(context, today)?.let { return it }
        explicitDate(fallbackText, today)?.let { return it }
        weekdayOffset(context, today)?.let { return today.plusDays(it.toLong()) }
        weekdayOffset(fallbackText, today)?.let { return today.plusDays(it.toLong()) }

        val lower = "$context $fallbackText".lowercase()
        val offset = when {
            containsAny(context, "大后天", "大後天") -> 3
            containsAny(context, "后天", "後天") -> 2
            containsAny(context, "明天", "明早", "明晚") || "tomorrow" in lower -> 1
            containsAny(context, "昨天", "昨日") -> -1
            "前天" in context -> -2
            containsAny(context, "今天", "今晚", "今早", "今日") || "today" in lower -> 0
            else -> globalDayOffset(fallbackText)
        }
        return today.plusDays(offset.toLong())
    }

    private fun globalDayOffset(text: String): Int = when {
        containsAny(text, "大后天", "大後天") -> 3
        containsAny(text, "后天", "後天") -> 2
        containsAny(text, "明天", "明早", "明晚") -> 1
        containsAny(text, "昨天", "昨日") -> -1
        "前天" in text -> -2
        else -> 0
    }

    private val explicitDateRegex = Regex(
        """(?:(\d{4})\s*年)?\s*(\d{1,2})\s*月\s*(\d{1,2})\s*(?:日|号|號)?""",
    )

    private val relativeMonthDayRegex = Regex(
        """(?:下个月|下個月|下月)\s*(?:的\s*)?(\d{1,2})\s*(?:日|号|號)?""",
    )

    private fun relativeMonthDate(text: String, referenceDate: LocalDate): LocalDate? =
        relativeMonthDayRegex.find(text)?.let { relativeMonthDate(it, referenceDate) }

    private fun relativeMonthDate(match: MatchResult, referenceDate: LocalDate): LocalDate? {
        val day = match.groupValues[1].toIntOrNull() ?: return null
        val nextMonth = referenceDate.withDayOfMonth(1).plusMonths(1)
        return day.takeIf { it in 1..nextMonth.lengthOfMonth() }?.let(nextMonth::withDayOfMonth)
    }

    private fun explicitDate(text: String, referenceDate: LocalDate): LocalDate? =
        explicitDateRegex.find(text)?.let { explicitDate(it, referenceDate) }

    private fun explicitDate(match: MatchResult, referenceDate: LocalDate): LocalDate? {
        val month = match.groupValues[2].toIntOrNull() ?: return null
        val day = match.groupValues[3].toIntOrNull() ?: return null
        if (month !in 1..12 || day !in 1..31) return null
        val explicitYear = match.groupValues[1].toIntOrNull()
        val year = explicitYear ?: referenceDate.year
        val date = runCatching { LocalDate.of(year, month, day) }.getOrNull() ?: return null
        return if (date < referenceDate && explicitYear == null) date.plusYears(1) else date
    }

    private data class WeekdayExpression(
        val offset: Int,
        val range: IntRange,
    )

    private val weekdayRegex = Regex(
        """(?:(下周|下週|下个周|下個周|下星期|下个星期|下個星期|下礼拜|下禮拜|本周|本週|这周|這週|本星期|这星期|這星期|本礼拜|本禮拜)\s*(?:周|週|星期|礼拜|禮拜)?\s*([一二三四五六日天])|(?:周|週|星期|礼拜|禮拜)\s*([一二三四五六日天]))""",
    )

    private fun weekdayMatches(text: String, referenceDate: LocalDate): List<WeekdayExpression> =
        weekdayRegex.findAll(text).mapNotNull { match ->
            val prefix = match.groupValues[1].ifEmpty { null }
            val dayText = match.groupValues[2].ifEmpty { match.groupValues[3] }
            weekdayOffset(prefix, dayText, referenceDate)?.let { offset ->
                WeekdayExpression(offset, match.range)
            }
        }.toList()

    private fun weekdayOffset(text: String, referenceDate: LocalDate): Int? =
        weekdayMatches(text, referenceDate).firstOrNull()?.offset

    private fun weekdayOffset(
        prefix: String?,
        dayText: String,
        referenceDate: LocalDate,
    ): Int? {
        val targetWeekday = when (dayText) {
            "一" -> 1
            "二" -> 2
            "三" -> 3
            "四" -> 4
            "五" -> 5
            "六" -> 6
            "日", "天" -> 7
            else -> return null
        }
        if (prefix != null) {
            val monday = referenceDate.minusDays((referenceDate.dayOfWeek.value - 1).toLong())
            val base = monday.plusDays(if ("下" in prefix) 7 else 0)
            val target = base.plusDays((targetWeekday - 1).toLong())
            return Duration.between(referenceDate.atStartOfDay(), target.atStartOfDay()).toDays().toInt()
        }
        return (targetWeekday - referenceDate.dayOfWeek.value + 7) % 7
    }

    private fun hourWithPeriod(hour: Int, context: String): Int {
        if (hour !in 0..23) return hour
        if (containsAny(context, "下午", "晚上", "今晚", "傍晚", "晚间", "pm")) {
            if (hour == 12) return if (containsAny(context, "晚上", "今晚", "晚间")) 0 else 12
            if (hour < 12) return hour + 12
        }
        if ("中午" in context && hour < 11) return hour + 12
        if ("凌晨" in context && hour == 12) return 0
        return hour
    }

    private fun leadRule(text: String): LeadRule? {
        val dayPattern = Regex(
            """(?:提前|提早|早)\s*([零〇一二两兩三四五六七八九十\d]+)\s*(?:天|日)(?:的|在)?\s*(早上|上午|中午|午前|下午|晚上|傍晚|晚间|晚間)?""",
        )
        dayPattern.find(text)?.let { match ->
            val days = max(chineseNumber(match.groupValues[1]) ?: 1, 1)
            val period = match.groupValues.getOrNull(2).orEmpty().ifEmpty { null }
            return LeadRule(
                offsetSeconds = days * 24 * 60 * 60,
                preferredHour = period?.let(::defaultHour),
                preferredMinute = period?.let { 0 },
            )
        }

        val patterns = listOf(
            Regex("""(?:提前|提早|早)\s*([零〇一二两兩三四五六七八九十\d半]+)\s*(?:个|個)?\s*(小时|小時|钟头|鐘頭)"""),
            Regex("""(?:提前|提早|早)\s*([零〇一二两兩三四五六七八九十\d半]+)\s*(分钟|分鐘|分)"""),
            Regex("""(?:提前|提早|早)\s*([零〇一二两兩三四五六七八九十\d半]+)\s*(刻钟|刻鐘)"""),
        )
        patterns.forEach { pattern ->
            pattern.find(text)?.let { match ->
                val amount = match.groupValues[1]
                val unit = match.groupValues[2]
                val seconds = when {
                    containsAny(unit, "小时", "小時", "钟头", "鐘頭") ->
                        if (amount == "半") 30 * 60 else (chineseNumber(amount) ?: 1) * 60 * 60
                    "刻" in unit -> (chineseNumber(amount) ?: 1) * 15 * 60
                    else -> if (amount == "半") 30 else (chineseNumber(amount) ?: 1) * 60
                }
                return LeadRule(max(seconds, 1))
            }
        }
        return when {
            containsAny(text, "提前半个小时", "提前半個小時", "提前半小时", "提前半小時") ->
                LeadRule(30 * 60)
            containsAny(text, "提前一刻钟", "提前1刻钟", "提前一刻鐘") ->
                LeadRule(15 * 60)
            containsAny(text, "提前半分钟", "提前半分鐘") -> LeadRule(30)
            else -> null
        }
    }

    private fun title(text: String, category: ReminderCategory): String = when (category) {
        ReminderCategory.MEETING -> {
            val person = capture(
                Regex("""(?:和|与|與)\s*([^，,。]+?)\s*(?:开会|開會|会议|會議)"""),
                text,
            )
            when {
                "重要" in text && containsAny(text, "会议", "會議", "开会", "開會") -> "重要会议"
                person != null -> "与 $person 开会"
                containsAny(text, "评审", "評審") -> "评审会议"
                else -> "会议"
            }
        }
        ReminderCategory.WORK -> when {
            containsAny(text, "报告", "報告") -> if ("提交" in text) "提交报告" else "交报告"
            containsAny(text, "项目", "專案") -> "项目任务"
            else -> "工作任务"
        }
        ReminderCategory.BUSINESS_TRIP -> {
            val place = capture(
                Regex("""(?:去|到|飞往|飛往)\s*([^，,。]+?)(?:出差|开会|開會|工作|办事|辦事|提前|提醒|通知|$)"""),
                text,
            )
            if (place.isNullOrEmpty()) "出差安排" else "${place}出差"
        }
        ReminderCategory.TRAVEL -> {
            val place = capture(Regex("""去\s*([^，,。]*?)(?:旅游|旅行|出差)"""), text)
            when {
                place != null && containsAny(text, "出发", "出發") -> "${place}旅游出发"
                place != null -> "${place}旅游"
                "出差" in text -> "出差安排"
                containsAny(text, "出发", "出發") -> "出发提醒"
                else -> "旅行安排"
            }
        }
        ReminderCategory.APPOINTMENT -> when {
            containsAny(text, "见面", "見面", "会面", "會面") -> "见面"
            containsAny(text, "面试", "面試") -> "面试"
            containsAny(text, "牙医", "牙醫") -> "牙医预约"
            containsAny(text, "约见", "約見", "见客户", "見客戶") -> "约见"
            else -> "预约"
        }
        ReminderCategory.FINANCE -> when {
            "租金" in text -> "交租金"
            containsAny(text, "还款", "還款") -> "还款"
            else -> "付款提醒"
        }
        ReminderCategory.HEALTH -> when {
            "健身" in text -> "健身"
            containsAny(text, "吃药", "吃藥") -> "吃药"
            containsAny(text, "体检", "體檢") -> "体检"
            else -> "健康提醒"
        }
        ReminderCategory.LEARNING -> when {
            containsAny(text, "考试", "考試", "测验", "測驗") -> "考试准备"
            containsAny(text, "课程", "課程", "上课", "上課") -> "课程学习"
            else -> "学习计划"
        }
        ReminderCategory.SHOPPING -> when {
            containsAny(text, "采购", "採購") -> "采购清单"
            containsAny(text, "超市", "买菜", "買菜") -> "超市采购"
            else -> "购物提醒"
        }
        ReminderCategory.HOUSEHOLD -> when {
            containsAny(text, "洗衣", "洗衣服") -> "洗衣提醒"
            containsAny(text, "清洁", "清潔", "打扫", "打掃") -> "家务清洁"
            else -> "家庭事务"
        }
        ReminderCategory.PERSONAL -> when {
            containsAny(text, "妈妈", "媽媽") -> "给妈妈打电话"
            "生日" in text -> "生日提醒"
            else -> cleanedFallbackTitle(text)
        }
        ReminderCategory.OTHER -> when {
            containsAny(text, "球赛", "球賽", "比赛", "比賽") ->
                if ("重要" in text) "重要球赛" else "看球赛"
            else -> cleanedFallbackTitle(text)
        }
    }

    /**
     * Local, on-device intent classification for every natural-language reminder.
     * It deliberately uses a stable taxonomy so a user can later correct a category in the editor.
     */
    fun classifyCategory(text: String): ReminderCategory = when {
        containsAny(text, "出差", "差旅", "business trip") -> ReminderCategory.BUSINESS_TRIP
        containsAny(text, "去", "到", "飞往", "飛往", "travel to") &&
            containsAny(text, "工作", "客户", "客戶", "办事", "辦事", "拜访", "拜訪", "work", "client") ->
            ReminderCategory.BUSINESS_TRIP
        containsAny(
            text,
            "会议", "會議", "开会", "開會", "周会", "週會", "全员会", "全員會",
            "复盘会", "復盤會", "评审", "評審", "同步", "对齐", "對齊", "交流晚宴",
            "午餐会", "午餐會", "meeting", "review",
        ) ->
            ReminderCategory.MEETING
        containsAny(
            text,
            "旅游", "旅行", "出发", "出發", "航班", "机票", "機票", "高铁", "高鐵",
            "火车", "火車", "酒店", "登机", "登機", "值机", "值機", "行李",
        ) ||
            containsAny(text, "去上海", "去纽约", "去紐約", "去北京", "去深圳", "去广州", "去廣州", "flight", "train", "ticket", "hotel", "itinerary") ->
            ReminderCategory.TRAVEL
        containsAny(
            text,
            "租金", "付款", "缴费", "繳費", "还款", "還款", "发票", "發票", "账单", "帳單",
            "报销", "報銷", "预算", "預算", "房租", "水电", "水電", "invoice", "bill", "payment",
        ) ->
            ReminderCategory.FINANCE
        containsAny(
            text,
            "健身", "吃药", "吃藥", "服药", "服藥", "跑步", "晨跑", "医院", "醫院", "体检", "體檢",
            "牙科", "牙醫", "医生", "醫生", "workout", "medicine", "health",
        ) ->
            ReminderCategory.HEALTH
        containsAny(text, "学习", "學習", "课程", "課程", "上课", "上課", "考试", "考試", "复习", "複習", "培训", "培訓", "读书", "讀書", "导师", "導師", "study", "course", "exam") ->
            ReminderCategory.LEARNING
        containsAny(text, "购物", "購物", "买", "買", "采购", "採購", "超市", "菜市场", "菜市場", "shopping", "grocery", "purchase") ->
            ReminderCategory.SHOPPING
        containsAny(text, "洗衣", "洗衣服", "干洗", "乾洗", "清洁", "清潔", "打扫", "打掃", "家务", "家務", "维修", "維修", "快递", "快遞", "laundry", "cleaning", "household") ->
            ReminderCategory.PERSONAL
        containsAny(
            text,
            "报告", "報告", "项目", "專案", "工作", "提交", "交付", "截止", "方案", "合同", "法务", "法務",
            "审核", "審核", "供应商", "供應商", "报价", "報價", "演示", "文稿", "调研", "調研", "访谈", "訪談",
            "收件箱", "里程碑", "版本", "发布", "發佈", "okr", "report", "project", "deadline",
        ) ->
            ReminderCategory.WORK
        containsAny(text, "约见", "約見", "见面", "見面", "会面", "會面", "面试", "面試", "预约", "預約", "牙医", "牙醫", "客户", "客戶", "appointment", "interview") ->
            ReminderCategory.APPOINTMENT
        containsAny(text, "妈妈", "媽媽", "外婆", "父亲", "父親", "孩子", "家里", "家裡", "生日", "简历", "簡歷", "午餐", "晚餐", "family", "birthday", "call mom") ->
            ReminderCategory.PERSONAL
        else -> ReminderCategory.OTHER
    }

    private fun location(text: String): String? =
        Regex("""(?:地点|地點|在|从|從)\s*([^，,。]+?)(?:出发|出發|提醒|$)""")
            .find(text)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            ?.ifEmpty { null }

    private fun capture(regex: Regex, text: String): String? =
        regex.find(text)?.groupValues?.getOrNull(1)?.trim()?.ifEmpty { null }

    private fun cleanedFallbackTitle(text: String): String {
        var cleaned = text
        listOf(
            "麻烦你", "麻煩你", "请", "請", "帮我", "幫我", "记得", "記得", "提醒我", "通知我",
            "我打算", "我想", "我要", "我今天", "我明天", "我后天", "我後天", "今天", "明天", "后天", "後天",
            "有一个", "有一個", "一个", "一個", "开始完成", "開始完成",
        ).forEach { cleaned = cleaned.replace(it, "") }
        cleaned = cleaned.replace(Regex("""\d{1,2}:\d{2}"""), "")
        cleaned = cleaned.replace(
            Regex(
                """([零〇一二两兩三四五六七八九十\d]{1,4})\s*(?:个|個)?\s*(?:分钟|分鐘|分)\s*(?:以后|以後|之后|之後|后|後)""",
            ),
            "",
        )
        cleaned = cleaned.replace(
            Regex("""\bin\s+\d{1,4}\s*(?:minutes?|mins?)\b""", RegexOption.IGNORE_CASE),
            "",
        )
        cleaned = cleaned.replace(
            Regex("""([零〇一二两兩三四五六七八九十\d]{1,3})\s*(点|點|时|時)(钟|鐘)?(半|一刻|三刻|[零〇一二两兩三四五六七八九十\d]{1,3}\s*分?)?"""),
            "",
        )
        cleaned = cleaned.replace('，', ' ').replace(',', ' ').replace('。', ' ').trim()
        return cleaned.take(12).ifEmpty { "新的提醒" }
    }

    private fun normalizedFutureDate(
        date: ZonedDateTime,
        referenceTime: ZonedDateTime,
    ): ZonedDateTime = when {
        date.isAfter(referenceTime) -> date
        date.toLocalDate() != referenceTime.toLocalDate() -> date
        else -> date.plusDays(1)
    }

    private fun normalizedTriggerDate(
        triggerTime: ZonedDateTime,
        eventTime: ZonedDateTime?,
        referenceTime: ZonedDateTime,
    ): ZonedDateTime {
        if (eventTime != null && eventTime.isAfter(referenceTime) && triggerTime.isBefore(referenceTime)) {
            return referenceTime.plusMinutes(1)
        }
        return normalizedFutureDate(triggerTime, referenceTime)
    }

    private fun atTime(date: LocalDate, hour: Int, minute: Int, zoneId: ZoneId): ZonedDateTime =
        LocalDateTime.of(date, LocalTime.of(hour, minute)).atZone(zoneId)

    private fun contextAround(range: IntRange, text: String): String {
        val start = max(0, range.first - 12)
        val endExclusive = minOf(text.length, range.last + 1 + 12)
        return text.substring(start, endExclusive)
    }

    private fun IntRange.intersects(other: IntRange): Boolean =
        first <= other.last && other.first <= last

    private fun containsAny(text: String, vararg needles: String): Boolean =
        needles.any { text.contains(it, ignoreCase = true) }

    private fun chineseNumber(text: String): Int? {
        val normalized = text
            .replace("两", "二")
            .replace("兩", "二")
            .replace("零", "0")
            .replace("〇", "0")
            .trim()
        normalized.toIntOrNull()?.let { return it }
        if (normalized == "半") return 0

        val digits = mapOf(
            '一' to 1,
            '二' to 2,
            '三' to 3,
            '四' to 4,
            '五' to 5,
            '六' to 6,
            '七' to 7,
            '八' to 8,
            '九' to 9,
        )
        if (normalized == "十") return 10
        if (normalized.startsWith("十")) return 10 + (normalized.drop(1).firstOrNull()?.let(digits::get) ?: 0)
        if ("十" in normalized) {
            val parts = normalized.split("十", limit = 2)
            val tens = parts[0].firstOrNull()?.let(digits::get) ?: 1
            val ones = parts.getOrNull(1)?.firstOrNull()?.let(digits::get) ?: 0
            return tens * 10 + ones
        }
        return normalized.singleOrNull()?.let(digits::get)
    }
}
