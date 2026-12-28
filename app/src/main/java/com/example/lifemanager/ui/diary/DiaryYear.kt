package com.example.lifemanager.ui.diary

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.lifemanager.domain.diary.DiaryEntry
import com.example.lifemanager.domain.diary.DiaryMood
import com.example.lifemanager.domain.diary.DiaryRules
import java.time.LocalDate
import java.time.YearMonth

internal data class MoodDay(val date: LocalDate, val count: Int, val mood: DiaryMood?)
internal data class MoodMonth(val month: YearMonth, val days: List<MoodDay>) {
    val description: String get() {
        val records = days.filter { it.count > 0 }
        val summary = records.joinToString("。") { day ->
            "${day.date.dayOfMonth}日${day.mood?.label ?: "未标记"}，${day.count}篇"
        }
        return "${month.year}年${month.monthValue}月，" + summary.ifBlank { "没有日记" }
    }
}

internal fun moodYear(year: Int, entries: List<DiaryEntry>): List<MoodMonth> {
    val dates = DiaryRules.ordered(entries.filter { it.date.year == year }).groupBy { it.date }
    return (1..12).map { number ->
        val month = YearMonth.of(year, number)
        MoodMonth(month, (1..month.lengthOfMonth()).map { day ->
            val date = month.atDay(day)
            val records = dates[date].orEmpty()
            MoodDay(date, records.size, records.firstNotNullOfOrNull { it.mood })
        })
    }
}

@Composable
private fun moodColor(mood: DiaryMood?) = when (mood) {
    DiaryMood.HAPPY -> Color(0xFFE9A324)
    DiaryMood.CALM -> Color(0xFF269781)
    DiaryMood.NEUTRAL -> Color(0xFF91B968)
    DiaryMood.LOW -> Color(0xFF5583CD)
    DiaryMood.IRRITATED -> Color(0xFFCB5751)
    DiaryMood.TIRED -> Color(0xFF9574BA)
    null -> MaterialTheme.colorScheme.outline
}

@Composable
internal fun DiaryYear(state: DiaryUiState, enabled: Boolean, onOpen: (YearMonth) -> Unit) {
    var year by remember(state.stamp.generation, state.month.year) { mutableIntStateOf(state.month.year) }
    val months = remember(year, state.entries) { moodYear(year, state.entries) }
    OutlinedCard {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(enabled = enabled, onClick = { year-- }) { Text("上年") }
                Text("$year 年心情像素图", style = MaterialTheme.typography.titleSmall)
                TextButton(enabled = enabled, onClick = { year++ }) { Text("下年") }
            }
            Text("每格一天，周日开始。多篇取最近一次标记的心情，点月份查看日记。", style = MaterialTheme.typography.bodySmall)
            months.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { month ->
                        Column(Modifier.weight(1f).clickable(enabled = enabled, onClickLabel = "打开月历") { onOpen(month.month) }
                            .semantics { contentDescription = month.description }) {
                            Text("${month.month.monthValue} 月", style = MaterialTheme.typography.labelSmall)
                            val offset = month.month.atDay(1).dayOfWeek.value % 7
                            repeat(6) { week ->
                                Row {
                                    repeat(7) { column ->
                                        val day = month.days.getOrNull(week * 7 + column - offset)
                                        val color = when {
                                            day == null -> Color.Transparent
                                            day.count == 0 -> MaterialTheme.colorScheme.surfaceVariant
                                            else -> moodColor(day.mood)
                                        }
                                        Spacer(Modifier.weight(1f).aspectRatio(1f).padding(1.dp).background(color, RoundedCornerShape(2.dp)))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            val legend = DiaryMood.entries.map { it.label to moodColor(it) } +
                listOf("未标记" to moodColor(null), "无记录" to MaterialTheme.colorScheme.surfaceVariant)
            legend.chunked(4).forEach { row ->
                Row {
                    row.forEach { (label, color) ->
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Spacer(Modifier.size(10.dp).background(color, RoundedCornerShape(2.dp)))
                            Text(label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DiaryMemories(memories: List<DiaryEntry>, dismiss: () -> Unit, open: (Long) -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text("那年今日 · ${memories.size} 篇") },
        text = {
            LazyColumn {
                items(memories, key = { it.id }) { entry ->
                    Column(Modifier.fillMaxWidth().clickable { open(entry.id) }.padding(vertical = 12.dp)) {
                        Text(entry.date.toString() + (entry.mood?.let { " · ${it.label}" } ?: ""), style = MaterialTheme.typography.labelMedium)
                        Text(entry.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium)
                        Text(entry.body.ifBlank { "${entry.media.size} 个附件" }, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    HorizontalDivider()
                }
            }
        },
        confirmButton = { TextButton(onClick = dismiss) { Text("关闭") } }
    )
}
