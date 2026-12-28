package com.example.lifemanager.ui.habit

import android.app.Application
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import kotlin.test.assertTrue
import androidx.compose.runtime.CompositionLocalProvider
import com.example.lifemanager.ui.settings.LocalDateFormat
import com.example.lifemanager.domain.model.DateFormat
import androidx.lifecycle.viewModelScope
import com.example.lifemanager.domain.model.Habit
import com.example.lifemanager.domain.model.HabitFrequencyType
import com.example.lifemanager.domain.model.HabitRecord
import com.example.lifemanager.domain.repository.HabitRepository
import com.example.lifemanager.ui.theme.LifeManagerTheme
import com.example.lifemanager.ui.common.GenerationAccess
import com.example.lifemanager.ui.common.TestGenerations
import com.example.lifemanager.domain.maintenance.MaintenanceCoordinator
import com.example.lifemanager.domain.maintenance.MaintenanceState
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
@LooperMode(LooperMode.Mode.PAUSED)
class HabitScreenRegressionTest {
    @get:Rule val compose = createComposeRule()
    private var model: HabitViewModel? = null
    private val generations = TestGenerations()
    private val coordinator = MaintenanceCoordinator(generations)
    private val access = GenerationAccess(generations, coordinator)
    private val maintenanceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @After fun cleanup() { maintenanceScope.cancel(); model?.viewModelScope?.cancel() }

    @Test fun recentWeekConfirmsBackfillAndUndoForTheSelectedDay() {
        val today = LocalDate.now()
        val yesterday = today.minusDays(1)
        val repository = show(Habit(id = 1, name = "阅读", startDate = yesterday))
        (2L..6L).forEach {
            compose.onNodeWithContentDescription("阅读，${today.minusDays(it)}，非打卡日").assertIsNotEnabled()
        }
        compose.onNodeWithContentDescription("阅读，$today，应打卡，未完成").assertIsEnabled()
        compose.onNodeWithContentDescription("阅读，$yesterday，应打卡，未完成").performClick()
        assertTrue(repository.records.value.isEmpty())
        compose.onNodeWithText("确认补卡").performClick()
        compose.waitUntil(5000) {
            compose.waitForIdle()
            val state = model!!.uiState.value
            !state.isWorking && state.statistics?.totalCompleted == 1 && repository.records.value.singleOrNull()?.date == yesterday
        }
        compose.onNodeWithContentDescription("阅读，$yesterday，已打卡").performClick()
        compose.onNodeWithText("确认撤销").performClick()
        compose.waitUntil(5000) { repository.records.value.isEmpty() }
    }

    @Test fun monthlyBackfillUpdatesGrowthProfile() {
        val today = LocalDate.now()
        val date = today.minusDays(8)
        show(Habit(id = 1, name = "阅读", startDate = date))
        compose.onNodeWithText("统计").performClick()
        val stats = compose.onNodeWithContentDescription("打卡统计与林场")
        if (today.month != date.month) {
            stats.performScrollToNode(hasText("上月"))
            compose.onNodeWithText("上月").performClick()
            compose.waitUntil(5000) { compose.waitForIdle(); model!!.uiState.value.visibleMonth.month == date.month }
        }
        stats.performScrollToNode(hasContentDescription("$date，应打卡，未完成"))
        compose.onNodeWithContentDescription("$date，应打卡，未完成").performClick()
        compose.onNodeWithText("确认补卡").performClick()
        compose.waitUntil(5000) { compose.waitForIdle(); model!!.uiState.value.statistics?.longestStreak == 1 }
        stats.performScrollToNode(hasText("成长档案"))
        compose.onNodeWithText("累计打卡 1 天").assertExists()
    }

    @Test fun growthCurveDistinguishesAnEmptyMonthFromAnEarnedMilestone() {
        val today = LocalDate.now()
        val repository = show(Habit(id = 1, name = "阅读", startDate = today.minusDays(60)))
        compose.onNodeWithText("统计").performClick()
        val stats = compose.onNodeWithContentDescription("打卡统计与林场")
        stats.performScrollToNode(hasText("近 30 天暂无打卡记录"))
        compose.onNodeWithText("完成首次打卡，解锁第一枚成就").assertExists()
        repository.records.value = listOf(0L, 1L, 2L, 29L, 30L).map {
            HabitRecord(habitId = 1, date = today.minusDays(it), createdAt = Instant.EPOCH)
        }
        compose.waitUntil(5000) { compose.waitForIdle(); model!!.uiState.value.statistics?.totalCompleted == 5 }
        stats.performScrollToNode(hasContentDescription("近 30 天累计打卡 4 天"))
        compose.onNodeWithText("连续 3 天").assertExists()
    }

