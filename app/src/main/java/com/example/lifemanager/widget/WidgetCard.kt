package com.example.lifemanager.widget

import com.example.lifemanager.domain.model.Habit
import com.example.lifemanager.domain.model.HabitForest
import com.example.lifemanager.domain.model.HabitRecord
import com.example.lifemanager.domain.plan.*
import com.example.lifemanager.domain.usecase.HabitRules
import java.time.LocalDate
import java.time.ZoneId

internal enum class WidgetKind(val provider: Class<out DaybudWidget>) {
    TODAY(TodayWidget::class.java), MONTH(MonthWidget::class.java),
    HABITS(HabitsWidget::class.java), FOREST(ForestWidget::class.java), ANNIVERSARY(AnniversaryWidget::class.java)
}

internal data class WidgetCard(val kind: WidgetKind, val title: String, val body: String, val day: LocalDate,
    val marked: Set<LocalDate> = emptySet(), val forest: HabitForest? = null)

private fun String.brief() = replace(Regex("[\\r\\n]+"), " ").take(40)

internal fun planWidget(kind: WidgetKind, today: LocalDate, snapshot: PlanCalendarSnapshot): WidgetCard {
    val month = kind == WidgetKind.MONTH
    val mode = if (month) PlanCalendarMode.MONTH else PlanCalendarMode.DAY
    val days = PlanCalendarQuery.select(snapshot.plans, today, mode, ZoneId.of("Asia/Shanghai"),
        snapshot.exceptions, includeCompleted = true)
    val active = days.getValue(today).filterNot { it.plan.isCompleted }
    if (month) return WidgetCard(kind, "${today.year} 年 ${today.monthValue} 月", "今日待办 ${active.size} 项", today,
        days.filterValues { it.isNotEmpty() }.keys)
    val titles = active.take(3).joinToString("\n") { "·  ${it.plan.title.brief()}" }
    return WidgetCard(kind, "今日计划  ${today.monthValue}/${today.dayOfMonth}",
        if (active.isEmpty()) "今天没有待完成的安排" else "待完成 ${active.size} 项\n$titles", today)
}

internal fun habitWidget(today: LocalDate, habits: List<Habit>, records: List<HabitRecord>): WidgetCard {
    val done = records.filter { it.date == today }.mapTo(mutableSetOf()) { it.habitId }
    val pending = habits.filter { it.id !in done && HabitRules.isExpectedOn(it, today) }
    val titles = pending.take(3).joinToString("\n") { "·  ${it.name.brief()}" }
    return WidgetCard(WidgetKind.HABITS, "今日打卡  ${today.monthValue}/${today.dayOfMonth}",
        "已打卡 ${done.size} 项 · 待打卡 ${pending.size} 项" + if (titles.isEmpty()) "" else "\n$titles", today)
}

internal fun forestWidget(today: LocalDate, forest: HabitForest): WidgetCard =
    WidgetCard(WidgetKind.FOREST, "我的森林 · ${forest.trees.size} 棵",
        "成树 ${forest.trees.count { it.isMature }} 棵 · 水滴 ${forest.availableDrops.values.sum()} 滴", today, forest = forest)
