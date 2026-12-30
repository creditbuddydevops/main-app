package com.example.creditbuddy.security

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Debug
import android.view.Window
import android.view.WindowManager
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.io.File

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
    private const val PREFS = "creditbuddy_security_prefs"
    private const val KEY_SCREEN_PRIVACY = "screen_privacy_enabled"
    private const val KEY_BIOMETRIC_LOCK = "biometric_lock_enabled"

    private const val ALLOWED_AUTH =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isScreenPrivacyEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SCREEN_PRIVACY, true)

    fun setScreenPrivacyEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SCREEN_PRIVACY, enabled).apply()
    }

    fun isBiometricLockEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BIOMETRIC_LOCK, false)

    fun setBiometricLockEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_BIOMETRIC_LOCK, enabled).apply()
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
