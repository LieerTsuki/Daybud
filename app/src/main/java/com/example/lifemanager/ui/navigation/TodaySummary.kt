package com.example.lifemanager.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.lifemanager.domain.maintenance.DataGeneration
import com.example.lifemanager.domain.usecase.SubscriptionRules
import com.example.lifemanager.ui.diary.DiaryUiState
import com.example.lifemanager.ui.habit.*
import com.example.lifemanager.ui.plan.PlanUiState
import com.example.lifemanager.ui.plan.planDisplayZone
import com.example.lifemanager.ui.subscription.SubscriptionUiState
import com.example.lifemanager.ui.subscription.moneyText
import java.time.LocalDate

private fun String.singleLine() = replace(Regex("[\\r\\n]+"), " ")

internal fun todayFootprints(day: LocalDate, token: DataGeneration?, board: PlanUiState,
    habits: HabitUiState, sub: SubscriptionUiState): String? {
    if (token == null) return null
    return buildList {
        if (board.generation == token && board.isAvailable && !board.isLoading && !board.isMaintaining) {
            board.rows.forEach { (plan) ->
                if (plan.isCompleted && plan.completedAt?.atZone(planDisplayZone)?.toLocalDate() == day)
                    add("完成计划 · ${plan.title.singleLine()}")
            }
        }
        if (habits.generation == token && habits.isAvailable && !habits.isLoading && !habits.isMaintaining &&
            habits.localTime.toLocalDate() == day) {
            habits.cards.filter { it.completedToday }.forEach { add("打卡 · ${it.habit.name.singleLine()}") }
        }
        if (sub.generation == token && sub.isAvailable && !sub.isLoading && !sub.isMaintaining) {
            val names = sub.subscriptions.associate { it.id to it.appName.singleLine() }
            sub.payments.filter { it.paidAt == day }.forEach {
                add("已付款 · ${names[it.subscriptionId] ?: "历史订阅"} ${moneyText(it.amountMinor, it.currency)}")
            }
        }
    }.joinToString("\n").ifBlank { null }
}

@Composable
internal fun TodaySummary(date: LocalDate, token: DataGeneration, habits: HabitUiState, model: HabitViewModel,
    plans: com.example.lifemanager.ui.plan.PlanViewModel, board: PlanUiState,
    sub: SubscriptionUiState, diary: DiaryUiState?, enabled: Boolean, navigate: (V1Destination) -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (habits.generation == token && habits.isAvailable && !habits.isMaintaining && !habits.isLoading &&
                habits.localTime.toLocalDate() == date) {
                val pending = habits.cards.filter { it.canToggleToday && !it.completedToday }
                TextButton({ navigate(V1Destination.HABIT) }, enabled = enabled) { Text("待打卡 · ${pending.size} 项") }
                pending.take(5).forEach { card ->
                    OutlinedButton({
                        if (model.uiState.value.localTime.toLocalDate() == date &&
                            model.uiState.value.cards.any { it.habit.id == card.habit.id && !it.completedToday })
                            model.toggleToday(card.habit.id, token)
                    }, enabled = enabled && !habits.isWorking, modifier = Modifier.fillMaxWidth()) {
                        Text("打卡 · ${card.habit.name}")
                    }
                }
                habits.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                HorizontalDivider()
            }
            if (sub.generation == token && sub.isAvailable && !sub.isMaintaining && !sub.isLoading) {
                val due = remember(sub.subscriptions, date) {
                    sub.subscriptions.mapNotNull { subscription ->
                        SubscriptionRules.effectiveNextBillingDate(subscription, date)
                            ?.takeIf { it in date..date.plusDays(6) }?.let { it to subscription }
                    }.sortedBy { it.first }
                }
                TextButton({ navigate(V1Destination.SUBSCRIPTION) }, enabled = enabled) {
                    Text("未来七天预计扣费 · ${due.size} 项")
                }
                due.take(5).forEach { (day, item) ->
                    Text("$day  ${item.appName}  ${moneyText(item.amountMinor, item.currency)}")
                }
                HorizontalDivider()
            }
            if (diary != null && diary.stamp.generation == token && !diary.maintaining && !diary.loading && !diary.readFailed) {
                val count = diary.entries.count { it.date == date }
                TextButton({ navigate(V1Destination.DIARY) }, enabled = enabled) {
                    Text(if (count == 0) "去写今日日记" else "今日日记 · $count 篇")
                }
                ReviewButton(board, habits, sub, diary, plans, token, enabled)
            }
        }
    }
}
