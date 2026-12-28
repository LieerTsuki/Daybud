package com.example.lifemanager.domain.plan

import com.example.lifemanager.domain.maintenance.DataGeneration
import com.example.lifemanager.domain.model.Tag
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

data class PlanCalendarSnapshot(val plans: List<Plan>, val exceptions: Map<Long, List<PlanException>>)
enum class OccurrenceAction { COMPLETE, SKIP, RESTORE, DETACH, DEFER, SPLIT }

interface OccurrenceRepository {
    suspend fun loadCalendarSnapshot(): PlanCalendarSnapshot
    suspend fun changeOccurrence(series: Plan, date: LocalDate, action: OccurrenceAction, expected: DataGeneration): Long
}

suspend fun PlanRepository.readCalendarSnapshot(): PlanCalendarSnapshot {
    if (this is OccurrenceRepository) return loadCalendarSnapshot()
    val plans = observeAll().first()
    return PlanCalendarSnapshot(plans, plans.associate { it.id to getExceptions(it.id) })
}

data class PlanException(val planId: Long, val occurrenceDate: LocalDate, val isCancelled: Boolean)
enum class PlanLegacySource { TODO, SCHEDULE }

/** Mutations must be admitted by the shared maintenance coordinator before invoking this boundary.
 * Each mutation additionally checks the original token atomically with its Room write.
 */
interface PlanRepository {
    fun observeAll(): Flow<List<Plan>>
    fun observeTags(): Flow<List<Tag>>
    suspend fun get(id: Long): Plan?
    suspend fun getExceptions(id: Long): List<PlanException>
    suspend fun findLegacyPlan(source: PlanLegacySource, legacyId: Long): Long?
    /** tagNames is the desired selection. Exact existing raw names retain their linked identity;
     * only newly added names are trimmed. Completion is a separate operation, not overwritten by edit.
     */
    suspend fun save(plan: Plan, tagNames: List<String>, expected: DataGeneration): Long
    suspend fun setCompleted(id: Long, completed: Boolean, expected: DataGeneration)
    suspend fun delete(id: Long, expected: DataGeneration)
    suspend fun saveException(value: PlanException, expected: DataGeneration)
}
