package com.example.lifemanager.ui.diary

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import com.example.lifemanager.domain.diary.*
import java.time.Instant
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = Application::class)
@LooperMode(LooperMode.Mode.PAUSED)
class DiaryBrowseTest {
    @get:Rule val compose = createComposeRule()
    private val time = Instant.parse("2026-10-19T04:00:00Z")
    private val entry = DiaryEntry(
        1, LocalDate.parse("2026-10-19"), "窗台", "今天 Rain", DiaryMood.CALM,
        listOf(DiaryMedia("photo", "image/png", 64, "a".repeat(64))), time, time, 1
    )
    private lateinit var world: DiaryViewModelTest.World

    @Before fun show() {
        val other = entry.copy(id = 2, title = "远足", body = "山顶", mood = null, media = emptyList())
        val past = other.copy(id = 3, date = LocalDate.parse("2024-10-19"), title = "往年晨跑")
        world = DiaryViewModelTest.World(Dispatchers.Main.immediate, listOf(entry, other, past, past.copy(id = 4, title = "往年晚霞")))
        compose.setContent { DiaryScreen(world.model, footprints = "慢跑\n阅读") }
        compose.waitForIdle()
    }
    @After fun close() { world.model.viewModelScope.cancel() }

    @Test fun searchOpensBodyMatchAndOmitsUnrelatedEntries() {
        node("搜索标题和正文").performTextInput("rain")
        node("找到 1 篇日记").assertExists()
        node("窗台").performClick()
        node("编辑").assertExists()
        assertEquals(1L, world.model.uiState.value.detail?.id)
    }

    @Test fun calendarShowsMoodAndStatisticsCountBothEntries() {
        node("日历").performClick()
        node("平静").assertExists()
        node("统计").performClick()
        node("2 篇 · 1 天 · 8 字").assertExists()
        node("未标记 · 1 篇").assertExists()
    }

    @Test fun albumLinksBackToSourceEvenWhenMediaIsMissing() {
        node("相册").performClick()
        node("附件不可用").assertExists()
        node("查看日记").performClick()
        node("编辑").assertExists()
        assertEquals(1L, world.model.uiState.value.detail?.id)
    }

    @Test fun yearChartOpensMonthUsingAccessibleDescription() {
        node("统计").performClick()
        val month = hasContentDescription("2026年10月，19日平静，2篇")
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex)).performScrollToNode(month)
        compose.onNode(month).performClick()
        node("2026-10").assertExists()
        assertEquals(DiarySection.CALENDAR, world.model.uiState.value.section)
    }

    @Test fun memoriesDialogOpensSpecifiedEntryInsteadOfRandomOne() {
        node("全部 2 篇").performClick()
        compose.onNode(hasText("往年晨跑") and hasAnyAncestor(isDialog())).performClick()
        node("编辑").assertExists()
        assertEquals(3L, world.model.uiState.value.detail?.id)
    }

    @Test fun selectedFootprintAndTemplateAreBothSavedWithoutMedia() {
        node("写日记").performClick()
        node("插入今日足迹").performClick()
        compose.onNodeWithText("慢跑").performClick()
        compose.onNodeWithText("插入").performClick()
        node("模板").performClick()
        compose.onNode(hasAnyAncestor(isDialog()) and SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex))
            .performScrollToNode(hasText("窗台"))
        compose.onNodeWithText("窗台").performClick()
        compose.onNodeWithText("插入正文").performClick()
        node("返回").performClick()
        compose.waitForIdle()
        assertEquals("慢跑\n\n今天 Rain", world.persisted.body)
        assertEquals(emptyList(), world.persisted.media)
    }

    private fun node(text: String): SemanticsNodeInteraction {
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex))
            .performScrollToNode(hasText(text))
        return compose.onNodeWithText(text)
    }
}
