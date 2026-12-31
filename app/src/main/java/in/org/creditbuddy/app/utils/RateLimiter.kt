package `in`.org.creditbuddy.app.utils

import com.google.firebase.auth.FirebaseAuth

object RateLimiter {
    private var lastLoanApplicationTimeMs = 0L
    private val coinClaimTimestamps = mutableListOf<Long>()

    // Failed Login Brute-Force Lockout System
    private val failedLoginAttemptsMap = mutableMapOf<String, Int>()
    private val lockoutUntilMap = mutableMapOf<String, Long>()

    // Daily WhatsApp OTP Rate Limiter (Max 2 OTPs per 24 hours per phone/device)
    private val otpRequestTimestampsMap = mutableMapOf<String, MutableList<Long>>()
    private const val MAX_OTP_PER_DAY = 2
    private const val TWENTY_FOUR_HOURS_MS = 24 * 60 * 60 * 1000L

    private const val MIN_LOAN_INTERVAL_MS = 30_000L // 30 seconds
    private const val MAX_COIN_CLAIMS_PER_MINUTE = 5
    private const val ONE_MINUTE_MS = 60_000L
    private const val MAX_LOGIN_ATTEMPTS = 3
    private const val LOCKOUT_DURATION_MS = 300_000L // 5 minutes

    /**
     * Checks if WhatsApp OTP can be requested (Max 2 per day to prevent spam).
     */
    fun canRequestOtp(phoneOrDevice: String): Pair<Boolean, String?> {
        val now = System.currentTimeMillis()
        val key = phoneOrDevice.filter { it.isDigit() }.ifBlank { phoneOrDevice }
        val timestamps = otpRequestTimestampsMap.getOrPut(key) { mutableListOf() }

        // Remove timestamps older than 24 hours
        timestamps.removeAll { now - it > TWENTY_FOUR_HOURS_MS }

        if (timestamps.size >= MAX_OTP_PER_DAY) {
            val oldest = timestamps.firstOrNull() ?: now
            val msUntilReset = (oldest + TWENTY_FOUR_HOURS_MS) - now
            val hours = (msUntilReset / (1000 * 60 * 60)).coerceAtLeast(0)
            val minutes = ((msUntilReset / (1000 * 60)) % 60).coerceAtLeast(1)
            return Pair(
                false,
                "Daily OTP Limit Reached: Maximum $MAX_OTP_PER_DAY WhatsApp OTPs per day allowed to prevent spam. Try again in ${hours}h ${minutes}m."
            )
        }
        return Pair(true, null)
    }

    /**
     * Records a newly dispatched WhatsApp OTP.
     */
    fun recordOtpRequest(phoneOrDevice: String) {
        val now = System.currentTimeMillis()
        val key = phoneOrDevice.filter { it.isDigit() }.ifBlank { phoneOrDevice }
        val timestamps = otpRequestTimestampsMap.getOrPut(key) { mutableListOf() }
        timestamps.add(now)
    }

    /**
     * Returns how many OTP requests remain today for this number.
     */
    fun getRemainingOtpRequests(phoneOrDevice: String): Int {
        val now = System.currentTimeMillis()
        val key = phoneOrDevice.filter { it.isDigit() }.ifBlank { phoneOrDevice }
        val timestamps = otpRequestTimestampsMap.getOrPut(key) { mutableListOf() }
        timestamps.removeAll { now - it > TWENTY_FOUR_HOURS_MS }
        return (MAX_OTP_PER_DAY - timestamps.size).coerceAtLeast(0)
    }

    /**
     * Checks if loan application rate limit is respected.
     */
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

    /**
     * Checks if coin earning rate limit is respected.
     */
    fun canClaimCoins(): Pair<Boolean, String?> {
        val now = System.currentTimeMillis()
        coinClaimTimestamps.removeAll { now - it > ONE_MINUTE_MS }
        if (coinClaimTimestamps.size >= MAX_COIN_CLAIMS_PER_MINUTE) {
            return Pair(false, "Anti-Abuse Protection: Maximum $MAX_COIN_CLAIMS_PER_MINUTE coin claims per minute reached.")
        }
        coinClaimTimestamps.add(now)
        return Pair(true, null)
    }

    /**
     * Verifies if device / phone is locked out due to repeated failed OTP / login attempts.
     */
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

    /**
     * Records a failed login attempt. If attempts exceed threshold, triggers 5-minute lockout.
     */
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

    /**
     * Resets failed login attempts upon successful login.
     */
    fun recordSuccessfulLogin(deviceIdOrPhone: String) {
        failedLoginAttemptsMap.remove(deviceIdOrPhone)
        lockoutUntilMap.remove(deviceIdOrPhone)
    }

    /**
     * Verifies that the current user is authenticated via Firebase Auth.
     */
    fun isAuthorized(): Boolean {
        val user = FirebaseAuth.getInstance().currentUser
        return user != null
    }
}
