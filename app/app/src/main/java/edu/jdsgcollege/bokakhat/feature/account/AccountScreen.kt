package edu.jdsgcollege.bokakhat.feature.account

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
internal fun Account(navigate: (Page) -> Unit) = ScrollPage {
    Section("Your space", "Personalize your campus experience")
    Card(shape = shape, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Person, null, Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
            }
            Text("Browsing as a guest", style = MaterialTheme.typography.headlineMedium)
            Text("Public resources are available without an account. Sign-in will be enabled once the backend is connected.")
            Button(onClick = { navigate(Page.Welcome) }, modifier = Modifier.fillMaxWidth()) { Text("Sign-in options") }
        }
    }
    Tile("Profile preview", "Explore student and teacher profile forms", Icons.Default.Edit) { navigate(Page.Profile) }
    Tile("Settings", "Appearance and app preferences", Icons.Default.Settings) { navigate(Page.Settings) }
    Tile("About & privacy", "Independent companion, data handling", Icons.Default.Info) { navigate(Page.About) }
}

@Composable
internal fun Welcome(onGoogle: () -> Unit) = ScrollPage {
    Spacer(Modifier.height(24.dp))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Emblem(112) }
    Section("Welcome back.", "Your JDSG campus account")
    Text("Authentication is not configured in this frontend preview. The next milestone will add real Google OAuth and account verification.")
    OutlinedButton(onClick = onGoogle, modifier = Modifier.fillMaxWidth().height(56.dp)) {
        Icon(Icons.Default.AccountCircle, null)
        Spacer(Modifier.width(12.dp)); Text("Continue with Google • preview")
    }
    Text("No credentials are requested or transmitted by this screen.", style = MaterialTheme.typography.bodySmall)
}

