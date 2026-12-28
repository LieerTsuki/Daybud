package com.example.lifemanager.domain.plan

import com.example.lifemanager.domain.model.ScheduleRepeatRule
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Re-anchor on the same recurrence phase, excluding at most a short prefix.
 * E.g. a January 31 series cannot be re-anchored on February 28 without losing March 31.
 */
internal fun splitAnchor(series: Plan, date: LocalDate): LocalDate {
    val original = anchorDate(series, ZoneId.of(series.timeZone))
    require(date > original && series.isRepeating)
    val step = series.repeatInterval.toLong()
    val weekly = series.repeatRule == ScheduleRepeatRule.WEEKLY ||
        (series.repeatRule == ScheduleRepeatRule.CUSTOM && series.repeatDaysOfWeek.isNotEmpty())
    return when {
        weekly -> date.minusDays(ChronoUnit.DAYS.between(original, date) % 7)
        series.repeatRule == ScheduleRepeatRule.MONTHLY -> {
            var month = YearMonth.from(date)
            while (month.lengthOfMonth() < original.dayOfMonth) month = month.minusMonths(step)
            month.atDay(original.dayOfMonth)
        }
        series.repeatRule == ScheduleRepeatRule.YEARLY -> {
            var year = date.year
            val anniversary = java.time.MonthDay.from(original)
            while (!anniversary.isValidYear(year)) year = Math.subtractExact(year, series.repeatInterval)
            anniversary.atYear(year)
        }
        else -> date
    }
}
