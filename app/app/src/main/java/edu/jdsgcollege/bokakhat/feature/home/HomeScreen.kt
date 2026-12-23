package edu.jdsgcollege.bokakhat.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import edu.jdsgcollege.bokakhat.R
import edu.jdsgcollege.bokakhat.core.design.*
import edu.jdsgcollege.bokakhat.core.navigation.*
import edu.jdsgcollege.bokakhat.feature.notices.NoticeViewModel

@Composable
internal fun Home(model: NoticeViewModel, navigate: (Page) -> Unit, openBoard: (Boolean, String?) -> Unit) = ScrollPage {
    Box(Modifier.fillMaxWidth().heightIn(min = 155.dp).clip(RoundedCornerShape(24.dp))) {
        Image(painterResource(R.drawable.college_front), "College campus in Bokakhat",
            Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color(0xEE101E34), Color(0x44101E34)))))
        Column(Modifier.align(Alignment.BottomStart).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("JDSG  /  BOKAKHAT", color = Color.White, style = MaterialTheme.typography.labelLarge)
            Text("Campus desk", color = Color.White, style = MaterialTheme.typography.headlineLarge)
            Text("Notices, classes and college resources", color = Color.White, style = MaterialTheme.typography.bodyMedium)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Notice board", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        TextButton(onClick = { openBoard(false, null) }) { Text("View all") }
    }
    if (model.latest.isEmpty()) {
        Tile(if (model.refreshing) "Checking for notices…" else "Open notice board",
            when { model.refreshing -> "Looking for college announcements"
                model.error != null -> "Feed unavailable. Retry or visit the official source."
                else -> "College announcements and official source links" }, Icons.Default.Notifications) { openBoard(false, null) }
    } else {
        model.latest.take(2).forEach { notice ->
            Tile(notice.title, notice.category, Icons.Default.Article) { openBoard(false, notice.id) }
        }
    }
    Text("My tools", style = MaterialTheme.typography.titleLarge)
    Tile("Saved notices", if (model.savedIds.isEmpty()) "Keep useful announcements here" else "${model.savedIds.size} bookmarked on this phone",
        Icons.Default.Bookmark) { openBoard(true, null) }
    Tile("Class routine", "Your week, sorted by day and time", Icons.Default.Schedule) { navigate(Page.Routine) }
    Tile("Campus directory", "Room index, admissions and college resources", Icons.Default.School) { navigate(Page.Campus) }
    Text("Independent alternative built by a JDSG College student", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
}
