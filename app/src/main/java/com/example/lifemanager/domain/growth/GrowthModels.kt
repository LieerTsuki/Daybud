package com.example.lifemanager.domain.growth

import java.time.LocalDate

enum class FocusStatus { RUNNING, PAUSED, COMPLETED, CANCELLED }

data class FocusSession(
    val id: Long,
    val title: String,
    val planId: Long?,
    val durationMinutes: Int,
    val startedAtMillis: Long,
    val elapsedSeconds: Int,
    val status: FocusStatus,
    val habitId: Long? = null,
    val generation: Long? = null,
    val endedAtMillis: Long? = null,
    val rewarded: Boolean = false,
)

data class GoalStage(val name: String, val done: Boolean = false)

data class LongTermGoal(
    val id: Long,
    val title: String,
    val description: String,
    val targetDate: LocalDate?,
    val progress: Int,
    val createdAtMillis: Long,
    val stages: List<GoalStage> = emptyList(),
    val planId: Long? = null,
    val habitId: Long? = null,
    val diaryId: Long? = null,
    val generation: Long? = null,
    val auto: Boolean = false,
    val archived: Boolean = false,
)

data class FutureLetter(
    val id: Long,
    val title: String,
    val body: String,
    val openDate: LocalDate,
    val createdAtMillis: Long,
    val openedAtMillis: Long?,
)

data class Anniversary(
    val id: Long,
    val title: String,
    val date: LocalDate,
    val yearly: Boolean,
    val note: String,
    val createdAtMillis: Long,
    val lunar: Boolean = false,
    val advance: Int = 0,
    val color: Int = 0xFFDEF3E3.toInt(),
)

data class GrowthSnapshot(
    val focusHistory: List<FocusSession> = emptyList(),
    val activeFocus: FocusSession? = null,
    val goals: List<LongTermGoal> = emptyList(),
    val letters: List<FutureLetter> = emptyList(),
    val anniversaries: List<Anniversary> = emptyList(),
    val restUntil: Long? = null,
    val watering: Map<Long, Int> = emptyMap(),
    val reminders: Boolean = false,
)

internal fun Anniversary.solarDaysFrom(today: LocalDate): Long {
    val target = if (!yearly || date >= today) date else {
        val monthDay = java.time.MonthDay.from(date)
        val candidate = monthDay.atYear(today.year)
        if (candidate < today) monthDay.atYear(today.year + 1) else candidate
    }
    return java.time.temporal.ChronoUnit.DAYS.between(today, target)
}

internal fun Long.dayLabel() = when {
    this < 0 -> "已过 ${-this} 天"
    this == 0L -> "就是今天"
    else -> "还有 $this 天"
}

internal fun FocusSession.endDate(zone: java.time.ZoneId): LocalDate =
    java.time.Instant.ofEpochMilli(endedAtMillis ?: startedAtMillis + elapsedSeconds * 1000L)
        .atZone(zone).toLocalDate()

interface GrowthStore {
    fun load(): GrowthSnapshot
    fun save(snapshot: GrowthSnapshot)
}

val GrowthSnapshot.drops get() = focusHistory.count { it.rewarded } - watering.values.sum()
val GrowthSnapshot.trees get() = goals.filter { it.progress == 100 }.map { it.id } + letters.map { it.id }

fun GrowthSnapshot.relink(generation: Long?) = copy(
    focusHistory = focusHistory.map { it.copy(generation = it.generation?.let { generation }) },
    activeFocus = activeFocus?.copy(generation = activeFocus.generation?.let { generation }),
    goals = goals.map { it.copy(generation = it.generation?.let { generation }, auto = it.auto && generation != null) }
)
