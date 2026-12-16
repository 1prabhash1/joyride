package dev.skydroid

import android.content.Context
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties.*
import android.util.Base64
import org.json.JSONObject
import java.net.*
import java.security.*
import javax.crypto.*
import javax.crypto.spec.GCMParameterSpec
import javax.net.ssl.HttpsURLConnection

/** Public-client PKCE. Only the system browser sees the login page. */
class ChatLogin(context: Context) {
    private val signedInMessage = context.getString(R.string.signed_in)
    private val store = context.getSharedPreferences("account", Context.MODE_PRIVATE)
    private val client = "app_EMoamEEZ73f0CkXaXp7hrann"
    private val issuer = "https://auth.openai.com"
    private val callback = "http://127.0.0.1:1455/auth/callback"
    private val alias = "skydroid.login"
    val signedIn get() = store.contains("session")

    private fun key(): Key {
        val keys = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        return keys.getKey(alias, null) ?: KeyGenerator.getInstance("AES", "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(alias, PURPOSE_ENCRYPT or PURPOSE_DECRYPT)
                .setBlockModes(BLOCK_MODE_GCM).setEncryptionPaddings(ENCRYPTION_PADDING_NONE).build())
            generateKey()
        }
    }

    fun signOut() {
        store.edit().clear().apply()
        KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.deleteEntry(alias)
    }

    private fun encode(bytes: ByteArray) =
        Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    private fun random() = encode(ByteArray(32).also { SecureRandom().nextBytes(it) })

    fun login(openBrowser: (Uri) -> Unit) {
        val state = random()
        val verifier = random()
        val challenge = encode(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
        val query = mapOf("response_type" to "code", "client_id" to client, "redirect_uri" to callback,
            "scope" to "openid profile email offline_access", "state" to state,
            "code_challenge" to challenge, "code_challenge_method" to "S256",
            "id_token_add_organizations" to "true", "codex_cli_simplified_flow" to "true",
            "originator" to "skydroid")
        val url = Uri.parse("$issuer/oauth/authorize").buildUpon()
        query.forEach { (k,v) -> url.appendQueryParameter(k,v) }
        ServerSocket().use { server ->
            server.reuseAddress = true
            server.bind(InetSocketAddress("127.0.0.1", 1455))
            server.soTimeout = 180_000
            openBrowser(url.build())
            val until = android.os.SystemClock.elapsedRealtime() + server.soTimeout
            while (android.os.SystemClock.elapsedRealtime() < until) {
                server.soTimeout = (until - android.os.SystemClock.elapsedRealtime()).coerceAtLeast(1).toInt()
                server.accept().use { socket ->
                    socket.soTimeout = 3000
                    val line = runCatching {
                        val input = socket.getInputStream().buffered()
                        buildString {
                            while (length < 16384) {
                                val c = input.read()
                                if (c < 0 || c == 10) break
                                append(c.toChar())
                            }
                        }
                    }.getOrNull() ?: return@use
                    if (!line.startsWith("GET /auth/callback?")) return@use
                    val uri = Uri.parse(line.split(" ")[1])
                    if (uri.getQueryParameter("state") != state) return@use
                    val code = checkNotNull(uri.getQueryParameter("code"))
                    exchange(mapOf("grant_type" to "authorization_code", "code" to code,
                        "redirect_uri" to callback, "code_verifier" to verifier))
                    val body = signedInMessage.toByteArray(Charsets.UTF_8)
                    runCatching {
                        val output = socket.getOutputStream()
                        output.write(("HTTP/1.1 200 OK\r\nCache-Control: no-store\r\n" +
                            "Content-Type: text/plain; charset=utf-8\r\nConnection: close\r\nContent-Length: ${body.size}\r\n\r\n").toByteArray())
                        output.write(body)
                    }
                    return
                }
            }
            error("Sign-in expired")
        }
    }

    fun access(refresh: Boolean): String {
        val data = Base64.decode(store.getString("session", ""), Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, data.copyOf(12)))
        val auth = JSONObject(String(cipher.doFinal(data, 12, data.size - 12)))
        if (!refresh && auth.getLong("expires") > System.currentTimeMillis() + 60_000)
            return auth.getString("access_token")
        return exchange(mapOf("grant_type" to "refresh_token", "refresh_token" to auth.getString("refresh_token")))
    }

    private fun exchange(fields: Map<String, String>): String {
        val request = URL("$issuer/oauth/token").openConnection() as HttpsURLConnection
        try {
            request.instanceFollowRedirects = false
            request.connectTimeout = 10000
            request.readTimeout = 15000
            request.requestMethod = "POST"
            request.doOutput = true
            request.setRequestProperty("Content-Type","application/x-www-form-urlencoded")
            val body = (fields + ("client_id" to client)).entries.joinToString("&") { (k,v) -> "$k=${Uri.encode(v)}" }
            request.outputStream.use { it.write(body.toByteArray()) }
            check(request.responseCode == 200)
            val result = request.inputStream.use { JSONObject(String(it.readNBytes(131072))) }
            val access = result.getString("access_token")
            val auth = JSONObject().put("access_token", access)
                .put("refresh_token", result.optString("refresh_token").ifEmpty { fields["refresh_token"] })
                .put("expires", System.currentTimeMillis() + result.optLong("expires_in", 3600) * 1000)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key())
            val bytes = cipher.iv + cipher.doFinal(auth.toString().toByteArray())
            check(store.edit().putString("session", Base64.encodeToString(bytes, Base64.NO_WRAP)).commit())
            return access
        } finally { request.disconnect() }
    }
}
