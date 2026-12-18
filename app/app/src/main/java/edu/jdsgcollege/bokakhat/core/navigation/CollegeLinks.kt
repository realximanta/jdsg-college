package edu.jdsgcollege.bokakhat.core.navigation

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
