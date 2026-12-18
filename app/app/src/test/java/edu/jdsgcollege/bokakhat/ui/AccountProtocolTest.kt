package edu.jdsgcollege.bokakhat.feature.account

import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class AccountProtocolTest {
    private val now = Instant.parse("2026-01-01T00:00:00Z")
    private fun session(expiry: String = "2026-01-01T01:00:00Z") =
        CampusSession("opaque-test-session", expiry, CampusProfile("synthetic@example.invalid", "Synthetic", "teacher", "pending"))

    @Test fun sendsSameChallengeToGoogleAndServerAndUsesOnlyServerProfile() = runBlocking {
        val verified = establishSession({ "single-use-challenge" },
            { nonce -> assertEquals("single-use-challenge", nonce); "synthetic-provider-credential" },
            { id, nonce -> assertEquals("synthetic-provider-credential", id); assertEquals("single-use-challenge", nonce); session() }, now)
        assertEquals("pending", verified.profile.status)
        assertEquals("teacher", verified.profile.role)
    }
    @Test fun emptyChallengeDoesNotLaunchChooser() {
        var pickerUsed = false
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { establishSession({ "" }, { pickerUsed = true; "test" }, { _,_ -> session() }, now) }
        }
        assertFalse(pickerUsed)
    }
    @Test fun rejectedProviderTokenDoesNotCreateSession() {
        assertThrows(IllegalStateException::class.java) {
            runBlocking { establishSession({ "nonce" }, { "synthetic" }, { _,_ -> error("unauthorized") }, now) }
        }
    }
    @Test fun expiredSessionIsNotAccepted() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { establishSession({ "nonce" }, { "synthetic" }, { _,_ -> session(now.toString()) }, now) }
        }
    }
    @Test fun roleAndFieldInputAreRestricted() {
        assertTrue(validProfile("A", "student", "")); assertFalse(validProfile("", "student", ""))
        assertFalse(validProfile("A", "admin", "")); assertFalse(validProfile("A".repeat(81), "student", ""))
    }
}
