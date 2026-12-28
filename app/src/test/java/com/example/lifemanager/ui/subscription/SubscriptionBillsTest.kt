package com.example.lifemanager.ui.subscription

import com.example.lifemanager.domain.model.BillingCycle
import com.example.lifemanager.domain.model.Subscription
import com.example.lifemanager.domain.model.SubscriptionPayment
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import kotlin.test.*

class SubscriptionBillsTest {
    @Test fun calendarUsesMondayFirstLeapDatesAndKeepsActualPaymentsSeparate() {
        val month = YearMonth.of(2028, 2)
        val bill = subscriptionBillMonth(listOf(subscription(1, "2026-01-31", 100), subscription(2, "2026-01-31", 200)),
            listOf(SubscriptionPayment(1, 1, 150, "CNY", month.atDay(29)),
                SubscriptionPayment(2, 2, 400, "CNY", month.atDay(1))), month)
        val weeks = bill.calendarWeeks()
        assertEquals(5, weeks.size)
        assertTrue(weeks.all { it.size == 7 })
        assertNull(weeks.first()[0])
        val first = assertNotNull(weeks.first()[1])
        assertEquals(month.atDay(1), first.date)
        assertEquals(0L, first.forecastMinor)
        assertEquals(400L, first.actualMinor)
        val last = assertNotNull(weeks.last()[1])
        assertEquals(month.atDay(29), last.date)
        assertEquals(300L, last.forecastMinor)
        assertEquals(150L, last.actualMinor)
        assertNull(weeks.last()[2])
    }

    @Test fun annualQuoteComparesTwelveMonthlyChargesUsingCurrencyPrecisionAndCheckedArithmetic() {
        val cheaper = assertNotNull(compareAnnualQuote("12.50", "100", "CNY"))
        assertEquals(15000L, cheaper.twelveMonthsMinor)
        assertEquals(5000L, cheaper.savingsMinor)
        assertEquals(-100L, assertNotNull(compareAnnualQuote("100", "1300", "JPY")).savingsMinor)
        assertEquals(0L, assertNotNull(compareAnnualQuote("100", "1200", "JPY")).savingsMinor)
        assertNull(compareAnnualQuote("100", "12.01", "JPY"))
        assertNull(compareAnnualQuote("100", "-5", "JPY"))
        assertNull(compareAnnualQuote(Long.MAX_VALUE.toString(), "100", "JPY"))
    }

    @Test fun annualCostsKeepCurrenciesSeparateAndIncludeTodaysChargesInRemainingForecast() {
        val today = LocalDate.of(2026, 10, 22)
        val list = listOf(
            subscription(1, "2026-01-22", 100).copy(category = " 学习 "),
            subscription(2, "2026-01-31", 200, BillingCycle.QUARTERLY),
            subscription(3, "2026-01-31", 300).copy(isActive = false),
            subscription(4, "2026-01-31", 500).copy(currency = "JPY"),
        )
        val payments = listOf(SubscriptionPayment(1, 3, 300, "CNY", today),
            SubscriptionPayment(2, 1, 700, "USD", today), SubscriptionPayment(3, 1, 100, "CNY", today.minusYears(1)))
        val cny = subscriptionYear(list, payments, today, 2026, "CNY")
        assertEquals(2000L, cny.forecastMinor)
        assertEquals(500L, cny.remainingMinor)
        assertEquals(300L, cny.actualMinor)
        assertEquals(mapOf("学习" to 1200L, "未分类" to 800L), cny.categories)
        assertEquals(12, cny.months.size)
        assertEquals(300L, cny.months[9].forecastMinor)
        assertEquals(300L, cny.months[9].actualMinor)
        assertEquals(6000L, subscriptionYear(list, payments, today, 2026, "JPY").forecastMinor)
        assertEquals(700L, subscriptionYear(list, payments, today, 2026, "USD").actualMinor)
        assertEquals(0L, subscriptionYear(list, payments, today, 2025, "CNY").remainingMinor)
        assertEquals(2000L, subscriptionYear(list, payments, today, 2027, "CNY").remainingMinor)
    }

    @Test fun annualForecastChecksOverflowEvenWhenEachMonthFits() {
        assertFailsWith<ArithmeticException> {
            subscriptionYear(listOf(subscription(1, "2026-01-01", Long.MAX_VALUE)), emptyList(),
                LocalDate.of(2026, 1, 1), 2026, "CNY")
        }
    }

    @Test fun yearWithFiftyThreeWeeklyChargesAndAPlannedCancellationUsesTheActualCalendar() {
        val weekly = subscription(1, "2026-01-01", 100, BillingCycle.WEEKLY)
        val today = LocalDate.of(2026, 12, 31)
        val full = subscriptionYear(listOf(weekly), emptyList(), today, 2026, "CNY")
        assertEquals(5300L, full.forecastMinor)
        assertEquals(100L, full.remainingMinor)
        val limited = subscriptionYear(listOf(weekly.copy(cancelDate = LocalDate.of(2026, 1, 8))),
            emptyList(), today, 2026, "CNY")
        assertEquals(200L, limited.forecastMinor)
        assertEquals(0L, limited.remainingMinor)
    }

