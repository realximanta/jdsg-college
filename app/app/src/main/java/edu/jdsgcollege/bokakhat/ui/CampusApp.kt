package edu.jdsgcollege.bokakhat.ui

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

private val Royal = Color(0xFF35368D)
private val Ink = Color(0xFF202147)
private val Paper = Color(0xFFF7F7FC)
private val Lilac = Color(0xFFEBEAFE)
private val shape = RoundedCornerShape(24.dp)
private const val Website = "https://jdsgcollege.edu.in/"

private enum class Page(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Default.Home),
    Notices("Notices", Icons.Default.Notifications),
    Campus("Campus", Icons.Default.School),
    Account("Account", Icons.Default.Person),
    Welcome("Welcome", Icons.Default.ArrowBack),
    Settings("Settings", Icons.Default.Settings),
    Profile("Profile", Icons.Default.Edit),
    About("About", Icons.Default.Info)
}
private val tabs = listOf(Page.Home, Page.Notices, Page.Campus, Page.Account)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampusApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("campus_ui", Context.MODE_PRIVATE) }
    var theme by remember { mutableStateOf(prefs.getString("theme", "System") ?: "System") }
    var page by rememberSaveable { mutableStateOf(Page.Home.name) }
    val current = Page.valueOf(page)
    val stateHolder = rememberSaveableStateHolder()
    var settingsReturn by rememberSaveable { mutableStateOf(Page.Home.name) }
    var aboutReturn by rememberSaveable { mutableStateOf(Page.Campus.name) }
    val dark = theme == "Dark" || (theme == "System" && isSystemInDarkTheme())
    val snackbar = remember { SnackbarHostState() }
    var message by remember { mutableStateOf<String?>(null) }
    val uri = LocalUriHandler.current
    val openSite: () -> Unit = {
        try { uri.openUri(Website) } catch (_: Exception) { message = "No browser is available." }
    }
    val navigate: (Page) -> Unit = { destination ->
        if (destination == Page.Settings && current != Page.Settings) settingsReturn = current.name
        if (destination == Page.About && current != Page.About) aboutReturn = current.name
        page = destination.name
    }
    val goBack: () -> Unit = {
        page = when(current) {
            Page.Profile, Page.Welcome -> Page.Account.name
            Page.Settings -> settingsReturn
            Page.About -> aboutReturn
            else -> Page.Home.name
        }
    }
    BackHandler(current != Page.Home, onBack = goBack)
    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); message = null }
    }
    MaterialTheme(colorScheme = if (dark) darkColorScheme(
        primary = Color(0xFFC5C4FF), onPrimary = Color(0xFF25256C),
        primaryContainer = Color(0xFF393A83), onPrimaryContainer = Color(0xFFE5E4FF),
        background = Color(0xFF13131D), surface = Color(0xFF1C1C28),
        surfaceVariant = Color(0xFF2C2C3D), onSurfaceVariant = Color(0xFFD0CFE0)
    ) else lightColorScheme(
        primary = Royal, onPrimary = Color.White, primaryContainer = Lilac,
        onPrimaryContainer = Ink, background = Paper, surface = Color.White,
        surfaceVariant = Color(0xFFEEEEF6), onSurfaceVariant = Color(0xFF515267)
    ), typography = Typography(
        headlineLarge = Typography().headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.7).sp),
        headlineMedium = Typography().headlineMedium.copy(fontWeight = FontWeight.Bold),
        titleLarge = Typography().titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = Typography().titleMedium.copy(fontWeight = FontWeight.SemiBold)
    )) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbar) },
            topBar = {
                TopAppBar(
                    title = {
                        if (current == Page.Home) Row(verticalAlignment = Alignment.CenterVertically) {
                            Emblem(36)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("JDSG College", style = MaterialTheme.typography.titleMedium)
                                Text("Bokakhat, Assam", style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else Text(current.label)
                    },
                    navigationIcon = {
                        if (current !in tabs) IconButton(onClick = goBack) { Icon(Icons.Default.ArrowBack, "Back") }
                    },
                    actions = {
                        if (current != Page.Settings) IconButton(onClick = { navigate(Page.Settings) }) {
                            Icon(Icons.Default.Settings, "Settings")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
                )
            },
            bottomBar = {
                if (current in tabs) Surface(
                    modifier = Modifier.fillMaxWidth(), shadowElevation = 6.dp,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                ) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        tabs.forEach { tab ->
                            NavigationBarItem(selected = current == tab, onClick = { navigate(tab) },
                                icon = { Icon(tab.icon, contentDescription = null) },
                                label = { Text(tab.label) })
                        }
                    }
                }
            }
        ) { padding ->
            AnimatedContent(
                targetState = current,
                modifier = Modifier.fillMaxSize().padding(padding),
                transitionSpec = {
                    (fadeIn(tween(200)) + slideInHorizontally(tween(280)) { it / 12 })
                        .togetherWith(fadeOut(tween(120)) + slideOutHorizontally(tween(180)) { -it / 20 })
                }, label = "campus route"
            ) { destination ->
                stateHolder.SaveableStateProvider(destination.name) {
                when (destination) {
                    Page.Home -> Home(navigate, openSite)
                    Page.Notices -> Notices(openSite)
                    Page.Campus -> Campus(navigate, openSite)
                    Page.Account -> Account(navigate)
                    Page.Welcome -> Welcome { message = "Google sign-in will be connected in milestone 2. No account was created." }
                    Page.Settings -> Settings(theme) {
                        theme = it
                        prefs.edit().putString("theme", it).apply()
                    }
                    Page.Profile -> Profile { message = "Preview only. Profile data was not uploaded or saved." }
                    Page.About -> About(openSite)
                }
                }
            }
        }
    }
}

