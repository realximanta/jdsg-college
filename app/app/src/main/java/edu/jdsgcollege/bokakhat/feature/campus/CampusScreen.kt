package edu.jdsgcollege.bokakhat.feature.campus

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import edu.jdsgcollege.bokakhat.R
import edu.jdsgcollege.bokakhat.core.design.*
import edu.jdsgcollege.bokakhat.core.navigation.*
import edu.jdsgcollege.bokakhat.feature.content.CollegeContentReader

@Composable
internal fun Campus(navigate: (Page) -> Unit, openUrl: (String) -> Unit) = ScrollPage {
    Section("Campus directory", "Jogananda Deva Satradhikar Goswami College · Bokakhat")
    Image(painterResource(R.drawable.college_front), "College building", Modifier.fillMaxWidth().height(150.dp).clip(shape), contentScale = ContentScale.Crop)
    Text("My campus tools", style = MaterialTheme.typography.titleLarge)
    Tile("Class routine", "Keep your own weekly timetable on this phone.", Icons.Default.Schedule, modifier = Modifier.testTag("campus-routine")) { navigate(Page.Routine) }
    Tile("Room index", "Find a room or subject in your saved routine.", Icons.Default.LocationOn, modifier = Modifier.testTag("campus-room")) { navigate(Page.Rooms) }
    Text("College resources", style = MaterialTheme.typography.titleLarge)
    Tile("About the college", "Read about the college in Bokakhat and its history.", Icons.Default.Info, modifier = Modifier.testTag("campus-about")) { navigate(Page.About) }
    Tile("Admissions", "Admission information, procedure and seat capacity.", Icons.Default.MenuBook, modifier = Modifier.testTag("campus-admissions")) { navigate(Page.Admissions) }
    Tile("Academic calendar", "Browse calendars published by the college, by session.", Icons.Default.Event, modifier = Modifier.testTag("campus-calendar")) { navigate(Page.AcademicCalendar) }
    Tile("Official website", "jdsgcollege.edu.in · opens in your browser", Icons.Default.Language, modifier = Modifier.testTag("campus-website")) { openUrl(Website) }
}

private data class CampusResource(val slug: String, val title: String, val preview: String)

// Canonical public pages, not search queries, the app's own policies or an admissions submission portal.
private val aboutCollege = CampusResource(
    "about-the-college", "About the college",
    "Jogananda Deva Satradhikar Goswami College was established in 1964 in Bokakhat, Assam, and is affiliated with Dibrugarh University."
)
private val admissionResources = listOf(
    CampusResource("admission", "Admissions",
        "Read the college’s admission information. Use a dated notice for your course and session to confirm deadlines."),
    CampusResource("admission-procedure", "Admission procedure",
        "This guide covers the college’s admission procedure. The app does not accept applications or collect admission documents."),
    CampusResource("seat-capacity", "Seat capacity",
        "Check the course and session on the college’s published seat list. Capacity does not tell you how many seats remain.")
)
private val academicCalendar = CampusResource(
    "academic-calendar-2", "Academic calendar",
    "The college lists calendars for different sessions. Open the document for your session; an academic calendar is not an individual exam timetable."
)

@Composable
private fun ResourceReader(resource: CampusResource) {
    // Start a separate reader/scroll position when switching between admissions topics.
    key(resource.slug) {
        CollegeContentReader(sourceUrl = "${Website}${resource.slug}/", fallbackTitle = resource.title, fallbackText = resource.preview)
    }
}

@Composable
internal fun CollegeAbout() {
    Box(Modifier.fillMaxSize().testTag("campus-college-reader")) { ResourceReader(aboutCollege) }
}

@Composable
internal fun Admissions() {
    var selectedSlug by rememberSaveable { mutableStateOf(admissionResources.first().slug) }
    val active = admissionResources.firstOrNull { it.slug == selectedSlug } ?: admissionResources.first()
    Column(Modifier.fillMaxSize().testTag("campus-admissions-reader")) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            admissionResources.forEach { resource ->
                FilterChip(
                    selected = active == resource,
                    onClick = { selectedSlug = resource.slug },
                    modifier = Modifier.testTag(resource.slug),
                    label = { Text(if (resource.slug == "admission") "Overview" else resource.title) }
                )
            }
        }
        HorizontalDivider()
        Box(Modifier.fillMaxWidth().weight(1f)) { ResourceReader(active) }
    }
}

@Composable
internal fun AcademicCalendar() {
    Box(Modifier.fillMaxSize().testTag("campus-calendar-reader")) { ResourceReader(academicCalendar) }
}
