package com.example.lifemanager.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.lifemanager.R
import com.example.lifemanager.domain.model.*
import com.example.lifemanager.domain.plan.*
import java.time.*
import kotlin.test.assertTrue
import kotlin.test.assertFalse
import kotlin.test.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DaybudWidgetDeviceTest {
    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext
    @Test fun allFourProvidersAreRegisteredAndTheirRemoteViewsInflate() {
        val manager = AppWidgetManager.getInstance(context)
        val available = manager.installedProviders.map { it.provider.className }
        val day = LocalDate.of(2026, 12, 28)
        for (kind in WidgetKind.entries) {
            assertTrue(kind.provider.name in available, kind.name)
            val remote = widgetView(context, WidgetCard(kind, "测试", "记录", day, if (kind == WidgetKind.MONTH) setOf(day) else emptySet()))
            val view = remote.apply(context, FrameLayout(context))
            assertEquals("测试", view.findViewById<TextView>(R.id.widget_title).text.toString())
            assertTrue(view.findViewById<View>(R.id.widget_root).hasOnClickListeners())
            clearedWidgetView(context).reapply(context, view)
            assertEquals("日子芽", view.findViewById<TextView>(R.id.widget_title).text.toString())
            assertFalse(view.findViewById<TextView>(R.id.widget_body).text.contains("记录"))
            assertEquals(View.GONE, view.findViewById<View>(R.id.widget_illustration).visibility)
            assertEquals("日子芽，数据更新中", view.findViewById<View>(R.id.widget_root).contentDescription.toString())
        }
    }

    @Test fun snapshotUsesActualStatusesAndCancelledDates() {
        val day = LocalDate.of(2026, 12, 28)
        val item = Plan(1, "读书", timeZone = "Asia/Shanghai", timeMode = PlanTimeMode.ALL_DAY,
            allDayStartDate = day, allDayEndDate = day, repeatRule = ScheduleRepeatRule.DAILY,
            createdAt = Instant.EPOCH, updatedAt = Instant.EPOCH)
        val plans = PlanCalendarSnapshot(listOf(item), mapOf(1L to listOf(PlanException(1, day, true))))
        val today = planWidget(WidgetKind.TODAY, day, plans)
        assertFalse(today.body.contains("读书"))
        val calendar = planWidget(WidgetKind.MONTH, day, plans)
        assertEquals(setOf(day.plusDays(1), day.plusDays(2), day.plusDays(3)), calendar.marked)
        val habit = Habit(1, "晨练", startDate = day)
        assertTrue(habitWidget(day, listOf(habit), emptyList()).body.contains("晨练"))
        assertFalse(habitWidget(day, listOf(habit), listOf(HabitRecord(1, 1, day, Instant.EPOCH))).body.contains("晨练"))
        val forest = HabitForest(listOf(ForestTree(1,1,TreeSpecies.PINE,Instant.EPOCH,20)),mapOf(1L to 4))
        assertTrue(forestWidget(day, forest).body.contains("4"))
    }
}
