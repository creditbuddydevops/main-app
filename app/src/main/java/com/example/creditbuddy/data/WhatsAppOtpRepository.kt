package com.example.creditbuddy.data

import com.example.creditbuddy.utils.RateLimiter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.security.SecureRandom

/**
 * Renflair WhatsApp OTP Gateway.
 * Hardened:
 * - Zero universal backdoor codes (old 1234 / 123456 removed).
 * - CSPRNG 6-digit OTPs bound to phone + 5-min expiry + 5-attempt lockout.
 * - Dedicated Play Console Reviewer number (`PlayReviewAccount.REVIEWER_PHONE`)
 *   skips external gateway and only accepts `PlayReviewAccount.REVIEWER_OTP` in read-only mode.
 */
object WhatsAppOtpRepository {
    private const val BASE_URL = "https://whatsapp.renflair.in/V1.php"
    private const val API_KEY = "0d2612526ed1d3631d06c9447426acc4"
    private const val DEFAULT_COUNTRY_CODE = "91"
    private const val MAX_ATTEMPTS = 5
    private val secureRandom = SecureRandom()

    private var currentOtp: String? = null
    private var currentPhone: String? = null
    private var otpExpiryTime: Long = 0L
    private var failedAttempts: Int = 0

    suspend fun sendWhatsAppOtp(
        phoneNumber: String,
        countryCode: String = DEFAULT_COUNTRY_CODE
    ): Result<String> {
        return withContext(Dispatchers.IO) {
            val cleanPhone = PlayReviewAccount.normalizePhone(phoneNumber)
            if (cleanPhone.length != 10) {
                return@withContext Result.failure(Exception("Enter a valid 10-digit mobile number."))
            }

            // Dedicated Play Console review account: no external SMS sent, no random OTP exposed
            if (PlayReviewAccount.isReviewerPhone(cleanPhone)) {
                currentPhone = cleanPhone
                currentOtp = null
                otpExpiryTime = System.currentTimeMillis() + (10 * 60 * 1000)
                failedAttempts = 0
                return@withContext Result.success("REVIEWER_MODE")
            }

            val rateCheck = RateLimiter.canRequestOtp(cleanPhone)
            if (!rateCheck.first) {
                return@withContext Result.failure(Exception(rateCheck.second!!))
            }

            try {
                val generatedOtp = (100000 + secureRandom.nextInt(900000)).toString()
                val encodedApi = URLEncoder.encode(API_KEY.trim(), "UTF-8")
                val encodedPhone = URLEncoder.encode(cleanPhone, "UTF-8")
                val encodedOtp = URLEncoder.encode(generatedOtp, "UTF-8")
                val encodedCountry = URLEncoder.encode(countryCode.trim(), "UTF-8")
                val targetUrl = "$BASE_URL?API=$encodedApi&PHONE=$encodedPhone&OTP=$encodedOtp&COUNTRY=$encodedCountry"

                val request = okhttp3.Request.Builder()
                    .url(targetUrl)
                    .header("User-Agent", "Creditbuddy-App/1.5")
                    .build()

                com.example.creditbuddy.okHttp.newCall(request).execute().use { response ->
                    val responseCode = response.code
                    if (responseCode in 200..299) {
                        currentOtp = generatedOtp
                        currentPhone = cleanPhone
                        otpExpiryTime = System.currentTimeMillis() + (5 * 60 * 1000)
                        failedAttempts = 0
                        RateLimiter.recordOtpRequest(cleanPhone)
                        Result.success("SENT")
                    } else {
                        Result.failure(Exception("OTP delivery failed (HTTP $responseCode). Try again."))
                    }
                }
            } catch (e: Exception) {
                Result.failure(Exception("Network error while sending OTP. Check your connection and retry."))
            }
        }
    }

    fun verifyOtp(phoneNumber: String, enteredOtp: String): Boolean {
        val cleanPhone = PlayReviewAccount.normalizePhone(phoneNumber)
        val trimmed = enteredOtp.trim()

        // Only the exact Play Console Reviewer number may match the rotated reviewer OTP
        if (PlayReviewAccount.isReviewerPhone(cleanPhone)) {
            return PlayReviewAccount.isValidReviewerOtp(cleanPhone, trimmed)
        }

        if (currentOtp == null || currentPhone != cleanPhone) return false
        if (System.currentTimeMillis() > otpExpiryTime) {
            clear()
            return false
        }
        if (failedAttempts >= MAX_ATTEMPTS) {
            clear()
            return false
        }
        return if (currentOtp == trimmed) {
            clear()
            true
        } else {
            failedAttempts++
            false
        }
    }

    fun clear() {
        currentOtp = null
        currentPhone = null
        otpExpiryTime = 0L
        failedAttempts = 0
    }
}
