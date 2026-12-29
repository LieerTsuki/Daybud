package com.example.lifemanager.ui.growth

import com.example.lifemanager.domain.growth.*

import androidx.compose.material3.MaterialTheme
import androidx.room.Room
import com.example.lifemanager.data.local.LifeManagerDatabase
import com.example.lifemanager.data.growth.GrowthStorage
import com.example.lifemanager.platform.daysFrom
import com.example.lifemanager.platform.lunarLabel
import kotlinx.coroutines.runBlocking
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GrowthToolsDeviceTest {
    @get:Rule val compose = createComposeRule()
    private val today get() = LocalDate.now(growthZone)
    private val memory = object : GrowthStore {
        var data = GrowthSnapshot()
        override fun save(snapshot: GrowthSnapshot) { data = snapshot }
        override fun load() = data
    }
    private val links = GrowthLinks(1, mapOf(1L to "阅读计划"), mapOf(2L to "阅读习惯"),
        mapOf(3L to "读书日记"), setOf(2L)) {}

    private fun card() {
        val model = GrowthViewModel(memory)
        compose.setContent { MaterialTheme { GrowthToolsCard(model, links, true) } }
    }

    @Test fun lunarNewYearRollsForwardAndIsNotSolar() {
        val day = LocalDate.of(2024, 2, 10)
        val anniversary = Anniversary(1, "春节", day, true, "", 1, lunar = true)
        assertEquals("农历1月1日", lunarLabel(day))
        assertEquals(1L, anniversary.daysFrom(LocalDate.of(2025, 1, 28)))
        assertEquals(0L, anniversary.daysFrom(LocalDate.of(2025, 1, 29)))
    }

    @Test fun localStoreRoundTripKeepsNullDatesAndLinks() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, LifeManagerDatabase::class.java).build()
        val goal = LongTermGoal(2, "书单", "", null, 50, 1,
            listOf(GoalStage("上", true), GoalStage("下")), 1, 2, 3, 4)
        val session = FocusSession(3, "写作", 2, 25, 123, 20, FocusStatus.PAUSED, 4, 5)
        val sample = GrowthSnapshot(listOf(session.copy(id = 1, status = FocusStatus.COMPLETED, endedAtMillis = 500)),
            session, listOf(goal), listOf(FutureLetter(4, "寄给明天", "🌱\n正文", today.plusDays(1), 100, null)),
            listOf(Anniversary(5, "考试", today, false, "加油", 120)))
        try {
            runBlocking {
                GrowthStorage.write(db, sample)
                check(!db.growthDao().read()!!.contains("正文"))
                assertEquals(sample, GrowthStorage.read(db))
            }
        } finally { db.close() }
    }

    @Test fun invalidDateKeepsBodyAndSealedLetterIsHidden() {
        card()
        compose.onNodeWithText("未来书信").performClick()
        compose.onNodeWithText("信件标题").performTextInput("未拆封")
        compose.onNodeWithText("写给未来的内容").performTextInput("保留这段文字")
        compose.onNodeWithText("开启日期").performScrollTo().performTextReplacement("2027-02-30")
        compose.onNodeWithText("封存信件").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("保留这段文字").assertExists()
        compose.onNodeWithText("开启日期").performTextReplacement(today.plusDays(1).toString())
        compose.onNodeWithText("封存信件").performScrollTo().performClick()
        compose.onNodeWithText("还要等待 1 天").assertExists()
        compose.onNodeWithText("保留这段文字").assertDoesNotExist()
        assertEquals("保留这段文字", memory.data.letters.single().body)
    }

    @Test fun dueLetterNeedsExplicitOpen() {
        memory.data = GrowthSnapshot(letters = listOf(FutureLetter(1, "到期", "隐藏的正文", today, 0, null)))
        card()
        compose.onNodeWithText("未来书信").performClick()
        compose.onNodeWithText("隐藏的正文").assertDoesNotExist()
        compose.onNodeWithText("打开这封信").performClick()
        compose.onNodeWithText("隐藏的正文").assertExists()
    }

    @Test fun goalStagesCanBeCheckedAndUndone() {
        card()
        compose.onNodeWithText("长期目标").performClick()
        compose.onNodeWithText("目标名称").performTextInput("论文")
        compose.onNodeWithText("阶段，每行一个（可选）").performTextInput("准备\n提交")
        compose.onNodeWithText("保存目标").performScrollTo().performClick()
        compose.onNodeWithContentDescription("准备").performClick()
        compose.onNodeWithText("已完成 50%").assertExists()
        compose.onNodeWithContentDescription("准备").performClick()
        compose.onNodeWithText("已完成 0%").assertExists()
    }

    @Test fun anniversarySavedAndDeleteCanBeDismissed() {
        card()
        compose.onNodeWithText("纪念日倒数").performClick()
        compose.onNodeWithText("纪念日名称").performTextInput("毕业")
        compose.onNodeWithText("保存纪念日").performScrollTo().performClick()
        compose.onNodeWithText("$today · 每年 · 就是今天").assertExists()
        compose.onNodeWithText("最近纪念日 · 毕业 · 就是今天").assertExists()
        compose.onNodeWithText("删除纪念日").performClick()
        compose.onNodeWithText("取消").performClick()
        compose.onNodeWithText("毕业").assertExists()
    }

    @Test fun planStartsAndPausesFocus() {
        val model = GrowthViewModel(memory)
        compose.setContent { MaterialTheme { FocusDialog(model, links, 1) {} } }
        compose.onNodeWithText("开始").performClick()
        compose.onNodeWithText("暂停").performClick()
        compose.onNodeWithText("继续").assertExists()
        assertEquals(1L, memory.data.activeFocus?.planId)
        assertEquals(FocusStatus.PAUSED, memory.data.activeFocus?.status)
        compose.onNodeWithText("取消本次专注").performClick()
        compose.waitForIdle()
        assertEquals(FocusStatus.CANCELLED, memory.data.focusHistory.single().status)
    }
}
