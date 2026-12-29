package com.example.lifemanager.ui.habit

import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import com.example.lifemanager.domain.model.HabitFrequencyType
import com.example.lifemanager.domain.model.TreeSpecies
import java.time.DayOfWeek
import java.time.LocalDate
import com.example.lifemanager.ui.settings.displayDate
import java.time.YearMonth

@Composable
fun HabitScreen(viewModel: HabitViewModel = hiltViewModel()) {
    val owner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(owner, viewModel, haptics) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            launch {
                viewModel.completedActions.collect { token ->
                    val current = viewModel.uiState.value
                    if (current.generation == token && current.isAvailable && !current.isMaintaining) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
            }
            while (isActive) {
                viewModel.refreshTime()
                delay(60_000)
            }
        }
    }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val renderedGeneration = state.generation
    val editorGeneration = state.editor.generation
    HabitContent(
        state = state,
        onTabSelected = viewModel::selectTab,
        onOpenEditor = { viewModel.openEditor(it, renderedGeneration) },
        onCloseEditor = { viewModel.closeEditor(editorGeneration) },
        onToggleToday = { viewModel.toggleToday(it, renderedGeneration) },
        onToggleDate = { id, day -> viewModel.toggleDate(id, day, renderedGeneration) },
        onSelectStatsHabit = viewModel::selectStatsHabit,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onNameChanged = { viewModel.onNameChanged(it, editorGeneration) },
        onSpeciesChanged = { viewModel.onSpeciesChanged(it, editorGeneration) },
        onWaterTree = { viewModel.waterTree(it, renderedGeneration) },
        onPlantTree = { viewModel.plantTree(it, renderedGeneration) },
        onFrequencyChanged = { viewModel.onFrequencyChanged(it, editorGeneration) },
        onFrequencyValueChanged = { viewModel.onFrequencyValueChanged(it, editorGeneration) },
        onCustomDayToggled = { viewModel.onCustomDayToggled(it, editorGeneration) },
        onStartDateChanged = { viewModel.onStartDateChanged(it, editorGeneration) },
        onNoteChanged = { viewModel.onNoteChanged(it, editorGeneration) },
        onSave = { viewModel.saveHabit(editorGeneration) },
        onDelete = { viewModel.deleteHabit(it, editorGeneration) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitContent(
    state: HabitUiState,
    onTabSelected: (HabitTab) -> Unit,
    onOpenEditor: (com.example.lifemanager.domain.model.Habit?) -> Unit,
    onCloseEditor: () -> Unit,
    onToggleToday: (Long) -> Unit,
    onToggleDate: (Long, HabitCalendarDay) -> Unit,
    onSelectStatsHabit: (Long) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onNameChanged: (String) -> Unit,
    onSpeciesChanged: (TreeSpecies) -> Unit,
    onWaterTree: (Long) -> Unit,
    onPlantTree: (Long) -> Unit,
    onFrequencyChanged: (HabitFrequencyType) -> Unit,
    onFrequencyValueChanged: (String) -> Unit,
    onCustomDayToggled: (DayOfWeek) -> Unit,
    onStartDateChanged: (LocalDate) -> Unit,
    onNoteChanged: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: (Long) -> Unit,
) {
    val canWrite = state.isAvailable && !state.isMaintaining && !state.isWorking && !state.editor.isSaving
    val today = state.localTime.toLocalDate()
    var pending by remember(state.generation, canWrite, today) {
        mutableStateOf<Pair<Long, HabitCalendarDay>?>(null)
    }
    val chooseDay: (Long, HabitCalendarDay) -> Unit = { id, day -> pending = id to day }
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("打卡") }, actions = {
                if (state.selectedTab == HabitTab.TASKS && canWrite) {
                    Button(onClick = { onOpenEditor(null) },
                        modifier = Modifier.padding(end = 12.dp).heightIn(min = 48.dp)
                            .semantics { contentDescription = "添加习惯" }) {
                        Text("新增")
                    }
                }
            })
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (state.isMaintaining) Text("正在维护数据，请稍后重试", modifier = Modifier.padding(16.dp))
            TabRow(selectedTabIndex = state.selectedTab.ordinal) {
                HabitTab.entries.forEach { tab ->
                    Tab(
                        selected = state.selectedTab == tab,
                        onClick = { onTabSelected(tab) },
                        text = { Text(if (tab == HabitTab.TASKS) "任务" else "统计") },
                    )
                }
            }
            state.errorMessage?.let { message ->
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            when (state.selectedTab) {
                HabitTab.TASKS -> HabitTaskList(state.cards, canWrite, onOpenEditor, onToggleToday, chooseDay)
                HabitTab.STATS -> HabitStats(
                    state = state,
                    onSelectHabit = onSelectStatsHabit,
                    onPreviousMonth = onPreviousMonth,
                    onNextMonth = onNextMonth,
                    canWrite = canWrite,
                    onChooseDay = chooseDay,
                    onWaterTree = onWaterTree,
                    onPlantTree = onPlantTree,
                )
            }
        }
    }
    pending?.let { (id, day) ->
        val habit = state.habits.firstOrNull { it.id == id } ?: return@let
        val action = when {
            day.isCompleted -> "撤销"
            day.date == today -> "打卡"
            else -> "补卡"
        }
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("${habit.name} · $action") },
            text = {
                val consequence = if (day.isCompleted) "将收回这次打卡的水滴。如果已用于浇水，原树会退回一次成长。"
                    else "将获得 1 滴水，可在森林里手动浇给这个习惯的树。"
                Text("${displayDate(day.date)}\n$consequence")
            },
            confirmButton = {
                TextButton(onClick = { pending = null; onToggleDate(id, day) }, enabled = canWrite) { Text("确认$action") }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("取消") } },
        )
    }
    if (state.editor.isOpen) {
        HabitEditorDialog(
            editor = state.editor,
            canWrite = state.isAvailable && !state.isMaintaining && !state.isWorking,
            onClose = onCloseEditor,
            onNameChanged = onNameChanged,
            onSpeciesChanged = onSpeciesChanged,
            onFrequencyChanged = onFrequencyChanged,
            onFrequencyValueChanged = onFrequencyValueChanged,
            onCustomDayToggled = onCustomDayToggled,
            onStartDateChanged = onStartDateChanged,
            onNoteChanged = onNoteChanged,
            onSave = onSave,
            onDelete = onDelete,
        )
    }
}

