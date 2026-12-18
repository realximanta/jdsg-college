package edu.jdsgcollege.bokakhat.core.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import java.net.URI

internal const val Website = "https://jdsgcollege.edu.in/"

/** Only launch verified college HTTPS links. Keep off-site intents out of notice payloads. */
internal fun collegeLink(value: String): String? = runCatching {
    val uri = URI(value)
    value.takeIf {
        uri.scheme.equals("https", true) && uri.rawUserInfo == null && uri.port in listOf(-1, 443) &&
            uri.host?.lowercase() in setOf("jdsgcollege.edu.in", "www.jdsgcollege.edu.in")
    }
}.getOrNull()

internal enum class Page(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Default.Home), Notices("Notices", Icons.Default.Notifications),
    Campus("Campus", Icons.Default.School), Account("Account", Icons.Default.Person),
    Welcome("Sign in", Icons.Default.ArrowBack), Settings("Settings", Icons.Default.Settings),
    Profile("Profile", Icons.Default.Edit), About("About", Icons.Default.Info),
    Routine("Class routine", Icons.Default.Schedule), Rooms("Room index", Icons.Default.LocationOn)
}
internal val tabs = listOf(Page.Home, Page.Notices, Page.Campus, Page.Account)
