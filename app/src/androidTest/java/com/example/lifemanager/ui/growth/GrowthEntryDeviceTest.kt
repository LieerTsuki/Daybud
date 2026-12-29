package com.example.lifemanager.ui.growth

import com.example.lifemanager.domain.growth.*

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifemanager.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Run on the isolated emulator without modifying any records. */
@RunWith(AndroidJUnit4::class)
class GrowthEntryDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun todayShowsAllFourToolsAndRestoresOpenLetterDraft() {
        compose.waitUntil(15000) {
            compose.onAllNodes(hasText("今天") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("今天").performClick()
        compose.waitUntil(15000) {
            compose.onAllNodes(hasText("成长工具")).fetchSemanticsNodes().isNotEmpty()
        }
        listOf("番茄专注", "长期目标", "纪念日倒数", "未来书信").forEach {
            compose.onNodeWithText(it).performScrollTo().assertIsEnabled()
        }
        compose.onNodeWithText("未来书信").performClick()
        if (compose.onAllNodesWithText("＋写一封信").fetchSemanticsNodes().isNotEmpty())
            compose.onNodeWithText("＋写一封信").performScrollTo().performClick()
        compose.onNodeWithText("信件标题").performTextInput("旋转草稿")
        compose.activityRule.scenario.recreate()
        compose.waitUntil(15000) {
            compose.onAllNodesWithText("旋转草稿").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("旋转草稿").assertExists()
    }
}
