package com.example.lifemanager.ui.diary

import androidx.lifecycle.viewModelScope
import com.example.lifemanager.domain.diary.*
import com.example.lifemanager.domain.maintenance.*
import com.example.lifemanager.ui.common.GenerationAccess
import java.lang.reflect.Proxy
import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Test
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class DiaryViewModelTest {
    @Test fun leapYearIncludesFeb29AndCountsEveryEntryUsingLatestMarkedMood() {
        val leap = LocalDate.parse("2024-02-29")
        val entry = DiaryEntry(1, leap, "早", "春风", DiaryMood.CALM, emptyList(), Instant.EPOCH, Instant.EPOCH, 1)
        val months = moodYear(2024, listOf(
            entry, entry.copy(id = 2, mood = DiaryMood.HAPPY), entry.copy(id = 3, mood = null),
            entry.copy(id = 4, date = LocalDate.parse("2024-12-31"), mood = null),
            entry.copy(id = 5, date = LocalDate.parse("2025-01-01"))
        ))
        assertEquals(366, months.sumOf { it.days.size })
        assertEquals(leap, months[1].days.last().date)
        assertEquals(3, months[1].days.last().count)
        assertEquals(DiaryMood.HAPPY, months[1].days.last().mood)
        assertContains(months[1].description, "29日开心，3篇")
        assertContains(months.last().description, "31日未标记，1篇")
        assertEquals(0, months.first().days.first().count)
        assertEquals(365, moodYear(2025, emptyList()).sumOf { it.days.size })
    }

    @Test fun memoryBrowserAndMonthJumpKeepAllEntriesFromSameDay() = scenario { w ->
        val date = LocalDate.parse("2024-10-19")
        val entry = DiaryEntry(1, date, "早", "日出", DiaryMood.HAPPY, emptyList(), w.now, w.now, 1)
        val owner = World(StandardTestDispatcher(testScheduler), listOf(entry, entry.copy(id = 2), entry.copy(id = 3, date = date.plusDays(1))))
        try {
            runCurrent()
            val model = owner.model
            assertEquals(listOf(2L, 1L), model.uiState.value.memories.map { it.id })
            model.openMonth(YearMonth.from(date), model.uiState.value.stamp)
            assertEquals(DiarySection.CALENDAR, model.uiState.value.section)
            assertEquals(3, model.uiState.value.visibleEntries.size)
            model.selectDate(date, model.uiState.value.stamp)
            assertEquals(listOf(2L, 1L), model.uiState.value.visibleEntries.map { it.id })
        } finally { owner.model.viewModelScope.cancel() }
    }

    @Test fun footprintsFillBlankDraftAndRejectStaleOrBackdatedInput() = scenario { w ->
        w.model.newEntry(w.model.uiState.value.stamp)
        runCurrent()
        val old = w.model.uiState.value.stamp
        w.model.appendText("开头  ", old, todayOnly = true)
        w.model.appendText("过时", old, todayOnly = true)
        w.model.changeDate(LocalDate.parse("2026-10-18"), w.model.uiState.value.stamp)
        w.model.appendText("今日", w.model.uiState.value.stamp, todayOnly = true)
        assertEquals("开头  ", w.model.uiState.value.draft?.body)
        w.model.appendText("模板", w.model.uiState.value.stamp)
        w.model.leave(w.model.uiState.value.stamp)
        runCurrent()
        assertEquals("开头  \n\n模板", w.persisted.body)
    }

    @Test fun searchChecksWholeBodyTitleAndResetsOnGenerationChange() = scenario { w ->
        val now = w.now
        val entry = DiaryEntry(1, LocalDate.parse("2026-10-19"), "秋", "落叶".repeat(1200)+"River", DiaryMood.CALM, emptyList(), now, now, 0)
        val other = entry.copy(id = 2, title = "RIVER", body = "散步")
        val state = DiaryUiState(entries = listOf(entry, other, entry.copy(id = 3, body = "山顶")), query = " river ")
        assertEquals(listOf(entry, other), state.visibleEntries)
        val stamp = w.model.uiState.value.stamp
        w.model.search("旧数据", stamp)
        assertEquals("旧数据", w.model.uiState.value.query)
        w.generation.value = DataGeneration(5)
        runCurrent()
        w.model.search("过期输入", stamp)
        assertEquals("", w.model.uiState.value.query)
    }

    @Test fun writingSummaryCountsUnicodeCodePointsAndEveryMood() {
        val time = Instant.EPOCH
        val entry = DiaryEntry(1, LocalDate.parse("2026-10-19"), "标题", "中  文\n🌱", DiaryMood.CALM, emptyList(), time, time, 0)
        val stats = writingSummary(listOf(entry, entry.copy(id = 2, body = " A ", mood = null)))
        assertEquals(4L, stats.characters)
        assertEquals(1, stats.days)
        assertEquals(1, stats.moods[DiaryMood.CALM])
        assertEquals(1, stats.moods[null])
    }

    @Test fun pdfOnlyIncludesSelectedMonthChronologicallyAndConsumesTicketOnce() = scenario { w ->
        val entry = DiaryEntry(1, LocalDate.parse("2026-10-19"), "秋", "落叶", DiaryMood.CALM, emptyList(), w.now, w.now, 0)
        val older = entry.copy(id = 2, date = LocalDate.parse("2026-10-01"))
        val other = entry.copy(id = 3, date = LocalDate.parse("2025-10-01"))
        val owner = World(StandardTestDispatcher(testScheduler), listOf(entry, older, other))
        try {
            runCurrent()
            val stamp = owner.model.uiState.value.stamp
            assertNotNull(owner.model.beginPdf(stamp))
            owner.model.finishPdf(null)
            assertNotNull(owner.model.beginPdf(stamp))
            val exports = mutableListOf<List<Long>>()
            owner.model.finishPdf { month, entries ->
                assertEquals(YearMonth.of(2026, 10), month)
                exports.add(entries.map { it.id })
            }
            runCurrent()
            owner.model.finishPdf { _, _ -> fail("Duplicate result") }
            runCurrent()
            assertEquals(listOf(listOf(2L, 1L)), exports)
            assertFalse(owner.model.uiState.value.busy)
        } finally { owner.model.viewModelScope.cancel() }
    }

    @Test fun pdfPickerDoesNotLeakEntriesAcrossGenerationChanges() = scenario { w ->
        val entry = DiaryEntry(1, LocalDate.parse("2026-10-19"), "秋", "落叶", DiaryMood.CALM, emptyList(), w.now, w.now, 0)
        val owner = World(StandardTestDispatcher(testScheduler), listOf(entry))
        try {
            runCurrent()
            val stamp = owner.model.uiState.value.stamp
            assertNotNull(owner.model.beginPdf(stamp))
            owner.generation.value = DataGeneration(5)
            runCurrent()
            var writes = 0
            owner.model.finishPdf { _, _ -> writes++ }
            runCurrent()
            assertEquals(0, writes)
            assertNull(owner.model.beginPdf(stamp))
        } finally { owner.model.viewModelScope.cancel() }
    }

    @Test fun changingMonthClearsPreviousDayFilter() = scenario { w ->
        val stamp = w.model.uiState.value.stamp
        w.model.showSection(DiarySection.CALENDAR, stamp)
        w.model.selectDate(LocalDate.parse("2026-10-19"), stamp)
        w.model.changeMonth(-1, stamp)
        assertEquals(YearMonth.of(2026, 9), w.model.uiState.value.month)
        assertNull(w.model.uiState.value.selectedDate)
    }

    @Test fun calendarShowsOnlyEntriesInDisplayedMonth() {
        val now = Instant.parse("2026-10-19T04:00:00Z")
        val entry = DiaryEntry(1, LocalDate.parse("2026-10-19"), "秋", "落叶", DiaryMood.CALM, emptyList(), now, now, 0)
        val previous = entry.copy(id = 2, date = LocalDate.parse("2026-09-30"))
        val state = DiaryUiState(entries = listOf(entry, previous), section = DiarySection.CALENDAR, month = YearMonth.of(2026, 10))
        assertEquals(listOf(entry), state.visibleEntries)
        assertEquals(listOf(entry, previous), state.copy(section = DiarySection.LIST).visibleEntries)
    }

    @Test fun `initial publication reads diary content only once`() = scenario { w ->
        assertFalse(w.model.uiState.value.loading)
        assertEquals(1,w.contentReads)
    }
    @Test fun `idle input persists after one second and explicit leave flushes latest text`() = scenario { w ->
        w.model.newEntry(w.model.uiState.value.stamp); runCurrent()
        w.model.changeBody("第一段", w.model.uiState.value.stamp)
        advanceTimeBy(999); runCurrent(); assertEquals("", w.persisted.body)
        advanceTimeBy(1); runCurrent(); assertEquals("第一段", w.persisted.body)
        w.model.changeBody("离开前最后一句", w.model.uiState.value.stamp)
        w.model.leave(w.model.uiState.value.stamp); runCurrent()
        assertEquals("离开前最后一句", w.persisted.body)
        assertNull(w.model.uiState.value.draft)
    }
    @Test fun `continuous input persists within five seconds without losing newer edits`() = scenario { w ->
        w.model.newEntry(w.model.uiState.value.stamp); runCurrent()
        repeat(11) { n ->
            w.model.changeBody("文字$n", w.model.uiState.value.stamp)
            advanceTimeBy(450); runCurrent()
        }
        assertEquals("", w.persisted.body)
        advanceTimeBy(50); runCurrent(); assertEquals("文字10", w.persisted.body)
    }
    @Test fun `stale picker cannot attach to a reopened draft`() = scenario { w ->
        w.model.newEntry(w.model.uiState.value.stamp); runCurrent()
        val picker = w.model.beginPicker(w.model.uiState.value.stamp)!!
        w.model.leave(w.model.uiState.value.stamp); runCurrent()
        w.model.resumeDraft("draft", w.model.uiState.value.stamp); runCurrent()
        w.model.importSelected(listOf("content://old"), picker); runCurrent()
        assertEquals(0, w.mediaReads)
        assertTrue(w.model.uiState.value.draft!!.media.isEmpty())
    }
    @Test fun `data replacement invalidates editor and late selection`() = scenario { w ->
        w.model.newEntry(w.model.uiState.value.stamp); runCurrent()
        val picker = w.model.beginPicker(w.model.uiState.value.stamp)!!
        w.generation.value = DataGeneration(5); runCurrent()
        w.model.importSelected(listOf("content://old"), picker); runCurrent()
        assertEquals(0, w.mediaReads); assertNull(w.model.uiState.value.draft)
    }
    @Test fun `failed autosave keeps input and retry persists same draft`() = scenario { w ->
        w.model.newEntry(w.model.uiState.value.stamp); runCurrent()
        w.failSave = true
        w.model.changeBody("保留这段", w.model.uiState.value.stamp)
        advanceTimeBy(1000); runCurrent()
        assertEquals("保留这段", w.model.uiState.value.draft!!.body)
        assertEquals(DiarySaveStatus.FAILED, w.model.uiState.value.saveStatus)
        w.failSave = false; w.model.retrySave(w.model.uiState.value.stamp); runCurrent()
        assertEquals("保留这段", w.persisted.body)
        assertEquals(DiarySaveStatus.SAVED, w.model.uiState.value.saveStatus)
    }
    @Test fun `recreated owner reopens durable draft with its saved text`() = scenario { w ->
        w.model.newEntry(w.model.uiState.value.stamp); runCurrent()
        w.model.changeBody("重开后继续写",w.model.uiState.value.stamp)
        advanceTimeBy(1000);runCurrent()
        val restored=DiaryViewModel(w.repository,GenerationAccess(w.generations,w.coordinator),StandardTestDispatcher(testScheduler),Clock.fixed(w.now,ZoneId.of("Asia/Shanghai")),w.media)
        try {
            runCurrent();restored.resumeDraft("draft",restored.uiState.value.stamp);runCurrent()
            assertEquals("重开后继续写",restored.uiState.value.draft!!.body)
        } finally { restored.viewModelScope.cancel() }
    }
    @Test fun `import already in progress releases its pin after data replacement`() = scenario { w ->
        val result=CompletableDeferred<DiaryImportedAttachment>()
        var released=0
        w.importMedia={ _,_->result.await() }
        w.model.newEntry(w.model.uiState.value.stamp);runCurrent()
        val ticket=w.model.beginPicker(w.model.uiState.value.stamp)!!
        w.model.importSelected(listOf("content://selected"),ticket);runCurrent()
        assertEquals(1,w.mediaReads)
        w.generation.value=DataGeneration(5);runCurrent()
        result.complete(DiaryImportedAttachment(DiaryMedia("11111111-1111-1111-1111-111111111111","image/jpeg",1,"a".repeat(64)),java.io.Closeable { released++ }))
        runCurrent()
        assertEquals(1,released)
        assertNull(w.model.uiState.value.draft)
        assertTrue(w.persisted.media.isEmpty())
    }
    @Test fun `completed import reaches disk while the next slow attachment is still copying`() = scenario { w ->
        val slow=CompletableDeferred<DiaryImportedAttachment>()
        var released=0
        w.importMedia={ source,_->
            if(source=="first")DiaryImportedAttachment(DiaryMedia("11111111-1111-1111-1111-111111111111","image/jpeg",1,"a".repeat(64)),java.io.Closeable { released++ })
            else slow.await()
        }
        w.model.newEntry(w.model.uiState.value.stamp);runCurrent()
        val ticket=w.model.beginPicker(w.model.uiState.value.stamp)!!
        w.model.importSelected(listOf("first","slow"),ticket);runCurrent()
        assertTrue(w.persisted.media.isEmpty())
        advanceTimeBy(1000);runCurrent()
        assertEquals(listOf("11111111-1111-1111-1111-111111111111"),w.persisted.media.map { it.id })
        assertEquals(1,released)
        assertTrue(w.model.uiState.value.busy)
    }
    @Test fun `cancellation at importer dispatcher return releases completed lease`() = scenario { w ->
        var released=0
        w.importMedia={ _,_->
            w.model.viewModelScope.cancel()
            DiaryImportedAttachment(DiaryMedia("11111111-1111-1111-1111-111111111111","image/jpeg",1,"a".repeat(64)),java.io.Closeable { released++ })
        }
        w.model.newEntry(w.model.uiState.value.stamp);runCurrent()
        val ticket=w.model.beginPicker(w.model.uiState.value.stamp)!!
        w.model.importSelected(listOf("content://selected"),ticket);runCurrent()
        assertEquals(1,released)
        assertTrue(w.persisted.media.isEmpty())
    }
    private fun scenario(block:suspend TestScope.(World)->Unit)=runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val w=World(StandardTestDispatcher(testScheduler))
        try { runCurrent(); block(w) } finally { w.model.viewModelScope.cancel();runCurrent(); Dispatchers.resetMain() }
    }
    internal class World(dispatcher:CoroutineDispatcher, entries:List<DiaryEntry> = emptyList()) {
        val generation=MutableStateFlow(DataGeneration(4))
        val generations=object:DataGenerationRepository {
            override fun observe()=generation
            override suspend fun current()=generation.value
            override suspend fun commit(expected:DataGeneration,mutation:suspend ()->Unit):DataGeneration { mutation();generation.value=DataGeneration(expected.value+1);return generation.value }
        }
        val now=Instant.parse("2026-10-19T04:00:00Z")
        var persisted=DiaryDraft("draft",null,null,LocalDate.parse("2026-10-19"),"","",null,emptyList(),now,now,0)
        var failSave=false
        var mediaReads=0
        var contentReads=0
        var importMedia:suspend (String,Long)->DiaryImportedAttachment={ _,_->error("stale selection must never import") }
        val drafts=MutableStateFlow<List<DiaryDraft>>(emptyList())
        // This boundary substitutes only disk persistence; the ViewModel, timers and generation admission are real.
        val repository=Proxy.newProxyInstance(DiaryRepository::class.java.classLoader,arrayOf(DiaryRepository::class.java)) { _, method,args ->
            when(method.name.substringBefore('-')) {
                "observeEntries" -> flow { contentReads++;emit(emptyList<DiaryEntry>()) }
                "observeDrafts" -> drafts
                "observeChanges" -> drafts.map { Unit }
                "readContent" -> { contentReads++;DiaryContentSnapshot(entries,drafts.value) }
                "createDraft" -> persisted.also { drafts.value=listOf(it) }
                "readDraft" -> persisted
                "saveDraft" -> {
                    check(!failSave) { "disk full" }
                    check(args[1] == persisted.revision) { "stale revision" }
                    (args[0] as DiaryDraft).copy(revision=persisted.revision+1).also { persisted=it;drafts.value=listOf(it) }
                }
                else -> error("Unexpected persistence operation ${method.name}")
            }
        } as DiaryRepository
        val media=object:DiaryMediaAccess {
            override suspend fun importSource(source:String,remainingBytes:Long):DiaryImportedAttachment { mediaReads++;return importMedia(source,remainingBytes) }
            override fun file(media:DiaryMedia)=java.io.File("missing")
        }
        val coordinator=MaintenanceCoordinator(generations)
        val model=DiaryViewModel(repository,GenerationAccess(generations,coordinator),dispatcher,Clock.fixed(now,ZoneId.of("Asia/Shanghai")),media)
    }
}

