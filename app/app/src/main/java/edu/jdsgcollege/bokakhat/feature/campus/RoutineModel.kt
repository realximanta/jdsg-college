package edu.jdsgcollege.bokakhat.feature.campus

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
