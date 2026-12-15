package edu.jdsgcollege.bokakhat.feature.notices

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import coil.compose.AsyncImage
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import edu.jdsgcollege.bokakhat.R
import edu.jdsgcollege.bokakhat.ui.*
import edu.jdsgcollege.bokakhat.core.design.*
import edu.jdsgcollege.bokakhat.core.navigation.*
import edu.jdsgcollege.bokakhat.feature.notices.*

import androidx.compose.ui.platform.testTag

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Notices(openSite: () -> Unit, model: NoticeViewModel) {
    val preview = model.preview
    val query = model.query
    val category = model.category
    val onlySaved = model.onlySaved
    val savedIds = model.savedIds
    var selected by remember { mutableStateOf<Notice?>(null) }
    val filtered = model.filtered
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Section("Notice board", "Announcements, exams and college updates") }
        item {
            OutlinedTextField(query, { model.query = it }, Modifier.fillMaxWidth().testTag("notice-search"), singleLine = true,
                label = { Text("Search notices") }, leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { model.query = "" }) { Icon(Icons.Default.Clear, "Clear search") } },
                shape = RoundedCornerShape(20.dp))
        }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "Exams", "Admissions", "General").forEach { value ->
                    FilterChip(selected = category == value, onClick = { model.category = value }, label = { Text(value) })
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterChip(selected = onlySaved, onClick = { model.onlySaved = !onlySaved }, label = { Text("Saved") },
                    leadingIcon = { Icon(Icons.Default.Bookmark, null) })
                Spacer(Modifier.weight(1f))
                Text("Show examples", style = MaterialTheme.typography.labelMedium)
                Switch(checked = preview, onCheckedChange = { model.preview = it }, modifier = Modifier.padding(start = 8.dp).testTag("notice-preview"))
            }
        }
        if (preview) item { Text("DEMO CONTENT • Not official notices", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
        if (filtered.isEmpty()) item {
            EmptyPanel(Icons.Default.NotificationsOff,
                if (preview) "No matching notices" else "Live notices are not connected",
                if (preview) "Try a different search or filter." else "Read current announcements on the college website. Synchronization is planned for milestone 2.",
                if (preview) null else openSite)
        }
        items(filtered, key = { it.id }) { notice ->
            Card(onClick = { selected = notice }, modifier = Modifier.fillMaxWidth().testTag("notice-" + notice.id), shape = shape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(notice.category.uppercase() + " • EXAMPLE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(notice.title, style = MaterialTheme.typography.titleMedium)
                        Text(notice.description, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = {
                        model.toggleSaved(notice.id)
                    }, modifier = Modifier.testTag("bookmark-" + notice.id)) { Icon(if (notice.id in savedIds) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        if (notice.id in savedIds) "Remove bookmark" else "Bookmark") }
                }
            }
        }
    }
    selected?.let { notice ->
        ModalBottomSheet(onDismissRequest = { selected = null }) {
            Column(Modifier.fillMaxWidth().padding(24.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("EXAMPLE NOTICE", style = MaterialTheme.typography.labelLarge)
                Section(notice.title, notice.description)
                Button(onClick = { selected = null }, modifier = Modifier.fillMaxWidth()) { Text("Close") }
            }
        }
    }
}

