package com.example.lifemanager.ui.plan

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.lifemanager.domain.plan.*
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal enum class AgendaTab(val label: String) { DAY("今天"), WEEK("本周"), SEARCH("查找") }
internal data class AgendaResult(val days: Map<LocalDate, List<PlanListRow>> = emptyMap(),
    val matches: List<PlanListRow> = emptyList(), val error: String? = null)

@Composable
internal fun agendaResult(state: PlanUiState, tab: AgendaTab?, offset: Int, query: String): AgendaResult? {
    if (tab == null || !state.isAvailable || state.isMaintaining || state.isLoading) return null
    return key(state.generation, state.rows, state.exceptions, state.today, state.displayZone, tab, offset, query) {
        produceState<AgendaResult?>(null) {
            value = withContext(Dispatchers.Default) {
                if (tab == AgendaTab.SEARCH) {
                    val term = query.trim()
                    AgendaResult(matches = if (term.isBlank()) emptyList() else state.rows.filter { row ->
                        with(row.plan) {
                            (listOfNotNull(title, description, location, participants) + tagNames)
                                .any { it.contains(term, ignoreCase = true) }
                        }
                    })
                } else try {
                    val week = tab == AgendaTab.WEEK
                    val date = if (week) state.today.plusWeeks(offset.toLong()) else state.today.plusDays(offset.toLong())
                    val mode = if (week) PlanCalendarMode.WEEK else PlanCalendarMode.DAY
                    AgendaResult(PlanCalendarQuery.select(state.rows.map { it.plan }, date, mode, state.displayZone,
                        state.exceptions, includeCompleted = true))
                } catch (_: PlanExpansionLimitException) {
                    AgendaResult(error = "本期安排过多，无法完整展开，请缩小查看范围。")
                } catch (_: java.time.DateTimeException) {
                    AgendaResult(error = "日期超出可显示范围")
                }
            }
        }.value
    }
}

// Merge overlapping intervals before suggesting daytime gaps. Deadlines are points, not meetings.
internal fun availability(day: LocalDate, rows: List<PlanListRow>, zone: ZoneId): String {
    val busy = rows.filterNot { it.plan.isCompleted }.mapNotNull { it.occurrence?.time }
    if (busy.any { it is PlanOccurrenceTime.AllDay }) return "有全天安排"
    val start = day.atTime(8, 0).atZone(zone).toInstant()
    val end = day.atTime(20, 0).atZone(zone).toInstant()
    val formatter = DateTimeFormatter.ofPattern("HH:mm").withZone(zone)
    var cursor = start
    var latestEnd = day.atStartOfDay(zone).toInstant()
    var overlaps = false
    val gaps = mutableListOf<String>()
    fun gap(until: java.time.Instant) {
        if (until >= cursor.plusSeconds(1800)) gaps += "${formatter.format(cursor)}–${formatter.format(until)}"
    }
    for (range in busy.filterIsInstance<PlanOccurrenceTime.Timed>().sortedBy { it.start }) {
        if (maxOf(range.start, day.atStartOfDay(zone).toInstant()) < latestEnd) overlaps = true
        latestEnd = maxOf(latestEnd, range.end)
        gap(minOf(range.start, end))
        cursor = maxOf(cursor, range.end)
    }
    gap(end)
    return (if (overlaps) "时段重叠 · " else "") + if (gaps.isEmpty()) "白天没有半小时空档"
        else "空闲 " + gaps.joinToString("、")
}

internal fun LazyListScope.agendaContent(tab: AgendaTab, offset: Int, query: String, result: AgendaResult?,
    state: PlanUiState, move: (Int) -> Unit, search: (String) -> Unit, open: (Long) -> Unit,
    act: (PlanListRow) -> Unit, reschedule: (Plan) -> Unit, select: (List<Long>) -> Unit,
    onFocus: ((Long) -> Unit)?, todayContent: @Composable () -> Unit) {
    if (tab == AgendaTab.SEARCH) item {
        PlanInput("查找计划", query, true, hint = "输入计划名称、备注、地点、参与人或标签", onChange = search)
    } else item {
        val week = tab == AgendaTab.WEEK
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton({ move(offset - 1) }, Modifier.semantics { contentDescription = if (week) "上一周" else "上一天" }) {
                Text(if (week) "上周" else "前一天")
            }
            Text(if (week) "一周安排" else when (offset) {
                0 -> "今日安排"
                -1 -> "昨日安排"
                1 -> "明日预览"
                else -> "当天安排"
            }, style = MaterialTheme.typography.titleMedium)
            TextButton({ move(offset + 1) }, Modifier.semantics { contentDescription = if (week) "下一周" else "下一天" }) {
                Text(if (week) "下周" else "后一天")
            }
        }
    }
    if (result == null) {
        if (state.isAvailable && !state.isMaintaining) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        return
    }
    if (result.error != null) item { Text(result.error, color = MaterialTheme.colorScheme.error) }
    fun entries(rows: List<PlanListRow>, prefix: String) {
        items(rows, key = { "agenda-$prefix-${it.plan.id}-${it.occurrence?.occurrenceDate}" }) { row ->
            val plan = row.plan
            val done = plan.isCompleted
            val enabled = plan.id !in state.pendingIds && plan.id !in state.reminderFailures
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(done, { act(row) }, enabled = enabled, modifier = Modifier.semantics {
                        contentDescription = "安排 · ${if (done) "撤销完成" else "完成"} ${plan.title}"
                    })
                    Column(Modifier.weight(1f).clickable(enabled) { open(plan.id) }.padding(vertical = 10.dp)) {
                        Text(plan.title, color = if (done) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                            textDecoration = if (done) TextDecoration.LineThrough else null)
                        Text(planTimeSummary(row), style = MaterialTheme.typography.bodySmall)
                        if (!done && onFocus != null) {
                            TextButton({ onFocus(plan.id) }, enabled = enabled,
                                modifier = Modifier.semantics { contentDescription = "开始专注 · ${plan.title}" }) { Text("专注") }
                        }
                    }
                    if (!done && !plan.isRepeating) {
                        TextButton({ reschedule(plan) }, enabled = enabled) { Text("改期") }
                    }
                }
            }
        }
    }
    if (tab == AgendaTab.SEARCH && query.isNotBlank()) {
        item { Text("找到 ${result.matches.size} 项计划") }
        entries(result.matches, "search")
    }
    if (tab == AgendaTab.DAY && offset == 0) item(key = "today-priorities") { TodayPriorities(state, open, select) }
    result.days.forEach { (day, rows) ->
        item {
            Column {
                Text("$day · 周${"一二三四五六日"[day.dayOfWeek.value - 1]} · ${rows.size} 项",
                    style = MaterialTheme.typography.titleSmall)
                Text(remember(day, rows, state.displayZone) { availability(day, rows, state.displayZone) },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
        entries(rows, day.toString())
    }
    if (tab == AgendaTab.DAY && offset == 0) {
        item(key = "today-content") { todayContent() }
        val start = state.today.atStartOfDay(state.displayZone).toInstant()
        val overdue = state.rows.filter { PlanStatisticsRules.isOverdue(it.plan, start) }
        if (overdue.isNotEmpty()) {
            item { Text("往日未完成 · ${overdue.size} 项", style = MaterialTheme.typography.titleMedium) }
            entries(overdue, "overdue")
        }
    }
    item { HorizontalDivider() }
}
