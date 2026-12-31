package `in`.org.creditbuddy.app.security

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Debug
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.view.Window
import android.view.WindowManager
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class DeviceSecurityStatus(
    val isRooted: Boolean = false,
    val isDebuggerAttached: Boolean = false,
    val isEmulator: Boolean = false,
    val hasDeviceLockCapability: Boolean = false,
    val screenPrivacyEnabled: Boolean = true,
    val biometricLockEnabled: Boolean = false
) {
    val integrityOk: Boolean
        get() = !isRooted && !isDebuggerAttached
}

object SecurityManager {
    private const val LEGACY_PREFS = "creditbuddy_security_prefs"
    private const val ENC_PREFS = "creditbuddy_security_prefs_enc"
    private const val KEY_ALIAS = "creditbuddy_sec_prefs_aes_key"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEY_SCREEN_PRIVACY = "screen_privacy_enabled"
    private const val KEY_BIOMETRIC_LOCK = "biometric_lock_enabled"

    private const val ALLOWED_AUTH =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

    private fun encPrefs(context: Context) =
        context.getSharedPreferences(ENC_PREFS, Context.MODE_PRIVATE)

    private fun legacyPrefs(context: Context) =
        context.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        gen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    private fun encryptValue(plaintext: String): String? {
        return try {
            val cipher = Cipher.getInstance(GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            "${Base64.encodeToString(iv, Base64.NO_WRAP)}.${Base64.encodeToString(ciphertext, Base64.NO_WRAP)}"
        } catch (_: Exception) {
            null
        }
    }

    private fun decryptValue(payload: String?): String? {
        if (payload.isNullOrBlank()) return null
        return try {
            val parts = payload.split(".")
            if (parts.size != 2) return null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ciphertext = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun readEncryptedBoolean(context: Context, key: String, default: Boolean): Boolean {
        val enc = encPrefs(context)
        val decrypted = decryptValue(enc.getString(key, null))
        if (decrypted != null) {
            return decrypted == "true"
        }
        // One-time migration from legacy plain SharedPreferences
        val legacy = legacyPrefs(context)
        if (legacy.contains(key)) {
            val migrated = legacy.getBoolean(key, default)
            writeEncryptedBoolean(context, key, migrated)
            legacy.edit().remove(key).apply()
            return migrated
        }
        return default
    }

    private fun writeEncryptedBoolean(context: Context, key: String, value: Boolean) {
        val encrypted = encryptValue(if (value) "true" else "false")
        if (encrypted != null) {
            encPrefs(context).edit().putString(key, encrypted).apply()
            legacyPrefs(context).edit().remove(key).apply()
        }
    }

    fun isScreenPrivacyEnabled(context: Context): Boolean =
        readEncryptedBoolean(context, KEY_SCREEN_PRIVACY, true)

    fun setScreenPrivacyEnabled(context: Context, enabled: Boolean) {
        writeEncryptedBoolean(context, KEY_SCREEN_PRIVACY, enabled)
    }

    fun isBiometricLockEnabled(context: Context): Boolean =
        readEncryptedBoolean(context, KEY_BIOMETRIC_LOCK, false)

    fun setBiometricLockEnabled(context: Context, enabled: Boolean) {
        writeEncryptedBoolean(context, KEY_BIOMETRIC_LOCK, enabled)
    }

    fun clearEncryptedPrefs(context: Context) {
        encPrefs(context).edit().clear().apply()
        legacyPrefs(context).edit().clear().apply()
    }

    fun applyScreenPrivacy(window: Window, enabled: Boolean) {
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    fun canUseAppLock(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        return manager.canAuthenticate(ALLOWED_AUTH) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun checkDeviceIntegrity(context: Context): DeviceSecurityStatus {
        return DeviceSecurityStatus(
            isRooted = detectRoot(),
            isDebuggerAttached = Debug.isDebuggerConnected() || Debug.waitingForDebugger(),
            isEmulator = detectEmulator(),
            hasDeviceLockCapability = canUseAppLock(context),
            screenPrivacyEnabled = isScreenPrivacyEnabled(context),
            biometricLockEnabled = isBiometricLockEnabled(context)
        )
    }

    private fun detectRoot(): Boolean {
        val buildTags = Build.TAGS
        if (buildTags != null && buildTags.contains("test-keys")) return true

        val paths = arrayOf(
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/bin/su",
            "/system/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/data/local/su",
            "/su/bin/su",
            "/system/xbin/magisk"
        )
        return paths.any {
            try {
                File(it).exists()
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun detectEmulator(): Boolean {
        val fp = Build.FINGERPRINT.lowercase()
        val model = Build.MODEL.lowercase()
        val hw = Build.HARDWARE.lowercase()
        return fp.startsWith("generic") ||
            fp.contains("emulator") ||
            model.contains("emulator") ||
            model.contains("android sdk built for x86") ||
            hw.contains("goldfish") ||
            hw.contains("ranchu")
    }

    fun promptUnlock(
        activity: FragmentActivity,
        title: String = "Unlock Creditbuddy",
        subtitle: String = "Use fingerprint, face unlock, or device PIN",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                onError(errString.toString())
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                onError("Verification failed. Try again.")
            }
        }

        val prompt = BiometricPrompt(activity, executor, callback)
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(ALLOWED_AUTH)
            .build()
        prompt.authenticate(info)
    }

    /**
     * Strictly allows opening only HTTPS external links from remote config, banners, or updates.
     */
    fun openSafeHttpsUrl(context: Context, rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("https://")) return false
        return try {
            val uri = Uri.parse(trimmed)
            if (uri.scheme != "https" || uri.host.isNullOrBlank()) return false
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
