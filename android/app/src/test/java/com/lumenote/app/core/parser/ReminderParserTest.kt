package com.lumenote.app.core.parser

import com.lumenote.app.core.model.ReminderImportance
import com.lumenote.app.core.model.ReminderCategory
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ReminderParserTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val referenceTime = ZonedDateTime.of(2026, 7, 17, 10, 30, 0, 0, zone)

    @Test
    fun `tonight at twelve rolls to next day midnight`() {
        val result = ReminderParser.parse(
            "今晚12:00要提醒我看一个重要的球赛",
            referenceTime,
        )

        val expected = ZonedDateTime.of(2026, 7, 18, 0, 0, 0, 0, zone)
        assertEquals(expected, result.triggerTime)
        assertEquals(expected, result.eventTime)
        assertEquals(ReminderImportance.IMPORTANT, result.importance)
        assertEquals("重要球赛", result.title)
    }

    @Test
    fun `next saturday with one day noon lead uses friday noon`() {
        val result = ReminderParser.parse(
            "下周六有一个出差去南京提前一天的中午提醒我",
            referenceTime,
        )

        assertEquals(
            ZonedDateTime.of(2026, 7, 24, 12, 0, 0, 0, zone),
            result.triggerTime,
        )
        assertEquals(
            ZonedDateTime.of(2026, 7, 25, 9, 0, 0, 0, zone),
            result.eventTime,
        )
        assertEquals("南京出差", result.title)
        assertEquals(1_260, result.remindBeforeMinutes)
    }

    @Test
    fun `next week sunday aliases map to sunday`() {
        listOf("下周日提醒我休息", "下周天提醒我休息").forEach { input ->
            val result = ReminderParser.parse(input, referenceTime)
            assertEquals(
                ZonedDateTime.of(2026, 7, 26, 9, 0, 0, 0, zone),
                result.triggerTime,
            )
        }
    }

    @Test
    fun `period defaults match product rules`() {
        val cases = mapOf(
            "明天早上提醒我跑步" to 6,
            "明天中午提醒我吃饭" to 12,
            "明天晚上提醒我读书" to 18,
        )

        cases.forEach { (input, expectedHour) ->
            val result = ReminderParser.parse(input, referenceTime)
            assertEquals(expectedHour, result.triggerTime.hour)
            assertEquals(18, result.triggerTime.dayOfMonth)
        }
    }

    @Test
    fun `next month date and noon time create an important meeting`() {
        val result = ReminderParser.parse(
            "下个月15号的中午12点，提醒我开一个重要的会议。",
            referenceTime,
        )

        assertEquals(
            ZonedDateTime.of(2026, 8, 15, 12, 0, 0, 0, zone),
            result.triggerTime,
        )
        assertEquals(ReminderCategory.MEETING, result.category)
        assertEquals(ReminderImportance.IMPORTANT, result.importance)
        assertEquals("重要会议", result.title)
    }

    @Test
    fun `next month fifteenth at noon follows the next calendar month`() {
        val julyReference = ZonedDateTime.of(2026, 7, 23, 10, 30, 0, 0, zone)
        val result = ReminderParser.parse(
            "下个月15号的中午12点提醒我开会",
            julyReference,
        )

        assertEquals(
            ZonedDateTime.of(2026, 8, 15, 12, 0, 0, 0, zone),
            result.triggerTime,
        )
        assertEquals(ReminderCategory.MEETING, result.category)
    }

    @Test
    fun `raw text is preserved exactly after outer whitespace is removed`() {
        val input = "  明天上午提醒我提交报告  "
        val result = ReminderParser.parse(input, referenceTime)

        assertEquals("明天上午提醒我提交报告", result.rawText)
        assertNotNull(result.eventTime)
    }

    @Test
    fun `relative minutes are calculated from the current instant`() {
        listOf(5, 10, 15, 37).forEach { minutes ->
            val result = ReminderParser.parse(
                "${minutes}分钟后提醒我喝水",
                referenceTime,
            )

            assertEquals(referenceTime.plusMinutes(minutes.toLong()), result.triggerTime)
        }
    }

    @Test
    fun `traditional relative minutes and English relative minutes are supported`() {
        assertEquals(
            referenceTime.plusMinutes(10),
            ReminderParser.parse("10分鐘後提醒我開會", referenceTime).triggerTime,
        )
        assertEquals(
            referenceTime.plusMinutes(15),
            ReminderParser.parse("remind me to stretch in 15 minutes", referenceTime).triggerTime,
        )
    }

    @Test
    fun `classifies reminder intents into the complete category taxonomy`() {
        val cases = mapOf(
            "明天和客户开会" to ReminderCategory.MEETING,
            "下周去上海出差" to ReminderCategory.BUSINESS_TRIP,
            "周末采购办公用品" to ReminderCategory.SHOPPING,
            "明晚复习课程" to ReminderCategory.LEARNING,
            "今天洗衣服" to ReminderCategory.PERSONAL,
            "预约体检" to ReminderCategory.HEALTH,
            "更新季度预算表" to ReminderCategory.FINANCE,
            "领取干洗衣物" to ReminderCategory.PERSONAL,
            "准备明天的演示文稿" to ReminderCategory.WORK,
            "开始产品周会" to ReminderCategory.MEETING,
            "team meeting" to ReminderCategory.MEETING,
        )

        cases.forEach { (text, category) ->
            assertEquals(category, ReminderParser.classifyCategory(text))
        }
    }
}