@Composable
private fun HabitTaskList(
    cards: List<HabitCard>,
    canWrite: Boolean,
    onOpenEditor: (com.example.lifemanager.domain.model.Habit) -> Unit,
    onToggleToday: (Long) -> Unit,
    onChooseDay: (Long, HabitCalendarDay) -> Unit,
) {
    if (cards.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("还没有习惯，点击“新增”创建第一项打卡。", textAlign = TextAlign.Center)
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().semantics { contentDescription = "打卡任务" },
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("最近七天 · 点日期补卡或撤销", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(cards, key = { it.habit.id }) { card ->
            Card(onClick = { onOpenEditor(card.habit) }, enabled = canWrite) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TreeIllustration(card.tree?.species ?: TreeSpecies.fromHabit(card.habit), card.tree?.wateringCount ?: 0,
                        Modifier.size(68.dp))
                    Column(Modifier.weight(1f)) {
                        Text(card.habit.name, style = MaterialTheme.typography.titleMedium)
                        Text(frequencyLabel(card.habit.frequencyType, card.habit.frequencyValue))
                        Text("当前连续 ${card.currentStreak} 次 · ${card.progress.completed}/${card.progress.target}")
                    }
                }
                WeekHabitView(card, canWrite, onChooseDay)
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    Text("${(card.tree?.species ?: TreeSpecies.fromHabit(card.habit)).label} · ${growthLabel(card.tree?.wateringCount ?: 0)} · ${card.tree?.wateringCount ?: 0}/20",
                        modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(
                        onClick = { onToggleToday(card.habit.id) },
                        enabled = card.canToggleToday && canWrite,
                        modifier = Modifier.semantics {
                            contentDescription = if (card.completedToday) "撤销打卡：${card.habit.name}" else "打卡：${card.habit.name}"
                        },
                    ) { Text(if (card.completedToday) "撤销" else "打卡") }
                }
            }
        }
    }
}

