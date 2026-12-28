package com.example.lifemanager.ui.plan

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.lifemanager.domain.plan.Plan
import com.example.lifemanager.domain.plan.PlanTimeMode
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** Keep the same Shanghai wall time, elapsed duration, tags and all inactive historical fields. */
internal fun rescheduleDraft(plan: Plan, date: LocalDate): PlanDraft {
    require(!plan.isCompleted && !plan.isRepeating && plan.id > 0)
    val draft = PlanDraft(plan)
    fun move(time: Instant): Instant =
        date.atTime(time.atZone(planDisplayZone).toLocalTime()).atZone(planDisplayZone).toInstant()
    return when (plan.timeMode) {
        PlanTimeMode.TIMED -> {
            val start = move(plan.startAt!!)
            val end = start.plus(Duration.between(plan.startAt, plan.endAt!!))
            draft.copy(startAt = instantText(start, plan.timeZone), endAt = instantText(end, plan.timeZone))
        }
        PlanTimeMode.DEADLINE -> plan.dueAt?.let { draft.copy(dueAt = instantText(move(it), plan.timeZone)) }
            ?: draft.copy(dueDate = date.toString())
        PlanTimeMode.ALL_DAY -> draft.copy(allDayStart = date.toString(),
            allDayEnd = date.plusDays(ChronoUnit.DAYS.between(plan.allDayStartDate, plan.allDayEndDate)).toString())
        PlanTimeMode.NONE -> draft.copy(mode = PlanTimeMode.DEADLINE, dateOnly = true, dueDate = date.toString())
    }
}

@Composable
internal fun MovePlanDialog(plan: Plan, initial: LocalDate, dismiss: () -> Unit, open: (PlanDraft) -> Unit) {
    var selected by remember(plan, initial) { mutableStateOf(initial) }
    val monday = selected.minusDays(selected.dayOfWeek.value - 1L)
    val preview = remember(plan, selected) { runCatching {
        val draft = rescheduleDraft(plan, selected)
        draft to PlanDraftRules.build(draft)
    } }
    AlertDialog(onDismissRequest = dismiss, title = { Text("调整日期") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(plan.title, maxLines = 2)
            Text("原安排 · ${planTimeSummary(plan)}", style = MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton({ selected = selected.minusWeeks(1) }) { Text("上周") }
                TextButton({ selected = initial }) { Text("重置") }
                TextButton({ selected = selected.plusWeeks(1) }) { Text("下周") }
            }
            Text("拖动选择日期", style = MaterialTheme.typography.labelMedium)
            Slider((selected.dayOfWeek.value - 1).toFloat(), {
                selected = monday.plusDays(it.roundToInt().toLong())
            }, valueRange = 0f..6f, steps = 5, modifier = Modifier.semantics {
                contentDescription = "调整到 $selected，星期${"一二三四五六日"[selected.dayOfWeek.value - 1]}"
            })
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                for (i in 0L..6L) {
                    val day = monday.plusDays(i)
                    Text(day.dayOfMonth.toString(), color = if (day == selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            preview.onSuccess { Text("新安排 · ${planTimeSummary(it.second)}") }
                .onFailure { Text("无法直接调整，请在详情中编辑计划。") }
        }
    }, confirmButton = {
        TextButton({ preview.getOrNull()?.let { open(it.first) } }, enabled = preview.isSuccess) { Text("核对更改") }
    }, dismissButton = { TextButton(dismiss) { Text("取消") } })
}
