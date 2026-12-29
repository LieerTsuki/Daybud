package com.example.lifemanager.ui.growth

import com.example.lifemanager.domain.growth.*

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableFloatStateOf
import com.example.lifemanager.platform.daysFrom
import java.time.LocalDate
import com.example.lifemanager.platform.lunarLabel
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import java.time.temporal.ChronoUnit

private enum class GrowthDialog { FOCUS, GOALS, LETTERS, ANNIVERSARIES }

internal data class GrowthLinks(
    val generation: Long,
    val plans: Map<Long, String>,
    val habits: Map<Long, String>,
    val diaries: Map<Long, String>,
    val pending: Set<Long>,
    val checkIn: (Long) -> Unit,
)

@Composable
internal fun GrowthToolsCard(model: GrowthViewModel, links: GrowthLinks, enabled: Boolean) {
    val state by model.uiState.collectAsStateWithLifecycle()
    var dialog by rememberSaveable { mutableStateOf<GrowthDialog?>(null) }
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("成长工具", modifier = Modifier.weight(1f), style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
                if (state.snapshot != GrowthSnapshot() && enabled)
                    DeleteAction("清空成长工具", "全部成长工具记录") { model.clearAll() }
            }
            Text("已纳入 V5 备份 · 书信本机加密", style = androidx.compose.material3.MaterialTheme.typography.labelMedium)
            if (state.readFailed) {
                Text("读取失败，已停止写入以保护原记录。")
                return@Column
            }
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                model.reminders(it)
            }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("专注、休息与日期提醒", Modifier.weight(1f))
                Switch(state.snapshot.reminders, { on ->
                    if (on && android.os.Build.VERSION.SDK_INT >= 33) permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    else model.reminders(on)
                }, enabled = enabled)
            }
            if (state.snapshot.reminders) Text("日期提醒为北京时间 09:00，系统省电可能延迟通知。", style = MaterialTheme.typography.bodySmall)
            if (state.restSeconds > 0) Text("休息中 · ${formatSeconds(state.restSeconds.toLong())}")
            state.snapshot.activeFocus?.let { FocusProgress(it) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ToolButton("番茄专注", { dialog = GrowthDialog.FOCUS }, enabled, Modifier.weight(1f))
                ToolButton("长期目标", { dialog = GrowthDialog.GOALS }, enabled, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ToolButton("未来书信", { dialog = GrowthDialog.LETTERS }, enabled, Modifier.weight(1f))
                ToolButton("纪念日倒数", { dialog = GrowthDialog.ANNIVERSARIES }, enabled, Modifier.weight(1f))
            }
            state.snapshot.goals.firstOrNull { !it.archived && it.progress < 100 }?.let { goal ->
                Text("目标进度 · ${goal.title} ${goal.progress}%", style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
            }
            val dueLetters = state.snapshot.letters.count { it.openDate <= state.today && it.openedAtMillis == null }
            val nextAnniversary = state.snapshot.anniversaries.filter { it.daysFrom(state.today) >= 0 }.minByOrNull { it.daysFrom(state.today) }
            if (dueLetters > 0) Text("有 $dueLetters 封未来书信可以打开")
            nextAnniversary?.let { Text("最近纪念日 · ${it.title} · ${it.daysFrom(state.today).dayLabel()}") }
            state.message?.let {
                Text(it, color = androidx.compose.material3.MaterialTheme.colorScheme.primary)
                TextButton(model::clearMessage) { Text("收起") }
            }
        }
    }
    if (state.readFailed) return
    when (dialog) {
        GrowthDialog.FOCUS -> FocusDialog(model, links, null) { dialog = null }
        GrowthDialog.GOALS -> GoalsDialog(state.snapshot.goals, links, enabled, model) { dialog = null }
        GrowthDialog.LETTERS -> LettersDialog(state.snapshot.letters, state.today, enabled, model) { dialog = null }
        GrowthDialog.ANNIVERSARIES -> AnniversaryDialog(state.snapshot.anniversaries, state.today, enabled, model) { dialog = null }
        null -> Unit
    }
}

