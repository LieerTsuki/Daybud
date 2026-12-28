package com.example.lifemanager.ui.plan

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.lifemanager.domain.model.TodoPriority
import com.example.lifemanager.domain.plan.*
import java.time.ZoneId

@Composable
internal fun PlanListItem(row: PlanListRow, enabled: Boolean, displayZone: ZoneId, onCompleted: (Long, Boolean) -> Unit,
    onOpen: ((Long) -> Unit)? = null) {
    val plan = row.plan
    val title = plan.title.ifBlank { "（历史空标题）" }
    val paper by animateColorAsState(if (plan.isCompleted) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surface, label = "plan-paper")
    Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = paper),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Checkbox(checked = plan.isCompleted, enabled = enabled, onCheckedChange = { onCompleted(plan.id, it) },
                modifier = Modifier.semantics { contentDescription = "${if (plan.isCompleted) "撤销完成" else "完成"}：$title" })
            Column(Modifier.weight(1f).then(if (onOpen != null) Modifier.clickable(enabled = enabled,
                onClickLabel = "打开计划详情") { onOpen(plan.id) } else Modifier), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (plan.isCompleted) TextDecoration.LineThrough else null)
                if (!plan.description.isNullOrEmpty()) Text(plan.description, style = MaterialTheme.typography.bodyMedium)
                Text(timeLabel(row, displayZone), style = MaterialTheme.typography.bodySmall)
                Text(priorityLabel(plan.priority), style = MaterialTheme.typography.labelMedium)
                if (plan.tagNames.isNotEmpty()) Text("标签：${plan.tagNames.joinToString(" · ")}", style = MaterialTheme.typography.bodySmall)
                if (plan.isRepeating) Text(planRepeatSummary(plan), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

internal fun priorityLabel(value: TodoPriority): String = when (value) {
    TodoPriority.NONE -> "不重要不紧急"
    TodoPriority.LOW -> "紧急不重要"
    TodoPriority.MEDIUM -> "重要不紧急"
    TodoPriority.HIGH -> "重要且紧急"
}

@Composable
@Suppress("UNUSED_PARAMETER")
internal fun timeLabel(row: PlanListRow, zone: ZoneId): String = planTimeSummary(row)
