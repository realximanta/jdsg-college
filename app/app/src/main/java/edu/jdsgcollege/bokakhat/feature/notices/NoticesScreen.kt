package edu.jdsgcollege.bokakhat.feature.notices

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import edu.jdsgcollege.bokakhat.core.design.*
import edu.jdsgcollege.bokakhat.core.navigation.Website
import edu.jdsgcollege.bokakhat.core.navigation.collegeLink
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Notices(openUrl: (String) -> Unit, model: NoticeViewModel, requestedId: String?, consumed: () -> Unit) {
    val filtered = model.filtered
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(requestedId) { if (requestedId != null) { detailId = requestedId; consumed() } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Section("Notice board", "Announcements and documents from the college website") }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(model.sourceLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    model.lastUpdatedAt?.let { at -> Text("Last synced: " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(at)),
                        style = MaterialTheme.typography.bodySmall) }
                }
                OutlinedButton(onClick = model::refresh, enabled = !model.refreshing, modifier = Modifier.testTag("notice-refresh")) {
                    Text(if (model.refreshing) "Checking…" else "Refresh")
                }
            }
            if (model.refreshing) LinearProgressIndicator(Modifier.fillMaxWidth())
            model.error?.let { error -> Text(error, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
        }
        item {
            OutlinedTextField(model.query, { model.query = it }, Modifier.fillMaxWidth().testTag("notice-search"),
                label = { Text("Search notices") }, singleLine = true, leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = { if (model.query.isNotEmpty()) IconButton(onClick = { model.query = "" }) { Icon(Icons.Default.Clear, "Clear search") } })
        }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = model.onlySaved, onClick = { model.onlySaved = !model.onlySaved }, label = { Text("Saved") },
                    leadingIcon = { Icon(Icons.Default.Bookmark, null) })
                listOf("All", "Exams", "Admissions", "General").forEach { category ->
                    FilterChip(selected = model.category == category, onClick = { model.category = category }, label = { Text(category) })
                }
            }
        }
        if (filtered.isEmpty() && !model.refreshing) item {
            val filtering = model.query.isNotBlank() || model.category != "All"
            val pair = when {
                filtering -> "No matching notices" to "Try another word or category."
                model.onlySaved -> "No saved notices" to "Tap the bookmark on a notice to keep it on this phone."
                model.error != null -> "Notice feed unavailable" to "Retry when connected, or visit the college website directly."
                else -> "No notices available" to "The source returned no announcements. Check again later or visit the official site."
            }
            EmptyPanel(Icons.Default.NotificationsNone, pair.first, pair.second)
            if (filtering) TextButton(onClick = { model.query = ""; model.category = "All" }) { Text("Clear filters") }
        }
        items(filtered, key = { it.id }) { notice ->
            Card(onClick = { detailId = notice.id }, modifier = Modifier.fillMaxWidth().testTag("notice-" + notice.id), shape = shape) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(notice.category.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(notice.title, style = MaterialTheme.typography.titleMedium)
                        if (notice.description.isNotBlank()) Text(notice.description, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    val saved = notice.id in model.savedIds
                    IconButton(onClick = { model.toggleSaved(notice.id) }, modifier = Modifier.testTag("bookmark-" + notice.id)) {
                        Icon(if (saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, if (saved) "Remove bookmark" else "Bookmark")
                    }
                }
            }
        }
        item { TextButton(onClick = { openUrl(Website) }) { Text("Visit college website") } }
    }
    val notice = detailId?.let { id -> filtered.firstOrNull { it.id == id } ?: model.latest.firstOrNull { it.id == id } }
    notice?.let {
        ModalBottomSheet(onDismissRequest = { detailId = null }) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(notice.category.uppercase(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Section(notice.title, notice.description.takeIf { it.isNotBlank() })
                collegeLink(notice.sourceUrl)?.let { link ->
                    Button(onClick = { openUrl(link) }, modifier = Modifier.fillMaxWidth()) { Text("Open original notice") }
                }
                TextButton(onClick = { detailId = null }, modifier = Modifier.testTag("notice-detail-close")) { Text("Close") }
            }
        }
    }
}
