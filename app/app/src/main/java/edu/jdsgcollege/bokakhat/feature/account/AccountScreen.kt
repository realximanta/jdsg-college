package edu.jdsgcollege.bokakhat.feature.account

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import edu.jdsgcollege.bokakhat.core.design.*
import edu.jdsgcollege.bokakhat.core.navigation.Page

@Composable
internal fun Account(navigate: (Page) -> Unit, model: AccountViewModel) = ScrollPage {
    val p = model.profile
    var confirmDelete by remember { mutableStateOf(false) }
    Section("Your space", "Campus companion account")
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Default.AccountCircle, null, Modifier.size(42.dp))
            Text(p?.displayName ?: if (model.savedSession) "Account not verified this time" else "Browsing as a guest",
                style = MaterialTheme.typography.headlineSmall)
            when {
                p != null -> {
                    Text(p.email)
                    Text("Requested role: ${p.role}. Verification: ${p.status}.")
                }
                model.savedSession -> {
                    Text("Your saved session must be checked online before your profile is shown.")
                    OutlinedButton(onClick = model::restore, enabled = !model.busy) { Text("Retry connection") }
                }
                else -> {
                    Text("Public notices and campus resources are open to everyone. You do not need a college account to browse.")
                    Button(onClick = { navigate(Page.Welcome) }, enabled = !model.busy) { Text("Sign-in options") }
                }
            }
        }
    }
    Card(onClick = { navigate(Page.Profile) }, modifier = Modifier.fillMaxWidth().testTag("account-profile")) {
        Column(Modifier.padding(18.dp)) {
            Text(if (p == null) "Profile requirements" else "Edit profile", style = MaterialTheme.typography.titleMedium)
            Text(if (p == null) "Learn how student and teacher profiles work." else "Manage your details and optional photo.")
        }
    }
    Tile("Settings", "Appearance, reading comfort and notice alerts", Icons.Default.Settings) { navigate(Page.Settings) }
    Tile("About this app", "Meet the student-built campus companion", Icons.Default.Info, Modifier.testTag("account-about")) { navigate(Page.AppAbout) }
    Tile("App privacy", "What stays on your phone and how to delete an account", Icons.Default.Lock, Modifier.testTag("account-privacy")) { navigate(Page.Privacy) }
    if (model.savedSession) {
        OutlinedButton(onClick = model::signOut, enabled = !model.busy) { Text("Sign out") }
        if (p != null) TextButton(onClick = { confirmDelete = true }, enabled = !model.busy) { Text("Delete companion account") }
    }
    AccountStatus(model)
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false },
        title = { Text("Delete your companion account?") },
        text = { Text("This permanently removes your companion profile, its photo, and all its sessions. Your Google account is not deleted.") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; model.erase() }) { Text("Delete account") } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep account") } })
}

@Composable
internal fun AccountStatus(model: AccountViewModel) {
    if (model.busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    model.message?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
}

@Composable
internal fun Welcome(model: AccountViewModel, onDone: () -> Unit) = ScrollPage {
    val context = LocalContext.current
    Box(Modifier.fillMaxWidth().padding(top = 20.dp), contentAlignment = Alignment.Center) { Emblem(88) }
    Section("Welcome back.", "Sign in to your companion profile")
    Text(if (model.configured) "Google handles the account picker. The companion server checks your identity; signing in does not verify college enrolment or employment."
        else "Google sign-in is unavailable in this build. You can still use notices and campus resources without sharing personal information.")
    OutlinedButton(onClick = { model.signIn(context, onDone) }, enabled = model.configured && !model.busy && !model.savedSession,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("account-google")) { Text("Sign in with Google") }
    TextButton(onClick = onDone, enabled = !model.busy) { Text("Back to account") }
    AccountStatus(model)
}
