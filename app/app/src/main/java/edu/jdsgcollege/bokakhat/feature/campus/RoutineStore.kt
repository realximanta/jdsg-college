package edu.jdsgcollege.bokakhat.feature.campus

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal val weekdays = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
internal data class CampusClass(val id: String, val subject: String, val day: Int, val time: String, val room: String)
private val clock = Regex("(?:[01]\\d|2[0-3]):[0-5]\\d")
internal fun classError(subject: String, day: Int, time: String, room: String): String? = when {
    subject.isBlank() || subject.trim().length > 80 -> "Enter a subject of 1–80 characters."
    day !in weekdays.indices -> "Choose a weekday."
    !clock.matches(time.trim()) -> "Use 24-hour time, such as 09:30."
    room.trim().length > 60 -> "Keep the room name under 61 characters."
    else -> null
}
internal fun sortedRoutine(entries: List<CampusClass>) =
    entries.sortedWith(compareBy({ it.day }, { it.time }, { it.subject.lowercase() }))
internal fun groupRooms(entries: List<CampusClass>, query: String): Map<String, List<CampusClass>> =
    sortedRoutine(entries).filter { it.room.isNotBlank() }.groupBy { it.room.trim().lowercase() }
        .toSortedMap().filter { (room, items) -> room.contains(query.trim(), true) || items.any { it.subject.contains(query.trim(), true) } }

internal class RoutineStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("campus_personal_routine", Context.MODE_PRIVATE)
    fun read(): List<CampusClass> {
        val rows = JSONArray(prefs.getString("classes", "[]") ?: "[]")
        return sortedRoutine(buildList {
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                add(CampusClass(row.getString("id"), row.getString("subject"), row.getInt("day"), row.getString("time"), row.getString("room")))
            }
        })
    }
    fun write(entries: List<CampusClass>) {
        val rows = JSONArray()
        entries.forEach { row ->
            rows.put(JSONObject().put("id", row.id).put("subject", row.subject).put("day", row.day)
                .put("time", row.time).put("room", row.room))
        }
        // Small, device-only dataset, no cloud or automatically transferred student information.
        prefs.edit().putString("classes", rows.toString()).apply()
    }
    fun newId(): String = UUID.randomUUID().toString()
}
