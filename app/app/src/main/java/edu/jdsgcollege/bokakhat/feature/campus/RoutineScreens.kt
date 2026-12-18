package edu.jdsgcollege.bokakhat.feature.campus

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import edu.jdsgcollege.bokakhat.core.design.*

@Composable
internal fun RoutineScreen(rooms: Boolean, openRoutine: () -> Unit) {
    val context = LocalContext.current
    val store = remember { RoutineStore(context) }
    val initial = remember { runCatching { store.read() } }
    var classes by remember { mutableStateOf(initial.getOrDefault(emptyList())) }
    var editor by rememberSaveable { mutableStateOf<String?>(null) }
    var removal by rememberSaveable { mutableStateOf<String?>(null) }
    var search by rememberSaveable { mutableStateOf("") }
    if (initial.isFailure) {
        ScrollPage { Section("Could not read your routine", "Your saved data was not changed. Close this screen and try again.") }
        return
    }
    fun save(updated: List<CampusClass>) {
        val sorted = sortedRoutine(updated)
        store.write(sorted)
        classes = sorted
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Section(if (rooms) "My room index" else "My weekly routine",
                if (rooms) "Rooms from your personal timetable. This is not a campus map."
                else "Add classes from your own timetable. Only you can see this list on this device.")
        }
        if (rooms) {
            item {
                OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth().testTag("room-search"), label = { Text("Search room or subject") }, singleLine = true)
            }
            val grouped = groupRooms(classes, search)
            if (grouped.isEmpty()) item {
                EmptyPanel(Icons.Default.LocationOn, if (search.isBlank()) "No saved rooms" else "No matching rooms",
                    if (search.isBlank()) "Add a class with a room name to build your index." else "Try another room or subject.")
                TextButton(onClick = openRoutine) { Text("Open class routine") }
            }
            for ((roomKey, slots) in grouped) {
                item(key = "room-" + roomKey) {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(slots.first().room, style = MaterialTheme.typography.titleMedium)
                            slots.forEach { Text("${weekdays[it.day]} · ${it.time}  /  ${it.subject}", style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                }
            }
        } else {
            item { Button(onClick = { editor = "" }, modifier = Modifier.testTag("add-class")) { Icon(Icons.Default.Add, null); Text("Add class") } }
            if (classes.isEmpty()) item { EmptyPanel(Icons.Default.Schedule, "No classes saved", "Start with a subject, weekday and time. A room is optional.") }
            for ((day, slots) in classes.groupBy { it.day }) {
                item(key = "day-" + day) { Text(weekdays[day], style = MaterialTheme.typography.titleLarge) }
                items(slots, key = { it.id }) { slot ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).padding(start = 4.dp)) {
                                Text(slot.time, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(slot.subject, style = MaterialTheme.typography.titleMedium)
                                if (slot.room.isNotBlank()) Text(slot.room)
                            }
                            IconButton(onClick = { editor = slot.id }) { Icon(Icons.Default.Edit, "Edit " + slot.subject) }
                            IconButton(onClick = { removal = slot.id }) { Icon(Icons.Default.DeleteOutline, "Remove " + slot.subject) }
                        }
                    }
                }
            }
        }
    }
    editor?.let { id ->
        val previous = classes.firstOrNull { it.id == id }
        ClassEditor(id, previous, { editor = null }) { subject, day, time, room ->
            val row = CampusClass(previous?.id ?: store.newId(), subject.trim(), day, time.trim(), room.trim())
            save(classes.filterNot { it.id == row.id } + row)
            editor = null
        }
    }
    classes.firstOrNull { it.id == removal }?.let { row ->
        AlertDialog(onDismissRequest = { removal = null }, title = { Text("Remove class?") },
            text = { Text("${row.subject}, ${weekdays[row.day]} at ${row.time}, will be removed from this phone.") },
            confirmButton = { TextButton(onClick = { save(classes.filterNot { it.id == row.id }); removal = null }) { Text("Remove") } },
            dismissButton = { TextButton(onClick = { removal = null }) { Text("Cancel") } })
    }
}

@Composable
private fun ClassEditor(id: String, old: CampusClass?, dismiss: () -> Unit, submit: (String, Int, String, String) -> Unit) {
    var subject by rememberSaveable(id) { mutableStateOf(old?.subject.orEmpty()) }
    var day by rememberSaveable(id) { mutableIntStateOf(old?.day ?: 0) }
    var time by rememberSaveable(id) { mutableStateOf(old?.time.orEmpty()) }
    var room by rememberSaveable(id) { mutableStateOf(old?.room.orEmpty()) }
    var attempted by rememberSaveable(id) { mutableStateOf(false) }
    val error = classError(subject, day, time, room)
    AlertDialog(onDismissRequest = dismiss, title = { Text(if (old == null) "Add a class" else "Edit class") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(subject, { subject = it.take(80) }, Modifier.fillMaxWidth().testTag("field-subject"), label = { Text("Subject") }, singleLine = true)
                Text("Repeats every", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    weekdays.forEachIndexed { i, label ->
                        FilterChip(selected = day == i, onClick = { day = i }, label = { Text(label) })
                    }
                }
                OutlinedTextField(time, { time = it.take(5) }, Modifier.fillMaxWidth().testTag("field-time"), label = { Text("Start time (HH:mm)") }, singleLine = true)
                OutlinedTextField(room, { room = it.take(60) }, Modifier.fillMaxWidth().testTag("field-room"), label = { Text("Room (optional)") }, singleLine = true)
                if (attempted && error != null) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { Button(onClick = { attempted = true; if (error == null) submit(subject, day, time, room) }, modifier = Modifier.testTag("save-class")) { Text("Save class") } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } })
}
