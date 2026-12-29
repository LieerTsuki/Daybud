package com.example.lifemanager.platform

import android.icu.util.Calendar
import android.icu.util.ChineseCalendar
import android.icu.util.TimeZone
import com.example.lifemanager.domain.growth.*
import java.time.*
import java.time.temporal.ChronoUnit

val growthTimeZone: ZoneId = ZoneId.of("Asia/Shanghai")
private fun lunar(date: LocalDate) = ChineseCalendar(TimeZone.getTimeZone("Asia/Shanghai")).apply {
    timeInMillis = date.atTime(12, 0).atZone(growthTimeZone).toInstant().toEpochMilli()
}
fun lunarLabel(date: LocalDate): String = with(lunar(date)) {
    "农历" + (if (get(Calendar.IS_LEAP_MONTH) == 1) "闰" else "") +
        "${get(Calendar.MONTH) + 1}月${get(Calendar.DAY_OF_MONTH)}日"
}

// The chosen solar day anchors the lunar month. Prefer its leap counterpart when present.
fun Anniversary.daysFrom(today: LocalDate): Long {
    if (!yearly || !lunar || today <= date) return solarDaysFrom(today)
    val source = lunar(date)
    val month = source.get(Calendar.MONTH)
    val day = source.get(Calendar.DAY_OF_MONTH)
    val leap = source.get(Calendar.IS_LEAP_MONTH)
    val year = lunar(today).get(Calendar.EXTENDED_YEAR)
    for (offset in 0..2) {
        val target = lunar(today)
        fun select(flag: Int) {
            target.clear()
            target.set(Calendar.EXTENDED_YEAR, year + offset)
            target.set(Calendar.MONTH, month)
            target.set(Calendar.IS_LEAP_MONTH, flag)
            target.set(Calendar.DAY_OF_MONTH, 1)
            target.set(Calendar.HOUR_OF_DAY, 12)
        }
        select(leap)
        if (target.get(Calendar.MONTH) != month || target.get(Calendar.IS_LEAP_MONTH) != leap) select(0)
        target.set(Calendar.DAY_OF_MONTH, minOf(day, target.getActualMaximum(Calendar.DAY_OF_MONTH)))
        val result = Instant.ofEpochMilli(target.timeInMillis).atZone(growthTimeZone).toLocalDate()
        if (result >= today) return ChronoUnit.DAYS.between(today, result)
    }
    error("无法计算农历日期")
}
