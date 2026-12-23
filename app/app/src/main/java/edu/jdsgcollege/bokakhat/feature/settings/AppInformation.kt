package edu.jdsgcollege.bokakhat.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import edu.jdsgcollege.bokakhat.BuildConfig
import edu.jdsgcollege.bokakhat.core.design.ScrollPage
import edu.jdsgcollege.bokakhat.core.design.Section

@Composable
private fun InfoBlock(title: String, body: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun AppAbout() = ScrollPage {
    Text("CAMPUS COMPANION", Modifier.testTag("app-about"), style = MaterialTheme.typography.labelLarge)
    Section("About this app", "An independent alternative built by a JDSG College student.")
    InfoBlock("Built for campus life", "Read public college notices, find campus resources and keep a personal class routine on your phone. You can use these features without signing in.")
    InfoBlock("Who publishes what?", "The student developer maintains this companion. It is not the official JDSG College app and does not represent the college. Notices and academic decisions come from the college; confirm important dates with the original notice or college office.")
    Text("Android version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.labelLarge)
}

@Composable
internal fun AppPrivacy() = ScrollPage {
    Text("CAMPUS COMPANION", Modifier.testTag("app-privacy"), style = MaterialTheme.typography.labelLarge)
    Section("Privacy in this app", "This describes the student-built Android app, not the college website.")
    InfoBlock("If you browse as a guest", "No account is required. Loading public notices, campus pages or attachments contacts their sources or the configured companion service. These services receive normal network information such as your IP address.")
    InfoBlock("What stays on this phone", "Your personal class routine, bookmarks, cached public notices, reading preferences and alert choices are stored locally. They are not part of your companion profile. Removing a bookmark or a class removes that saved item. Clearing the app’s storage in Android also removes these local records and signs this installation out.")
    InfoBlock("If you choose to sign in", "Google handles the sign-in prompt. In a configured build, the companion service on Cloudflare verifies a Google ID token and stores an account identifier, email and display name. Your Google password is never entered in this app. The app protects its saved companion session with the Android Keystore.")
    InfoBlock("Profile and access", "The service stores the role, course or department you submit and your verification status. Your optional profile photo is stored privately. Selecting a role or signing in does not establish enrolment or employment; do not submit student records or identity documents.")
    InfoBlock("Delete your companion account", "While signed in and online, open Account, choose Delete companion account, then confirm. This removes your companion profile and ends its sessions; photo removal is retried if storage is temporarily unavailable. It does not delete your Google account or erase your on-device routine and bookmarks. Signing out or uninstalling alone does not delete the server account.")
}
