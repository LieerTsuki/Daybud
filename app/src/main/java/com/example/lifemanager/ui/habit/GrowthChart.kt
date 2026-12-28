package com.example.lifemanager.ui.habit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.lifemanager.domain.model.ForestTree
import com.example.lifemanager.domain.model.HabitFrequencyType
import com.example.lifemanager.ui.settings.displayDate
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GrowthChart(stats: HabitStatistics, today: LocalDate, trees: List<ForestTree>) {
    val curve = stats.growthCurve
    val total = curve.lastOrNull() ?: 0
    val colors = MaterialTheme.colorScheme
    Text("成长曲线", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleSmall)
    if (total == 0) {
        Text("近 30 天暂无打卡记录", color = colors.onSurfaceVariant)
    } else {
        val summary = "近 30 天累计打卡 $total 天"
        Text(summary, style = MaterialTheme.typography.bodyMedium)
        Canvas(Modifier.fillMaxWidth().height(94.dp).padding(6.dp).semantics { contentDescription = summary }) {
            val step = size.width / curve.lastIndex
            fun point(i: Int) = Offset(step * i, size.height * (1f - curve[i].toFloat() / total))
            for (y in listOf(0f, size.height / 2, size.height)) {
                drawLine(colors.outlineVariant, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }
            for (i in 1..curve.lastIndex) {
                drawLine(colors.primary, point(i - 1), point(i), 2.dp.toPx(), StrokeCap.Round)
                if (curve[i] > curve[i - 1]) drawCircle(colors.primary, 3.dp.toPx(), point(i))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(displayDate(today.minusDays(29)), style = MaterialTheme.typography.labelSmall)
            Text(displayDate(today), style = MaterialTheme.typography.labelSmall)
        }
    }
    val achievements = buildList {
        if (stats.totalCompleted > 0) add("首次打卡")
        val unit = when (stats.habit.frequencyType) {
            HabitFrequencyType.DAILY -> "天"
            HabitFrequencyType.WEEKLY -> "周"
            HabitFrequencyType.MONTHLY -> "月"
            HabitFrequencyType.CUSTOM -> "次"
        }
        listOf(3, 7, 30).lastOrNull { stats.longestStreak >= it }?.let { add("连续 $it $unit") }
        listOf(10, 50, 100, 365).lastOrNull { stats.totalCompleted >= it }?.let { add("累计 $it 天") }
        if (trees.any { it.wateringCount > 0 }) add("首次浇水")
        if (trees.any { it.isMature }) add("第一棵成树")
    }
    Text("我的成就", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleSmall)
    if (achievements.isEmpty()) Text("完成首次打卡，解锁第一枚成就", color = colors.onSurfaceVariant)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        achievements.forEach { label ->
            Surface(shape = MaterialTheme.shapes.medium, color = colors.primaryContainer, contentColor = colors.onPrimaryContainer) {
                Text(label, Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
