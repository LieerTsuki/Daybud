package com.example.lifemanager.ui.subscription

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import com.example.lifemanager.ui.settings.displayDate
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

@Composable
internal fun SubscriptionCalendar(bill: SubscriptionBillMonth, today: LocalDate, selectedDay: Int?, select: (Int?) -> Unit) {
    val weeks = remember(bill) { bill.calendarWeeks() }
    val colors = MaterialTheme.colorScheme
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = colors.surface)) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("● 预计", color = colors.primary)
                Text("● 实付", color = colors.tertiary)
                Text("点日期看明细", style = MaterialTheme.typography.bodySmall)
            }
            Row {
                listOf("一", "二", "三", "四", "五", "六", "日").forEach {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Text(it, style = MaterialTheme.typography.labelMedium) }
                }
            }
            weeks.forEach { week ->
                Row {
                    week.forEach { cell ->
                        if (cell == null) Spacer(Modifier.weight(1f))
                        else {
                            val day = cell.date.dayOfMonth
                            val chosen = selectedDay == day
                            val description = "${displayDate(cell.date)}，预计 ${moneyText(cell.forecastMinor, bill.currency)}，实付 ${moneyText(cell.actualMinor, bill.currency)}"
                            Column(Modifier.weight(1f).heightIn(min = 48.dp)
                                .background(when {
                                    chosen -> colors.primaryContainer
                                    cell.date == today -> colors.surfaceContainerHigh
                                    else -> colors.surface
                                }, RoundedCornerShape(12.dp))
                                .clickable { select(if (chosen) null else day) }
                                .semantics { selected = chosen; contentDescription = description },
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Text(day.toString(), color = if (chosen) colors.onPrimaryContainer else colors.onSurface)
                                Row(Modifier.height(8.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    if (cell.forecastMinor > 0) Box(Modifier.size(6.dp).background(colors.primary, CircleShape))
                                    if (cell.actualMinor > 0) Box(Modifier.size(6.dp).background(colors.tertiary, CircleShape))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SubscriptionMonthSummary(bill: SubscriptionBillMonth, today: LocalDate, listTab: Boolean, activeCount: Int) {
    val current = bill.month == YearMonth.from(today)
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = if (listTab) 12.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(if (listTab) 4.dp else 8.dp)) {
            Text(if (current) "本月预计" else "当月预计", style = MaterialTheme.typography.labelLarge)
            val forecast = moneyText(bill.forecastMinor, bill.currency)
            Text(forecast, style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.semantics { contentDescription = "当月预计费用 $forecast" })
            if (listTab) Text("${bill.month.monthValue}月 · $activeCount 项 ${bill.currency} 订阅", style = MaterialTheme.typography.bodyMedium)
            else {
                HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
                Text("已记录实际扣费  ${moneyText(bill.actualMinor, bill.currency)}", style = MaterialTheme.typography.bodyMedium)
            }
            if (current) {
                val remaining = bill.entries.filter { it.date >= today }.sumOf { it.subscription.amountMinor }
                Text("本月剩余预计（含今天）  ${moneyText(remaining, bill.currency)}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
internal fun BillEmptyCard(title: String, subtitle: String) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun BillDueBadge(date: LocalDate, today: LocalDate) {
    val days = ChronoUnit.DAYS.between(today, date)
    val near = days in 0..3
    Surface(shape = RoundedCornerShape(8.dp),
        color = if (near) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = if (near) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant) {
        Text(when { days == 0L -> "今天扣费"; days == 1L -> "明天扣费"; days < 0L -> "已过日期"; else -> "$days 天后" },
            Modifier.padding(horizontal = 10.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
internal fun BillDateHeading(date: LocalDate, today: LocalDate) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val week = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")[date.dayOfWeek.value - 1]
        Text("${displayDate(date)} · $week", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (date >= today) BillDueBadge(date, today)
    }
}

@Composable
internal fun BillEntryCard(entry: SubscriptionBillEntry, enabled: Boolean, onOpen: () -> Unit) {
    Card(onClick = onOpen, enabled = enabled, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(entry.subscription.appName, style = MaterialTheme.typography.titleMedium)
                Text(cycleLabel(entry.subscription.billingCycle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            Text(moneyText(entry.subscription.amountMinor, entry.subscription.currency), style = MaterialTheme.typography.titleMedium)
        }
    }
}
