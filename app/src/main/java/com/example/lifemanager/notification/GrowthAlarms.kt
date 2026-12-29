package com.example.lifemanager.notification

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import com.example.lifemanager.LifeManagerApp
import com.example.lifemanager.data.growth.GrowthStorage
import com.example.lifemanager.domain.growth.*
import com.example.lifemanager.platform.*
import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.*

internal data class GrowthEvent(val key: String, val time: Long, val text: String)

internal fun GrowthSnapshot.events(now: Long): List<GrowthEvent> = buildList {
    val today = Instant.ofEpochMilli(now).atZone(growthTimeZone).toLocalDate()
    fun morning(date: LocalDate) = date.atTime(9, 0).atZone(growthTimeZone).toInstant().toEpochMilli()
    activeFocus?.takeIf { it.status == FocusStatus.RUNNING }?.let {
        add(GrowthEvent("focus", it.startedAtMillis + it.durationMinutes * 60000L, "专注结束，休息一下吧"))
    }
    focusHistory.lastOrNull()?.takeIf { it.rewarded }?.endedAtMillis?.let {
        add(GrowthEvent("focus", it, "专注结束，休息一下吧"))
    }
    restUntil?.let { add(GrowthEvent("rest", kotlin.math.abs(it), "休息结束，准备好了吗？")) }
    goals.filter { !it.archived && it.progress < 100 }.forEach { goal ->
        goal.targetDate?.let { add(GrowthEvent("goal${goal.id}", morning(it), "有长期目标今天截止")) }
    }
    letters.filter { it.openedAtMillis == null }.forEach {
        add(GrowthEvent("letter${it.id}", morning(it.openDate), "有一封未来书信可以拆开了"))
    }
    anniversaries.forEach {
        val date = today.plusDays(it.daysFrom(today))
        add(GrowthEvent("date${it.id}", morning(date), "今天是你记录的纪念日"))
        if (it.advance > 0) {
            val start = today.plusDays(it.advance.toLong())
            add(GrowthEvent("before${it.id}", morning(today.plusDays(it.daysFrom(start))), "纪念日还有 ${it.advance} 天"))
        }
    }
}

class GrowthReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { GrowthAlarms.sync(context.applicationContext as LifeManagerApp) }
            finally { pending.finish() }
        }
    }
}

/** Only time is scheduled. Read current, generation-guarded data at delivery and never expose titles. */
object GrowthAlarms {
    private const val channel = "growth"
    private val mutex = Mutex()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    fun refresh(app: LifeManagerApp) { scope.launch { sync(app) } }

    suspend fun sync(app: LifeManagerApp) = mutex.withLock {
        try {
            val token = app.maintenance.capture()
            app.maintenance.run(token) {
                val manager = app.getSystemService(AlarmManager::class.java)
                val notify = app.getSystemService(NotificationManager::class.java)
                val alarm = PendingIntent.getBroadcast(app, 0, Intent(app, GrowthReceiver::class.java), PendingIntent.FLAG_IMMUTABLE)
                val data = GrowthStorage.read(app.database)
                manager.cancel(alarm)
                val prefs = app.getSharedPreferences("growth_alerts", 0)
                if (!data.reminders) {
                    notify.cancel(channel, 1)
                    prefs.edit().clear().apply()
                    return@run
                }
                val now = System.currentTimeMillis()
                val events = data.events(now)
                val next = events.filter { it.time > now }.minOfOrNull { it.time }
                if (next != null) {
                    try {
                        if (Build.VERSION.SDK_INT < 31 || manager.canScheduleExactAlarms())
                            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, alarm)
                        else manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, alarm)
                    } catch (_: SecurityException) { manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, alarm) }
                }
                val seen = prefs.getStringSet("seen", emptySet()).orEmpty()
                val ready = events.filter { now - it.time in 0L..(if (it.key == "focus" || it.key == "rest") 3600000L else 53999999L) }
                fun stamp(item: GrowthEvent) = "${token.value}-${item.key}-${item.time}"
                val fresh = ready.filterNot { stamp(it) in seen }
                if (fresh.isEmpty() || (Build.VERSION.SDK_INT >= 33 &&
                    app.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)) return@run
                notify.createNotificationChannel(NotificationChannel(channel, "成长工具", NotificationManager.IMPORTANCE_HIGH))
                val text = fresh.map { it.text }.distinct().joinToString(" · ")
                val open = PendingIntent.getActivity(app, 48, app.packageManager.getLaunchIntentForPackage(app.packageName)!!,
                    PendingIntent.FLAG_IMMUTABLE)
                notify.notify(channel, 1, Notification.Builder(app, channel).setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentTitle("日子芽 · 成长工具").setContentText(text).setStyle(Notification.BigTextStyle().bigText(text))
                    .setContentIntent(open).setAutoCancel(true).build())
                prefs.edit().putStringSet("seen", ready.map(::stamp).toSet()).apply()
            }
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { android.util.Log.w("Growth", "提醒更新失败 ${e.javaClass.simpleName}") }
    }
}
