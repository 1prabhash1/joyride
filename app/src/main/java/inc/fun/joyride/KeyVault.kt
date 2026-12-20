package inc.`fun`.joyride

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed AES-256-GCM vault storing one encrypted API key per provider.
 * Keys are encrypted with an Android Keystore key and never leave their assigned host.
 */
internal class KeyVault(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = store.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    fun saveKey(provider: ModelProvider, rawKey: String) {
        val trimmed = rawKey.trim()
        require(trimmed.isNotEmpty()) { "API key cannot be empty" }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(trimmed.toByteArray(Charsets.UTF_8))
        val encoded = Base64.encodeToString(iv, Base64.NO_WRAP) +
            ":" + Base64.encodeToString(ciphertext, Base64.NO_WRAP)

        prefs.edit()
            .putString(keyPref(provider), encoded)
            .putString(suffixPref(provider), trimmed.takeLast(4).uppercase())
            .apply()
    }

    fun readKey(provider: ModelProvider): String? {
        val blob = prefs.getString(keyPref(provider), null) ?: return null
        val parts = blob.split(':', limit = 2)
        if (parts.size != 2) return null
        return runCatching {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrNull()
    }

    fun hasKey(provider: ModelProvider): Boolean = prefs.contains(keyPref(provider))

    fun savedSuffix(provider: ModelProvider): String? =
        prefs.getString(suffixPref(provider), null)

    fun removeKey(provider: ModelProvider) {
        prefs.edit()
            .remove(keyPref(provider))
            .remove(suffixPref(provider))
            .apply()
    }

    fun saveSelection(selection: ModelSelection) {
        prefs.edit()
            .putString("provider", selection.provider.id)
            .putString("model_${selection.provider.id}", selection.modelId.trim())
            .putString("endpoint_${selection.provider.id}", selection.customEndpoint.trim())
            .apply()
    }

    fun loadSelection(): ModelSelection {
        val provider = ModelProvider.fromId(prefs.getString("provider", ModelProvider.GEMINI.id))
        val modelId = prefs.getString("model_${provider.id}", null)
            ?.takeIf { it.isNotBlank() } ?: provider.defaultModel
        val endpoint = prefs.getString("endpoint_${provider.id}", "").orEmpty()
        return ModelSelection(provider = provider, modelId = modelId, customEndpoint = endpoint)
    }

    private fun keyPref(provider: ModelProvider) = "enc_key_${provider.id}"
    private fun suffixPref(provider: ModelProvider) = "suffix_${provider.id}"

    companion object {
        private const val PREFS_NAME = "joyride_model_vault"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "joyride_provider_keys_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
