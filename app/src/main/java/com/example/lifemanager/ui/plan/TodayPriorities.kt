package com.example.lifemanager.ui.plan

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun TodayPriorities(state: PlanUiState, open: (Long) -> Unit, select: (List<Long>) -> Unit) {
    val date = state.today.toString()
    val generation = state.generation?.value
    key(date, generation) {
        var editing by remember { mutableStateOf(false) }
        val byId = remember(state.rows) { state.rows.associateBy { it.plan.id } }
        val choices = state.todayPriorities.mapNotNull(byId::get)
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("今日三件事", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    TextButton({ editing = true }) { Text("选择 ${choices.size}/3") }
                }
                choices.forEachIndexed { index, row ->
                    TextButton({ open(row.plan.id) }) {
                        Text("${index + 1}. ${row.plan.title}" + if (row.plan.isCompleted) " · 已完成" else "")
                    }
                }
                if (choices.isEmpty()) Text("挑出今天想优先做的事，选择保留在本次会话。", style = MaterialTheme.typography.bodySmall)
            }
        }
        if (editing) {
            var draft by remember { mutableStateOf(choices.map { it.plan.id }) }
            val candidates = state.rows.filter { !it.plan.isCompleted || it.plan.id in draft }
            AlertDialog(onDismissRequest = { editing = false }, title = { Text("今日优先 · ${draft.size}/3") }, text = {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
                    if (candidates.isEmpty()) item { Text("没有待选计划") }
                    items(candidates, key = { it.plan.id }) { row ->
                        val id = row.plan.id
                        val selected = id in draft
                        val enabled = selected || draft.size < 3
                        Row(Modifier.fillMaxWidth().toggleable(selected, enabled) {
                            draft = if (it) draft + id else draft - id
                        }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(selected, null, enabled = enabled)
                            Column(Modifier.padding(8.dp)) {
                                Text(row.plan.title)
                                Text(planTimeSummary(row), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }, confirmButton = { TextButton({ select(draft); editing = false }) { Text("确定") } },
                dismissButton = { TextButton({ editing = false }) { Text("取消") } })
        }
    }
}
