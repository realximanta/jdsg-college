package edu.jdsgcollege.bokakhat.feature.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import edu.jdsgcollege.bokakhat.core.design.*
import edu.jdsgcollege.bokakhat.feature.account.*

@Composable
private fun Roles(role: String, enabled: Boolean, change: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        for ((key,title) in listOf("student" to "Student", "teacher" to "Teacher")) {
            FilterChip(selected = key == role, onClick = { change(key) }, enabled = enabled,
                label = { Text(title) }, modifier = Modifier.testTag("role-$key"))
        }
    }
}

@Composable
internal fun Profile(model: AccountViewModel) = ScrollPage {
    val p = model.profile
    if (p == null) {
        var role by remember { mutableStateOf("student") }
        Section("Profile requirements", "Choose a role to see how it works. No information is collected here.")
        Roles(role, true) { role = it }
        Text(if (role == "student") "Sign in with Google to save a display name and optionally your programme. A companion account is not proof of enrolment."
            else "Sign in with Google to request a teacher profile. Selecting Teacher does not verify employment or grant special access.")
        AccountStatus(model)
    } else key(p.email) {
        var role by remember(p.role) { mutableStateOf(p.role) }
        var name by remember(p.displayName) { mutableStateOf(p.displayName) }
        var course by remember(p.course) { mutableStateOf(p.course) }
        var department by remember(p.department) { mutableStateOf(p.department) }
        var pendingUri by remember { mutableStateOf<Uri?>(null) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { pendingUri = it }
        val detail = if (role == "student") course else department
        val context = LocalContext.current
        Section("Your profile", "Only saved when you tap Save profile.")
        Roles(role, !model.busy) { role = it }
        OutlinedTextField(name, { name = it.take(80) }, Modifier.fillMaxWidth(), enabled = !model.busy,
            label = { Text("Display name") }, singleLine = true)
        OutlinedTextField(detail, { if (role == "student") course = it.take(80) else department = it.take(80) },
            Modifier.fillMaxWidth(), enabled = !model.busy, label = { Text(if (role == "student") "Programme (optional)" else "Department (optional)") }, singleLine = true)
        Text("Current verification: ${p.status}. Your requested role is not a permission.")
        Button(onClick = { model.save(name, role, detail) }, enabled = !model.busy && validProfile(name, role, detail)) { Text("Save profile") }
        HorizontalDivider()
        Text("Profile photo", style = MaterialTheme.typography.titleMedium)
        val displayed: Any? = pendingUri ?: model.avatar
        if (displayed != null) AsyncImage(model = ImageRequest.Builder(context).data(displayed)
            .diskCachePolicy(CachePolicy.DISABLED).memoryCachePolicy(CachePolicy.DISABLED).build(),
            contentDescription = if (pendingUri != null) "Selected photo, not uploaded" else "Your saved profile photo",
            modifier = Modifier.size(100.dp), contentScale = ContentScale.Crop)
        if (pendingUri != null) {
            Text("Upload shares only the resized photo with the companion server, without its original file metadata.")
            Button(onClick = { pendingUri?.let(model::upload); pendingUri = null }, enabled = !model.busy) { Text("Upload selected photo") }
            TextButton(onClick = { pendingUri = null }) { Text("Discard selection") }
        } else {
            OutlinedButton(onClick = { picker.launch("image/*") }, enabled = !model.busy) { Text("Choose photo") }
            if (p.hasAvatar) {
                if (model.avatar == null) TextButton(onClick = model::viewAvatar, enabled = !model.busy) { Text("Show saved photo") }
                TextButton(onClick = model::removePhoto, enabled = !model.busy) { Text("Remove saved photo") }
            }
        }
        AccountStatus(model)
    }
}
