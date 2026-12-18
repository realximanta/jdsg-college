package edu.jdsgcollege.bokakhat.data.local

import android.content.Context

internal class AppearanceRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("campus_ui", Context.MODE_PRIVATE)
    fun read(): String = prefs.getString("theme", "System")?.takeIf { it in choices } ?: "System"
    fun write(theme: String) {
        require(theme in choices)
        prefs.edit().putString("theme", theme).apply()
    }
    private companion object { val choices = setOf("System", "Light", "Dark") }
}
