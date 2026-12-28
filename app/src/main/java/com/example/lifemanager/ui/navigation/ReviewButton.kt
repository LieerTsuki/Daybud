package com.example.lifemanager.ui.navigation

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.lifemanager.domain.maintenance.DataGeneration
import com.example.lifemanager.ui.diary.DiaryUiState
import com.example.lifemanager.ui.habit.HabitUiState
import com.example.lifemanager.ui.plan.PlanUiState
import com.example.lifemanager.ui.plan.PlanViewModel
import com.example.lifemanager.ui.subscription.SubscriptionUiState
import kotlinx.coroutines.*

@Composable
internal fun ReviewButton(board: PlanUiState, habits: HabitUiState, sub: SubscriptionUiState, diary: DiaryUiState,
    plans: PlanViewModel, token: DataGeneration, enabled: Boolean) {
    var show by rememberSaveable(token.value) { mutableStateOf(false) }
    OutlinedButton({ show = true }, Modifier.fillMaxWidth(), enabled = enabled) { Text("生活回顾 · 周报 / 月报 / 年度") }
    if (!show || !enabled || board.generation != token) return
    var period by rememberSaveable(token.value) { mutableStateOf(ReviewPeriod.WEEK) }
    var offset by rememberSaveable(token.value) { mutableIntStateOf(0) }
    val report = key(period, offset, token, board.rows, board.today, habits.records, habits.habits,
        sub.subscriptions, sub.payments, diary.entries, board.isAvailable, board.isLoading, board.isMaintaining,
        sub.generation, sub.isAvailable, sub.isMaintaining, sub.isLoading, habits.generation, habits.isAvailable,
        habits.isMaintaining, habits.isLoading, diary.stamp.generation, diary.readFailed) {
        produceState<LifeReview?>(null) {
            value = withContext(Dispatchers.Default) { lifeReview(board, habits, sub, diary, period, offset) }
        }.value
    }
    val scope = rememberCoroutineScope()
    val resolver = LocalContext.current.applicationContext.contentResolver
    var pending by remember(token) { mutableStateOf<LifeReview?>(null) }
    var status by remember(token, period, offset) { mutableStateOf<String?>(null) }
    fun complete(uri: Uri?, pdf: Boolean) {
        val frozen = pending ?: return
        if (uri == null) { pending = null; return }
        scope.launch {
            status = "正在导出…"
            try {
                plans.exportReview(token) {
                    checkNotNull(resolver.openOutputStream(uri, "wt")).use { writeReviewGraphic(frozen, it, pdf) }
                }
                status = "已导出汇总"
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { status = "导出失败，请检查可用空间及保存位置" }
            finally { pending = null }
        }
    }
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { complete(it, true) }
    val image = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { complete(it, false) }
    Dialog(onDismissRequest = { if (pending == null) show = false }) {
        Surface(shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth().fillMaxHeight(.89f)) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("生活回顾", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    TextButton({ show = false }, enabled = pending == null) { Text("关闭") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReviewPeriod.entries.forEach { choice ->
                        FilterChip(period == choice, { period = choice; offset = 0 },
                            label = { Text(choice.label) }, enabled = pending == null)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton({ offset-- }, enabled = pending == null &&
                        period.range(board.today, offset).first.year > 1900) { Text("上一期") }
                    TextButton({ offset = 0 }, enabled = pending == null && offset != 0) { Text("回本期") }
                    TextButton({ offset++ }, enabled = pending == null && offset < 0) { Text("下一期") }
                }
                if (report == null) Text("数据尚未就绪，请稍后再查看。")
                else key(period, offset) {
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Text("${report.first} — ${report.last}", style = MaterialTheme.typography.titleSmall)
                            Text(report.counts.entries.joinToString("  ") { "${it.key} ${it.value}" })
                            report.paid.forEach { Text("实付  $it") }
                            Text("有记录的日子  ${report.days.size} / ${report.dayCount}")
                            ReviewCharts(report)
                            Text("从左至右按日期排列，颜色越深记录越多。柱高表示${if (period == ReviewPeriod.YEAR) "每月" else "每日"}记录数。",
                                style = MaterialTheme.typography.bodySmall)
                        }
                        item {
                            Text("导出仅含汇总和图表，文件未加密。", style = MaterialTheme.typography.bodySmall)
                            Row {
                                fun launch(asPdf: Boolean) {
                                    pending = report
                                    val name = "Daybud-${report.first}-${report.last}"
                                    try {
                                        if (asPdf) pdf.launch("$name.pdf") else image.launch("$name.png")
                                    } catch (_: Exception) { pending = null; status = "无法打开保存位置" }
                                }
                                TextButton({ launch(false) }, enabled = pending == null) { Text("导出长图") }
                                TextButton({ launch(true) }, enabled = pending == null) { Text("导出 PDF") }
                            }
                            status?.let { Text(it) }
                            HorizontalDivider()
                        }
                        if (report.days.isEmpty()) item { Text("这段时间还没有记录") }
                        items(report.days.keys.toList(), key = { it.toEpochDay() }) { date ->
                            Column {
                                Text(date.toString(), color = MaterialTheme.colorScheme.primary)
                                report.days.getValue(date).forEach { Text(it, maxLines = 3) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewCharts(report: LifeReview) {
    val color = MaterialTheme.colorScheme.primary
    val cells = remember(report) { List(report.dayCount) { report.days[report.first.plusDays(it.toLong())].orEmpty().size } }
    val columns = if (cells.size > 31) 28 else 7
    val rows = (cells.size + columns - 1) / columns
    Canvas(Modifier.fillMaxWidth().height((rows * 10 + 80).dp).semantics {
        contentDescription = report.trend.joinToString("，") { "${it.first} ${it.second}条" }
    }) {
        val peak = cells.max().coerceAtLeast(1)
        val dx = size.width / columns
        val dy = 10.dp.toPx()
        cells.forEachIndexed { index, count ->
            drawRect(color.copy(alpha = if (count == 0) .09f else .25f + .75f * count / peak),
                Offset(index % columns * dx, index / columns * dy), Size(dx * .86f, dy * .8f))
        }
        val maximum = report.trend.maxOf { it.second }.coerceAtLeast(1)
        val step = size.width / report.trend.size
        report.trend.forEachIndexed { i, (_, count) ->
            val h = 60.dp.toPx() * count / maximum
            drawRect(color, Offset(i * step, size.height - h), Size(step * .72f, h))
        }
    }
}
