package com.example.lifemanager.ui.subscription

import com.example.lifemanager.domain.model.Subscription
import com.example.lifemanager.domain.model.SubscriptionPayment
import com.example.lifemanager.domain.model.SubscriptionMonthStats
import com.example.lifemanager.domain.usecase.SubscriptionRules
import java.time.LocalDate
import java.time.YearMonth

internal data class SubscriptionBillEntry(val subscription: Subscription, val date: LocalDate)

internal data class SubscriptionCalendarDay(val date: LocalDate, val forecastMinor: Long, val actualMinor: Long)

/** Null cells keep each week Monday-aligned, without introducing out-of-month charges. */
internal fun SubscriptionBillMonth.calendarWeeks(): List<List<SubscriptionCalendarDay?>> {
    val offset = month.atDay(1).dayOfWeek.value - 1
    val days = month.lengthOfMonth()
    val forecasts = LongArray(days + 1)
    val records = LongArray(days + 1)
    for (entry in entries) {
        val day = entry.date.dayOfMonth
        forecasts[day] = Math.addExact(forecasts[day], entry.subscription.amountMinor)
    }
    for (payment in payments) {
        val day = payment.paidAt.dayOfMonth
        records[day] = Math.addExact(records[day], payment.amountMinor)
    }
    return List((offset + days + 6) / 7 * 7) { cell ->
        val day = cell - offset + 1
        if (day in 1..days) SubscriptionCalendarDay(month.atDay(day), forecasts[day], records[day]) else null
    }.chunked(7)
}

internal data class SubscriptionQuote(val twelveMonthsMinor: Long, val savingsMinor: Long)

internal fun compareAnnualQuote(monthly: String, annual: String, currency: String): SubscriptionQuote? {
    val monthlyMinor = SubscriptionRules.parseAmountMinor(monthly, currency) ?: return null
    val annualMinor = SubscriptionRules.parseAmountMinor(annual, currency) ?: return null
    if (monthlyMinor > Long.MAX_VALUE / 12) return null
    val twelveMonths = monthlyMinor * 12
    return SubscriptionQuote(twelveMonths, twelveMonths - annualMinor)
}

internal data class SubscriptionBillMonth(
    val month: YearMonth,
    val entries: List<SubscriptionBillEntry>,
    val payments: List<SubscriptionPayment>,
    val forecastMinor: Long,
    val actualMinor: Long,
    val currency: String,
)

/** Derives only the requested month, using the original calendar anchors and exact minor units. */
internal fun subscriptionBillMonth(subscriptions: List<Subscription>, payments: List<SubscriptionPayment>, month: YearMonth,
    currency: String = "CNY"): SubscriptionBillMonth {
    val entries = subscriptions.filter { it.currency == currency }.flatMap { subscription ->
        SubscriptionRules.forecastOccurrences(subscription, month.atDay(1), month.atEndOfMonth())
            .map { SubscriptionBillEntry(subscription, it) }
    }.sortedWith(compareBy<SubscriptionBillEntry> { it.date }.thenBy { it.subscription.id })
    val actual = payments.filter { it.currency == currency && YearMonth.from(it.paidAt) == month }
        .sortedWith(compareByDescending<SubscriptionPayment> { it.paidAt }.thenByDescending { it.id })
    return SubscriptionBillMonth(month, entries, actual,
        entries.fold(0L) { total, entry -> Math.addExact(total, entry.subscription.amountMinor) },
        actual.fold(0L) { total, payment -> Math.addExact(total, payment.amountMinor) }, currency)
}

internal data class SubscriptionYear(
    val forecastMinor: Long,
    val actualMinor: Long,
    val remainingMinor: Long,
    val categories: Map<String, Long>,
    val months: List<SubscriptionMonthStats>,
)

/** Forecast uses calendar occurrences, independent of manually entered payment history. */
internal fun subscriptionYear(subscriptions: List<Subscription>, payments: List<SubscriptionPayment>,
    today: LocalDate, year: Int, currency: String): SubscriptionYear {
    val start = LocalDate.of(year, 1, 1)
    val end = LocalDate.of(year, 12, 31)
    val forecast = LongArray(12)
    val actual = LongArray(12)
    val categories = mutableMapOf<String, Long>()
    var remaining = 0L
    for (item in subscriptions) {
        if (item.currency != currency) continue
        val category = item.category?.trim().orEmpty().ifEmpty { "未分类" }
        for (date in SubscriptionRules.forecastOccurrences(item, start, end)) {
            val index = date.monthValue - 1
            forecast[index] = Math.addExact(forecast[index], item.amountMinor)
            categories[category] = Math.addExact(categories[category] ?: 0L, item.amountMinor)
            if (date >= today) remaining = Math.addExact(remaining, item.amountMinor)
        }
    }
    for (payment in payments) {
        if (payment.currency != currency || payment.paidAt.year != year) continue
        val index = payment.paidAt.monthValue - 1
        actual[index] = Math.addExact(actual[index], payment.amountMinor)
    }
    return SubscriptionYear(
        forecast.fold(0L) { total, value -> Math.addExact(total, value) },
        actual.fold(0L) { total, value -> Math.addExact(total, value) },
        remaining, categories.entries.sortedByDescending { it.value }.associate { it.key to it.value },
        forecast.indices.map { SubscriptionMonthStats(YearMonth.of(year, it + 1), forecast[it], actual[it]) },
    )
}