@Composable
private fun Emblem(size: Int) {
    Image(painterResource(R.drawable.college_emblem), "JDSG College emblem",
        Modifier.size(size.dp).clip(RoundedCornerShape((size / 5).dp)).background(Color.White).padding(3.dp),
        contentScale = ContentScale.Fit)
}

@Composable
private fun ScrollPage(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
}

@Composable
private fun Section(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        subtitle?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
private fun Tile(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Home(navigate: (Page) -> Unit, openSite: () -> Unit) = ScrollPage {
    Text("YOUR CAMPUS COMPANION", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
    Section("Welcome to JDSG.", "Everything campus, in one place.")
    Box(Modifier.fillMaxWidth().height(228.dp).clip(RoundedCornerShape(30.dp))) {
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
private fun Quick(title: String, subtitle: String, icon: ImageVector, modifier: Modifier, action: () -> Unit) {
    Card(onClick = action, modifier = modifier.heightIn(min = 144.dp), shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(30.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
    }
}

internal data class Notice(val id: String, val title: String, val category: String, val description: String)
private val examples = listOf(
    Notice("sample-1", "Examination announcement", "Exams", "Example layout for an examination notice. This is not a real announcement."),
    Notice("sample-2", "Admission information", "Admissions", "Example layout for admission information. No actual dates or requirements are implied."),
    Notice("sample-3", "Campus update", "General", "Example layout for a general college update.")
)
internal fun filterNotices(notices: List<Notice>, query: String, category: String, saved: Set<String>, onlySaved: Boolean): List<Notice> =
    notices.filter { n -> (category == "All" || n.category == category) &&
        (!onlySaved || n.id in saved) && (n.title.contains(query.trim(), true) || n.description.contains(query.trim(), true)) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Notices(openSite: () -> Unit) {
    var preview by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("All") }
    var onlySaved by rememberSaveable { mutableStateOf(false) }
    var savedIds by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var selected by remember { mutableStateOf<Notice?>(null) }
    val data = if (preview) examples else emptyList()
    val filtered = filterNotices(data, query, category, savedIds.toSet(), onlySaved)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Section("Notice board", "Announcements, exams and college updates") }
        item {
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Search notices") }, leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Clear, "Clear search") } },
                shape = RoundedCornerShape(20.dp))
        }
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "Exams", "Admissions", "General").forEach { value ->
                    FilterChip(selected = category == value, onClick = { category = value }, label = { Text(value) })
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterChip(selected = onlySaved, onClick = { onlySaved = !onlySaved }, label = { Text("Saved") },
                    leadingIcon = { Icon(Icons.Default.Bookmark, null) })
                Spacer(Modifier.weight(1f))
                Text("Show examples", style = MaterialTheme.typography.labelMedium)
                Switch(checked = preview, onCheckedChange = { preview = it }, modifier = Modifier.padding(start = 8.dp))
            }
        }
        if (preview) item { Text("DEMO CONTENT • Not official notices", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary) }
        if (filtered.isEmpty()) item {
            EmptyPanel(Icons.Default.NotificationsOff,
                if (preview) "No matching notices" else "Live notices are not connected",
                if (preview) "Try a different search or filter." else "Read current announcements on the college website. Synchronization is planned for milestone 2.",
                if (preview) null else openSite)
        }
        items(filtered, key = { it.id }) { notice ->
            Card(onClick = { selected = notice }, modifier = Modifier.fillMaxWidth(), shape = shape,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(notice.category.uppercase() + " • EXAMPLE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(notice.title, style = MaterialTheme.typography.titleMedium)
                        Text(notice.description, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = {
                        savedIds = ArrayList(if (notice.id in savedIds) savedIds.filterNot { it == notice.id } else savedIds + notice.id)
                    }) { Icon(if (notice.id in savedIds) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        if (notice.id in savedIds) "Remove bookmark" else "Bookmark") }
                }
            }
        }
    }
    selected?.let { notice ->
        ModalBottomSheet(onDismissRequest = { selected = null }) {
            Column(Modifier.fillMaxWidth().padding(24.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("EXAMPLE NOTICE", style = MaterialTheme.typography.labelLarge)
                Section(notice.title, notice.description)
                Button(onClick = { selected = null }, modifier = Modifier.fillMaxWidth()) { Text("Close") }
            }
        }
    }
}

@Composable
private fun EmptyPanel(icon: ImageVector, title: String, body: String, action: (() -> Unit)? = null) {
    Card(Modifier.fillMaxWidth(), shape = shape, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, Modifier.size(44.dp), tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleLarge, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text(body, textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
            action?.let { FilledTonalButton(onClick = it) { Text("Visit college website") } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Campus(navigate: (Page) -> Unit, openSite: () -> Unit) {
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
private fun About(openSite: () -> Unit) = ScrollPage {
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

@Composable
private fun Account(navigate: (Page) -> Unit) = ScrollPage {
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
private fun Welcome(onGoogle: () -> Unit) = ScrollPage {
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

@Composable
private fun Profile(onSave: () -> Unit) = ScrollPage {
    var student by remember { mutableStateOf(true) }
    var name by remember { mutableStateOf("") }
    var course by remember { mutableStateOf("") }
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
        FilterChip(student, { student = true }, { Text("Student") })
        FilterChip(!student, { student = false }, { Text("Teacher") })
    }
    AnimatedContent(student, label = "profile role") { isStudent ->
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Field(name, { name = it }, "Full name")
            Field(course, { course = it }, if (isStudent) "Class / programme" else "Department")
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
private fun Field(value: String, change: (String) -> Unit, label: String) {
    OutlinedTextField(value, change, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true, shape = RoundedCornerShape(16.dp))
}

@Composable
private fun Settings(theme: String, onTheme: (String) -> Unit) = ScrollPage {
    Section("Make it yours", "Appearance and preferences")
    Card(Modifier.fillMaxWidth(), shape = shape, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp)) {
            Text("Appearance", style = MaterialTheme.typography.titleLarge)
            listOf("System", "Light", "Dark").forEach { option ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = theme == option, onClick = { onTheme(option) })
                    Text(option)
                }
            }
        }
    }
    EmptyPanel(Icons.Default.Notifications, "Notification preferences", "Live alerts will be configurable after notice synchronization is connected.")
    Text("Version 3.0.0 • Frontend preview", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
