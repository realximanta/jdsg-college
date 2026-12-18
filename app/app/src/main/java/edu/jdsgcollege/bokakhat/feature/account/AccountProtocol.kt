package edu.jdsgcollege.bokakhat.feature.account

import java.time.Instant

internal data class CampusProfile(
    val email: String, val displayName: String, val role: String, val status: String,
    val course: String = "", val department: String = "", val hasAvatar: Boolean = false
)
internal class CampusSession(val token: String, val expiresAt: String, val profile: CampusProfile)

// A user is never signed in locally on the strength of Google's picker result alone.
internal suspend fun establishSession(
    challenge: suspend () -> String,
    chooseGoogle: suspend (String) -> String,
    verify: suspend (String, String) -> CampusSession,
    now: Instant = Instant.now()
): CampusSession {
    val nonce = challenge().also { require(it.isNotBlank() && it.length <= 512) }
    val idToken = chooseGoogle(nonce).also { require(it.isNotBlank() && it.length <= 16_384) }
    val session = verify(idToken, nonce)
    require(session.token.isNotBlank() && session.token.length <= 4096)
    require(Instant.parse(session.expiresAt).isAfter(now))
    require(session.profile.email.isNotBlank())
    return session
}

internal fun validProfile(name: String, role: String, detail: String): Boolean =
    name.trim().length in 1..80 && role in setOf("student", "teacher") && detail.trim().length <= 80
