package com.example.lifemanager.ui.navigation

import com.example.lifemanager.ui.diary.DiaryUiState
import com.example.lifemanager.ui.habit.HabitUiState
import com.example.lifemanager.ui.plan.PlanUiState
import com.example.lifemanager.ui.plan.planDisplayZone
import com.example.lifemanager.ui.subscription.SubscriptionUiState
import com.example.lifemanager.ui.subscription.amountText
import com.example.lifemanager.ui.subscription.moneyText
import java.math.BigDecimal
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal enum class ReviewPeriod(val label: String) {
    WEEK("周报"), MONTH("月报"), YEAR("年度");
    fun range(today: LocalDate, offset: Int): Pair<LocalDate, LocalDate> {
        require(offset in -5200..0)
        val first = when (this) {
            WEEK -> today.minusDays(today.dayOfWeek.value - 1L).plusWeeks(offset.toLong())
            MONTH -> today.withDayOfMonth(1).plusMonths(offset.toLong())
            YEAR -> today.withDayOfYear(1).plusYears(offset.toLong())
        }
        val end = when (this) {
            WEEK -> first.plusWeeks(1)
            MONTH -> first.plusMonths(1)
            YEAR -> first.plusYears(1)
        }
        return first to minOf(today, end.minusDays(1))
    }
}

internal data class LifeReview(
    val first: LocalDate, val last: LocalDate, val days: Map<LocalDate, List<String>>,
    val counts: Map<String, Int>, val paid: List<String>, val period: ReviewPeriod,
) {
    val dayCount = ChronoUnit.DAYS.between(first, last).toInt() + 1
    val trend by lazy {
        val step = when (period) { ReviewPeriod.YEAR -> ChronoUnit.MONTHS; else -> ChronoUnit.DAYS }
        val size = step.between(first, last).toInt() + 1
        List(size) { i ->
            val date = first.plus(i.toLong(), step)
            val label = if (step == ChronoUnit.MONTHS) "${date.monthValue}月" else "${date.dayOfMonth}日"
            val events = if (step == ChronoUnit.MONTHS) days.filterKeys { it.month == date.month }.values.sumOf { it.size }
                else days[date].orEmpty().size
            label to events
        }
    }
}

internal fun lifeReview(board: PlanUiState, habits: HabitUiState, sub: SubscriptionUiState, diary: DiaryUiState,
    period: ReviewPeriod, offset: Int): LifeReview? {
    val generation = board.generation ?: return null
    if (!board.isAvailable || board.isMaintaining || board.isLoading ||
        habits.generation != generation || !habits.isAvailable || habits.isMaintaining || habits.isLoading ||
        sub.generation != generation || !sub.isAvailable || sub.isMaintaining || sub.isLoading ||
        diary.stamp.generation != generation || diary.maintaining || diary.loading || diary.readFailed) return null
    val (first, last) = period.range(board.today, offset)
    val days = sortedMapOf<LocalDate, MutableList<String>>(reverseOrder())
    val counts = linkedMapOf("完成计划" to 0, "打卡" to 0, "日记" to 0, "付款" to 0)
    fun record(date: LocalDate, kind: String, title: String) {
        if (date !in first..last) return
        counts[kind] = counts.getValue(kind) + 1
        days.getOrPut(date) { mutableListOf() }.add("$kind · " + title.replace('\n',' ').replace('\r',' '))
    }
    board.rows.forEach { (plan) ->
        if (plan.isCompleted) plan.completedAt?.let { record(it.atZone(planDisplayZone).toLocalDate(), "完成计划", plan.title) }
    }
    val names = habits.habits.associate { it.id to it.name }
    habits.records.forEach { record(it.date, "打卡", names[it.habitId] ?: "历史习惯") }
    diary.entries.forEach { record(it.date, "日记", it.title.ifBlank { "无标题" }) }
    val services = sub.subscriptions.associate { it.id to it.appName }
    val totals = sortedMapOf<String, BigDecimal>()
    for (payment in sub.payments) with(payment) {
        if (paidAt in first..last) {
            record(paidAt, "付款", "${services[subscriptionId] ?: "历史订阅"}  ${moneyText(amountMinor, currency)}")
            totals[currency] = (totals[currency] ?: BigDecimal.ZERO) + amountText(amountMinor, currency).toBigDecimal()
        }
    }
    val amounts = totals.map { (code, amount) -> (if (code == "CNY") "¥" else "$code ") + amount.toPlainString() }
    return LifeReview(first, last, days, counts, amounts, period)
}
