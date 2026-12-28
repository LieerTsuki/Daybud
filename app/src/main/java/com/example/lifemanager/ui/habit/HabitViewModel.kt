package com.example.lifemanager.ui.habit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lifemanager.di.IoDispatcher
import com.example.lifemanager.ui.common.GenerationAccess
import com.example.lifemanager.domain.maintenance.DataGeneration
import com.example.lifemanager.domain.maintenance.MaintenanceBusyException
import com.example.lifemanager.domain.maintenance.MaintenanceState
import com.example.lifemanager.domain.maintenance.StaleGenerationException
import com.example.lifemanager.domain.model.Habit
import com.example.lifemanager.domain.model.HabitFrequencyType
import com.example.lifemanager.domain.model.HabitRecord
import com.example.lifemanager.domain.model.HabitForest
import com.example.lifemanager.domain.model.TreeSpecies
import com.example.lifemanager.domain.repository.HabitRepository
import com.example.lifemanager.domain.usecase.HabitRules
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.Clock
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class HabitViewModel @Inject constructor(
    private val repository: HabitRepository,
    @param:IoDispatcher private val dispatcher: CoroutineDispatcher,
    private val access: GenerationAccess,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {
    private val localTime = MutableStateFlow(LocalDateTime.now(clock).truncatedTo(ChronoUnit.HOURS))
    private val visibleMonth = MutableStateFlow(YearMonth.from(localTime.value))
    private val state = MutableStateFlow(HabitUiState(localTime = localTime.value, visibleMonth = visibleMonth.value))
    val uiState = state.asStateFlow()
    private val completions = MutableSharedFlow<DataGeneration>(extraBufferCapacity = 1)
    val completedActions = completions.asSharedFlow()
    private var snapshot: Snapshot? = null // Only read/published on Main, never late-stamp emitted DTOs.

    init {
        viewModelScope.launch(dispatcher) {
            try {
                combine(access.generations.distinctUntilChanged(), access.maintenance, visibleMonth, localTime) { generation, phase, month, time ->
                    ReadContext(generation, phase, month, time)
                }.collectLatest { context ->
                    withContext(Dispatchers.Main.immediate) {
                        if (state.value.generation != null && state.value.generation != context.generation) invalidateSnapshot()
                        state.update { it.copy(isMaintaining = context.phase != MaintenanceState.IDLE) }
                    }
                    if (context.phase != MaintenanceState.IDLE) return@collectLatest
                    try {
                        // Observer emissions are invalidations, not values to tag with a newer generation.
                        // Count every historical check-in, including legacy rows before an edited start date.
                        val end = maxOf(context.time.toLocalDate(), context.month.atEndOfMonth())
                        combine(repository.observeHabits(), repository.observeRecords(LocalDate.MIN, end),
                            repository.observeForest()) { _, _, _ -> Unit }.collect {
                            access.read({
                                val habits = repository.observeHabits().first()
                                Snapshot(habits, repository.observeRecords(LocalDate.MIN, end).first(),
                                    repository.observeForest().first(), context.month, context.time)
                            }) { token, fresh ->
                                if (state.value.generation != null && state.value.generation != token) invalidateSnapshot()
                                snapshot = fresh
                                recompose(state.value.copy(generation = token, isAvailable = true, isLoading = false))
                            }
                        }
                    } catch (error: Exception) {
                        if (error is CancellationException) throw error
                        if (error !is MaintenanceBusyException && error !is StaleGenerationException) {
                            access.publishResult(context.generation) {
                                state.update { it.copy(isAvailable = false, isLoading = false, errorMessage = "读取习惯或打卡记录失败，请重新打开页面") }
                            }
                        }
                    }
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                withContext(Dispatchers.Main.immediate) {
                    state.update { it.copy(isAvailable = false, isLoading = false, errorMessage = "读取数据世代失败，请重新启动应用并检查数据") }
                }
            }
        }
    }

    fun refreshTime() {
        val now = LocalDateTime.now(clock).truncatedTo(ChronoUnit.HOURS)
        val previousMonth = YearMonth.from(localTime.value)
        if (visibleMonth.value == previousMonth) visibleMonth.value = YearMonth.from(now)
        localTime.value = now
    }

    fun selectTab(tab: HabitTab) {
        state.update { it.copy(selectedTab = tab) }
    }

    fun previousMonth() {
        visibleMonth.value = visibleMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        visibleMonth.value = visibleMonth.value.plusMonths(1)
    }

    fun selectStatsHabit(id: Long) {
        recompose(state.value.copy(selectedStatsHabitId = id))
    }

    fun openEditor(habit: Habit? = null, generation: DataGeneration? = uiState.value.generation) {
        if (state.value.editor.isSaving || state.value.isWorking || !state.value.isAvailable || generation != state.value.generation) return
        val token = eventToken(generation) ?: return
        if (habit != null && state.value.habits.none { it == habit }) return
        state.update { it.copy(editor = HabitEditorState(
            generation = token,
            isOpen = true,
            editingId = habit?.id,
            createdAt = habit?.createdAt,
            name = habit?.name.orEmpty(),
            iconKey = habit?.iconKey ?: TreeSpecies.PINE.key,
            species = habit?.let(TreeSpecies::fromHabit) ?: TreeSpecies.PINE,
            color = habit?.color ?: 0xFF00695C.toInt(),
            frequencyType = habit?.frequencyType ?: HabitFrequencyType.DAILY,
            frequencyValue = habit?.frequencyValue?.toString() ?: "1",
            customDaysOfWeek = habit?.customDaysOfWeek.orEmpty(),
            startDate = habit?.startDate ?: LocalDate.now(clock),
            note = habit?.note.orEmpty(),
        )) }
    }

    fun closeEditor(generation: DataGeneration? = state.value.editor.generation) {
        if (!state.value.editor.isSaving && state.value.editor.generation == generation) state.update { it.copy(editor = HabitEditorState()) }
    }

    fun onNameChanged(value: String, generation: DataGeneration? = state.value.editor.generation) = updateEditor(generation) { it.copy(name = value, validationMessage = null) }
    fun onSpeciesChanged(value: TreeSpecies, generation: DataGeneration? = state.value.editor.generation) = updateEditor(generation) { it.copy(iconKey = value.key, species = value) }
    fun onFrequencyChanged(value: HabitFrequencyType, generation: DataGeneration? = state.value.editor.generation) = updateEditor(generation) {
        it.copy(frequencyType = value, validationMessage = null)
    }
    fun onFrequencyValueChanged(value: String, generation: DataGeneration? = state.value.editor.generation) = updateEditor(generation) { it.copy(frequencyValue = value, validationMessage = null) }
    fun onCustomDayToggled(day: DayOfWeek, generation: DataGeneration? = state.value.editor.generation) = updateEditor(generation) {
        it.copy(customDaysOfWeek = it.customDaysOfWeek.toggle(day), validationMessage = null)
    }
    fun onStartDateChanged(value: LocalDate, generation: DataGeneration? = state.value.editor.generation) = updateEditor(generation) { it.copy(startDate = value) }
    fun onNoteChanged(value: String, generation: DataGeneration? = state.value.editor.generation) = updateEditor(generation) { it.copy(note = value) }

    fun saveHabit(generation: DataGeneration? = state.value.editor.generation) {
        val current = state.value.editor
        if (!current.isOpen || current.isSaving || state.value.isWorking || !state.value.isAvailable || generation != current.generation) return
        val token = eventToken(current.generation) ?: return
        val frequencyValue = current.frequencyValue.toIntOrNull() ?: 0
        HabitRules.validate(
            current.name,
            current.frequencyType,
            frequencyValue,
            current.customDaysOfWeek,
        )?.let { message ->
            updateEditor { it.copy(validationMessage = message) }
            return
        }
        val now = Instant.now(clock)
        val habit = Habit(
            id = current.editingId ?: 0,
            name = current.name,
            iconKey = current.iconKey,
            color = current.color,
            frequencyType = current.frequencyType,
            frequencyValue = frequencyValue,
            customDaysOfWeek = current.customDaysOfWeek,
            startDate = current.startDate,
            note = current.note,
            createdAt = current.createdAt ?: now,
            updatedAt = now,
        )
        updateEditor { it.copy(isSaving = true, validationMessage = null) }
        viewModelScope.launch(dispatcher) {
            try {
                access.run(token) {
                    if (current.editingId != null) require(repository.observeHabits().first().any { it.id == current.editingId }) { "习惯已删除，请重新打开页面" }
                    repository.saveHabit(habit)
                    withContext(Dispatchers.Main.immediate) {
                        state.update { it.copy(editor = HabitEditorState(), errorMessage = null) }
                    }
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                reportFailure(token, "保存习惯失败", error)
            } finally {
                withContext(NonCancellable + Dispatchers.Main.immediate) {
                    state.update { if (it.editor.generation == token) it.copy(editor = it.editor.copy(isSaving = false)) else it }
                }
            }
        }
    }

    fun deleteHabit(id: Long, generation: DataGeneration? = uiState.value.generation) {
        if (!state.value.isAvailable || state.value.editor.isSaving || state.value.isWorking || generation != state.value.generation) return
        val token = eventToken(generation) ?: return
        state.update { it.copy(isWorking = true) }
        viewModelScope.launch(dispatcher) {
            try {
                access.run(token) {
                    repository.deleteHabit(id)
                    withContext(Dispatchers.Main.immediate) {
                        recompose(state.value.copy(
                            selectedStatsHabitId = state.value.selectedStatsHabitId.takeUnless { it == id },
                            editor = state.value.editor.takeUnless { it.editingId == id } ?: HabitEditorState(),
                            errorMessage = null,
                        ))
                    }
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                reportFailure(token, "删除习惯失败", error)
            } finally {
                finishWork(token)
            }
        }
    }

    fun toggleToday(habitId: Long, generation: DataGeneration? = uiState.value.generation) {
        val today = LocalDate.now(clock)
        if (today != state.value.localTime.toLocalDate()) {
            refreshTime()
            return
        }
        val day = state.value.cards.firstOrNull { it.habit.id == habitId }?.recentDays?.lastOrNull() ?: return
        toggleDate(habitId, day, generation)
    }

    fun toggleDate(habitId: Long, day: HabitCalendarDay, generation: DataGeneration?) {
        val current = state.value
        if (!current.isAvailable || current.isWorking || current.isMaintaining || current.editor.isSaving || generation != current.generation) return
        val token = eventToken(generation) ?: return
        val date = day.date
        val habit = current.habits.firstOrNull { it.id == habitId } ?: return
        val existing = snapshot?.records?.firstOrNull { it.habitId == habitId && it.date == date }
        if (day.isCompleted != (existing != null)) return
        if (date > LocalDate.now(clock) || (existing == null && !HabitRules.isExpectedOn(habit, date))) {
            state.update { it.copy(errorMessage = "该日期不能补卡：习惯不存在、尚未开始或不是指定打卡日") }
            return
        }
        state.update { it.copy(errorMessage = null, isWorking = true) }
        viewModelScope.launch(dispatcher) {
            try {
                access.run(token) {
                    // Do not turn a delayed backfill confirmation into a deletion, or vice versa.
                    val latest = repository.observeRecords(date, date).first().firstOrNull { it.habitId == habitId && it.date == date }
                    check(latest == existing && date <= LocalDate.now(clock)) { "日期或打卡记录已变化，请重新选择" }
                    if (repository.toggleRecord(habitId, date)) completions.tryEmit(token)
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                reportFailure(token, "更新打卡失败", error)
            } finally {
                finishWork(token)
            }
        }
    }

    fun waterTree(treeId: Long, generation: DataGeneration? = uiState.value.generation) {
        val tree = state.value.forest.trees.firstOrNull { it.id == treeId } ?: return
        if (tree.isMature || (state.value.forest.availableDrops[tree.habitId] ?: 0) <= 0) return
        runForestAction(generation, "浇水失败") { token ->
            repository.waterTree(treeId)
            completions.tryEmit(token)
        }
    }

    fun plantTree(habitId: Long, generation: DataGeneration? = uiState.value.generation) {
        if (state.value.habits.none { it.id == habitId }) return
        val trees = state.value.forest.trees.filter { it.habitId == habitId }
        if (trees.any { !it.isMature }) return
        runForestAction(generation, "种树失败") { repository.plantTree(habitId) }
    }

    private fun runForestAction(generation: DataGeneration?, action: String, operation: suspend (DataGeneration) -> Unit) {
        if (!state.value.isAvailable || state.value.isWorking || state.value.editor.isSaving || generation != state.value.generation) return
        val token = eventToken(generation) ?: return
        state.update { it.copy(isWorking = true, errorMessage = null) }
        viewModelScope.launch(dispatcher) {
            try { access.run(token) { operation(token) } }
            catch (error: Exception) {
                if (error is CancellationException) throw error
                reportFailure(token, action, error)
            } finally { finishWork(token) }
        }
    }

    private suspend fun finishWork(token: DataGeneration) {
        withContext(NonCancellable + Dispatchers.Main.immediate) {
            state.update { if (it.generation == token) it.copy(isWorking = false) else it }
        }
    }

    private fun updateEditor(generation: DataGeneration? = state.value.editor.generation, transform: (HabitEditorState) -> HabitEditorState) {
        state.update { if (it.editor.isOpen && !it.editor.isSaving && it.editor.generation == generation) it.copy(editor = transform(it.editor)) else it }
    }

    private suspend fun reportFailure(token: DataGeneration, action: String, error: Exception) {
        if (error is StaleGenerationException) return
        try {
            access.publishResult(token) { state.update { it.copy(errorMessage = "$action：${error.message ?: "未知错误"}") } }
        } catch (unavailable: Exception) {
            if (unavailable is CancellationException) throw unavailable
            // Cannot validate an old result when the persisted generation is unreadable. Fail closed.
            withContext(Dispatchers.Main.immediate) {
                // Preserve the snapshot's last verified tag so a subsequent replacement still clears its draft.
                state.update { if (it.generation == token) it.copy(isAvailable = false, isLoading = false,
                    errorMessage = "读取数据世代失败，请重新启动应用并检查数据") else it }
            }
        }
    }

    private fun eventToken(generation: DataGeneration?): DataGeneration? = try {
        access.eventToken(generation)
    } catch (error: IllegalStateException) {
        state.update { it.copy(errorMessage = error.message) }
        null
    }

    private fun invalidateSnapshot() {
        snapshot = null
        state.update { it.copy(generation = null, habits = emptyList(), cards = emptyList(), records = emptyList(), statistics = null,
            forest = HabitForest(), isWorking = false,
            selectedStatsHabitId = null, editor = HabitEditorState(), errorMessage = null, isAvailable = false, isLoading = true) }
    }

    private fun recompose(controls: HabitUiState) {
        val data = snapshot ?: return
        state.value = composeState(data.habits, data.records, data.month, data.time, controls.selectedTab,
            controls.selectedStatsHabitId, controls.editor, controls.errorMessage).copy(
            generation = controls.generation, isMaintaining = controls.isMaintaining, isAvailable = controls.isAvailable,
            forest = data.forest, isWorking = controls.isWorking,
        )
    }

    private fun composeState(
        habitList: List<Habit>,
        recordList: List<HabitRecord>,
        month: YearMonth,
        time: LocalDateTime,
        tab: HabitTab,
        statsId: Long?,
        editorState: HabitEditorState,
        error: String?,
    ): HabitUiState {
        val today = time.toLocalDate()
        val byHabit = recordList.groupBy { it.habitId }
        val cards = habitList.map { habit ->
            val records = byHabit[habit.id].orEmpty().filter { it.date <= today }
            val dates = records.mapTo(mutableSetOf()) { it.date }
            val completedToday = today in dates
            HabitCard(
                habit = habit,
                completedToday = completedToday,
                canToggleToday = completedToday || HabitRules.isExpectedOn(habit, today),
                currentStreak = HabitRules.currentStreak(habit, records, today),
                progress = HabitRules.periodProgress(habit, records, today),
                recentDays = (6L downTo 0L).map { offset ->
                    val date = today.minusDays(offset)
                    HabitCalendarDay(date, HabitRules.isExpectedOn(habit, date), date in dates)
                },
                tree = snapshot?.forest?.trees?.filter { it.habitId == habit.id }?.let { trees ->
                    trees.firstOrNull { !it.isMature } ?: trees.lastOrNull()
                },
            )
        }
        val selectedHabit = habitList.firstOrNull { it.id == statsId } ?: habitList.firstOrNull()
        return HabitUiState(
            localTime = time,
            habits = habitList,
            records = recordList,
            cards = cards,
            selectedTab = tab,
            selectedStatsHabitId = selectedHabit?.id,
            statistics = selectedHabit?.let { habit -> statisticsFor(habit, byHabit[habit.id].orEmpty(), month, today) },
            visibleMonth = month,
            editor = editorState,
            errorMessage = error,
            isLoading = false,
        )
    }

    private fun statisticsFor(
        habit: Habit,
        records: List<HabitRecord>,
        month: YearMonth,
        today: LocalDate,
    ): HabitStatistics {
        val dates = records.mapTo(mutableSetOf()) { it.date }
        val history = records.filter { it.date <= today }
        val calendarDays = (1..month.lengthOfMonth()).map { day ->
            val date = month.atDay(day)
            HabitCalendarDay(date, HabitRules.isExpectedOn(habit, date), date in dates)
        }
        return HabitStatistics(
            habit = habit,
            currentStreak = HabitRules.currentStreak(habit, history, today),
            longestStreak = HabitRules.longestStreak(habit, history),
            periodProgress = HabitRules.periodProgress(habit, history, today),
            calendarDays = calendarDays,
            totalCompleted = dates.count { it <= today },
            growthCurve = (29L downTo 0L).runningFold(0) { total, offset ->
                total + if (today.minusDays(offset) in dates) 1 else 0
            },
            firstCompleted = history.minOfOrNull { it.date },
            lastCompleted = history.maxOfOrNull { it.date },
        )
    }

    private fun Set<DayOfWeek>.toggle(day: DayOfWeek): Set<DayOfWeek> =
        if (day in this) this - day else this + day

    private data class Snapshot(val habits: List<Habit>, val records: List<HabitRecord>, val forest: HabitForest, val month: YearMonth, val time: LocalDateTime)
    private data class ReadContext(val generation: DataGeneration, val phase: MaintenanceState, val month: YearMonth, val time: LocalDateTime)
}
