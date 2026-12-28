package com.example.lifemanager.data.plan

import android.database.Cursor
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import androidx.sqlite.db.SimpleSQLiteQuery
import com.example.lifemanager.data.local.entity.TagEntity
import com.example.lifemanager.domain.maintenance.DataGeneration
import com.example.lifemanager.domain.maintenance.StaleGenerationException
import com.example.lifemanager.domain.model.Tag
import com.example.lifemanager.domain.plan.*
import com.example.lifemanager.domain.model.ScheduleRepeatRule
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PlanRepositoryImpl(
    private val database: RoomDatabase,
    private val dao: PlanDao,
    private val clock: Clock,
) : PlanRepository, OccurrenceRepository {
    // Room already loads exceptions as a relation in the same transaction as each plan.
    override suspend fun loadCalendarSnapshot(): PlanCalendarSnapshot {
        val rows = dao.observeAll().first()
        validateTree(rows.map { it.entity })
        return PlanCalendarSnapshot(rows.map { it.toPlan() }, rows.associate { row ->
            row.entity.id to row.exceptions.map { it.toDomain() }.sortedBy { it.occurrenceDate }
        })
    }

    override suspend fun changeOccurrence(series: Plan, date: LocalDate, action: OccurrenceAction,
        expected: DataGeneration): Long = mutate(expected) {
        val row = requireExisting(series.id)
        if (row.toPlan() != series) throw PlanEditChangedException()
        require(series.isRepeating && !series.isCompleted)
        require(PlanRecurrence.starts(series, date, date, PlanExpansionBudget(10)).any())
        val restore = action == OccurrenceAction.RESTORE
        val day = date.toEpochDay()
        require(row.exceptions.any { it.occurrenceDate == day && it.isCancelled } == restore)
        if (action == OccurrenceAction.SPLIT) return@mutate splitSeries(row, series, date)
        val exception = PlanExceptionEntity(series.id, day, !restore)
        if (dao.updateException(exception) == 0) dao.insertException(exception)
        if (restore || action == OccurrenceAction.SKIP) return@mutate series.id

        // Exclude the original slot and persist its independent replacement atomically.
        // A rollback also restores the original reminder source and all tag links.
        val target = if (action == OccurrenceAction.DEFER) date.plusDays(1) else date
        val now = clock.millis()
        val completed = action == OccurrenceAction.COMPLETE
        val single = row.entity.copy(id = 0, parentId = series.id, repeatRule = ScheduleRepeatRule.NONE,
            repeatDaysOfWeek = null, repeatInterval = 1, repeatEndDate = null, createdAt = now, updatedAt = now,
            isCompleted = completed, completedAt = now.takeIf { completed })
        val detached = when (val slot = occurrenceAt(series, target, ZoneId.of(series.timeZone)).time) {
            is PlanOccurrenceTime.Timed -> single.copy(startAt = slot.start.toEpochMilli(), endAt = slot.end.toEpochMilli())
            is PlanOccurrenceTime.AllDay -> single.copy(allDayStartDate = slot.first.toEpochDay(),
                allDayEndDate = slot.lastInclusive.toEpochDay())
            else -> error("Only intervals can repeat")
        }
        val id = dao.insert(detached).also { check(it > 0) }
        detached.copy(id = id).toDomain()
        dao.insertLinks(row.tags.map { PlanTagCrossRef(id, it.id) })
        id
    }

    private suspend fun splitSeries(row: PlanWithRelations, series: Plan, date: LocalDate): Long {
        val anchor = splitAnchor(series, date)
        val zone = ZoneId.of(series.timeZone)
        val now = clock.millis()
        val next = row.entity.copy(id = 0, createdAt = now, updatedAt = now)
        val replacement = when (val slot = occurrenceAt(series, anchor, zone).time) {
            is PlanOccurrenceTime.Timed -> {
                // A new anchor in a DST gap must not silently shift all subsequent starts.
                require(slot.start.atZone(zone).toLocalTime() == series.startAt!!.atZone(zone).toLocalTime())
                next.copy(startAt = slot.start.toEpochMilli(), endAt = slot.end.toEpochMilli())
            }
            is PlanOccurrenceTime.AllDay -> next.copy(allDayStartDate = slot.first.toEpochDay(),
                allDayEndDate = slot.lastInclusive.toEpochDay())
            else -> error("Only intervals can repeat")
        }
        check(dao.update(row.entity.copy(repeatEndDate = date.minusDays(1).toEpochDay(), updatedAt = now)) == 1)
        val id = dao.insert(replacement).also { check(it > 0) }
        dao.insertLinks(row.tags.map { PlanTagCrossRef(id, it.id) })
        PlanRecurrence.starts(series, anchor, date.minusDays(1), PlanExpansionBudget(100)).forEach {
            dao.insertException(PlanExceptionEntity(id, it.toEpochDay(), true))
        }
        row.exceptions.filter { it.occurrenceDate >= date.toEpochDay() }.forEach {
            dao.insertException(it.copy(planId = id))
        }
        return id
    }

    override fun observeAll(): Flow<List<Plan>> = dao.observeAll().map { rows ->
        validateTree(rows.map { it.entity })
        rows.map { it.toPlan() }
    }

    override fun observeTags(): Flow<List<Tag>> = dao.observeTags().map { rows -> rows.map { it.toPlanTag() } }

    override suspend fun get(id: Long): Plan? = database.withTransaction {
        val row = dao.find(id) ?: return@withTransaction null
        validateParent(id, row.entity.parentId)
        row.toPlan()
    }

    override suspend fun getExceptions(id: Long): List<PlanException> = database.withTransaction {
        dao.exceptions(id).map { it.toDomain() }
    }

    override suspend fun findLegacyPlan(source: PlanLegacySource, legacyId: Long): Long? =
        dao.findLegacy(LegacyPlanSource.valueOf(source.name), legacyId)

    override suspend fun save(plan: Plan, tagNames: List<String>, expected: DataGeneration): Long = mutate(expected) {
        require(plan.id >= 0) { "Invalid plan identity" }
        val stored = if (plan.id == 0L) null else requireExisting(plan.id)
        val error = PlanRules.validateEdit(plan, stored?.toPlan())
        require(error == null) { "Invalid edited plan: $error" }
        val previous = stored?.entity
        if (previous == null) require(!plan.isCompleted && plan.completedAt == null) { "New plan must start pending" }
        validateParent(plan.id, plan.parentId)
        val now = clock.instant()
        val entity = plan.toEntity(now, previous)
        val id = if (previous == null) dao.insert(entity).also { check(it > 0) }
            else { check(dao.update(entity) == 1) { "Plan disappeared during edit" }; plan.id }
        val linkedTags = stored?.tags.orEmpty().associateBy { it.name }
        val tags = tagNames.mapNotNull { rawName ->
            // Historical raw names (including blank ones) identify existing linked tags exactly.
            linkedTags[rawName] ?: rawName.trim().takeIf(String::isNotEmpty)?.let { name ->
                dao.findTag(name) ?: run {
                    dao.insertTag(TagEntity(name = name, color = 0xFF000000.toInt() or (name.hashCode() and 0x00FFFFFF),
                        createdAt = now.toEpochMilli()))
                    checkNotNull(dao.findTag(name)) { "Tag could not be saved" }
                }
            }
        }.distinctBy { it.id }
        dao.deleteLinks(id)
        currentCoroutineContext().ensureActive()
        dao.insertLinks(tags.map { PlanTagCrossRef(id, it.id) })
        id
    }

    override suspend fun setCompleted(id: Long, completed: Boolean, expected: DataGeneration): Unit = mutate(expected) {
        val row = requireExisting(id).entity
        val current = row.toDomain()
        val updated = if (completed) PlanRules.complete(current, clock.instant())
            else PlanRules.undoCompletion(current, clock.instant())
        if (updated != current) {
            check(dao.update(row.copy(isCompleted = updated.isCompleted,
                completedAt = updated.completedAt?.toEpochMilli(), updatedAt = updated.updatedAt.toEpochMilli())) == 1)
        }
    }

    override suspend fun delete(id: Long, expected: DataGeneration): Unit = mutate(expected) {
        check(dao.delete(id) == 1) { "Plan no longer exists" }
    }

    override suspend fun saveException(value: PlanException, expected: DataGeneration): Unit = mutate(expected) {
        requireExisting(value.planId)
        val entity = PlanExceptionEntity(value.planId, value.occurrenceDate.toEpochDay(), value.isCancelled)
        if (dao.updateException(entity) == 0) dao.insertException(entity)
    }

    private suspend fun requireExisting(id: Long): PlanWithRelations {
        check(id > 0) { "Invalid plan identity" }
        val row = checkNotNull(dao.find(id)) { "Plan no longer exists" }
        validateParent(id, row.entity.parentId)
        row.toPlan()
        return row
    }

    private suspend fun validateParent(id: Long, parentId: Long?) {
        val path = HashSet<Long>()
        if (id > 0) path.add(id)
        var current = parentId
        while (current != null) {
            require(current > 0 && path.add(current)) { "Invalid parent or parent cycle" }
            current = requireNotNull(dao.findEntity(current)) { "Missing parent plan" }.parentId
        }
    }

    private fun validateTree(rows: List<PlanEntity>) {
        val parents = rows.associate { it.id to it.parentId }
        val done = HashSet<Long>()
        for (id in parents.keys) {
            val path = HashSet<Long>()
            var current: Long? = id
            while (current != null && current !in done) {
                require(current > 0 && current in parents && path.add(current)) { "Missing parent or parent cycle" }
                current = parents.getValue(current)
            }
            done.addAll(path)
        }
    }

    private fun PlanWithRelations.toPlan(): Plan {
        exceptions.forEach { it.toDomain() }
        return entity.toDomain(tags.sortedWith(compareBy<TagEntity> { it.name }.thenBy { it.id }))
    }

    private fun PlanExceptionEntity.toDomain(): PlanException =
        PlanException(planId, LocalDate.ofEpochDay(occurrenceDate), isCancelled)

    private suspend fun <T> mutate(expected: DataGeneration, block: suspend () -> T): T = database.withTransaction {
        cancellablePlanWriteBody {
            checkGeneration(expected)
            val result = block()
            currentCoroutineContext().ensureActive()
            // Detect unexpected metadata changes made by triggers before committing business writes.
            checkGeneration(expected)
            result
        }
    }

    private fun checkGeneration(expected: DataGeneration) {
        dao.read(SimpleSQLiteQuery("SELECT id, generation FROM app_maintenance")).use { cursor ->
            check(cursor.moveToFirst() && cursor.getType(0) == Cursor.FIELD_TYPE_INTEGER &&
                cursor.getLong(0) == 1L && cursor.getType(1) == Cursor.FIELD_TYPE_INTEGER) { "Local generation missing or corrupt" }
            val generation = cursor.getLong(1)
            check(generation >= 0 && !cursor.moveToNext()) { "Invalid local generation" }
            if (generation != expected.value) throw StaleGenerationException()
        }
    }
}
