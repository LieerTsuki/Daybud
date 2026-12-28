package com.example.lifemanager.ui.habit

import androidx.lifecycle.viewModelScope
import com.example.lifemanager.domain.model.Habit
import com.example.lifemanager.domain.model.HabitFrequencyType
import com.example.lifemanager.domain.model.HabitRecord
import com.example.lifemanager.domain.repository.HabitRepository
import com.example.lifemanager.ui.common.testGenerationAccess
import java.time.Instant
import java.time.Clock
import java.time.ZoneId
import java.time.YearMonth
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class HabitViewModelTest {
    @Test fun rollingWeekCrossesMonthForEveryHabitAndDoesNotFollowCalendarNavigation() = runTest {
        val today = LocalDate.of(2027, 1, 2)
        val clock = Clock.fixed(Instant.parse("2027-01-01T16:05:00Z"), ZoneId.of("Asia/Shanghai"))
        val lastYear = LocalDate.of(2026, 12, 31)
        val habits = listOf(habit(1).copy(startDate = lastYear), habit(2).copy(startDate = today))
        val records = listOf(
            HabitRecord(habitId = 1, date = lastYear, createdAt = Instant.EPOCH),
            HabitRecord(habitId = 1, date = today.plusDays(1), createdAt = Instant.EPOCH),
            HabitRecord(habitId = 1, date = LocalDate.of(2024, 1, 1), createdAt = Instant.EPOCH),
        )
        withModel(FakeHabitRepository(habits, records), clock) { model ->
            val state = model.uiState.value
            assertEquals(YearMonth.of(2027, 1), state.visibleMonth)
            assertEquals(listOf(7, 7), state.cards.map { it.recentDays.size })
            assertEquals(LocalDate.of(2026, 12, 27), state.cards.first().recentDays.first().date)
            assertEquals(today, state.cards.first().recentDays.last().date)
            assertTrue(state.cards.first().recentDays[4].isCompleted)
            assertFalse(state.cards.last().recentDays[4].isExpected)
            assertFalse(state.cards.last().recentDays[4].isCompleted)
            assertEquals(2, state.statistics?.totalCompleted)
            assertEquals(lastYear, state.statistics?.lastCompleted)
            val curve = assertNotNull(state.statistics).growthCurve
            assertEquals(31, curve.size) // baseline plus 30 daily values
            assertEquals(listOf(0, 1, 1, 1), curve.takeLast(4))
            model.previousMonth()
            advanceUntilIdle()
            assertEquals(state.cards, model.uiState.value.cards)
            assertEquals(curve, model.uiState.value.statistics?.growthCurve)
            assertTrue(model.uiState.value.statistics!!.calendarDays.last().isCompleted)
        }
    }

    @Test fun futureUnscheduledAndStaleCheckInsAreRefused() = runTest {
        val today = LocalDate.of(2027, 1, 2)
        val clock = Clock.fixed(Instant.parse("2027-01-02T10:00:00Z"), ZoneId.of("UTC"))
        val habit = habit(1).copy(startDate = today.minusDays(7), frequencyType = HabitFrequencyType.CUSTOM,
            customDaysOfWeek = setOf(today.dayOfWeek, today.plusDays(1).dayOfWeek))
        withModel(FakeHabitRepository(listOf(habit)), clock) { model ->
            val token = model.uiState.value.generation
            model.toggleDate(1, HabitCalendarDay(today.plusDays(1), true, false), token)
            advanceUntilIdle()
            assertFalse(model.uiState.value.statistics!!.calendarDays[2].isCompleted)
            model.toggleDate(1, HabitCalendarDay(today.minusDays(1), true, false), token)
            advanceUntilIdle()
            assertEquals(0, model.uiState.value.statistics?.totalCompleted)
            val day = model.uiState.value.cards.single().recentDays.last()
            model.toggleDate(1, day, token)
            advanceUntilIdle()
            model.toggleDate(1, day, token)
            advanceUntilIdle()
            assertEquals(1, model.uiState.value.statistics?.totalCompleted)
        }
    }

    @Test
    fun `save rejects blank habit name`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        var viewModel: HabitViewModel? = null
        try {
            val model = HabitViewModel(FakeHabitRepository(), dispatcher, testGenerationAccess())
            viewModel = model
            advanceUntilIdle()

            model.openEditor()
            model.onNameChanged("  ")
            model.saveHabit()
            advanceUntilIdle()

            assertEquals("习惯名称不能为空", model.uiState.value.editor.validationMessage)
        } finally {
            viewModel?.viewModelScope?.cancel()
            advanceUntilIdle()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `toggle updates completed state from repository flow`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        var viewModel: HabitViewModel? = null
        try {
            val model = HabitViewModel(
                FakeHabitRepository(habits = listOf(habit(id = 1))),
                dispatcher,
                testGenerationAccess(),
            )
            viewModel = model
            advanceUntilIdle()

            model.toggleToday(1)
            advanceUntilIdle()

            assertTrue(model.uiState.value.cards.single().completedToday)
        } finally {
            viewModel?.viewModelScope?.cancel()
            advanceUntilIdle()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `today toggle rejects habit whose start date is in the future`() = runTest {
        withModel(FakeHabitRepository(listOf(habit(1).copy(startDate = LocalDate.now().plusDays(2))))) { model ->
            model.toggleToday(1)
            advanceUntilIdle()
            assertFalse(model.uiState.value.cards.single().completedToday)
            assertNotNull(model.uiState.value.errorMessage)
        }
    }

    @Test
    fun `today toggle rejects an unselected weekday`() = runTest {
        val otherDay = LocalDate.now().plusDays(1).dayOfWeek
        val custom = habit(1).copy(frequencyType = HabitFrequencyType.CUSTOM, customDaysOfWeek = setOf(otherDay))
        withModel(FakeHabitRepository(listOf(custom))) { model ->
            model.toggleToday(1)
            advanceUntilIdle()
            assertFalse(model.uiState.value.cards.single().completedToday)
            assertNotNull(model.uiState.value.errorMessage)
        }
    }

    @Test
    fun `existing pre start record remains visible and can be undone`() = runTest {
        val futureHabit = habit(1).copy(startDate = LocalDate.now().plusDays(2))
        val legacy = HabitRecord(habitId = 1, date = LocalDate.now(), createdAt = Instant.EPOCH)
        withModel(FakeHabitRepository(listOf(futureHabit), listOf(legacy))) { model ->
            assertTrue(model.uiState.value.cards.single().completedToday)
            model.toggleToday(1)
            advanceUntilIdle()
            assertFalse(model.uiState.value.cards.single().completedToday)
        }
    }

    private suspend fun kotlinx.coroutines.test.TestScope.withModel(
        repository: HabitRepository,
        clock: Clock = Clock.systemDefaultZone(),
        body: suspend (HabitViewModel) -> Unit,
    ) {
        val dispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(dispatcher)
        val model = HabitViewModel(repository, dispatcher, testGenerationAccess(), clock)
        try {
            advanceUntilIdle()
            body(model)
        } finally {
            model.viewModelScope.cancel()
            advanceUntilIdle()
            Dispatchers.resetMain()
        }
    }

    private class FakeHabitRepository(habits: List<Habit> = emptyList(), records: List<HabitRecord> = emptyList()) : HabitRepository {
        private val habitState = MutableStateFlow(habits)
        private val recordState = MutableStateFlow(records)

        override fun observeHabits(): Flow<List<Habit>> = habitState

        override fun observeRecords(start: LocalDate, end: LocalDate): Flow<List<HabitRecord>> =
            recordState.map { records -> records.filter { it.date in start..end } }

        override suspend fun saveHabit(habit: Habit): Long {
            val saved = habit.copy(id = if (habit.id == 0L) habitState.value.size + 1L else habit.id)
            habitState.value = habitState.value.filterNot { it.id == saved.id } + saved
            return saved.id
        }

        override suspend fun deleteHabit(id: Long) {
            habitState.value = habitState.value.filterNot { it.id == id }
            recordState.value = recordState.value.filterNot { it.habitId == id }
        }

        override suspend fun toggleRecord(habitId: Long, date: LocalDate): Boolean {
            val current = recordState.value
            val existing = current.firstOrNull { it.habitId == habitId && it.date == date }
            recordState.value = if (existing == null) {
                current + HabitRecord(habitId = habitId, date = date, createdAt = Instant.EPOCH)
            } else {
                current - existing
            }
            return existing == null
        }
    }

    private fun habit(id: Long) = Habit(
        id = id,
        name = "阅读",
        startDate = LocalDate.now().minusDays(7),
    )
}
