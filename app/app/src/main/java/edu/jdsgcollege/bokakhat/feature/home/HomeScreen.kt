package edu.jdsgcollege.bokakhat.feature.home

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

@Composable
internal fun Home(navigate: (Page) -> Unit, openSite: () -> Unit) = ScrollPage {
    Text("YOUR CAMPUS COMPANION", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
    Section("Welcome to JDSG.", "Everything campus, in one place.")
    Box(Modifier.fillMaxWidth().height(250.dp).clip(RoundedCornerShape(32.dp))) {
        Image(painterResource(R.drawable.college_front), "College building",
            Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xEE171846)))))
        Column(Modifier.align(Alignment.BottomStart).padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Learn. Grow. Achieve.", color = Color.White, style = MaterialTheme.typography.headlineMedium)
            Text("Jogananda Deva Satradhikar Goswami College", color = Color.White, style = MaterialTheme.typography.bodyMedium)
        }
    }
    Text("Quick access", style = MaterialTheme.typography.titleLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Quick("Notices", "Updates & announcements", Icons.Default.Notifications, Modifier.weight(1f)) { navigate(Page.Notices) }
        Quick("Campus", "Explore college", Icons.Default.School, Modifier.weight(1f)) { navigate(Page.Campus) }
    }
    Tile("College website", "Official notices, admissions and resources", Icons.Default.Language, openSite)
    Tile("Your account", "Personalize your campus experience", Icons.Default.Person) { navigate(Page.Account) }
    Text("Independent student-developed companion • UI preview", style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun Quick(title: String, subtitle: String, icon: ImageVector, modifier: Modifier, action: () -> Unit) {
    Card(onClick = action, modifier = modifier.heightIn(min = 144.dp), shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(30.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
    }
}

