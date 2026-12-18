package edu.jdsgcollege.bokakhat.feature.campus

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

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