    @Test fun monthlyBillSwitchesIndependentlyForSubscriptionAndPaymentCurrencies() {
        val month = YearMonth.of(2026, 1)
        val subscriptions = listOf(subscription(1, "2026-01-20", 999), subscription(2, "2026-01-20", 100).copy(currency = "JPY"))
        val payments = listOf(SubscriptionPayment(1, 1, 300, "JPY", month.atDay(20)))
        val bill = subscriptionBillMonth(subscriptions, payments, month, "JPY")
        assertEquals(100L, bill.forecastMinor)
        assertEquals(300L, bill.actualMinor)
        assertEquals(2L, bill.entries.single().subscription.id)
    }

    private fun subscription(id: Long, anchor: String, amount: Long = 1500, cycle: BillingCycle = BillingCycle.MONTHLY) = Subscription(
        id = id, appName = "订阅$id", amountMinor = amount, billingCycle = cycle,
        nextBillingDate = LocalDate.parse(anchor), startDate = LocalDate.of(2026, 1, 1), createdAt = Instant.EPOCH, updatedAt = Instant.EPOCH)

    @Test fun requestedMonthUsesDateOrderAndStableIdsWithoutCombiningForeignMoneyOrActualPayments() {
        val list = listOf(subscription(4, "2026-10-22", 2000), subscription(2, "2026-10-02", 3500),
            subscription(1, "2026-10-02", 1200), subscription(5, "2026-10-01").copy(currency = "USD"))
        val payments = listOf(SubscriptionPayment(1, 2, 3000, "CNY", LocalDate.of(2026, 10, 3)),
            SubscriptionPayment(2, 4, 999, "USD", LocalDate.of(2026, 10, 5)),
            SubscriptionPayment(3, 2, 3500, "CNY", LocalDate.of(2026, 9, 3)))
        val bill = subscriptionBillMonth(list, payments, YearMonth.of(2026, 10))
        assertEquals(listOf(1L, 2L, 4L), bill.entries.map { it.subscription.id })
        assertEquals(listOf("2026-10-02", "2026-10-02", "2026-10-22"), bill.entries.map { it.date.toString() })
        assertEquals(6700L, bill.forecastMinor)
        assertEquals(3000L, bill.actualMinor)
        assertEquals(listOf(1L), bill.payments.map { it.id })
    }

    @Test fun weeklySubscriptionHasEveryChargeInSelectedMonthAndCanceledHistoryStaysActualOnly() {
        val week = subscription(1, "2026-10-01", 1000, BillingCycle.WEEKLY)
        val cancelled = subscription(2, "2026-10-01", 4000).copy(isActive = false, cancelDate = LocalDate.of(2026, 10, 2))
        val payment = SubscriptionPayment(8, 2, 4000, "CNY", LocalDate.of(2026, 10, 1))
        val bill = subscriptionBillMonth(listOf(cancelled, week), listOf(payment), YearMonth.of(2026, 10))
        assertEquals(listOf(1, 8, 15, 22, 29), bill.entries.map { it.date.dayOfMonth })
        assertEquals(5000L, bill.forecastMinor)
        assertEquals(4000L, bill.actualMinor)
    }

    @Test fun monthSwitchRetainsOriginalMonthEndAndLeapAnchors() {
        val monthly = subscription(1, "2026-01-31")
        assertEquals(LocalDate.of(2026, 2, 28), subscriptionBillMonth(listOf(monthly), emptyList(), YearMonth.of(2026, 2)).entries.single().date)
        assertEquals(LocalDate.of(2026, 3, 31), subscriptionBillMonth(listOf(monthly), emptyList(), YearMonth.of(2026, 3)).entries.single().date)
        val yearly = subscription(2, "2024-02-29", cycle = BillingCycle.YEARLY).copy(startDate = LocalDate.of(2024, 1, 1))
        assertEquals(LocalDate.of(2028, 2, 29), subscriptionBillMonth(listOf(yearly), emptyList(), YearMonth.of(2028, 2)).entries.single().date)
    }

    @Test fun emptyAndOutOfMonthRecordsProduceZeroAndOverflowIsNeverPresentedAsNegativeMoney() {
        val empty = subscriptionBillMonth(emptyList(), emptyList(), YearMonth.of(2026, 10))
        assertEquals(0L, empty.forecastMinor)
        assertEquals(0L, empty.actualMinor)
        assertFailsWith<ArithmeticException> {
            subscriptionBillMonth(listOf(subscription(1, "2026-10-01", Long.MAX_VALUE), subscription(2, "2026-10-02", 1)), emptyList(), YearMonth.of(2026, 10))
        }
        assertEquals("¥15.00", moneyText(1500))
        assertEquals("JPY 1500", moneyText(1500, "JPY"))
    }
}
