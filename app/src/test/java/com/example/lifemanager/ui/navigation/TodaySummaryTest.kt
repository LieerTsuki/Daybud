package com.example.lifemanager.ui.navigation

import com.example.lifemanager.domain.maintenance.DataGeneration
import com.example.lifemanager.domain.model.*
import com.example.lifemanager.domain.plan.*
import com.example.lifemanager.ui.habit.*
import com.example.lifemanager.ui.plan.PlanUiState
import com.example.lifemanager.ui.subscription.SubscriptionUiState
import java.time.*
import org.junit.Test
import kotlin.test.*

class TodaySummaryTest {
    @Test fun footprintsRequireSameGenerationAndActualEvents() {
        val day = LocalDate.of(2026, 2, 1)
        val token = DataGeneration(3)
        val now = Instant.parse("2026-01-31T16:00:00Z")
        val done = Plan(id = 1, title = "写作\n练习", timeZone = "Asia/Shanghai", createdAt = now,
            updatedAt = now, isCompleted = true, completedAt = now)
        val board = PlanUiState(token, rows = listOf(PlanListRow(done), PlanListRow(done.copy(id = 2,
            title = "昨天", completedAt = now.minusMillis(1)))), today = day, isAvailable = true, isLoading = false)
        val habits = HabitUiState(generation = token, localTime = day.atStartOfDay(), isLoading = false,
            isAvailable = true, cards = listOf(HabitCard(Habit(name = "晨跑", startDate = day), true, true, 1,
                HabitPeriodProgress(1, 1, true))))
        val payments = SubscriptionUiState(generation = token, isLoading = false, isAvailable = true,
            subscriptions = listOf(Subscription(1, "云盘", 999, "CNY", BillingCycle.MONTHLY, day, day,
                createdAt = now, updatedAt = now)),
            payments = listOf(SubscriptionPayment(subscriptionId = 1, amountMinor = 200, currency = "JPY", paidAt = day)))
        val lines = todayFootprints(day, token, board, habits, payments)!!
        assertEquals(listOf("完成计划 · 写作 练习", "打卡 · 晨跑", "已付款 · 云盘 JPY 200"), lines.lines())
        assertNull(todayFootprints(day, DataGeneration(4), board, habits, payments))
        assertNull(todayFootprints(day, token, board.copy(isMaintaining = true), habits.copy(isAvailable = false),
            payments.copy(payments = emptyList())))
    }
}
