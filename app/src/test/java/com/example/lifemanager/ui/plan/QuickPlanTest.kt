package com.example.lifemanager.ui.plan

import com.example.lifemanager.domain.model.ScheduleRepeatRule
import com.example.lifemanager.domain.plan.*
import java.time.*
import kotlin.test.*
import org.junit.Test

class QuickPlanTest {
    private val today = LocalDate.of(2026, 12, 31)
    private val base = Plan(title = "", timeZone = "Asia/Shanghai", createdAt = Instant.EPOCH, updatedAt = Instant.EPOCH)
    private fun parse(text: String) = PlanDraftRules.build(quickDraft(text, today, base))

    @Test fun relativeAndWeeklyTimes() {
        val call = parse("明天下午3点半 给妈妈打电话")
        assertEquals("给妈妈打电话", call.title)
        assertEquals(Instant.parse("2027-01-01T07:30:00Z"), call.startAt)
        assertEquals(call.startAt!!.plusSeconds(3600), call.endAt)
        assertEquals(LocalDate.of(2027, 1, 4), parse("下周一交稿").allDayStartDate)
        assertEquals(ScheduleRepeatRule.DAILY, parse("每天 09:15 复习").repeatRule)
        assertEquals(ScheduleRepeatRule.WEEKLY, parse("每周日晚上8点跑步").repeatRule)
        assertEquals(PlanTimeMode.NONE, parse("买3个苹果").timeMode)
        assertFailsWith<IllegalArgumentException> { parse("明天 25:00 起床") }
        assertFailsWith<IllegalArgumentException> { parse("明天") }
    }

    @Test fun agendaShowsOverlapsAndMergesNestedBusyTime() {
        val zone = ZoneId.of("Asia/Shanghai")
        fun slot(from: Int, to: Int, done: Boolean = false) = PlanListRow(base.copy(isCompleted = done),
            PlanOccurrence(1, today, PlanOccurrenceTime.Timed(today.atTime(from,0).atZone(zone).toInstant(),
                today.atTime(to,0).atZone(zone).toInstant())))
        val hint = availability(today, listOf(slot(9,12), slot(10,11), slot(12,13), slot(14,17,true)), zone)
        assertEquals("时段重叠 · 空闲 08:00–09:00、13:00–20:00", hint)
    }

    @Test fun movingALatePlanKeepsDurationAndInactiveMetadata() {
        val timed = parse("今天晚上11点整理").copy(id = 4, dueDate = today, location = "家")
        val moved = PlanDraftRules.build(rescheduleDraft(timed, today.plusDays(1)))
        assertEquals(timed.startAt!!.plusSeconds(86400), moved.startAt)
        assertEquals(timed.endAt!!.plusSeconds(86400), moved.endAt)
        assertEquals(timed.location, moved.location)
        assertEquals(today, moved.dueDate)
        val all = parse("今天报告").copy(id = 3, allDayEndDate = today.plusDays(3))
        assertEquals(today.plusDays(4), PlanDraftRules.build(rescheduleDraft(all, today.plusDays(1))).allDayEndDate)
        assertFailsWith<IllegalArgumentException> { rescheduleDraft(timed.copy(isCompleted = true), today) }
        assertFailsWith<IllegalArgumentException> { rescheduleDraft(timed.copy(repeatRule = ScheduleRepeatRule.DAILY), today) }
    }
}
