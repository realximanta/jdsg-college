package edu.jdsgcollege.bokakhat.feature.profile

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
internal fun Profile(onSave: () -> Unit) = ScrollPage {
    var student by remember { mutableStateOf(true) }
    var name by remember { mutableStateOf("") }
    var course by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("") }
    var semester by remember { mutableStateOf("") }
    var roll by remember { mutableStateOf("") }
    var designation by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var emergency by remember { mutableStateOf("") }
    var photo by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { photo = it }
    Section("Profile preview", "UI only. Please use example information.")
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.size(80.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center) {
            if (photo != null) AsyncImage(model = photo, contentDescription = "Selected local profile image",
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Icon(Icons.Default.Person, null, Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Column {
            TextButton(onClick = { picker.launch("image/*") }) { Text("Choose local photo") }
            if (photo != null) TextButton(onClick = { photo = null }) { Text("Remove photo") }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FilterChip(student, { student = true }, { Text("Student") }, modifier = Modifier.testTag("role-student"))
        FilterChip(!student, { student = false }, { Text("Teacher") }, modifier = Modifier.testTag("role-teacher"))
    }
    AnimatedContent(student, label = "profile role") { isStudent ->
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Field(name, { name = it }, "Full name")
            if (isStudent) Field(course, { course = it }, "Class / programme")
            else Field(department, { department = it }, "Department")
            if (isStudent) {
                Field(semester, { semester = it }, "Year / semester")
                Field(roll, { roll = it }, "Roll number")
            } else {
                Field(designation, { designation = it }, "Designation")
                Text("Teacher access requires verification in milestone 2.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    OutlinedTextField(phone, { phone = it }, Modifier.fillMaxWidth(), label = { Text("Phone number (example)") },
        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), shape = RoundedCornerShape(16.dp))
    if (student) OutlinedTextField(emergency, { emergency = it }, Modifier.fillMaxWidth(), label = { Text("Emergency contact (optional)") },
        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), shape = RoundedCornerShape(16.dp))
    Text("Profile photo and fields are held in memory for this preview only. Nothing is uploaded or saved; use example information.", style = MaterialTheme.typography.bodySmall)
    Button(onClick = onSave, enabled = name.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Preview save") }
}

@Composable
internal fun Field(value: String, change: (String) -> Unit, label: String) {
    OutlinedTextField(value, change, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true, shape = RoundedCornerShape(16.dp))
}

