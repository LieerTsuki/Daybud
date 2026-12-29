package com.example.lifemanager.data.growth

import com.example.lifemanager.domain.growth.*
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

object GrowthJson {
    fun decode(text: String, decrypt: (String) -> String = { it }): GrowthSnapshot {
        val root = JSONObject(text)
        check(root.optInt("version", 1) == 1)
        return GrowthSnapshot(
            focusHistory = root.array("focusHistory").map(::readFocus),
            activeFocus = if (root.isNull("activeFocus")) null else readFocus(root.getJSONObject("activeFocus")).also {
                require(it.status == FocusStatus.RUNNING || it.status == FocusStatus.PAUSED)
            },
            goals = root.array("goals").map(::readGoal),
            letters = root.array("letters").map { readLetter(it).let { letter -> letter.copy(body = decrypt(letter.body)) } },
            anniversaries = root.array("anniversaries").map(::readAnniversary),
            restUntil = root.longOrNull("restUntil"),
            watering = root.array("watering").associate { it.getLong("id") to it.getInt("count") },
            reminders = root.optBoolean("reminders"),
        ).also(::validate)
    }

    private fun validate(data: GrowthSnapshot) = with(data) {
        val ids = focusHistory.map { it.id } + listOfNotNull(activeFocus?.id) + letters.map { it.id } +
            goals.map { it.id } + anniversaries.map { it.id }
        require(ids.size <= 100000 && ids.all { it in 1 until Long.MAX_VALUE } && ids.distinct().size == ids.size)
        require(watering.values.all { it in 1..20 } && watering.keys.all { id -> id in ids } && drops >= 0)
        require(focusHistory.all { it.status == FocusStatus.CANCELLED || it.status == FocusStatus.COMPLETED })
        require(focusHistory.none { it.rewarded && (it.status != FocusStatus.COMPLETED || it.elapsedSeconds != it.durationMinutes * 60) })
        require(letters.all { it.body.isNotBlank() && it.title.isNotBlank() && it.openDate.year in 1..9999 })
        require(goals.all { it.title.isNotBlank() && it.stages.size <= 500 && (!it.auto || it.planId != null) })
        require(anniversaries.all { it.title.isNotBlank() && it.advance in 0..365 && it.date.year in 1..9999 })
    }

    fun encode(snapshot: GrowthSnapshot, encrypt: (String) -> String = { it }): String {
        validate(snapshot)
        val root = JSONObject().apply {
            put("version", 1)
            put("restUntil", snapshot.restUntil)
            put("reminders", snapshot.reminders)
            put("watering", JSONArray(snapshot.watering.map { JSONObject().put("id", it.key).put("count", it.value) }))
            put("focusHistory", JSONArray(snapshot.focusHistory.map(::writeFocus)))
            snapshot.activeFocus?.let { put("activeFocus", writeFocus(it)) }
            put("goals", JSONArray(snapshot.goals.map(::writeGoal)))
            put("letters", JSONArray(snapshot.letters.map { writeLetter(it.copy(body = encrypt(it.body))) }))
            put("anniversaries", JSONArray(snapshot.anniversaries.map(::writeAnniversary)))
        }
        return root.toString()
    }

    private fun JSONObject.array(key: String): List<JSONObject> {
        if (!has(key)) return emptyList()
        val value = getJSONArray(key)
        return buildList { for (index in 0 until value.length()) add(value.getJSONObject(index)) }
    }

    private fun JSONObject.longOrNull(key: String) = if (isNull(key)) null else getLong(key)

    private fun writeFocus(value: FocusSession) = JSONObject().apply {
        put("id", value.id); put("title", value.title); put("planId", value.planId ?: JSONObject.NULL)
        put("durationMinutes", value.durationMinutes); put("startedAt", value.startedAtMillis)
        put("elapsedSeconds", value.elapsedSeconds); put("status", value.status.name)
        put("habitId", value.habitId)
        put("generation", value.generation)
        put("endedAt", value.endedAtMillis); put("rewarded", value.rewarded)
    }

    private fun readFocus(value: JSONObject) = FocusSession(
        id = value.getLong("id"), title = value.optString("title"),
        planId = value.longOrNull("planId"),
        durationMinutes = value.getInt("durationMinutes"), startedAtMillis = value.getLong("startedAt"),
        elapsedSeconds = value.optInt("elapsedSeconds"),
        status = FocusStatus.valueOf(value.getString("status")),
        habitId = value.longOrNull("habitId"),
        generation = value.longOrNull("generation"),
        endedAtMillis = value.longOrNull("endedAt"), rewarded = value.optBoolean("rewarded"),
    ).also {
        require(it.durationMinutes in 1..180 && it.elapsedSeconds in 0..it.durationMinutes * 60)
    }

    private fun writeGoal(value: LongTermGoal) = JSONObject().apply {
        put("id", value.id); put("title", value.title); put("description", value.description)
        put("targetDate", value.targetDate?.toString() ?: JSONObject.NULL); put("progress", value.progress)
        put("createdAt", value.createdAtMillis)
        put("stages", JSONArray(value.stages.map { JSONObject().put("name", it.name).put("done", it.done) }))
        put("planId", value.planId)
        put("habitId", value.habitId)
        put("diaryId", value.diaryId); put("auto", value.auto); put("archived", value.archived)
        put("generation", value.generation)
    }

    private fun readGoal(value: JSONObject) = LongTermGoal(
        value.getLong("id"), value.optString("title"), value.optString("description"),
        if (value.isNull("targetDate")) null else LocalDate.parse(value.getString("targetDate")),
        value.optInt("progress").coerceIn(0, 100), value.optLong("createdAt"),
        value.array("stages").map { GoalStage(it.getString("name"), it.getBoolean("done")) },
        value.longOrNull("planId"), value.longOrNull("habitId"), value.longOrNull("diaryId"), value.longOrNull("generation"),
        value.optBoolean("auto"), value.optBoolean("archived"),
    )

    private fun writeLetter(value: FutureLetter) = JSONObject().apply {
        put("id", value.id); put("title", value.title); put("body", value.body); put("openDate", value.openDate.toString())
        put("createdAt", value.createdAtMillis); put("openedAt", value.openedAtMillis ?: JSONObject.NULL)
    }

    private fun readLetter(value: JSONObject) = FutureLetter(
        value.getLong("id"), value.optString("title"), value.getString("body"),
        LocalDate.parse(value.getString("openDate")),
        value.optLong("createdAt"), value.longOrNull("openedAt"),
    )

    private fun writeAnniversary(value: Anniversary) = JSONObject().apply {
        put("id", value.id); put("title", value.title); put("date", value.date.toString()); put("yearly", value.yearly)
        put("lunar", value.lunar); put("advance", value.advance); put("color", value.color)
        put("note", value.note); put("createdAt", value.createdAtMillis)
    }

    private fun readAnniversary(value: JSONObject) = Anniversary(
        value.getLong("id"), value.optString("title"),
        LocalDate.parse(value.getString("date")),
        value.optBoolean("yearly"), value.optString("note"), value.optLong("createdAt"),
        value.optBoolean("lunar"), value.optInt("advance"), value.optInt("color", 0xFFDEF3E3.toInt()),
    )

}
