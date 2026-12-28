package com.example.lifemanager.ui.subscription

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

internal fun LazyListScope.subscriptionAnalysis(summary: SubscriptionYear, currency: String, currentYear: Boolean) {
    item(key = "year-summary") {
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("全年预计", style = MaterialTheme.typography.labelLarge)
                Text(moneyText(summary.forecastMinor, currency), style = MaterialTheme.typography.headlineLarge)
                Text("已记录实际扣费  ${moneyText(summary.actualMinor, currency)}")
                Text("年内剩余预计  ${moneyText(summary.remainingMinor, currency)}")
                Text(if (currentYear) "剩余预计从今天算到年底，不扣除手工记录。"
                    else "剩余预计只统计所选年份中今天及以后的扣费。",
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    item(key = "year-categories") {
        Text("分类占比 · 全年预计", style = MaterialTheme.typography.titleMedium)
    }
    if (summary.categories.isEmpty()) item { Text("这一年没有预计扣费") }
    items(summary.categories.toList(), key = { "category-${it.first}" }) { (category, amount) ->
        val ratio = if (summary.forecastMinor > 0) (amount.toFloat() / summary.forecastMinor).coerceIn(0f, 1f) else 0f
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(category, Modifier.weight(1f))
                Text("${moneyText(amount, currency)}  ·  ${kotlin.math.round(ratio * 100).toInt()}%")
            }
            LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth())
        }
    }
    val maxCost = summary.months.maxOf { maxOf(it.forecastMinor, it.actualMinor) }.coerceAtLeast(1L)
    item(key = "trend-heading") {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("月度趋势", style = MaterialTheme.typography.titleMedium)
            Text("按当前有效订阅和计费周期推算，过往金额以实际记录为准。", style = MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth()) {
                Text("月份", Modifier.width(50.dp))
                Text("预计", Modifier.weight(1f), color = MaterialTheme.colorScheme.primary)
                Text("实际", Modifier.weight(1f), color = MaterialTheme.colorScheme.tertiary)
            }
        }
    }
    items(summary.months, key = { "trend-${it.month}" }) { month ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("${month.month.monthValue}月", Modifier.width(50.dp))
            listOf(month.forecastMinor to MaterialTheme.colorScheme.primary,
                month.actualMinor to MaterialTheme.colorScheme.tertiary).forEach { (amount, color) ->
                Column(Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(moneyText(amount, currency), style = MaterialTheme.typography.bodyMedium)
                    Box(Modifier.fillMaxWidth().height(5.dp).background(MaterialTheme.colorScheme.surfaceVariant)) {
                        Box(Modifier.fillMaxWidth((amount.toFloat() / maxCost).coerceIn(0f, 1f)).fillMaxHeight().background(color))
                    }
                }
            }
        }
    }
}