    @Test fun maintenanceDisablesCheckInWithoutHidingExistingRecords() {
        show(Habit(id = 1, name = "阅读", startDate = LocalDate.now()))
        maintenanceScope.launch { coordinator.withSession { awaitCancellation() } }
        compose.waitUntil(5000) { compose.waitForIdle(); coordinator.state.value == MaintenanceState.READY && model!!.uiState.value.isMaintaining }
        compose.onNodeWithContentDescription("打卡：阅读").assertIsNotEnabled()
        compose.onNodeWithContentDescription("阅读，${LocalDate.now()}，应打卡，未完成").assertIsNotEnabled()
        compose.onNodeWithText("正在维护数据，请稍后重试").assertExists()
    }

    @Test fun maintenanceDisablesSaveAndDeleteButKeepsOpenEditor() {
        val habit = Habit(id = 1, name = "阅读", startDate = LocalDate.now())
        show(habit)
        compose.runOnIdle { model!!.openEditor(habit) }
        maintenanceScope.launch { coordinator.withSession { awaitCancellation() } }
        compose.waitUntil(5000) { compose.waitForIdle(); model!!.uiState.value.isMaintaining }
        compose.onNodeWithText("编辑习惯").assertExists()
        compose.onNodeWithText("保存").assertIsNotEnabled()
        compose.onNodeWithText("删除").assertIsNotEnabled()
    }

    @Test fun futureHabitHasDisabledCheckInButton() {
        show(Habit(id = 1, name = "阅读", startDate = LocalDate.now().plusDays(2)))
        compose.onNodeWithContentDescription("打卡：阅读").assertIsNotEnabled()
    }

    @Test fun unselectedWeekdayHasDisabledCheckInButton() {
        show(Habit(id = 1, name = "阅读", startDate = LocalDate.now(), frequencyType = HabitFrequencyType.CUSTOM,
            customDaysOfWeek = setOf(LocalDate.now().plusDays(1).dayOfWeek)))
        compose.onNodeWithContentDescription("打卡：阅读").assertIsNotEnabled()
    }

    @Test fun preStartLegacyRecordStillHasEnabledUndoButton() {
        val legacy = HabitRecord(habitId = 1, date = LocalDate.now(), createdAt = Instant.EPOCH)
        val repository = show(Habit(id = 1, name = "阅读", startDate = LocalDate.now().plusDays(2)), listOf(legacy))
        val undo = compose.onNodeWithContentDescription("撤销打卡：阅读").assertIsEnabled()
        val addBounds = compose.onNodeWithContentDescription("添加习惯").assertHeightIsAtLeast(48.dp)
            .fetchSemanticsNode().boundsInRoot
        assertTrue(!addBounds.overlaps(undo.fetchSemanticsNode().boundsInRoot), "新增入口不能遮住撤销打卡")
        undo.performClick()
        compose.waitForIdle()
        assertTrue(!model!!.uiState.value.editor.isOpen, "撤销打卡不应打开习惯编辑器")
        compose.waitUntil(5000) { repository.records.value.isEmpty() }
        compose.onNodeWithContentDescription("打卡：阅读").assertIsNotEnabled()
    }

    @Test fun unselectedWeekdayLegacyRecordCanBeUndoneButNotRecreated() {
        val today = LocalDate.now()
        val legacy = HabitRecord(habitId = 1, date = today, createdAt = Instant.EPOCH)
        val repository = show(Habit(id = 1, name = "阅读", startDate = today,
            frequencyType = HabitFrequencyType.CUSTOM,
            customDaysOfWeek = setOf(today.plusDays(1).dayOfWeek)), listOf(legacy))
        compose.onNodeWithContentDescription("撤销打卡：阅读").assertIsEnabled().performClick()
        compose.waitUntil(5000) { repository.records.value.isEmpty() }
        compose.onNodeWithContentDescription("打卡：阅读").assertIsNotEnabled()
    }

    @Test fun habitStartDateButtonKeepsYearMonthDayDespiteLegacyPreference() {
        val habit = Habit(id = 1, name = "阅读", startDate = LocalDate.of(2026, 10, 2))
        val viewModel = HabitViewModel(ScreenRepository(habit, emptyList()), Dispatchers.IO, access)
        model = viewModel
        compose.setContent { LifeManagerTheme { CompositionLocalProvider(LocalDateFormat provides DateFormat.DMY) {
            HabitScreen(viewModel)
        } } }
        compose.waitUntil(5000) { compose.waitForIdle(); viewModel.uiState.value.cards.size == 1 }
        compose.runOnIdle { viewModel.openEditor(habit) }
        compose.onNodeWithContentDescription("习惯编辑表单").performScrollToNode(hasText("开始日期：2026-10-02"))
        compose.onNodeWithText("开始日期：2026-10-02").assertExists()
    }

