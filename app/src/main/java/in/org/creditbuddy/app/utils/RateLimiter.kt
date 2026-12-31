package `in`.org.creditbuddy.app.utils

import android.content.Context
import android.content.SharedPreferences
import com.google.firebase.auth.FirebaseAuth

object RateLimiter {
    private const val PREFS_NAME = "creditbuddy_otp_limits"
    private var prefs: SharedPreferences? = null

    private var lastLoanApplicationTimeMs = 0L
    private val coinClaimTimestamps = mutableListOf<Long>()

    // Failed Login Brute-Force Lockout System
    private val failedLoginAttemptsMap = mutableMapOf<String, Int>()
    private val lockoutUntilMap = mutableMapOf<String, Long>()

    // Persistent WhatsApp OTP Rate Limiter (Max 3 OTPs per 24 hours + 60s resend cooldown)
    private val otpRequestTimestampsMap = mutableMapOf<String, MutableList<Long>>()
    private const val MAX_OTP_PER_DAY = 3
    private const val OTP_COOLDOWN_MS = 60_000L
    private const val TWENTY_FOUR_HOURS_MS = 24 * 60 * 60 * 1000L

    private const val MIN_LOAN_INTERVAL_MS = 30_000L // 30 seconds
    private const val MAX_COIN_CLAIMS_PER_MINUTE = 5
    private const val ONE_MINUTE_MS = 60_000L
    private const val MAX_LOGIN_ATTEMPTS = 3
    private const val LOCKOUT_DURATION_MS = 300_000L // 5 minutes

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }

    private fun readTimestamps(key: String): MutableList<Long> {
        val now = System.currentTimeMillis()
        val p = prefs
        val list = if (p != null) {
            val raw = p.getString("otp_ts_$key", "").orEmpty()
            raw.split(",")
                .mapNotNull { it.trim().toLongOrNull() }
                .filter { now - it < TWENTY_FOUR_HOURS_MS }
                .toMutableList()
        } else {
            otpRequestTimestampsMap.getOrPut(key) { mutableListOf() }
                .filter { now - it < TWENTY_FOUR_HOURS_MS }
                .toMutableList()
        }
        otpRequestTimestampsMap[key] = list
        return list
    }

    private fun saveTimestamps(key: String, list: List<Long>) {
        val now = System.currentTimeMillis()
        val pruned = list.filter { now - it < TWENTY_FOUR_HOURS_MS }.sorted()
        otpRequestTimestampsMap[key] = pruned.toMutableList()
        prefs?.edit()?.putString("otp_ts_$key", pruned.joinToString(","))?.apply()
    }

    private fun normalizeKey(phoneOrDevice: String): String =
        phoneOrDevice.filter { it.isDigit() }.takeLast(10).ifBlank { phoneOrDevice.take(32) }

    /**
     * Checks if WhatsApp OTP can be requested (60s cooldown + max 3 per 24 hours, persisted across restarts).
     */
    fun canRequestOtp(phoneOrDevice: String): Pair<Boolean, String?> {
        val now = System.currentTimeMillis()
        val key = normalizeKey(phoneOrDevice)
        val timestamps = readTimestamps(key)
        saveTimestamps(key, timestamps)

        val lastSent = timestamps.maxOrNull() ?: 0L
        if (lastSent > 0L && now - lastSent < OTP_COOLDOWN_MS) {
            val waitSec = ((OTP_COOLDOWN_MS - (now - lastSent)) / 1000L).coerceAtLeast(1)
            return Pair(false, "Please wait ${waitSec}s before requesting another OTP.")
        }

        if (timestamps.size >= MAX_OTP_PER_DAY) {
            val oldest = timestamps.minOrNull() ?: now
            val msUntilReset = (oldest + TWENTY_FOUR_HOURS_MS) - now
            val hours = (msUntilReset / (1000 * 60 * 60)).coerceAtLeast(0)
            val minutes = ((msUntilReset / (1000 * 60)) % 60).coerceAtLeast(1)
            return Pair(
                false,
                "Daily OTP limit reached ($MAX_OTP_PER_DAY/day). Try again in ${hours}h ${minutes}m."
            )
        }
        return Pair(true, null)
    }

    /**
     * Records a newly dispatched WhatsApp OTP persistently.
     */
    fun recordOtpRequest(phoneOrDevice: String) {
        val key = normalizeKey(phoneOrDevice)
        val timestamps = readTimestamps(key)
        timestamps.add(System.currentTimeMillis())
        saveTimestamps(key, timestamps)
    }

    /**
     * Returns how many OTP requests remain today for this number.
     */
    fun getRemainingOtpRequests(phoneOrDevice: String): Int {
        val key = normalizeKey(phoneOrDevice)
        val timestamps = readTimestamps(key)
        saveTimestamps(key, timestamps)
        return (MAX_OTP_PER_DAY - timestamps.size).coerceAtLeast(0)
    }

    fun getCooldownSeconds(phoneOrDevice: String): Int {
        val now = System.currentTimeMillis()
        val key = normalizeKey(phoneOrDevice)
        val lastSent = readTimestamps(key).maxOrNull() ?: return 0
        val remaining = OTP_COOLDOWN_MS - (now - lastSent)
        return if (remaining > 0) ((remaining + 999) / 1000).toInt() else 0
    }

    fun canApplyForLoan(): Pair<Boolean, String?> {
        val now = System.currentTimeMillis()
        val elapsed = now - lastLoanApplicationTimeMs
        if (elapsed < MIN_LOAN_INTERVAL_MS) {
            val remainingSec = ((MIN_LOAN_INTERVAL_MS - elapsed) / 1000).toInt()
            return Pair(false, "Rate Limit Exceeded: Please wait $remainingSec seconds before applying for another loan.")
        }
        lastLoanApplicationTimeMs = now
        return Pair(true, null)
    }

    fun canClaimCoins(): Pair<Boolean, String?> {
        val now = System.currentTimeMillis()
        coinClaimTimestamps.removeAll { now - it > ONE_MINUTE_MS }
        if (coinClaimTimestamps.size >= MAX_COIN_CLAIMS_PER_MINUTE) {
            return Pair(false, "Anti-Abuse Protection: Maximum $MAX_COIN_CLAIMS_PER_MINUTE coin claims per minute reached.")
        }
        coinClaimTimestamps.add(now)
        return Pair(true, null)
    }

    fun canAttemptLogin(deviceIdOrPhone: String): Pair<Boolean, String?> {
        val now = System.currentTimeMillis()
        val lockoutTime = lockoutUntilMap[deviceIdOrPhone] ?: 0L
        if (now < lockoutTime) {
            val remainingSec = ((lockoutTime - now) / 1000).toInt()
            return Pair(false, "Security Lockout: Too many failed login attempts. Try again in $remainingSec seconds.")
        } else if (lockoutTime > 0L) {
            lockoutUntilMap.remove(deviceIdOrPhone)
            failedLoginAttemptsMap.remove(deviceIdOrPhone)
        }
        return Pair(true, null)
    }

    fun recordFailedLoginAttempt(deviceIdOrPhone: String): String {
        val currentCount = (failedLoginAttemptsMap[deviceIdOrPhone] ?: 0) + 1
        failedLoginAttemptsMap[deviceIdOrPhone] = currentCount
        if (currentCount >= MAX_LOGIN_ATTEMPTS) {
            val lockoutUntil = System.currentTimeMillis() + LOCKOUT_DURATION_MS
            lockoutUntilMap[deviceIdOrPhone] = lockoutUntil
            return "Security Threshold Exceeded: Device locked out for 5 minutes."
        }
        val remainingAttempts = MAX_LOGIN_ATTEMPTS - currentCount
        return "Invalid OTP. $remainingAttempts attempt(s) remaining before security lockout."
    }

    fun recordSuccessfulLogin(deviceIdOrPhone: String) {
        failedLoginAttemptsMap.remove(deviceIdOrPhone)
        lockoutUntilMap.remove(deviceIdOrPhone)
    }

    fun isAuthorized(): Boolean = FirebaseAuth.getInstance().currentUser != null
}
