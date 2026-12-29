package com.example.lifemanager.widget

import com.example.lifemanager.platform.daysFrom
import com.example.lifemanager.domain.growth.dayLabel
import com.example.lifemanager.data.growth.GrowthStorage
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import androidx.room.InvalidationTracker
import com.example.lifemanager.LifeManagerApp
import com.example.lifemanager.data.local.LifeManagerDatabase
import com.example.lifemanager.domain.maintenance.MaintenanceCoordinator
import com.example.lifemanager.domain.maintenance.MaintenanceState
import com.example.lifemanager.domain.plan.PlanRepository
import com.example.lifemanager.domain.plan.readCalendarSnapshot
import com.example.lifemanager.domain.repository.HabitRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class TodayWidget : DaybudWidget()
class MonthWidget : DaybudWidget()
class HabitsWidget : DaybudWidget()
class ForestWidget : DaybudWidget()
class AnniversaryWidget : DaybudWidget()

abstract class DaybudWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = refresh(context)
    override fun onDisabled(context: Context) = refresh(context)

    private fun refresh(context: Context) {
        val app = context.applicationContext as? LifeManagerApp ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { withTimeoutOrNull(8000) { app.widgets.refresh() } }
            finally { pending?.finish() }
        }
    }
}

@Singleton
class DaybudWidgetUpdates @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val database: LifeManagerDatabase, private val maintenance: MaintenanceCoordinator,
    private val plans: PlanRepository, private val habits: HabitRepository,
) {
    private val mutex = Mutex()
    private val changes = Channel<Unit>(Channel.CONFLATED)
    private var observing = false
    private val observer = object : InvalidationTracker.Observer("plans", "plan_exceptions", "habits",
        "growth_tools", "habit_records", "habit_trees", "habit_waterings", "app_maintenance") {
        override fun onInvalidated(tables: Set<String>) { changes.trySend(Unit) }
    }

    fun start(scope: CoroutineScope) {
        scope.launch { maintenance.state.collect { changes.trySend(Unit) } }
        scope.launch { for (signal in changes) refresh() }
    }

    // Serialize system updates and invalidation callbacks. Only subscribe to business tables
    // when a widget has been added. Nothing is copied to preferences or a disk cache.
    suspend fun refresh() {
        try {
            mutex.withLock {
                val manager = AppWidgetManager.getInstance(context)
                val hosts = WidgetKind.entries.associateWith {
                    manager.getAppWidgetIds(ComponentName(context, it.provider))
                }.filterValues { it.isNotEmpty() }
                if (hosts.isEmpty()) {
                    if (observing) database.invalidationTracker.removeObserver(observer)
                    observing = false
                    return
                }
                fun clear(ids: IntArray) {
                    manager.updateAppWidget(ids, clearedWidgetView(context))
                }
                if (maintenance.state.value != MaintenanceState.IDLE) {
                    hosts.values.forEach(::clear)
                    return
                }
                try {
                    maintenance.run(maintenance.capture()) {
                        if (!observing) {
                            database.invalidationTracker.addObserver(observer)
                            observing = true
                        }
                        val local = LocalDate.now()
                        val today = LocalDate.now(ZoneId.of("Asia/Shanghai"))
                        val snapshot = if (WidgetKind.TODAY in hosts || WidgetKind.MONTH in hosts)
                            plans.readCalendarSnapshot() else null
                        for ((kind, ids) in hosts) {
                            try {
                                val card = when (kind) {
                                    WidgetKind.TODAY, WidgetKind.MONTH -> planWidget(kind, today, checkNotNull(snapshot))
                                    WidgetKind.HABITS -> habitWidget(local, habits.observeHabits().first(),
                                        habits.observeRecords(local, local).first())
                                    WidgetKind.ANNIVERSARY -> {
                                        val entries = GrowthStorage.read(database).anniversaries
                                        val lines = entries.sortedWith(compareBy({ it.daysFrom(today) < 0 }, { kotlin.math.abs(it.daysFrom(today)) }))
                                            .take(3).joinToString("\n") { "${it.title.take(18)} · ${it.daysFrom(today).dayLabel()}" }
                                        WidgetCard(kind, "纪念日倒数", lines.ifEmpty { "去成长工具添加纪念日" }, today)
                                    }
                                    WidgetKind.FOREST -> forestWidget(local, habits.observeForest().first())
                                }
                                if (maintenance.state.value == MaintenanceState.IDLE)
                                    manager.updateAppWidget(ids, widgetView(context, card))
                                else clear(ids)
                            } catch (cancel: CancellationException) { throw cancel }
                            catch (_: Exception) { clear(ids) }
                        }
                    }
                } catch (cancel: CancellationException) { throw cancel }
                catch (_: Exception) { hosts.values.forEach(::clear) }
            }
        } catch (cancel: CancellationException) { throw cancel }
        catch (error: Exception) {
            android.util.Log.w("DaybudWidget", "Widget host unavailable: ${error.javaClass.simpleName}")
        }
    }
}
