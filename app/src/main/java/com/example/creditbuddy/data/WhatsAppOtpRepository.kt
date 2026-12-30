package com.example.creditbuddy.data

import com.example.creditbuddy.utils.RateLimiter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Hardened OTP client (C-02 fix):
 * - Hardcoded live Renflair API key completely removed from the Android APK.
 * - No OTP generation or GET query-string secrets on the client.
 * - Routes OTP send/verify through HTTPS POST endpoints on the deployed dashboard backend:
 *     POST {serverBaseUrl}/api/mobile/otp/send
 *     POST {serverBaseUrl}/api/mobile/otp/verify  (issues Firebase Custom Token)
 * - Dedicated Play Console Reviewer sandbox continues only for the configured read-only UID.
 */
object WhatsAppOtpRepository {
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    /**
     * Deployed HTTPS dashboard origin handling server-side OTP dispatch & custom-token issuance.
     * No Renflair or Firebase secrets ever ship inside the Android APK.
     */
    @Volatile
    var serverBaseUrl: String = "https://panel.creditbuddy.org.in"

    @Volatile
    var lastCustomToken: String? = null
        private set

    private var activePhone: String? = null

    suspend fun sendWhatsAppOtp(
        phoneNumber: String,
        countryCode: String = "91"
    ): Result<String> {
        return withContext(Dispatchers.IO) {
            val cleanPhone = PlayReviewAccount.normalizePhone(phoneNumber)
            if (cleanPhone.length != 10) {
                return@withContext Result.failure(Exception("Enter a valid 10-digit mobile number."))
            }

            if (PlayReviewAccount.isReviewerPhone(cleanPhone)) {
                activePhone = cleanPhone
                lastCustomToken = null
                return@withContext Result.success("REVIEWER_MODE")
            }

            val base = serverBaseUrl.trim().trimEnd('/')
            if (!base.startsWith("https://")) {
                return@withContext Result.failure(
                    Exception("Phone OTP server is not configured yet. Please sign in with Google.")
                )
            }

            val rateCheck = RateLimiter.canRequestOtp(cleanPhone)
            if (!rateCheck.first) {
                return@withContext Result.failure(Exception(rateCheck.second ?: "Too many attempts."))
            }

            try {
                val payload = JSONObject()
                    .put("phone", cleanPhone)
                    .put("countryCode", countryCode.filter { it.isDigit() }.ifBlank { "91" })
                    .toString()

                val req = Request.Builder()
                    .url("$base/api/mobile/otp/send")
                    .post(payload.toRequestBody(JSON_MEDIA))
                    .header("User-Agent", "Creditbuddy-App/1.7")
                    .build()

                com.example.creditbuddy.okHttp.newCall(req).execute().use { res ->
                    if (res.isSuccessful) {
                        activePhone = cleanPhone
                        lastCustomToken = null
                        RateLimiter.recordOtpRequest(cleanPhone)
                        Result.success("SENT")
                    } else {
                        val msg = runCatching {
                            JSONObject(res.body?.string().orEmpty()).optString("error")
                        }.getOrNull()?.takeIf { it.isNotBlank() }
                            ?: "Unable to send OTP right now. Please try again."
                        Result.failure(Exception(msg))
                    }
                }
            } catch (_: Exception) {
                Result.failure(Exception("Network error while sending OTP. Check your connection and retry."))
            }
        }
    }

    suspend fun verifyOtpWithServer(phoneNumber: String, enteredOtp: String): Result<String?> {
        return withContext(Dispatchers.IO) {
            val cleanPhone = PlayReviewAccount.normalizePhone(phoneNumber)
            val trimmed = enteredOtp.trim()

            if (PlayReviewAccount.isReviewerPhone(cleanPhone)) {
                return@withContext if (PlayReviewAccount.isValidReviewerOtp(cleanPhone, trimmed)) {
                    Result.success(null)
                } else {
                    Result.failure(Exception("Invalid verification code."))
                }
            }

            val base = serverBaseUrl.trim().trimEnd('/')
            if (!base.startsWith("https://")) {
                return@withContext Result.failure(Exception("Phone OTP server is not configured yet."))
            }

            try {
                val payload = JSONObject()
                    .put("phone", cleanPhone)
                    .put("otp", trimmed)
                    .toString()

                val req = Request.Builder()
                    .url("$base/api/mobile/otp/verify")
                    .post(payload.toRequestBody(JSON_MEDIA))
                    .header("User-Agent", "Creditbuddy-App/1.7")
                    .build()

                com.example.creditbuddy.okHttp.newCall(req).execute().use { res ->
                    val body = res.body?.string().orEmpty()
                    val json = runCatching { JSONObject(body) }.getOrNull()
                    if (res.isSuccessful && json?.optBoolean("success") == true) {
                        val token = json.optString("customToken").ifBlank { null }
                        lastCustomToken = token
                        activePhone = null
                        Result.success(token)
                    } else {
                        val err = json?.optString("error")?.takeIf { it.isNotBlank() }
                            ?: "Invalid or expired verification code."
                        Result.failure(Exception(err))
                    }
                }
            } catch (_: Exception) {
                Result.failure(Exception("Network error verifying code. Retry."))
            }
        }
    }

    /**
     * Synchronous compatibility helper: strictly validates only the Play Console reviewer
     * sandbox offline; real user OTP verification must use `verifyOtpWithServer`.
     */
    fun verifyOtp(phoneNumber: String, enteredOtp: String): Boolean {
        val cleanPhone = PlayReviewAccount.normalizePhone(phoneNumber)
        val trimmed = enteredOtp.trim()
        if (PlayReviewAccount.isReviewerPhone(cleanPhone)) {
            return PlayReviewAccount.isValidReviewerOtp(cleanPhone, trimmed)
        }
        return false
    }

    fun clear() {
        activePhone = null
        lastCustomToken = null
    }
}
