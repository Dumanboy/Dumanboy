package io.bullx.console

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object SecurePrefs {
    private const val PREFS = "bullx_console_settings"
    private const val KEY_ALIAS = "bullx_console_customer_license_v2"
    private const val URL_KEY = "server_url"
    private const val SECRET_KEY = "customer_license_enc"
    private const val DEVICE_ID_KEY = "install_device_id"
    private const val WALLET_KEY = "wallet_private_key_enc"
    private const val WALLET_ALIAS = "bullx_console_wallet_store_v1"
    private const val ONBOARDING_PREFS = "bullx_onboarding_v1"
    private const val WELCOME_SEEN_KEY = "welcome_seen"
    private const val PAGE_GUIDE_PREFIX = "page_guide_seen_"

    fun hasSeenWelcome(context: Context): Boolean =
        context.getSharedPreferences(ONBOARDING_PREFS, Context.MODE_PRIVATE)
            .getBoolean(WELCOME_SEEN_KEY, false)

    fun markWelcomeSeen(context: Context) {
        context.getSharedPreferences(ONBOARDING_PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(WELCOME_SEEN_KEY, true).apply()
    }

    fun hasSeenPageGuide(context: Context, pageId: String): Boolean =
        context.getSharedPreferences(ONBOARDING_PREFS, Context.MODE_PRIVATE)
            .getBoolean(PAGE_GUIDE_PREFIX + pageId, false)

    fun markPageGuideSeen(context: Context, pageId: String) {
        context.getSharedPreferences(ONBOARDING_PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(PAGE_GUIDE_PREFIX + pageId, true).apply()
    }

    fun serverUrl(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(URL_KEY, "https://bullx-ai-console.bullx-console.workers.dev") ?: "https://bullx-ai-console.bullx-console.workers.dev"

    fun deviceId(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val stored = prefs.getString(DEVICE_ID_KEY, null)
        if (!stored.isNullOrBlank() && stored.matches(Regex("[a-fA-F0-9]{32}"))) return stored
        val created = UUID.randomUUID().toString().replace("-", "")
        prefs.edit().putString(DEVICE_ID_KEY, created).apply()
        return created
    }

    fun saveSettings(context: Context, serverUrl: String, accessCode: String?) {
        val cleanCode = accessCode?.trim()?.takeIf { it.isNotEmpty() }
        // Encrypt before touching preferences so a crypto error cannot leave a partial update.
        val encryptedCode = cleanCode?.let(::encryptAccessCode)
        val editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(URL_KEY, serverUrl.trim().trimEnd('/'))
        if (encryptedCode != null) editor.putString(SECRET_KEY, encryptedCode)
        editor.apply()
    }

    fun saveServerUrl(context: Context, value: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(URL_KEY, value.trim().trimEnd('/')).apply()
    }

    fun saveAccessCode(context: Context, value: String) {
        val clean = value.trim()
        if (clean.isEmpty()) {
            clearAccessCode(context)
            return
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(SECRET_KEY, encryptAccessCode(clean)).apply()
    }

    private fun encryptAccessCode(clean: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(clean.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    fun accessCode(context: Context): String {
        val encoded = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(SECRET_KEY, null) ?: return ""
        return try {
            val payload = Base64.decode(encoded, Base64.NO_WRAP)
            if (payload.size <= 12) return ""
            val iv = payload.copyOfRange(0, 12)
            val ciphertext = payload.copyOfRange(12, payload.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: Exception) {
            clearAccessCode(context)
            ""
        }
    }

    fun clearAccessCode(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(SECRET_KEY).apply()
    }


    fun saveWalletPrivateKey(context: Context, privateKey: String) {
        val clean = LocalWallet.normalizePrivateKey(privateKey)
        val encrypted = encryptWalletValue(clean)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(WALLET_KEY, encrypted).apply()
    }

    fun walletPrivateKey(context: Context): String {
        val encoded = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(WALLET_KEY, null) ?: return ""
        return try {
            val payload = Base64.decode(encoded, Base64.NO_WRAP)
            require(payload.size > 12) { "ذخیرهٔ کیف پول خراب است." }
            val iv = payload.copyOfRange(0, 12)
            val ciphertext = payload.copyOfRange(12, payload.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(WALLET_ALIAS), GCMParameterSpec(128, iv))
            LocalWallet.normalizePrivateKey(String(cipher.doFinal(ciphertext), Charsets.UTF_8))
        } catch (_: Exception) {
            clearWalletPrivateKey(context)
            ""
        }
    }

    fun clearWalletPrivateKey(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(WALLET_KEY).apply()
    }

    private fun encryptWalletValue(value: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey(WALLET_ALIAS))
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    private fun getOrCreateKey(alias: String = KEY_ALIAS): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}