@Composable
private fun HabitStats(
    state: HabitUiState,
    onSelectHabit: (Long) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    canWrite: Boolean,
    onChooseDay: (Long, HabitCalendarDay) -> Unit,
    onWaterTree: (Long) -> Unit,
    onPlantTree: (Long) -> Unit,
) {
    val statistics = state.statistics
    if (statistics == null) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
            item { com.example.lifemanager.ui.growth.MemorialForest(canWrite) }
            item { Text("创建习惯后即可查看打卡统计。", textAlign = TextAlign.Center) }
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().semantics { contentDescription = "打卡统计与林场" },
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        forestSection(state, onWaterTree, onPlantTree)
        item { com.example.lifemanager.ui.growth.MemorialForest(canWrite) }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(state.habits, key = { it.id }) { habit ->
                    FilterChip(
                        selected = habit.id == state.selectedStatsHabitId,
                        onClick = { onSelectHabit(habit.id) },
                        label = { Text(habit.name) },
                    )
                }
            }
        }
        item {
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${statistics.habit.name} 的统计", style = MaterialTheme.typography.titleMedium)
                    Text("当前连续：${statistics.currentStreak} 次")
                    Text("最长连续：${statistics.longestStreak} 次")
                    Text("当前周期：${statistics.periodProgress.completed}/${statistics.periodProgress.target}")
                }
            }
        }
        val trees = state.forest.trees.filter { it.habitId == statistics.habit.id }.sortedBy { it.id }
        item {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("成长档案", style = MaterialTheme.typography.titleMedium)
                    Text("累计打卡 ${statistics.totalCompleted} 天")
                    statistics.firstCompleted?.let { Text("首次打卡  ${displayDate(it)}") }
                    statistics.lastCompleted?.let { Text("最近打卡  ${displayDate(it)}") }
                    Text("浇水 ${trees.sumOf { it.wateringCount }} 次 · 已长成 ${trees.count { it.isMature }} 棵")
                    Text("可用水滴 ${state.forest.availableDrops[statistics.habit.id] ?: 0} 滴")
                    GrowthChart(statistics, state.localTime.toLocalDate(), trees)
                    if (trees.isNotEmpty()) LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(trees.size, key = { trees[it].id }) { index ->
                            val tree = trees[index]
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                TreeIllustration(tree.species, tree.wateringCount, Modifier.size(60.dp))
                                Text("第${index + 1}棵 · ${tree.species.label}", style = MaterialTheme.typography.labelLarge)
                                Text("${growthLabel(tree.wateringCount)} · ${tree.wateringCount}/20", style = MaterialTheme.typography.bodySmall)
                                Text("${displayDate(tree.plantedAt)} 种下", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
        item {
            MonthCalendar(
                today = state.localTime.toLocalDate(),
                canWrite = canWrite,
                month = state.visibleMonth,
                days = statistics.calendarDays,
                onPrevious = onPreviousMonth,
                onNext = onNextMonth,
                onChooseDay = { onChooseDay(statistics.habit.id, it) },
            )
        }
    }
}

@Composable
private fun MonthCalendar(
    today: LocalDate,
    canWrite: Boolean,
    month: YearMonth,
    days: List<HabitCalendarDay>,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onChooseDay: (HabitCalendarDay) -> Unit,
) {
    Card {
        Column(Modifier.padding(16.dp)) {
            Text("点日期补卡或撤销", style = MaterialTheme.typography.labelLarge)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onPrevious) { Text("上月") }
                Text("${month.year}年${month.monthValue}月", modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                TextButton(onClick = onNext) { Text("下月") }
            }
            Row(Modifier.fillMaxWidth()) {
                listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
                    Text(label, Modifier.weight(1f), textAlign = TextAlign.Center)
                }
            }
            val blanks = List(month.atDay(1).dayOfWeek.value - 1) { null }
            (blanks + days).chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        if (day == null) Spacer(Modifier.weight(1f).height(44.dp))
                        else CalendarDay(day, today, canWrite, onChooseDay)
                    }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f).height(44.dp)) }
                }
            }
        }
    }
}

