package com.example.lifemanager.domain.plan

import com.example.lifemanager.domain.model.ScheduleRepeatRule
import java.time.*
import kotlin.test.*
import org.junit.Test

class PlanAgendaVolumeTest {
    @Test fun weeklyVolumeKeepsTheCandidateLimitAndSkipsOnlyTheChosenSlots() {
        val monday = LocalDate.of(2026, 12, 28)
        val zone = ZoneId.of("Asia/Shanghai")
        val sample = Plan(title = "阅读", timeZone = zone.id, timeMode = PlanTimeMode.ALL_DAY,
            allDayStartDate = monday, allDayEndDate = monday, createdAt = Instant.EPOCH, updatedAt = Instant.EPOCH)
        val plans = (1L..1000L).map {
            sample.copy(id = it, repeatRule = if (it <= 200L) ScheduleRepeatRule.DAILY else ScheduleRepeatRule.NONE)
        }
        val exceptions = (1L..100L).associateWith { listOf(PlanException(it, monday, true)) }
        val start = System.nanoTime()
        val week = PlanCalendarQuery.select(plans, monday, PlanCalendarMode.WEEK, zone, exceptions, true)
        val elapsed = System.nanoTime() - start
        assertEquals(900, week.getValue(monday).size)
        assertEquals(2100, week.values.sumOf { it.size })
        assertEquals(200, week.getValue(monday.plusDays(6)).size)
        println("Synthetic agenda with 1000 plans and 100 exceptions, JVM ns = $elapsed")
        assertFailsWith<PlanExpansionLimitException> {
            PlanCalendarQuery.select(plans, monday, PlanCalendarMode.WEEK, zone, exceptions, true, maxCandidates = 2199)
        }
    }
}
