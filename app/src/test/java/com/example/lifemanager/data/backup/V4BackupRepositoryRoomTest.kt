package com.example.lifemanager.data.backup

import android.app.Application
import com.example.lifemanager.data.growth.GrowthStorage
import com.example.lifemanager.domain.growth.*
import com.example.lifemanager.notification.events
import com.example.lifemanager.data.diary.RoomDiaryRepository
import com.example.lifemanager.data.plan.PlanRepositoryImpl
import com.example.lifemanager.domain.model.ScheduleRepeatRule
import com.example.lifemanager.domain.plan.*
import com.example.lifemanager.domain.diary.*
import java.time.Instant
import com.example.lifemanager.data.local.V6RoomFixture
import com.example.lifemanager.data.repository.DataGenerationRepositoryImpl
import com.example.lifemanager.domain.backup.*
import com.example.lifemanager.domain.maintenance.*
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import kotlin.test.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28],application=Application::class)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class V4BackupRepositoryRoomTest {
    @Test fun growthRoundTripClearAndOlderFormatsPreserveDetachedData() = runBlocking {
        V6RoomFixture().use { fixture ->
            val db = fixture.database
            val diary = RoomDiaryRepository(db, MaintenanceCoordinator(DataGenerationRepositoryImpl(db)), Clock.systemUTC())
            val backup = V4BackupRepository(db, V2BackupRepositoryImpl(db, db.backupSnapshotDao()), diary)
            val mutations = V4BackupMutationRepository(db, V2BackupMutationRepositoryImpl(db, db.backupSnapshotDao()), diary)
            val day = LocalDate.of(2026, 12, 29)
            val sample = GrowthSnapshot(
                goals = listOf(LongTermGoal(1, "目标", "", day, 100, 1, generation = 0)),
                anniversaries = listOf(Anniversary(2, "纪念日", day.plusDays(3), true, "", 2, advance = 3)),
                focusHistory = listOf(FocusSession(3, "测试", null, 1, 30, 60, FocusStatus.COMPLETED, rewarded = true)),
                watering = mapOf(1L to 1), reminders = true)
            GrowthStorage.write(db, sample)
            val doc = V2BackupFixtures.document(backup.snapshot())
            val codec = V4BackupManifest()
            val raw = codec.encode(doc)
            val decoded = codec.decode(raw)
            assertEquals(sample, decoded.payload.growth)
            assertFailsWith<BackupValidationException> {
                codec.decode(raw.decodeToString().replace("目标", "篡改").toByteArray())
            }
            val old = codec.decode(codec.encode(doc.copy(payload = doc.payload.copy(growth = null))))
            mutations.replace(DataGeneration(0), old.payload)
            assertEquals(sample.relink(null), GrowthStorage.read(db))
            mutations.clearBusinessData(DataGeneration(1))
            assertEquals(GrowthSnapshot(), GrowthStorage.read(db))
            mutations.replace(DataGeneration(2), decoded.payload)
            assertEquals(sample.relink(3L), GrowthStorage.read(db))
            val due = sample.events(Instant.parse("2026-12-29T00:00:00Z").toEpochMilli())
            assertEquals(Instant.parse("2026-12-29T01:00:00Z").toEpochMilli(), due.single { it.key == "before2" }.time)
        }
    }

    @Test fun recurrenceActionsSurviveV4RestoreAndRejectOldGeneration(): Unit = runBlocking {
        V6RoomFixture().use { fixture ->
            val db = fixture.database
            val maintenance = MaintenanceCoordinator(DataGenerationRepositoryImpl(db))
            val clock = Clock.systemUTC()
            val diary = RoomDiaryRepository(db, maintenance, clock)
            val backup = V4BackupRepository(db, V2BackupRepositoryImpl(db, db.backupSnapshotDao()), diary)
            val mutations = V4BackupMutationRepository(db, V2BackupMutationRepositoryImpl(db, db.backupSnapshotDao()), diary)
            val repo = PlanRepositoryImpl(db, db.planDao(), clock)
            val day = LocalDate.of(2026, 12, 28)
            val old = DataGeneration(0)
            val series = Plan(title = "阅读", timeZone = "Asia/Shanghai", createdAt = Instant.EPOCH, updatedAt = Instant.EPOCH,
                timeMode = PlanTimeMode.ALL_DAY, allDayStartDate = day, allDayEndDate = day, repeatRule = ScheduleRepeatRule.DAILY)
            val id = repo.save(series, listOf("成长"), old)
            val source = repo.get(id)!!
            val completed = repo.changeOccurrence(source, day, OccurrenceAction.COMPLETE, old)
            repo.changeOccurrence(source, day.plusDays(2), OccurrenceAction.SKIP, old)
            repo.changeOccurrence(source, day.plusDays(1), OccurrenceAction.SPLIT, old)
            val before = repo.readCalendarSnapshot()
            val codec = V4BackupManifest()
            val decoded = codec.decode(codec.encode(V2BackupFixtures.document(backup.snapshot()))).payload
            mutations.clearBusinessData(old)
            mutations.replace(DataGeneration(1), decoded)
            assertEquals(before, repo.readCalendarSnapshot())
            assertEquals(listOf("成长"), repo.get(completed)!!.tagNames)
            assertTrue(repo.get(completed)!!.isCompleted)
            assertFailsWith<StaleGenerationException> { repo.setCompleted(completed, false, old) }
            repo.setCompleted(completed, false, DataGeneration(2))
            assertFalse(repo.get(completed)!!.isCompleted)
        }
    }

    @Test fun mixedCloudExcerptAndSummaryReviewsSurviveManifestRestoreAndDeleteWithTheirSource():Unit=runBlocking {
        V6RoomFixture().use { fixture ->
            val db = fixture.database
            val generations = DataGenerationRepositoryImpl(db)
            val maintenance = MaintenanceCoordinator(generations)
            val diary = RoomDiaryRepository(db, maintenance, Clock.systemUTC())
            val repo = V4BackupRepository(db, V2BackupRepositoryImpl(db, db.backupSnapshotDao()), diary)
            val mutations = V4BackupMutationRepository(db, V2BackupMutationRepositoryImpl(db, db.backupSnapshotDao()), diary)
            val day = LocalDate.now(Clock.systemUTC())
            val draft = diary.createDraft(DataGeneration(0), day)
            val updated = diary.saveDraft(draft.copy(body="散步后准备学习。"), draft.revision, DataGeneration(0))
            val entry = diary.commitDraft(updated.id, updated.revision, DataGeneration(0))
            val snapshot = diary.snapshotRange(day, day, DataGeneration(0))
            val titles = listOf("生活回顾", "心情变化", "重要时刻", "个人成长", "温暖寄语")
            val historical = listOf("https://old.example", "phone-offline:" + "a".repeat(64), "phone-summary:v1:" + "a".repeat(64)).mapIndexed { i, provider ->
                DiaryReview("historical-$i", day, day, Instant.ofEpochMilli(123),
                    titles.map { DiaryReviewSection(it, "原样保留的历史内容-$i", listOf(entry.id)) },
                    listOf(DiarySourceRevision(entry.id, entry.revision)), provider=provider,model="old-model",inputHash="b".repeat(64))
            }
            historical.forEach { diary.saveReview(it, snapshot) }
            val full = repo.snapshot()
            val codec = V4BackupManifest()
            val decoded = codec.decode(codec.encode(V2BackupFixtures.document(full))).payload
            assertEquals(full, decoded)
            mutations.clearBusinessData(DataGeneration(0))
            assertTrue(repo.snapshot().diary!!.reviews.isEmpty())
            mutations.replace(DataGeneration(1), decoded)
            assertEquals(full, repo.snapshot())
            assertFailsWith<StaleGenerationException> { diary.saveReview(historical.first().copy(id="late-result"), snapshot) }
            diary.deleteEntry(entry.id, entry.revision, DataGeneration(2))
            assertTrue(repo.snapshot().diary!!.reviews.isEmpty())
        }
    }
    @Test fun durableReferencesAndExportPinsProtectRollbackAndRestoreButClearCollectsOrphans():Unit=runBlocking {
        val folder=java.nio.file.Files.createTempDirectory("v4-commit-gc").toFile()
        try { V6RoomFixture().use { fixture ->
            val db=fixture.database
            val storage=com.example.lifemanager.data.diary.FileDiaryStorage(folder)
            val generations=DataGenerationRepositoryImpl(db)
            val diary=RoomDiaryRepository(db,MaintenanceCoordinator(generations),Clock.systemUTC(),storage)
            val repo=V4BackupRepository(db,V2BackupRepositoryImpl(db,db.backupSnapshotDao()),diary)
            val mutations=V4BackupMutationRepository(db,V2BackupMutationRepositoryImpl(db,db.backupSnapshotDao()),diary,storage)
            val imported=storage.importPinned(java.io.ByteArrayInputStream(byteArrayOf(1,2,3)),"image/jpeg")
            val draft=diary.createDraft(DataGeneration(0),LocalDate.now(Clock.systemUTC()))
            diary.saveDraft(draft.copy(body="附件内容",media=listOf(imported.media)),draft.revision,DataGeneration(0))
            imported.pin.close()
            val before=repo.snapshot()
            assertFails { mutations.replace(DataGeneration(0),before.copy(diary=before.diary!!.copy(entrySequence=-1))) }
            assertEquals(DataGeneration(0),generations.current())
            assertTrue(storage.file(imported.media).isFile)
            val failingDiary=object:com.example.lifemanager.domain.diary.DiaryRepository by diary {
                override suspend fun clearWithinExistingTransaction() {
                    diary.clearWithinExistingTransaction()
                    error("Simulated failure after deleting diary rows")
                }
            }
            val failing=V4BackupMutationRepository(db,V2BackupMutationRepositoryImpl(db,db.backupSnapshotDao()),failingDiary,storage)
            assertFails { failing.clearBusinessData(DataGeneration(0)) }
            assertEquals(DataGeneration(0),generations.current())
            assertEquals(before,repo.snapshot())
            assertTrue(storage.file(imported.media).isFile)
            val exportPin=storage.withGate { storage.pin(before.diary!!.media) }
            mutations.clearBusinessData(DataGeneration(0))
            assertTrue(storage.file(imported.media).isFile)
            exportPin.close()
            val orphan=storage.importPinned(java.io.ByteArrayInputStream(byteArrayOf(9)),"image/jpeg")
            orphan.pin.close()
            mutations.replace(DataGeneration(1),before)
            assertTrue(storage.file(imported.media).isFile)
            assertFalse(storage.file(orphan.media).exists())
            mutations.clearBusinessData(DataGeneration(2))
            assertFalse(storage.file(imported.media).exists())
        } } finally { folder.deleteRecursively() }
    }
    @Test fun historicalRestorePreservesDiaryAndNewRestoreReplacesItAtomically():Unit=runBlocking {
        V6RoomFixture().use { fixture ->
            val db=fixture.database
            val generations=DataGenerationRepositoryImpl(db)
            val diary=RoomDiaryRepository(db,MaintenanceCoordinator(generations),Clock.systemUTC())
            val legacy=V2BackupRepositoryImpl(db,db.backupSnapshotDao())
            val repo=V4BackupRepository(db,legacy,diary)
            val mutations=V4BackupMutationRepository(db,V2BackupMutationRepositoryImpl(db,db.backupSnapshotDao()),diary)
            val draft=diary.createDraft(DataGeneration(0),LocalDate.now(Clock.systemUTC()))
            val saved=diary.saveDraft(draft.copy(body="手机里的真实草稿"),draft.revision,DataGeneration(0))
            val full=repo.snapshot()
            assertEquals(saved,full.diary!!.drafts.single())
            assertEquals(DataGeneration(1),mutations.replace(DataGeneration(0),full.copy(diary=null)))
            assertEquals(saved,diary.readDraft(saved.id))
            val empty=full.copy(diary=com.example.lifemanager.domain.diary.DiaryBackupSnapshot())
            assertEquals(DataGeneration(2),mutations.replace(DataGeneration(1),empty))
            assertNull(diary.readDraft(saved.id))
            assertEquals(DataGeneration(3),mutations.replace(DataGeneration(2),full))
            assertEquals(saved,diary.readDraft(saved.id))
        }
    }

    @Test fun failedDiaryReplacementRollsBackLegacyRowsAndGeneration():Unit=runBlocking {
        V6RoomFixture().use { fixture ->
            val db=fixture.database
            val generations=DataGenerationRepositoryImpl(db)
            val diary=RoomDiaryRepository(db,MaintenanceCoordinator(generations),Clock.systemUTC())
            val legacy=V2BackupRepositoryImpl(db,db.backupSnapshotDao())
            val repo=V4BackupRepository(db,legacy,diary)
            val mutations=V4BackupMutationRepository(db,V2BackupMutationRepositoryImpl(db,db.backupSnapshotDao()),diary)
            val before=repo.snapshot()
            val invalid=com.example.lifemanager.domain.diary.DiaryBackupSnapshot(entrySequence=-1)
            assertFails { mutations.replace(DataGeneration(0),before.copy(diary=invalid)) }
            assertEquals(DataGeneration(0),generations.current())
            assertEquals(before,repo.snapshot())
        }
    }
}
