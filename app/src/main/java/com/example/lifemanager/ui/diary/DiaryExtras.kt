package com.example.lifemanager.ui.diary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.lifemanager.domain.diary.DiaryEntry
import com.example.lifemanager.domain.diary.DiaryMedia
import com.example.lifemanager.domain.diary.DiaryMood
import java.io.File

internal data class WritingSummary(val days: Int, val characters: Long, val moods: Map<DiaryMood?, Int>)

internal fun writingSummary(entries: List<DiaryEntry>) = WritingSummary(
    days = entries.map { it.date }.distinct().size,
    characters = entries.sumOf { entry ->
        entry.body.codePoints().filter { !Character.isWhitespace(it) && !Character.isSpaceChar(it) }.count()
    },
    moods = entries.groupingBy { it.mood }.eachCount()
)

@Composable
internal fun DiaryWritingStats(entries: List<DiaryEntry>, status: String?, enabled: Boolean, export: () -> Unit) {
    val stats = remember(entries) { writingSummary(entries) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("当月写作", style = MaterialTheme.typography.labelLarge)
                Text("${entries.size} 篇 · ${stats.days} 天 · ${stats.characters} 字", style = MaterialTheme.typography.headlineSmall)
                Text("字数按正文的非空白字符计算，不含草稿。", style = MaterialTheme.typography.bodySmall)
            }
        }
        if (entries.isNotEmpty()) {
            OutlinedCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("心情分布", style = MaterialTheme.typography.titleMedium)
                    stats.moods.entries.sortedByDescending { it.value }.forEach { (mood, count) ->
                        Text("${mood?.label ?: "未标记"} · $count 篇")
                        LinearProgressIndicator(progress = { count.toFloat() / entries.size }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            OutlinedButton(onClick = export, enabled = enabled) { Text("导出当月 PDF") }
            Text("导出日期、标题、心情和正文，不含附件。PDF 未加密，请选择私密位置。", style = MaterialTheme.typography.bodySmall)
        }
        if (status != null) Text(status, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
internal fun DiaryAlbumCard(entry: DiaryEntry, enabled: Boolean, file: (DiaryMedia) -> File?, onView: (DiaryMedia) -> Unit, open: () -> Unit) {
    OutlinedCard {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = open)) {
                Column(Modifier.weight(1f)) {
                    Text(entry.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${entry.date} · ${entry.media.size} 个附件", style = MaterialTheme.typography.bodySmall)
                }
                Text("查看日记", color = MaterialTheme.colorScheme.primary)
            }
            entry.media.chunked(3).forEach { media ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    media.forEach { item ->
                        key(item.id) {
                            DiaryMediaPreview(item, file(item), Modifier.weight(1f).aspectRatio(1f).clickable(enabled = enabled) { onView(item) })
                        }
                    }
                    repeat(3 - media.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private val prompts = listOf(
    "每日回顾" to "今天发生了什么？\n\n我的感受是……\n\n明天想做的一件事：\n",
    "感恩三件事" to "一件让我微笑的小事：\n\n想感谢的人：\n\n想肯定自己的地方：\n",
    "一周复盘" to "本周最有成就感的事：\n\n我遇到的困难：\n\n下周想尝试的改变：\n"
)

@Composable
internal fun DiaryTemplatePicker(entries: List<DiaryEntry>, dismiss: () -> Unit, insert: (String) -> Unit) {
    var choice by remember { mutableStateOf<Pair<String, String>?>(null) }
    var query by remember { mutableStateOf("") }
    val selected = choice
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(selected?.first ?: "日记模板", maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            if (selected != null) {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("仅追加正文，保留已有内容。", style = MaterialTheme.typography.labelMedium)
                    Text(selected.second)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(prompts) { pair ->
                        TextButton(onClick = { choice = pair }) { Text(pair.first) }
                    }
                    item {
                        Text("自定义模板", style = MaterialTheme.typography.titleMedium)
                        Text("选择一篇已保存的日记复用正文。常用格式可写成一篇日记，随时编辑。", style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("按标题查找") }, singleLine = true)
                    }
                    items(entries.filter { it.body.isNotBlank() && it.title.contains(query.trim(), true) }, key = { it.id }) { entry ->
                        TextButton(onClick = { choice = entry.title to entry.body }) {
                            Column(Modifier.fillMaxWidth()) {
                                Text(entry.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(entry.date.toString(), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (selected != null) TextButton(onClick = { insert(selected.second) }) { Text("插入正文") }
        },
        dismissButton = {
            TextButton(onClick = { if (selected == null) dismiss() else choice = null }) {
                Text(if (selected == null) "取消" else "重新选择")
            }
        }
    )
}
