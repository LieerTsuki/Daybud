package com.example.lifemanager.ui.settings

import android.view.WindowManager
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.lifemanager.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals

@RunWith(AndroidJUnit4::class)
class DeviceAppearanceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun privacySwitchAppliesToTheCurrentWindowAndSurvivesRecreation() {
        val guard = hasContentDescription("隐藏后台预览并限制截屏")
        fun secure() = compose.activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0
        compose.waitUntil(15000) { compose.onAllNodes(hasContentDescription("设置入口") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("设置入口").performClick()
        compose.waitUntil(15000) { compose.onAllNodes(guard and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
        val original = compose.runOnIdle { secure() }
        try {
            compose.onNode(guard).performScrollTo().performClick()
            compose.runOnIdle { assertEquals(!original, secure()) }
            compose.activityRule.scenario.recreate()
            compose.waitUntil(15000) { compose.onAllNodes(guard and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
            compose.runOnIdle { assertEquals(!original, secure()) }
        } finally {
            if (compose.runOnIdle { secure() } != original) compose.onNode(guard).performScrollTo().performClick()
        }
        compose.runOnIdle { assertEquals(original, secure()) }
    }
}
