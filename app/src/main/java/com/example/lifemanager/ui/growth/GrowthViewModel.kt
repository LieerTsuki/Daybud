package com.example.lifemanager.ui.growth

import com.example.lifemanager.domain.growth.*

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GrowthUiState(
    val snapshot: GrowthSnapshot,
    val today: LocalDate,
    val message: String? = null,
    val readFailed: Boolean = false,
    val restSeconds: Int = 0,
)

internal val growthZone = ZoneId.of("Asia/Shanghai")

/** All actions, including foreground ticks, are dispatched on the UI thread. */
class GrowthViewModel(
    private val store: GrowthStore,
    private val clock: Clock = Clock.system(growthZone),
) : ViewModel() {
    private val state = MutableStateFlow(try {
        GrowthUiState(store.load(), LocalDate.now(clock))
    } catch (_: Exception) {
        GrowthUiState(GrowthSnapshot(), LocalDate.now(clock), readFailed = true)
    })
    val uiState: StateFlow<GrowthUiState> = state.asStateFlow()
    private val snapshot get() = state.value.snapshot
    private var lastId = with(snapshot) {
        listOfNotNull(focusHistory.maxOfOrNull { it.id }, activeFocus?.id, goals.maxOfOrNull { it.id },
            letters.maxOfOrNull { it.id }, anniversaries.maxOfOrNull { it.id }).maxOrNull() ?: 0L
    }

    init { tick() }

    fun tick() {
        val today = LocalDate.now(clock)
        if (state.value.today != today) state.value = state.value.copy(today = today)
        snapshot.restUntil?.takeIf { it > 0 }?.let {
            val seconds = ((it - clock.millis() + 999) / 1000L).coerceIn(0, 3600).toInt()
            state.value = state.value.copy(restSeconds = seconds)
            if (seconds == 0) save(snapshot.copy(restUntil = -it), "休息结束，可以开始下一次专注")
        }
        val active = snapshot.activeFocus ?: return
        if (active.status != FocusStatus.RUNNING) return
        val elapsed = ((clock.millis() - active.startedAtMillis) / 1000L)
            .coerceIn(active.elapsedSeconds.toLong(), active.durationMinutes * 60L).toInt()
        if (elapsed >= active.durationMinutes * 60) {
            record(active.copy(elapsedSeconds = elapsed), false, active.startedAtMillis + elapsed * 1000L)
        } else if (elapsed != active.elapsedSeconds) {
            // The persisted start instant is sufficient for recovery. Avoid a disk write per second.
            state.value = state.value.copy(snapshot = snapshot.copy(activeFocus = active.copy(elapsedSeconds = elapsed)))
        }
    }

    fun startFocus(title: String, planId: Long?, durationMinutes: Int, habitId: Long? = null, generation: Long? = null) {
        if (snapshot.activeFocus != null || (snapshot.restUntil ?: 0L) > 0L || title.isBlank() || durationMinutes !in 1..180) return
        val session = FocusSession(++lastId, title.trim(), planId, durationMinutes, clock.millis(), 0,
            FocusStatus.RUNNING, habitId, generation)
        save(snapshot.copy(activeFocus = session, restUntil = null), "专注已开始")
    }

    fun pauseFocus() {
        tick()
        val active = snapshot.activeFocus?.takeIf { it.status == FocusStatus.RUNNING } ?: return
        save(snapshot.copy(activeFocus = active.copy(status = FocusStatus.PAUSED)))
    }

    fun resumeFocus() {
        val active = snapshot.activeFocus?.takeIf { it.status == FocusStatus.PAUSED } ?: return
        save(snapshot.copy(activeFocus = active.copy(status = FocusStatus.RUNNING,
            startedAtMillis = clock.millis() - active.elapsedSeconds * 1000L)))
    }

    fun finishFocus(cancelled: Boolean = false) {
        tick()
        val active = snapshot.activeFocus ?: return
        record(active, cancelled || active.elapsedSeconds == 0, clock.millis())
    }

    private fun record(active: FocusSession, cancelled: Boolean, end: Long) {
        val ended = active.copy(endedAtMillis = end,
            rewarded = !cancelled && active.elapsedSeconds == active.durationMinutes * 60,
            status = if (cancelled) FocusStatus.CANCELLED else FocusStatus.COMPLETED)
        save(snapshot.copy(activeFocus = null, focusHistory = snapshot.focusHistory + ended),
            if (cancelled) "已取消本次专注" else if (ended.rewarded) "专注完成，获得 1 滴纪念林水滴" else "本次专注已记录")
    }

    fun addGoal(title: String, description: String, targetDate: LocalDate?, stages: String = "",
        planId: Long? = null, habitId: Long? = null, diaryId: Long? = null, generation: Long? = null, auto: Boolean = false) {
        if (title.isBlank()) return
        val steps = stages.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { GoalStage(it) }
        val goal = LongTermGoal(++lastId, title.trim(), description.trim(), targetDate, 0, clock.millis(),
            steps, planId, habitId, diaryId, generation, auto && planId != null && steps.isEmpty())
        save(snapshot.copy(goals = snapshot.goals + goal), "长期目标已保存")
    }

    fun setGoalProgress(id: Long, progress: Int) = changeGoal(id) {
        if (it.stages.isEmpty() && !it.auto) it.copy(progress = progress.coerceIn(0, 100)) else it
    }

    fun setStage(id: Long, index: Int, done: Boolean) = changeGoal(id) { goal ->
        if (index !in goal.stages.indices) return@changeGoal goal
        val steps = goal.stages.mapIndexed { i, stage -> if (i == index) stage.copy(done = done) else stage }
        goal.copy(stages = steps, progress = steps.count { it.done } * 100 / steps.size)
    }

    private fun changeGoal(id: Long, transform: (LongTermGoal) -> LongTermGoal) =
        save(snapshot.copy(goals = snapshot.goals.map { if (it.id == id) transform(it) else it }))

    fun archive(id: Long, archived: Boolean) = changeGoal(id) { it.copy(archived = archived) }
    fun syncPlans(generation: Long, plans: Map<Long, Boolean>) {
        save(snapshot.copy(goals = snapshot.goals.map { goal ->
            if (!goal.auto || goal.generation != generation || goal.archived) goal
            else plans[goal.planId]?.let { goal.copy(progress = if (it) 100 else 0) } ?: goal.copy(auto = false)
        }))
    }

    fun rest(minutes: Int) {
        if (minutes !in 0..60 || snapshot.activeFocus != null) return
        state.value = state.value.copy(restSeconds = minutes * 60)
        save(snapshot.copy(restUntil = if (minutes == 0) null else clock.millis() + minutes * 60000L))
        tick()
    }

    fun reminders(on: Boolean) = save(snapshot.copy(reminders = on))

    fun water(id: Long) {
        val count = snapshot.watering[id] ?: 0
        if (id in snapshot.trees && snapshot.drops > 0 && count < 20)
            save(snapshot.copy(watering = snapshot.watering + (id to count + 1)))
    }

    fun writeFailed() {
        state.value = state.value.copy(readFailed = true, message = "保存失败，请重新打开应用核对记录")
    }

    fun deleteGoal(id: Long) = save(snapshot.copy(watering = snapshot.watering - id, goals = snapshot.goals.filterNot { it.id == id }))

    fun addLetter(title: String, body: String, openDate: LocalDate): Boolean {
        if (title.isBlank() || body.isBlank() || openDate <= LocalDate.now(clock)) return false
        val letter = FutureLetter(++lastId, title.trim(), body.trim(), openDate, clock.millis(), null)
        return save(snapshot.copy(letters = snapshot.letters + letter), "未来书信已封存")
    }

    fun openLetter(id: Long) = save(snapshot.copy(letters = snapshot.letters.map {
        if (it.id == id && it.openedAtMillis == null && it.openDate <= LocalDate.now(clock))
            it.copy(openedAtMillis = clock.millis()) else it
    }))

    fun deleteLetter(id: Long) = save(snapshot.copy(watering = snapshot.watering - id, letters = snapshot.letters.filterNot { it.id == id }))

    fun addAnniversary(title: String, date: LocalDate, yearly: Boolean, note: String, lunar: Boolean = false, advance: Int = 0, color: Int = 0xFFDEF3E3.toInt()) {
        if (title.isBlank()) return
        val item = Anniversary(++lastId, title.trim(), date, yearly, note.trim(), clock.millis(), lunar, advance, color)
        save(snapshot.copy(anniversaries = snapshot.anniversaries + item), "纪念日已保存")
    }

    fun deleteAnniversary(id: Long) = save(snapshot.copy(anniversaries = snapshot.anniversaries.filterNot { it.id == id }))
    fun clearAll() = save(GrowthSnapshot(), "已清空成长工具")
    fun clearMessage() { state.value = state.value.copy(message = null) }

    private fun save(next: GrowthSnapshot, message: String? = null): Boolean {
        if (state.value.readFailed || next == snapshot) return false
        store.save(next)
        state.value = state.value.copy(snapshot = next, message = message)
        return true
    }

    class Factory(private val store: GrowthStore) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass == GrowthViewModel::class.java)
            return GrowthViewModel(store) as T
        }
    }
}
