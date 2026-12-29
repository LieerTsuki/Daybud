package com.example.lifemanager.ui.growth

import com.example.lifemanager.domain.growth.*

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

@Composable
internal fun GrowthTicker(model: GrowthViewModel) {
    val state by model.uiState.collectAsStateWithLifecycle()
    val running = state.snapshot.activeFocus?.status == FocusStatus.RUNNING || (state.snapshot.restUntil ?: 0L) > 0
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(model, running, owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                model.tick()
                delay(if (running) 1000L else 30000L)
            }
        }
    }
}

@Composable
internal fun LinkPicker(label: String, options: Map<Long, String>, selected: Long?, change: (Long?) -> Unit) {
    if (options.isEmpty() && selected == null) return
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton({ expanded = true }, Modifier.fillMaxWidth()) {
            Text("$label · ${options[selected] ?: "未选择"}", maxLines = 2)
        }
        DropdownMenu(expanded, { expanded = false }, Modifier.heightIn(max = 260.dp)) {
            DropdownMenuItem({ Text("不关联") }, { change(null); expanded = false })
            options.forEach { (id, name) ->
                DropdownMenuItem({ Text(name, maxLines = 2) }, { change(id); expanded = false })
            }
        }
    }
}

internal fun formatSeconds(seconds: Long) = "%02d:%02d".format(seconds / 60, seconds % 60)

@Composable
internal fun FocusProgress(active: FocusSession) {
    val total = active.durationMinutes * 60
    Text(active.title, style = MaterialTheme.typography.titleMedium)
    Text("${if (active.status == FocusStatus.RUNNING) "剩余" else "已暂停"} · ${formatSeconds(total.toLong() - active.elapsedSeconds)}",
        style = MaterialTheme.typography.headlineMedium)
    LinearProgressIndicator({ active.elapsedSeconds.toFloat() / total }, Modifier.fillMaxWidth())
}

@Composable
internal fun FocusDialog(model: GrowthViewModel, links: GrowthLinks, initialPlan: Long?, close: () -> Unit) {
    val state by model.uiState.collectAsStateWithLifecycle()
    val active = state.snapshot.activeFocus
    val history = state.snapshot.focusHistory
    val today = remember(history, state.today) {
        history.filter { it.status == FocusStatus.COMPLETED && it.endDate(growthZone) == state.today }
    }
    var title by rememberSaveable { mutableStateOf(links.plans[initialPlan].orEmpty()) }
    var duration by rememberSaveable { mutableStateOf("25") }
    var plan by rememberSaveable { mutableStateOf(initialPlan) }
    var habit by rememberSaveable { mutableStateOf<Long?>(null) }
    val minutes = duration.toIntOrNull()
    AlertDialog(onDismissRequest = close, title = { Text("番茄专注") }, text = {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Text("今日完成 ${today.size} 次 · ${formatSeconds(today.sumOf { it.elapsedSeconds.toLong() })}",
                    style = MaterialTheme.typography.titleSmall)
                if (active == null && state.message?.contains("专注") == true)
                    Text(state.message.orEmpty(), color = MaterialTheme.colorScheme.primary)
            }
            if (state.readFailed) item { Text("本机记录读取失败，请稍后重试") }
            else if (state.restSeconds > 0) item {
                Text("休息中 · ${formatSeconds(state.restSeconds.toLong())}", style = MaterialTheme.typography.headlineMedium)
                TextButton({ model.rest(0) }) { Text("结束休息") }
            }
            else if (active != null) item {
                FocusProgress(active)
                TextButton({ model.finishFocus(cancelled = true) }) { Text("取消本次专注") }
            } else {
                item {
                    Row {
                        TextButton({ model.rest(5) }) { Text("休息 5 分钟") }
                        TextButton({ model.rest(15) }) { Text("休息 15 分钟") }
                    }
                }
                items(today.filter { it.generation == links.generation && it.habitId in links.pending }
                    .distinctBy { it.habitId }) { session ->
                    val id = session.habitId!!
                    OutlinedButton({ links.checkIn(id) }) { Text("同步打卡 · ${links.habits[id]}") }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("专注内容") }, singleLine = true)
                        Text("后台继续计时。完整专注可获 1 滴纪念林水滴。", style = MaterialTheme.typography.bodySmall)
                        LinkPicker("关联计划", links.plans, plan) { id ->
                            if (title.isBlank() || title == links.plans[plan]) title = links.plans[id].orEmpty()
                            plan = id
                        }
                        LinkPicker("关联习惯", links.habits, habit) { habit = it }
                        if (habit != null) Text("完成后可确认今日打卡，按习惯规则获得森林水滴。")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(25, 50, 90).forEach { value ->
                                FilterChip(minutes == value, { duration = value.toString() }, label = { Text("$value 分") })
                            }
                        }
                        OutlinedTextField(duration, { if (it.length <= 3 && it.all(Char::isDigit)) duration = it },
                            Modifier.fillMaxWidth(), label = { Text("时长（1–180 分钟）") }, singleLine = true,
                            isError = minutes == null || minutes !in 1..180,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    }
                }
            }
            if (history.isNotEmpty()) item {
                HorizontalDivider()
                Text("近七日专注 · 分钟", style = MaterialTheme.typography.titleSmall)
                val totals = remember(history, state.today) {
                    val groups = history.filter { it.status == FocusStatus.COMPLETED }.groupBy { it.endDate(growthZone) }
                    (6 downTo 0).map { index ->
                        val day = state.today.minusDays(index.toLong())
                        day to groups[day].orEmpty().sumOf { it.elapsedSeconds.toLong() }
                    }
                }
                val max = totals.maxOf { it.second }.coerceAtLeast(1L)
                totals.forEach { (day, seconds) ->
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text("${day.monthValue}/${day.dayOfMonth}", Modifier.width(58.dp))
                        LinearProgressIndicator({ seconds.toFloat() / max }, Modifier.weight(1f))
                        Text("  ${formatSeconds(seconds)}", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text("专注记录")
            }
            items(history.asReversed(), key = { it.id }) { session ->
                Text("${session.endDate(growthZone)} · ${session.title}")
                val outcome = if (session.status == FocusStatus.CANCELLED) "已取消" else "已完成"
                Text("$outcome · ${formatSeconds(session.elapsedSeconds.toLong())}", style = MaterialTheme.typography.bodySmall)
                if (session.generation == links.generation) {
                    links.plans[session.planId]?.let { Text("计划 · $it") }
                    links.habits[session.habitId]?.let { Text("习惯 · $it") }
                }
            }
        }
    }, confirmButton = {
        if (state.restSeconds > 0) return@AlertDialog
        if (active == null) {
            TextButton({
                model.startFocus(title, plan, minutes ?: return@TextButton, habit, links.generation)
            }, enabled = !state.readFailed && title.isNotBlank() && minutes != null && minutes in 1..180) { Text("开始") }
        } else Row {
            if (active.status == FocusStatus.RUNNING) TextButton(model::pauseFocus) { Text("暂停") }
            else TextButton(model::resumeFocus) { Text("继续") }
            TextButton({ model.finishFocus() }, enabled = active.elapsedSeconds > 0) { Text("完成") }
        }
    }, dismissButton = { TextButton(close) { Text("关闭") } })
}
