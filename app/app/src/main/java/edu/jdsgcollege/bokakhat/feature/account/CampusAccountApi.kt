package edu.jdsgcollege.bokakhat.feature.account

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

internal class ApiFailure(val code: Int) : IOException("Account request failed")
internal class CampusAccountApi(private val origin: String) {
    private suspend fun request(path: String, method: String = "GET", token: String? = null,
        body: ByteArray? = null, type: String = "application/json", limit: Int = 64 * 1024): ByteArray =
        withContext(Dispatchers.IO) {
            val conn = URL(origin + path).openConnection() as HttpsURLConnection
            try {
                conn.instanceFollowRedirects = false // Never follow a redirect with credentials.
                conn.useCaches = false
                conn.connectTimeout = 9_000; conn.readTimeout = 12_000
                conn.requestMethod = method
                conn.setRequestProperty("Accept", if (path.endsWith("/avatar")) "image/webp, application/json" else "application/json")
                token?.let { conn.setRequestProperty("Authorization", "Bearer $it") }
                body?.let {
                    conn.doOutput = true
                    conn.setRequestProperty("Content-Type", type)
                    conn.setFixedLengthStreamingMode(it.size)
                    conn.outputStream.use { out -> out.write(it) }
                }
                if (conn.responseCode !in 200..299) throw ApiFailure(conn.responseCode)
                if (conn.responseCode == 204) return@withContext byteArrayOf()
                conn.inputStream.use { stream ->
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    while (true) {
                        val n = stream.read(buf)
                        if (n < 0) break
                        if (out.size() + n > limit) throw IOException("Response too large")
                        out.write(buf, 0, n)
                    }
                    out.toByteArray()
                }
            } finally { conn.disconnect() }
        }

    private fun obj(bytes: ByteArray) = JSONObject(bytes.toString(Charsets.UTF_8))
    private fun json(value: JSONObject) = value.toString().toByteArray(Charsets.UTF_8)
    private fun profile(p: JSONObject) = CampusProfile(
        p.getString("email"), p.getString("displayName"), p.getString("requestedRole"),
        p.getString("verificationStatus"), p.optString("course"), p.optString("department"), p.optBoolean("hasAvatar")
    )
    suspend fun nonce(): String = obj(request("/v1/auth/challenge", "POST", body = json(JSONObject()))).getString("nonce")
    suspend fun exchange(id: String, nonce: String): CampusSession {
        val r = obj(request("/v1/auth/google", "POST", body = json(JSONObject().put("idToken", id).put("nonce", nonce))))
        return CampusSession(r.getString("token"), r.getString("expiresAt"), profile(r.getJSONObject("profile")))
    }
    suspend fun me(token: String) = profile(obj(request("/v1/profile", token = token)).getJSONObject("profile"))
    suspend fun save(token: String, name: String, role: String, detail: String): CampusProfile {
        val edit = JSONObject().put("displayName", name.trim()).put("requestedRole", role)
            .put(if (role == "student") "course" else "department", detail.trim())
        return profile(obj(request("/v1/profile", "PUT", token, json(edit))).getJSONObject("profile"))
    }
    suspend fun revoke(token: String) { request("/v1/auth/session", "DELETE", token) }
    suspend fun erase(token: String) { request("/v1/profile", "DELETE", token) }
    suspend fun readAvatar(token: String) = request("/v1/profile/avatar", token = token, limit = 512_000)
    suspend fun putAvatar(token: String, image: ByteArray) {
        require(image.isNotEmpty() && image.size <= 512_000)
        request("/v1/profile/avatar", "PUT", token, image, "image/webp")
    }
    suspend fun removeAvatar(token: String) { request("/v1/profile/avatar", "DELETE", token) }
}
