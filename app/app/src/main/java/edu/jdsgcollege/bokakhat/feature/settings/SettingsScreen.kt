package edu.jdsgcollege.bokakhat.feature.settings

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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.testTag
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
internal fun Settings(theme: String, onTheme: (String) -> Unit) = ScrollPage {
    Section("Make it yours", "Appearance and preferences")
    Card(Modifier.fillMaxWidth(), shape = shape, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp).selectableGroup()) {
            Text("Appearance", style = MaterialTheme.typography.titleLarge)
            listOf("System", "Light", "Dark").forEach { option ->
                Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("theme-" + option)
                    .selectable(selected = theme == option, onClick = { onTheme(option) }, role = Role.RadioButton),
                    verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = theme == option, onClick = null)
                    Text(option)
                }
            }
        }
    }
    EmptyPanel(Icons.Default.Notifications, "Notification preferences", "Live alerts will be configurable after notice synchronization is connected.")
    Text("Version 3.0.0 • Frontend preview", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
