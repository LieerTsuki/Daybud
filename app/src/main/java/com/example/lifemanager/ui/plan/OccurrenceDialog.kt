package com.example.lifemanager.ui.plan

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.lifemanager.domain.maintenance.DataGeneration
import com.example.lifemanager.domain.plan.OccurrenceAction
import com.example.lifemanager.domain.plan.PlanListRow

@Composable
internal fun OccurrenceDialog(row: PlanListRow, state: PlanUiState, model: PlanViewModel,
    open: ((Long, DataGeneration?) -> Unit)?, dismiss: () -> Unit) {
    val id = row.plan.id
    val token = state.generation
    val date = row.occurrence?.occurrenceDate
    val enabled = state.isAvailable && !state.isMaintaining && !state.isLoading && id !in state.pendingIds &&
        id !in state.reminderFailures && state.rows.any { it.plan == row.plan } &&
        state.exceptions[id].orEmpty().none { it.isCancelled && it.occurrenceDate == date }
    fun select(action: OccurrenceAction) {
        dismiss()
        model.changeOccurrence(row, action, token, open)
    }
    AlertDialog(onDismissRequest = dismiss, title = { Text(row.plan.title, maxLines = 2) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (!enabled) Text("计划状态已变化或提醒待重试，请返回查看。")
                else if (date == null) Text("没有后续安排，可从月历选择过去的日期。")
                else {
                    Text(planTimeSummary(row), style = MaterialTheme.typography.titleMedium)
                    Text("仅完成、延期或拆出会生成独立计划，其他日期保持不变。", style = MaterialTheme.typography.bodySmall)
                    Button({ select(OccurrenceAction.COMPLETE) }, Modifier.fillMaxWidth()) { Text("仅完成本次") }
                    TextButton({ select(OccurrenceAction.SKIP) }, Modifier.fillMaxWidth()) { Text("跳过本次") }
                    TextButton({ select(OccurrenceAction.DEFER) }, Modifier.fillMaxWidth()) { Text("本次延后一天") }
                    TextButton({ select(OccurrenceAction.DETACH) }, Modifier.fillMaxWidth()) { Text("拆出本次，单独编辑") }
                    if (date > com.example.lifemanager.domain.plan.anchorDate(row.plan, java.time.ZoneId.of(row.plan.timeZone))) {
                        TextButton({ select(OccurrenceAction.SPLIT) }, Modifier.fillMaxWidth()) { Text("将本次及以后拆为新系列") }
                    }
                }
                TextButton({ dismiss(); model.setCompleted(id, true, token) }, Modifier.fillMaxWidth(), enabled) {
                    Text("完成整个系列", color = MaterialTheme.colorScheme.error)
                }
            }
        }, confirmButton = { TextButton(dismiss) { Text("取消") } })
}
