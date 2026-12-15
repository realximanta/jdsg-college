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
import edu.jdsgcollege.bokakhat.ui.*
import edu.jdsgcollege.bokakhat.core.design.*
import edu.jdsgcollege.bokakhat.core.navigation.*
import edu.jdsgcollege.bokakhat.feature.notices.*

import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.platform.testTag
import edu.jdsgcollege.bokakhat.data.local.AppearanceRepository
import edu.jdsgcollege.bokakhat.feature.home.Home
import edu.jdsgcollege.bokakhat.feature.campus.*
import edu.jdsgcollege.bokakhat.feature.account.*
import edu.jdsgcollege.bokakhat.feature.profile.Profile
import edu.jdsgcollege.bokakhat.feature.settings.Settings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CampusApp() {
    val context = LocalContext.current
    val preferences = remember { AppearanceRepository(context) }
    var theme by remember { mutableStateOf(preferences.read()) }
    val noticeModel: NoticeViewModel = viewModel()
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
    CampusTheme(dark) {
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), shadowElevation = 6.dp,
                    shape = RoundedCornerShape(28.dp)
                ) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        tabs.forEach { tab ->
                            NavigationBarItem(selected = current == tab, onClick = { navigate(tab) }, modifier = Modifier.testTag("nav-" + tab.name),
                                icon = { Icon(tab.icon, contentDescription = null) },
                                label = { Text(tab.label) }, alwaysShowLabel = true)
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
                    Page.Notices -> Notices(openSite, noticeModel)
                    Page.Campus -> Campus(navigate, openSite)
                    Page.Account -> Account(navigate)
                    Page.Welcome -> Welcome { message = "Google sign-in will be connected in milestone 2. No account was created." }
                    Page.Settings -> Settings(theme) {
                        theme = it
                        preferences.write(it)
                    }
                    Page.Profile -> Profile { message = "Preview only. Profile data was not uploaded or saved." }
                    Page.About -> About(openSite)
                }
                }
            }
        }
    }
}

