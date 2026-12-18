package edu.jdsgcollege.bokakhat.feature.account

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import edu.jdsgcollege.bokakhat.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class AccountViewModel(application: Application) : AndroidViewModel(application) {
    val configured = BuildConfig.API_BASE_URL.isNotBlank() && BuildConfig.WEB_CLIENT_ID.isNotBlank()
    private val api = CampusAccountApi(BuildConfig.API_BASE_URL)
    private val vault = SessionVault(application)
    private val credentials = CredentialManager.create(application)
    private var token: String? = null
    var profile by mutableStateOf<CampusProfile?>(null); private set
    var busy by mutableStateOf(false); private set
    var savedSession by mutableStateOf(false); private set
    var message by mutableStateOf<String?>(null); private set
    var avatar by mutableStateOf<ByteArray?>(null); private set
    init { if (configured) restore() }

    private fun run(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        message = null
        viewModelScope.launch {
            try { action() }
            catch (e: CancellationException) { throw e }
            catch (_: GetCredentialCancellationException) { message = "Sign-in canceled. You can keep browsing." }
            catch (_: NoCredentialException) { message = "No Google account was available. Add one on this device or stay a guest." }
            catch (e: ApiFailure) {
                if (e.code == 401 && savedSession) {
                    clearLocal()
                    message = "Your session expired. Sign in again."
                } else message = when(e.code) {
                    400, 422 -> "The account service rejected those details. Check them and try again."
                    401, 403 -> "The account service could not authorize this request."
                    429 -> "Too many requests. Wait a moment before trying again."
                    else -> "The account service is unavailable. Please try again later."
                }
            }
            catch (_: Exception) { message = "Couldn't complete that request. Check your connection and try again." }
            finally { busy = false }
        }
    }
    private suspend fun clearLocal() {
        token = null; profile = null; savedSession = false; avatar = null
        withContext(Dispatchers.IO) { vault.clear() }
    }
    fun restore() = run {
        val existing = withContext(Dispatchers.IO) { vault.load() } ?: return@run
        token = existing; savedSession = true
        profile = api.me(existing)
    }
    fun signIn(activityContext: Context, done: () -> Unit) {
        if (!configured || savedSession) return
        run {
            val session = establishSession(api::nonce, { nonce ->
                val option = GetSignInWithGoogleOption.Builder(BuildConfig.WEB_CLIENT_ID).setNonce(nonce).build()
                val result = credentials.getCredential(activityContext, GetCredentialRequest.Builder().addCredentialOption(option).build())
                val resultCredential = result.credential as? CustomCredential
                require(resultCredential != null && resultCredential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)
                GoogleIdTokenCredential.createFrom(resultCredential.data).idToken
            }, api::exchange)
            try { withContext(Dispatchers.IO) { vault.store(session.token) } }
            catch (e: Exception) {
                // Never expose a half-established local account if secure storage failed.
                try { api.revoke(session.token) } catch (_: java.io.IOException) {}
                throw e
            }
            token = session.token; savedSession = true; profile = session.profile
            done()
        }
    }
    fun save(name: String, role: String, detail: String) {
        val active = token ?: return
        if (!validProfile(name, role, detail)) { message = "Enter a name and keep each field under 81 characters."; return }
        run { profile = api.save(active, name, role, detail); message = "Profile saved." }
    }
    fun signOut() = run {
        val active = token
        clearLocal()
        val revoked = if (active == null) true else try { api.revoke(active); true }
            catch (e: ApiFailure) { e.code == 401 } catch (_: java.io.IOException) { false }
        try { credentials.clearCredentialState(ClearCredentialStateRequest()) }
        catch (e: CancellationException) { throw e } catch (_: Exception) { /* Local and server sessions are independent. */ }
        message = if (revoked) "Signed out." else "Signed out on this device. The server session could not be revoked and will expire."
    }
    fun erase() {
        val active = token ?: return
        run {
            api.erase(active); clearLocal()
            try { credentials.clearCredentialState(ClearCredentialStateRequest()) }
            catch (e: CancellationException) { throw e } catch (_: Exception) {}
            message = "Your companion account was deleted."
        }
    }
    fun viewAvatar() {
        val active = token ?: return
        run { avatar = api.readAvatar(active) }
    }
    fun upload(uri: Uri) {
        val active = token ?: return
        run {
            val bytes = AvatarImage.prepare(getApplication<Application>(), uri)
            api.putAvatar(active, bytes)
            profile = profile?.copy(hasAvatar = true); avatar = bytes; message = "Profile photo saved."
        }
    }
    fun removePhoto() {
        val active = token ?: return
        run { api.removeAvatar(active); avatar = null; profile = profile?.copy(hasAvatar = false); message = "Photo removed." }
    }
}