@Composable
private fun ToolButton(label: String, onClick: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = modifier.heightIn(min = 48.dp)) { Text(label) }
}

@Composable
private fun DeleteAction(label: String, subject: String, remove: () -> Unit) {
    var confirm by rememberSaveable { mutableStateOf(false) }
    TextButton({ confirm = true }) { Text(label) }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("确认删除？") },
        text = { Text("将永久删除$subject，无法撤销。") },
        confirmButton = { TextButton({ confirm = false; remove() }) { Text("确认删除") } },
        dismissButton = { TextButton({ confirm = false }) { Text("取消") } })
}

@Composable
private fun GoalsDialog(goals: List<LongTermGoal>, links: GrowthLinks, enabled: Boolean, model: GrowthViewModel, close: () -> Unit) {
    var adding by rememberSaveable { mutableStateOf(goals.isEmpty()) }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var dateText by rememberSaveable { mutableStateOf("") }
    var archive by rememberSaveable { mutableStateOf(false) }
    var auto by rememberSaveable { mutableStateOf(false) }
    var steps by rememberSaveable { mutableStateOf("") }
    var plan by rememberSaveable { mutableStateOf<Long?>(null) }
    var habit by rememberSaveable { mutableStateOf<Long?>(null) }
    var diary by rememberSaveable { mutableStateOf<Long?>(null) }
    AlertDialog(onDismissRequest = close, title = { Text("长期目标") }, text = {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                TextButton({ archive = !archive }) {
                    Text(if (archive) "返回进行中" else "已归档 · ${goals.count { it.archived }}")
                }
            }
            items(goals.filter { it.archived == archive }, key = { it.id }) { goal ->
                Text(goal.title, style = androidx.compose.material3.MaterialTheme.typography.titleSmall)
                if (goal.description.isNotBlank()) Text(goal.description)
                goal.targetDate?.let { Text("目标日期 · $it") }
                if (goal.generation == links.generation) {
                    goal.planId?.let { Text("计划 · ${links.plans[it] ?: "暂无可用记录"}") }
                    goal.habitId?.let { Text("习惯 · ${links.habits[it] ?: "暂无可用记录"}") }
                    goal.diaryId?.let { Text("日记 · ${links.diaries[it] ?: "暂无可用记录"}") }
                } else if (goal.planId != null || goal.habitId != null || goal.diaryId != null) {
                    Text("业务数据已更换，原关联已失效")
                }
                if (goal.archived || goal.auto) {
                    Text("${if (goal.archived) "归档进度" else "跟随计划完成状态"} · ${goal.progress}%")
                } else if (goal.stages.isEmpty()) {
                    var progress by remember(goal.progress) { mutableFloatStateOf(goal.progress.toFloat()) }
                    Slider(progress, { progress = it }, valueRange = 0f..100f,
                        onValueChangeFinished = { model.setGoalProgress(goal.id, progress.toInt()) },
                        modifier = Modifier.semantics { contentDescription = "${goal.title}进度" })
                    Text("${progress.toInt()}%")
                } else {
                    goal.stages.forEachIndexed { index, stage ->
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            androidx.compose.material3.Checkbox(stage.done, { model.setStage(goal.id, index, it) },
                                Modifier.semantics { contentDescription = stage.name })
                            Text(stage.name)
                        }
                    }
                    LinearProgressIndicator({ goal.progress / 100f }, Modifier.fillMaxWidth())
                    Text("已完成 ${goal.progress}%")
                }
                TextButton({ model.archive(goal.id, !goal.archived) }) { Text(if (archive) "恢复目标" else "归档目标") }
                DeleteAction("删除目标", goal.title) { model.deleteGoal(goal.id) }
                HorizontalDivider()
            }
            item {
                if (archive) return@item
                if (!adding) TextButton({ adding = true }) { Text("＋新增长期目标") }
                else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("目标名称") }, singleLine = true)
                    TextField(description, { description = it }, Modifier.fillMaxWidth(), label = { Text("描述") }, minLines = 2)
                    TextField(steps, { steps = it }, Modifier.fillMaxWidth(), label = { Text("阶段，每行一个（可选）") }, minLines = 2)
                    Text("按勾选阶段计算进度，留空可手动调整。")
                    val valid = dateText.isBlank() || dateText.toLocalDateOrNull() != null
                    DateInput("目标日期（可选）", dateText, valid) { dateText = it }
                    LinkPicker("关联计划", links.plans, plan) { plan = it }
                    if (plan != null && steps.isBlank()) {
                        FilterChip(auto, { auto = !auto }, label = { Text("按计划完成状态自动计算") })
                    }
                    LinkPicker("关联习惯", links.habits, habit) { habit = it }
                    LinkPicker("关联日记", links.diaries, diary) { diary = it }
                    TextButton({
                        model.addGoal(title, description, dateText.toLocalDateOrNull(), steps, plan, habit, diary, links.generation, auto)
                        auto = false
                        title = ""; description = ""; dateText = ""; steps = ""
                        plan = null; habit = null; diary = null; adding = false
                    }, enabled = enabled && title.isNotBlank() && valid && steps.lines().size <= 500) { Text("保存目标") }
                }
            }
        }
    }, confirmButton = { TextButton(close) { Text("完成") } })
}