    @Test fun calendarCellAccessibilityDateKeepsYearMonthDayDespiteLegacyPreference() {
        val today = LocalDate.now()
        val repository = ScreenRepository(Habit(id = 1, name = "阅读", startDate = today), emptyList())
        val viewModel = HabitViewModel(repository, Dispatchers.IO, access)
        model = viewModel
        compose.setContent { LifeManagerTheme { CompositionLocalProvider(LocalDateFormat provides DateFormat.DMY) {
            HabitScreen(viewModel)
        } } }
        compose.waitUntil(5000) { compose.waitForIdle(); viewModel.uiState.value.cards.size == 1 }
        compose.onNodeWithText("统计").performClick()
        val expected = today.toString()
        compose.onNodeWithContentDescription("打卡统计与林场").performScrollToNode(hasContentDescription("$expected，应打卡，未完成"))
        compose.onNodeWithContentDescription("$expected，应打卡，未完成").assertExists()
    }

    private fun show(habit: Habit, records: List<HabitRecord> = emptyList()): ScreenRepository {
        val repository = ScreenRepository(habit, records)
        val viewModel = HabitViewModel(repository, Dispatchers.IO, access)
        model = viewModel
        compose.setContent { LifeManagerTheme { HabitScreen(viewModel) } }
        compose.waitUntil(5000) { compose.waitForIdle(); viewModel.uiState.value.cards.size == 1 }
        compose.waitForIdle()
        return repository
    }

    // The calendar must pair its primary highlight with onPrimary, not inherited body text.
    @Test fun completedCalendarDayRetainsReadableContrastInLightTheme() = checkCompletedDayContrast(false)
    @Test fun completedCalendarDayRetainsReadableContrastInDarkTheme() = checkCompletedDayContrast(true)

    private fun checkCompletedDayContrast(dark: Boolean) {
        val today = LocalDate.now()
        val repository = ScreenRepository(Habit(id = 1, name = "阅读", startDate = today),
            listOf(HabitRecord(habitId = 1, date = today, createdAt = Instant.EPOCH)))
        val viewModel = HabitViewModel(repository, Dispatchers.IO, access)
        model = viewModel
        var background = Color.Unspecified
        compose.setContent { LifeManagerTheme(darkTheme = dark) {
            val primary = MaterialTheme.colorScheme.primary
            SideEffect { background = primary }
            HabitScreen(viewModel)
        } }
        compose.waitUntil(5000) { compose.waitForIdle(); viewModel.uiState.value.cards.size == 1 }
        compose.onNodeWithText("统计").performClick()
        compose.waitUntil(5000) { compose.waitForIdle(); viewModel.uiState.value.statistics != null }
        compose.onNodeWithContentDescription("打卡统计与林场").performScrollToNode(hasContentDescription("$today，已打卡"))
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNode(hasText(today.dayOfMonth.toString()) and
            hasAnyAncestor(hasContentDescription("$today，已打卡")), useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        assertTrue(layouts.isNotEmpty())
        layouts.forEach { layout ->
            val color = layout.layoutInput.style.color
            assertTrue(color != Color.Unspecified)
            val a = color.luminance()
            val b = background.luminance()
            assertTrue((maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f) >= 4.5f,
                "completed date numbers must have 4.5:1 contrast")
        }
    }

    private class ScreenRepository(habit: Habit, initialRecords: List<HabitRecord>) : HabitRepository {
        private val habits = MutableStateFlow(listOf(habit))
        val records = MutableStateFlow(initialRecords)
        override fun observeHabits() = habits
        override fun observeRecords(start: LocalDate, end: LocalDate) = records.map { it.filter { record -> record.date in start..end } }
        override suspend fun saveHabit(habit: Habit) = error("Not used by these check-in tests")
        override suspend fun deleteHabit(id: Long) = error("Not used by these check-in tests")
        override suspend fun toggleRecord(habitId: Long, date: LocalDate): Boolean {
            val existing = records.value.firstOrNull { it.habitId == habitId && it.date == date }
            records.value = if (existing != null) records.value - existing
                else records.value + HabitRecord(habitId = habitId, date = date, createdAt = Instant.EPOCH)
            return existing == null
        }
    }
}
