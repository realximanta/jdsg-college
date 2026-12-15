package edu.jdsgcollege.bokakhat.feature.campus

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Campus(navigate: (Page) -> Unit, openSite: () -> Unit) {
    var detail by rememberSaveable { mutableStateOf<String?>(null) }
    ScrollPage {
        Section("Explore campus", "Your guide to college life")
        Image(painterResource(R.drawable.college_front), "College building",
            Modifier.fillMaxWidth().height(180.dp).clip(shape), contentScale = ContentScale.Crop)
        Tile("About the college", "Get to know JDSG", Icons.Default.Info) { navigate(Page.About) }
        Tile("Class routine", "Timetable and daily schedule", Icons.Default.Schedule) { detail = "Class routine" }
        Tile("Room locator", "Classrooms and campus facilities", Icons.Default.LocationOn) { detail = "Room locator" }
        Tile("Admissions & academics", "Official college resources", Icons.Default.MenuBook, openSite)
        Tile("Official website", "jdsgcollege.edu.in", Icons.Default.Language, openSite)
    }
    detail?.let { title ->
        ModalBottomSheet(onDismissRequest = { detail = null }) {
            Column(Modifier.fillMaxWidth().padding(24.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Section(title, "No verified campus data has been configured yet. This screen will be connected after the UI milestone.")
                Button(onClick = openSite, modifier = Modifier.fillMaxWidth()) { Text("Visit college website") }
            }
        }
    }
}

@Composable
internal fun About(openSite: () -> Unit) = ScrollPage {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Emblem(84)
        Column(Modifier.weight(1f)) { Section("JDSG College", "Bokakhat, Assam") }
    }
    Text("Jogananda Deva Satradhikar Goswami College", style = MaterialTheme.typography.titleLarge)
    Text("Learn more about the institution, departments and academic resources on the college's official website.")
    Button(onClick = openSite, modifier = Modifier.fillMaxWidth()) { Text("Visit official website") }
    HorizontalDivider()
    Text("About this app", style = MaterialTheme.typography.titleLarge)
    Text("This is an independent student-developed campus companion. It is not an official college service unless authorized by the college.")
}