@Composable
private fun LettersDialog(letters: List<FutureLetter>, today: LocalDate, enabled: Boolean, model: GrowthViewModel, close: () -> Unit) {
    var adding by rememberSaveable { mutableStateOf(letters.isEmpty()) }
    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var dateText by rememberSaveable { mutableStateOf(today.plusMonths(1).toString()) }
    AlertDialog(onDismissRequest = close, title = { Text("给未来的自己写信") }, text = {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(letters, key = { it.id }) { letter ->
                val unlocked = letter.openDate <= today
                Text("${letter.title} · ${letter.openDate}", style = androidx.compose.material3.MaterialTheme.typography.titleSmall)
                when {
                    letter.openedAtMillis != null -> Text(letter.body)
                    unlocked -> TextButton({ model.openLetter(letter.id) }) { Text("打开这封信") }
                    else -> Text("还要等待 ${ChronoUnit.DAYS.between(today, letter.openDate)} 天")
                }
                DeleteAction("删除信件", letter.title) { model.deleteLetter(letter.id) }
                HorizontalDivider()
            }
            item {
                if (!adding) TextButton({ adding = true }) { Text("＋写一封信") }
                else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("信件标题") }, singleLine = true)
                    TextField(body, { body = it }, Modifier.fillMaxWidth(), label = { Text("写给未来的内容") }, minLines = 4)
                    val open = dateText.toLocalDateOrNull()
                    val valid = open != null && open > today
                    DateInput("开启日期", dateText, valid, "请输入今天之后的有效日期") { dateText = it }
                    Text("书信正文在本机加密，导出备份时为明文。")
                    TextButton({
                        if (open != null && model.addLetter(title, body, open)) {
                            title = ""; body = ""; adding = false
                        }
                    }, enabled = enabled && valid && title.isNotBlank() && body.isNotBlank()) { Text("封存信件") }
                }
            }
        }
    }, confirmButton = { TextButton(close) { Text("完成") } })
}

