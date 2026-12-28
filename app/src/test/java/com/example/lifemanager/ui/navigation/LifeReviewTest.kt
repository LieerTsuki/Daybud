package com.example.lifemanager.ui.navigation

import com.example.lifemanager.domain.maintenance.DataGeneration
import com.example.lifemanager.domain.diary.DiaryEntry
import com.example.lifemanager.domain.model.*
import com.example.lifemanager.domain.plan.*
import com.example.lifemanager.ui.diary.*
import com.example.lifemanager.ui.habit.HabitUiState
import com.example.lifemanager.ui.plan.PlanUiState
import com.example.lifemanager.ui.subscription.SubscriptionUiState
import java.time.*
import org.junit.Test
import kotlin.test.*

class LifeReviewTest {
    @Test fun weeklyReviewIncludesOnlyEventsAlreadyRecordedInTheSameGeneration() {
        val today = LocalDate.of(2026, 1, 2)
        val first = LocalDate.of(2025, 12, 29)
        val token = DataGeneration(3)
        val now = Instant.parse("2025-12-28T16:00:00Z")
        val done = Plan(id = 1, title = "早起", timeZone = "Asia/Shanghai", createdAt = now,
            updatedAt = now, isCompleted = true, completedAt = now)
        val board = PlanUiState(token, rows = listOf(PlanListRow(done), PlanListRow(done.copy(id = 2,
            completedAt = now.minusMillis(1)))), today = today, isAvailable = true, isLoading = false)
        val habits = HabitUiState(generation = token, localTime = today.atStartOfDay(), isLoading = false,
            isAvailable = true, habits = listOf(Habit(2, "阅读", startDate = first)),
            records = listOf(HabitRecord(4, 2, first, now)))
        val sub = SubscriptionUiState(generation = token, isLoading = false, isAvailable = true,
            payments = listOf(SubscriptionPayment(subscriptionId = 1, amountMinor = 199, currency = "CNY", paidAt = first),
                SubscriptionPayment(subscriptionId = 1, amountMinor = 29, currency = "JPY", paidAt = first),
                SubscriptionPayment(subscriptionId = 1, amountMinor = 29, currency = "JPY", paidAt = today.plusDays(1))))
        val diary = DiaryUiState(DiaryStamp(token), listOf(DiaryEntry(1, today, "周记", "不导出正文", null,
            emptyList(), now, now, 1)), loading = false)
        val report = lifeReview(board, habits, sub, diary, ReviewPeriod.WEEK, 0)!!
        assertEquals(first, report.first)
        assertEquals(today, report.last)
        assertEquals(2, report.days.size)
        assertEquals(5, report.days.values.sumOf { it.size })
        assertEquals(listOf("¥1.99", "JPY 29"), report.paid)
        assertFalse(report.days.toString().contains("不导出正文"))
        assertNull(lifeReview(board, habits.copy(generation = DataGeneration(5)), sub, diary, ReviewPeriod.YEAR, 0))
        assertNull(lifeReview(board, habits, sub.copy(isMaintaining = true), diary, ReviewPeriod.YEAR, 0))
        assertEquals(366, ReviewPeriod.YEAR.range(LocalDate.of(2025, 1, 1), -1).let { (a,b) -> b.dayOfYear - a.dayOfYear + 1 })
    }
}
