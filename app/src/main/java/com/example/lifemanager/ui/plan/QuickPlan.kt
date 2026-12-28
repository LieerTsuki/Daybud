package com.example.lifemanager.ui.plan

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.example.lifemanager.domain.model.ScheduleRepeatRule
import com.example.lifemanager.domain.plan.Plan
import com.example.lifemanager.domain.plan.PlanTimeMode
import java.time.Instant
import java.time.LocalDate

private val datePrefix = Regex("^(今天|明天|后天|每天|(?:每|下|本)?周[一二三四五六日天])")
private val timePrefix = Regex("""^(凌晨|早上|上午|中午|下午|晚上)?\s*(\d{1,2})(?:[:：](\d{2})|点(半|\d{1,2}分?)?)""")

/** Only consume an explicit leading date/time. Every result opens a normal editable draft. */
internal fun quickDraft(text: String, today: LocalDate, base: Plan): PlanDraft {
    val raw = text.trim()
    val date = datePrefix.find(raw)?.value.orEmpty()
    val rest = raw.removePrefix(date).trimStart()
    val time = timePrefix.find(rest)
    val title = rest.removePrefix(time?.value.orEmpty()).trim()
    require(title.isNotEmpty()) { "请填写计划内容" }
    val draft = PlanDraft(base, title = title)
    if (date.isEmpty() && time == null) return draft
    val day = when (date) {
        "明天" -> today.plusDays(1)
        "后天" -> today.plusDays(2)
        "今天", "每天", "" -> today
        else -> {
            val weekday = "一二三四五六日".indexOf(date.last()).let { if (it < 0) 7 else it + 1 }
            val shift = weekday - today.dayOfWeek.value
            today.plusDays(when {
                date.startsWith("下") -> shift + 7
                date.startsWith("本") -> shift
                else -> Math.floorMod(shift, 7)
            }.toLong())
        }
    }
    val repeat = when {
        date == "每天" -> ScheduleRepeatRule.DAILY
        date.startsWith("每周") -> ScheduleRepeatRule.WEEKLY
        else -> ScheduleRepeatRule.NONE
    }
    if (time == null) return draft.copy(mode = PlanTimeMode.ALL_DAY, repeatRule = repeat,
        allDayStart = day.toString(), allDayEnd = day.toString())
    val (period, hour, digits, suffix) = time.destructured
    val minutes = if (suffix == "半") 30 else (digits + suffix.removeSuffix("分")).ifEmpty { "0" }.toInt()
    val value = hour.toInt()
    require(value in 0..23 && minutes in 0..59 && (period.isBlank() || value in 1..12)) { "请检查小时和分钟" }
    val h = when (period) {
        "下午", "晚上" -> value % 12 + 12
        "中午" -> if (value in 1..5) value + 12 else value
        "凌晨", "早上", "上午" -> value % 12
        else -> value
    }
    val start = day.atTime(h, minutes).atZone(planDisplayZone).toInstant()
    return draft.copy(mode = PlanTimeMode.TIMED, startAt = instantText(start, base.timeZone),
        endAt = instantText(start.plusSeconds(3600), base.timeZone), repeatRule = repeat)
}

@Composable
internal fun QuickPlanDialog(today: LocalDate, dismiss: () -> Unit, open: (PlanDraft) -> Unit) {
    var raw by remember { mutableStateOf("") }
    val preview = remember(raw, today) {
        runCatching { quickDraft(raw, today,
            Plan(title = "", timeZone = planDisplayZone.id, createdAt = Instant.EPOCH, updatedAt = Instant.EPOCH)) }
    }
    AlertDialog(onDismissRequest = dismiss, title = { Text("快速添加") }, text = {
        Column {
            PlanInput("一句话计划", raw, true, hint = "例如 明天下午3点开会、每周日跑步") { raw = it }
            preview.onSuccess {
                val plan = PlanDraftRules.build(it)
                Text(plan.title)
                Text(planTimeSummary(plan))
                if (plan.isRepeating) Text(planRepeatSummary(plan))
            }.onFailure { if (raw.isNotBlank()) Text(it.message.orEmpty(), color = MaterialTheme.colorScheme.error) }
        }
    }, confirmButton = {
        TextButton({ preview.getOrNull()?.let(open) }, enabled = preview.isSuccess) { Text("核对计划") }
    }, dismissButton = { TextButton(dismiss) { Text("取消") } })
}
