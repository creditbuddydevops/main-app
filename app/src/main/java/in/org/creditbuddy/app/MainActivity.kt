package `in`.org.creditbuddy.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.fragment.app.FragmentActivity
import `in`.org.creditbuddy.app.security.SecurityManager
import `in`.org.creditbuddy.app.telemetry.Telemetry

class MainActivity : FragmentActivity() {
    private val isAppLocked = mutableStateOf(false)
    private var backgroundedAtMs: Long = 0L
    private val autoLockAfterMs: Long = 30_000L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Apply screenshot & recents-snapshot protection immediately
        val screenPrivacy = SecurityManager.isScreenPrivacyEnabled(this)
        SecurityManager.applyScreenPrivacy(window, screenPrivacy)

        // Require biometric/PIN unlock on launch if enabled and device supports it
        if (SecurityManager.isBiometricLockEnabled(this) && SecurityManager.canUseAppLock(this)) {
            isAppLocked.value = true
        }

        // Report device integrity warning without locking out legitimate users
        val integrity = SecurityManager.checkDeviceIntegrity(this)
        if (!integrity.integrityOk) {
            Telemetry.track(
                "security_warning",
                mapOf(
                    "rooted" to integrity.isRooted,
                    "debugger" to integrity.isDebuggerAttached,
                    "emulator" to integrity.isEmulator
                )
            )
        }

        enableEdgeToEdge()
        setContent {
            MainNavigation(
                isAppLocked = isAppLocked.value,
                onRequestUnlock = { triggerBiometricPrompt() },
                onLockNow = {
                    if (SecurityManager.canUseAppLock(this)) {
                        isAppLocked.value = true
                        triggerBiometricPrompt()
                    }
                },
                onScreenPrivacyChanged = { enabled ->
                    SecurityManager.setScreenPrivacyEnabled(this, enabled)
                    SecurityManager.applyScreenPrivacy(window, enabled)
                }
            )
        }

        if (isAppLocked.value) {
            window.decorView.post { triggerBiometricPrompt() }
        }
    }

    override fun onStop() {
        super.onStop()
        backgroundedAtMs = System.currentTimeMillis()
    }

    override fun onStart() {
        super.onStart()
        val elapsed = System.currentTimeMillis() - backgroundedAtMs
        if (
            backgroundedAtMs > 0L &&
            elapsed >= autoLockAfterMs &&
            SecurityManager.isBiometricLockEnabled(this) &&
            SecurityManager.canUseAppLock(this)
        ) {
            isAppLocked.value = true
            window.decorView.post { triggerBiometricPrompt() }
        }
    }

    private fun triggerBiometricPrompt() {
        if (!SecurityManager.canUseAppLock(this)) {
            isAppLocked.value = false
            return
        }
        SecurityManager.promptUnlock(
            activity = this,
            onSuccess = { isAppLocked.value = false },
            onError = { /* Keep lock overlay active until unlocked */ }
        )
    }
}
