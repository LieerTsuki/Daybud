package com.example.lifemanager.ui.growth

import com.example.lifemanager.domain.growth.*

import com.example.lifemanager.platform.daysFrom
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class GrowthViewModelTest {
    private val clock = object : Clock() {
        var time = Instant.parse("2028-02-28T15:58:00Z")
        override fun instant(): Instant = time
        override fun getZone() = growthZone
        override fun withZone(zone: ZoneId): Clock = fixed(time, zone)
        fun advance(seconds: Long) { time = time.plusSeconds(seconds) }
    }
    private val store = object : GrowthStore {
        var value = GrowthSnapshot()
        var writes = 0
        override fun load() = value
        override fun save(snapshot: GrowthSnapshot) { writes++; value = snapshot }
    }
    private val model = GrowthViewModel(store, clock)
    private val today = LocalDate.now(clock)

    @Test fun pauseRestartResumeExcludesIdleAndCompletesOnce() {
        model.startFocus("阅读", 11, 5, 22, 33)
        model.startFocus("另一个", null, 2)
        clock.advance(45)
        model.tick()
        assertEquals(1, store.writes)
        model.pauseFocus()
        clock.advance(120)
        val resumed = GrowthViewModel(store, clock)
        assertEquals(45, resumed.uiState.value.snapshot.activeFocus?.elapsedSeconds)
        resumed.resumeFocus()
        clock.advance(254)
        resumed.tick()
        assertEquals(299, resumed.uiState.value.snapshot.activeFocus?.elapsedSeconds)
        clock.advance(86401)
        val after = GrowthViewModel(store, clock)
        after.tick()
        after.finishFocus()
        assertNull(store.value.activeFocus)
        val item = store.value.focusHistory.single()
        assertEquals(11L, item.planId)
        assertEquals(22L, item.habitId)
        assertEquals(33L, item.generation)
        assertEquals(300, item.elapsedSeconds)
        assertEquals(FocusStatus.COMPLETED, item.status)
        assertEquals(today.plusDays(1), item.endDate(growthZone))
    }

    @Test fun cancellationAndEarlyFinishStoreActualTime() {
        model.startFocus("阅读", null, 25)
        clock.advance(15)
        model.finishFocus(true)
        model.startFocus("写作", null, 25)
        clock.advance(20)
        model.finishFocus()
        assertEquals(listOf(15, 20), store.value.focusHistory.map { it.elapsedSeconds })
        assertEquals(listOf(FocusStatus.CANCELLED, FocusStatus.COMPLETED), store.value.focusHistory.map { it.status })
    }

    @Test fun pauseAtDeadlineCompletesInstead() {
        model.startFocus("阅读", null, 1)
        clock.advance(60)
        model.pauseFocus()
        assertNull(store.value.activeFocus)
        assertEquals(FocusStatus.COMPLETED, store.value.focusHistory.single().status)
    }

    @Test fun goalStagesOwnProgressAndManualGoalsAreBounded() {
        model.addGoal("论文", "", today, " 阅读 \n\n写作", 1, 2, 3, 4)
        val id = store.value.goals.single().id
        model.setStage(id, 1, true)
        model.setGoalProgress(id, 90)
        assertEquals(50, store.value.goals.single().progress)
        model.setStage(id, 0, true)
        assertEquals(100, store.value.goals.single().progress)
        model.setStage(id, 1, false)
        assertEquals(50, store.value.goals.single().progress)
        val after = GrowthViewModel(store, clock)
        after.addGoal("书单", "", null)
        after.deleteGoal(id)
        after.setGoalProgress(store.value.goals.single().id, 250)
        assertEquals(100, store.value.goals.single().progress)
    }

    @Test fun letterOpensOnlyOnRequestAfterLocalMidnight() {
        assertFalse(model.addLetter("今天", "正文", today))
        assertTrue(model.addLetter("明天", "正文", today.plusDays(1)))
        val id = store.value.letters.single().id
        model.openLetter(id)
        assertNull(store.value.letters.single().openedAtMillis)
        clock.advance(120)
        model.tick()
        assertEquals(today.plusDays(1), model.uiState.value.today)
        assertNull(store.value.letters.single().openedAtMillis)
        model.openLetter(id)
        val first = clock.millis()
        clock.advance(5)
        model.openLetter(id)
        assertEquals(first, store.value.letters.single().openedAtMillis)
        model.deleteLetter(id)
        assertTrue(store.value.letters.isEmpty())
    }

    @Test fun anniversaryHandlesPastLeapYearsAndFutureFirstDate() {
        fun days(date: String, yearly: Boolean = true, now: String = "2027-02-28") =
            Anniversary(1, "旅行", LocalDate.parse(date), yearly, "", 0).daysFrom(LocalDate.parse(now))
        assertEquals(-1L, days("2027-02-27", false))
        assertEquals(0L, days("2024-02-29"))
        assertEquals(365L, days("2024-02-29", now = "2027-03-01"))
        assertEquals(366L, days("2028-02-29"))
        assertEquals(1L, days("2025-01-01", now = "2026-12-31"))
    }

    @Test fun independentClearRemovesAllGrowthData() {
        model.addAnniversary("毕业", today, false, "")
        model.addGoal("复习", "", null)
        model.addLetter("加油", "冲", today.plusMonths(1))
        model.startFocus("复习", null, 5)
        model.clearAll()
        assertEquals(GrowthSnapshot(), store.value)
    }

    @Test fun failureToReadNeverOverwritesLocalRecords() {
        val failed = GrowthViewModel(object : GrowthStore {
            override fun load(): GrowthSnapshot = error("damaged")
            override fun save(snapshot: GrowthSnapshot) = error("should not write")
        }, clock)
        assertTrue(failed.uiState.value.readFailed)
        failed.addGoal("测试", "", null)
        assertFalse(failed.addLetter("测试", "正文", today.plusDays(1)))
    }

    @Test fun onlyFullTomatoesFundWateringAndNeverDoubleSpend() {
        model.addLetter("信", "正文", today.plusDays(1))
        val tree = store.value.letters.single().id
        model.startFocus("学习", null, 1)
        clock.advance(59)
        model.finishFocus()
        assertEquals(0, store.value.drops)
        model.startFocus("学习", null, 1)
        clock.advance(60)
        model.tick()
        assertEquals(1, store.value.drops)
        model.water(tree)
        model.water(tree)
        assertEquals(0, store.value.drops)
        assertEquals(1, store.value.watering[tree])
    }

    @Test fun restCountsDownAcrossRestartAndCanBeCancelled() {
        model.rest(5)
        clock.advance(150)
        val resumed = GrowthViewModel(store, clock)
        assertEquals(150, resumed.uiState.value.restSeconds)
        resumed.startFocus("应被拒绝", null, 1)
        assertNull(store.value.activeFocus)
        clock.advance(151)
        resumed.tick()
        assertEquals(0, resumed.uiState.value.restSeconds)
        resumed.startFocus("继续", null, 1)
        assertNotNull(store.value.activeFocus)
        resumed.finishFocus(true)
        resumed.rest(15)
        resumed.rest(0)
        assertEquals(0, resumed.uiState.value.restSeconds)
    }

    @Test fun linkedGoalHonorsGenerationAndArchive() {
        model.addGoal("自动", "", null, planId = 9, generation = 4, auto = true)
        val goal = store.value.goals.single()
        model.syncPlans(3, mapOf(9L to true))
        assertTrue(store.value.trees.isEmpty())
        model.syncPlans(4, mapOf(9L to true))
        assertEquals(listOf(goal.id), store.value.trees)
        model.archive(goal.id, true)
        model.syncPlans(4, mapOf(9L to false))
        assertEquals(100, store.value.goals.single().progress)
        model.archive(goal.id, false)
        model.syncPlans(4, mapOf(9L to false))
        assertEquals(0, store.value.goals.single().progress)
    }
}
