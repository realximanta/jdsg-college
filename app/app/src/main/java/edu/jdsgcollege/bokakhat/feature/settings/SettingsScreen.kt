package edu.jdsgcollege.bokakhat.feature.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as SystemSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import edu.jdsgcollege.bokakhat.BuildConfig
import edu.jdsgcollege.bokakhat.core.design.*
import edu.jdsgcollege.bokakhat.data.local.NoticeAlerts

@Composable
internal fun Settings(theme: String, onTheme: (String) -> Unit) = ScrollPage {
    val context = LocalContext.current
    var alerts by remember { mutableStateOf(NoticeAlerts.enabled(context)) }
    var blocked by remember { mutableStateOf(alerts && !NoticeAlerts.canPost(context)) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val allowed = granted && NoticeAlerts.canPost(context)
        NoticeAlerts.setEnabled(context, allowed)
        alerts = allowed; blocked = !allowed
    }
    Section("Make it yours", "Appearance and preferences")
    Card(Modifier.fillMaxWidth()) {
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
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("New notice alerts", style = MaterialTheme.typography.titleLarge)
            Text("Notify on this device when refreshing the feed finds new notices. This is not a background push service.")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Notify on refresh", Modifier.weight(1f))
                Switch(checked = alerts && !blocked, modifier = Modifier.testTag("notice-alerts").semantics { contentDescription = "Notify on refresh" }, onCheckedChange = { on ->
                    if (!on || NoticeAlerts.canPost(context)) {
                        NoticeAlerts.setEnabled(context, on)
                        alerts = on; blocked = false
                    } else if (Build.VERSION.SDK_INT >= 33) {
                        permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else { blocked = true }
                })
            }
            if (blocked) {
                Text("Android is blocking notifications. Enable them in system settings, then turn alerts on here.")
                TextButton(onClick = {
                    val intent = Intent(SystemSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                    if (intent.resolveActivity(context.packageManager) != null) context.startActivity(intent)
                }) { Text("Open Android settings") }
            }
        }
    }
    HorizontalDivider()
    Section("On this device", "Theme, saved notices and your class routine stay on this phone. You can remove bookmarks and classes individually in their screens.")
    Section("Account privacy", "Browsing does not require an account. Signing in sends a Google ID token to the configured companion server. Saving a profile submits the fields you choose to share.")
    Text("Version " + BuildConfig.VERSION_NAME + " · Independent campus companion", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
