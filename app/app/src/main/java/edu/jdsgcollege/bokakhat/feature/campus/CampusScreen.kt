package edu.jdsgcollege.bokakhat.feature.campus

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import edu.jdsgcollege.bokakhat.R
import edu.jdsgcollege.bokakhat.core.design.*
import edu.jdsgcollege.bokakhat.core.navigation.*

@Composable
internal fun Campus(navigate: (Page) -> Unit, openUrl: (String) -> Unit) = ScrollPage {
    Section("Campus directory", "Jogananda Deva Satradhikar Goswami College · Bokakhat")
    Image(painterResource(R.drawable.college_front), "College building", Modifier.fillMaxWidth().height(150.dp).clip(shape), contentScale = ContentScale.Crop)
    Text("My campus tools", style = MaterialTheme.typography.titleLarge)
    Tile("Class routine", "Keep your own weekly timetable on this phone.", Icons.Default.Schedule, modifier = Modifier.testTag("campus-routine")) { navigate(Page.Routine) }
    Tile("Room index", "Find a room or subject in your saved routine.", Icons.Default.LocationOn, modifier = Modifier.testTag("campus-room")) { navigate(Page.Rooms) }
    Text("College resources", style = MaterialTheme.typography.titleLarge)
    Tile("About the college", "College identity and app information", Icons.Default.Info, modifier = Modifier.testTag("campus-about")) { navigate(Page.About) }
    Tile("Admissions", "Search the official site for admission notices", Icons.Default.MenuBook) { openUrl(Website + "?s=admission") }
    Tile("Academic calendar", "Find calendars on the official site; check the session year", Icons.Default.Event) { openUrl(Website + "?s=academic+calendar") }
    Tile("Official website", "jdsgcollege.edu.in · opens in your browser", Icons.Default.Language) { openUrl(Website) }
}

@Composable
internal fun About(openSite: () -> Unit) = ScrollPage {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Emblem(84); Column(Modifier.weight(1f)) { Section("JDSG College", "Bokakhat, Assam") }
    }
    Text("Jogananda Deva Satradhikar Goswami College", style = MaterialTheme.typography.titleLarge)
    Text("Visit the college website for information about departments, admissions and academic resources.")
    Button(onClick = openSite, modifier = Modifier.fillMaxWidth()) { Text("Visit official website") }
    HorizontalDivider()
    Text("About this app", style = MaterialTheme.typography.titleLarge)
    Text("An independent student-developed campus companion, not an official college service. Personal timetables and bookmarks are stored on this device. For decisions about exams or admissions, check the source notice.")
}