@Composable
private fun AnniversaryDialog(items: List<Anniversary>, today: LocalDate, enabled: Boolean, model: GrowthViewModel, close: () -> Unit) {
    var adding by rememberSaveable { mutableStateOf(items.isEmpty()) }
    var title by rememberSaveable { mutableStateOf("") }
    var dateText by rememberSaveable { mutableStateOf(today.toString()) }
    var note by rememberSaveable { mutableStateOf("") }
    var lunar by rememberSaveable { mutableStateOf(false) }
    var advance by rememberSaveable { mutableStateOf(0) }
    var color by rememberSaveable { mutableStateOf(0xFFDEF3E3.toInt()) }
    var hex by rememberSaveable { mutableStateOf("DEF3E3") }
    var yearly by rememberSaveable { mutableStateOf(true) }
    AlertDialog(onDismissRequest = close, title = { Text("纪念日倒数") }, text = {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items.sortedWith(compareBy({ it.daysFrom(today) < 0 }, { kotlin.math.abs(it.daysFrom(today)) })), key = { it.id }) { item ->
                val ink = if (android.graphics.Color.luminance(item.color) > 0.35f) Color.Black else Color.White
                Text(item.title, Modifier.fillMaxWidth().background(Color(item.color), RoundedCornerShape(14.dp)).padding(14.dp),
                    color = ink, style = MaterialTheme.typography.titleMedium)
                if (item.lunar) Text(lunarLabel(item.date))
                if (item.advance > 0) Text("提前 ${item.advance} 天提醒 · 需开启成长工具提醒")
                Text("${item.date} · ${if (item.yearly) "每年" else "一次性"} · ${item.daysFrom(today).dayLabel()}")
                if (item.note.isNotBlank()) Text(item.note)
                DeleteAction("删除纪念日", item.title) { model.deleteAnniversary(item.id) }
                HorizontalDivider()
            }
            item {
                if (!adding) TextButton({ adding = true }) { Text("＋添加纪念日") }
                else Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("纪念日名称") }, singleLine = true)
                    val date = dateText.toLocalDateOrNull()
                    DateInput("日期", dateText, date != null) { dateText = it }
                    TextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("备注") }, singleLine = true)
                    FilterChip(yearly, { yearly = !yearly }, label = { Text("每年重复") })
                    FilterChip(lunar, { lunar = !lunar }, label = { Text("按农历纪念") })
                    if (lunar && date != null) Text("所选公历日对应${lunarLabel(date)}。无闰月时取同名月，遇小月取月末。")
                    Text("提前提醒（天）")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0, 1, 3, 7).forEach { value ->
                            FilterChip(advance == value, { advance = value }, label = { Text("$value") })
                        }
                    }
                    TextField(hex, { value ->
                        hex = value.trim().removePrefix("#").take(6)
                        if (hex.matches(Regex("[A-Fa-f0-9]{6}"))) color = (0xFF000000L + hex.toLong(16)).toInt()
                    }, Modifier.fillMaxWidth(), label = { Text("背景色 · 六位十六进制") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("DEF3E3", "FFE2B5", "F9CED4", "CCDFFF").forEach { code ->
                            val shade = (0xFF000000L + code.toLong(16)).toInt()
                            FilterChip(color == shade, { color = shade; hex = code },
                                colors = FilterChipDefaults.filterChipColors(containerColor = Color(shade), selectedContainerColor = Color(shade)),
                                label = { Text(if (color == shade) "✓" else " ", color = Color.Black) },
                                modifier = Modifier.semantics { contentDescription = "选择背景色 $code" })
                        }
                    }
                    TextButton({
                        if (date != null) {
                            model.addAnniversary(title, date, yearly, note, lunar, advance, color)
                            title = ""; note = ""; adding = false
                        }
                    }, enabled = enabled && date != null && title.isNotBlank() && hex.matches(Regex("[A-Fa-f0-9]{6}"))) { Text("保存纪念日") }
                }
            }
        }
    }, confirmButton = { TextButton(close) { Text("完成") } })
}

private fun String.toLocalDateOrNull(): LocalDate? = runCatching { LocalDate.parse(trim()) }.getOrNull()?.takeIf { it.year in 1..9999 }

@Composable
private fun DateInput(label: String, value: String, valid: Boolean, error: String = "请输入有效日期", change: (String) -> Unit) {
    TextField(value, change, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true,
        isError = !valid, supportingText = { Text(if (valid) "yyyy-MM-dd" else "$error（yyyy-MM-dd）") })
}