@Composable
private fun RowScope.CalendarDay(
    day: HabitCalendarDay, today: LocalDate, canWrite: Boolean, onChooseDay: (HabitCalendarDay) -> Unit,
    habitName: String? = null,
) {
    val eligible = day.isExpected && day.date <= today
    val background = when {
        day.isCompleted -> MaterialTheme.colorScheme.primary
        eligible -> MaterialTheme.colorScheme.secondaryContainer
        else -> Color.Transparent
    }
    val foreground = when {
        day.isCompleted -> MaterialTheme.colorScheme.onPrimary
        eligible -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val status = when {
        day.isCompleted -> "已打卡"
        day.date > today -> "尚未到达"
        day.isExpected -> "应打卡，未完成"
        else -> "非打卡日"
    }
    val label = (habitName?.let { "$it，" } ?: "") + "${displayDate(day.date)}，$status"
    Column(
        modifier = Modifier.weight(1f)
            .clickable(enabled = canWrite && day.date <= today && (eligible || day.isCompleted), role = Role.Button) { onChooseDay(day) }
            .padding(2.dp).background(background, RoundedCornerShape(10.dp)).padding(vertical = 6.dp)
            .semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (habitName != null) {
            val weekday = "一二三四五六日"[day.date.dayOfWeek.value - 1].toString()
            Text(if (day.date == today) "今" else weekday, color = foreground, style = MaterialTheme.typography.labelSmall)
        }
        Text(day.date.dayOfMonth.toString(), color = foreground, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun WeekHabitView(card: HabitCard, canWrite: Boolean, onChooseDay: (Long, HabitCalendarDay) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        card.recentDays.forEach { day ->
            CalendarDay(day, card.recentDays.last().date, canWrite, { onChooseDay(card.habit.id, it) }, card.habit.name)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitEditorDialog(
    editor: HabitEditorState,
    canWrite: Boolean,
    onClose: () -> Unit,
    onNameChanged: (String) -> Unit,
    onSpeciesChanged: (TreeSpecies) -> Unit,
    onFrequencyChanged: (HabitFrequencyType) -> Unit,
    onFrequencyValueChanged: (String) -> Unit,
    onCustomDayToggled: (DayOfWeek) -> Unit,
    onStartDateChanged: (LocalDate) -> Unit,
    onNoteChanged: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: (Long) -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember(editor.editingId, editor.generation) { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (editor.editingId == null) "新建习惯" else "编辑习惯") },
        text = {
            LazyColumn(modifier = Modifier.semantics { contentDescription = "习惯编辑表单" }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { OutlinedTextField(editor.name, onNameChanged, label = { Text("名称") }, modifier = Modifier.fillMaxWidth(), isError = editor.validationMessage != null) }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("选择一棵树", style = MaterialTheme.typography.titleSmall)
                        TreeSpecies.entries.chunked(3).forEach { speciesRow ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                speciesRow.forEach { species ->
                                    SpeciesOption(species, editor.species == species,
                                        canWrite && !editor.isSaving, { onSpeciesChanged(species) }, Modifier.weight(1f))
                                }
                            }
                        }
                        Text("未长成的树随选择更新，成树永久保留。", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(HabitFrequencyType.entries) { type ->
                            FilterChip(selected = editor.frequencyType == type, onClick = { onFrequencyChanged(type) }, label = { Text(frequencyLabel(type, 1)) })
                        }
                    }
                }
                if (editor.frequencyType == HabitFrequencyType.WEEKLY || editor.frequencyType == HabitFrequencyType.MONTHLY) {
                    item { OutlinedTextField(editor.frequencyValue, onFrequencyValueChanged, label = { Text("目标次数") }, modifier = Modifier.fillMaxWidth()) }
                }
                if (editor.frequencyType == HabitFrequencyType.CUSTOM) {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            DayOfWeek.entries.forEach { day ->
                                FilterChip(selected = day in editor.customDaysOfWeek, onClick = { onCustomDayToggled(day) }, label = { Text(day.value.toString()) })
                            }
                        }
                    }
                }
                item { OutlinedButton(onClick = { showDatePicker = true }) { Text("开始日期：${displayDate(editor.startDate)}") } }
                item { OutlinedTextField(editor.note, onNoteChanged, label = { Text("备注（可选）") }, modifier = Modifier.fillMaxWidth()) }
                editor.validationMessage?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error) } }
            }
        },
        confirmButton = { Button(onClick = onSave, enabled = canWrite && !editor.isSaving) { Text("保存") } },
        dismissButton = {
            Row {
                if (editor.editingId != null) TextButton(onClick = { showDeleteConfirmation = true }, enabled = canWrite && !editor.isSaving) { Text("删除") }
                TextButton(onClick = onClose, enabled = !editor.isSaving) { Text("取消") }
            }
        },
    )
    if (showDeleteConfirmation && editor.editingId != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("删除这个习惯？") },
            text = { Text("将删除“${editor.name}”的全部打卡记录、水滴和林场树木。此操作无法撤销。") },
            confirmButton = { TextButton(onClick = { showDeleteConfirmation = false; onDelete(editor.editingId) },
                enabled = canWrite && !editor.isSaving) { Text("确认删除") } },
            dismissButton = { TextButton(onClick = { showDeleteConfirmation = false }) { Text("取消") } },
        )
    }
    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = editor.startDate.toEpochDay() * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { onStartDateChanged(LocalDate.ofEpochDay(it / 86_400_000L)) }
                    showDatePicker = false
                }) { Text("确定") }
            },
        ) { DatePicker(state = pickerState) }
    }
}

@Composable
private fun SpeciesOption(species: TreeSpecies, selected: Boolean, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Surface(
        modifier = modifier.selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = "选择树种：${species.label}" },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            TreeIllustration(species, 20, Modifier.size(48.dp))
            Text(species.label, style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
        }
    }
}

private fun frequencyLabel(type: HabitFrequencyType, value: Int): String = when (type) {
    HabitFrequencyType.DAILY -> "每天"
    HabitFrequencyType.WEEKLY -> "每周 ${value} 次"
    HabitFrequencyType.MONTHLY -> "每月 ${value} 次"
    HabitFrequencyType.CUSTOM -> "自定义星期"
}
