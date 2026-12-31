package `in`.org.creditbuddy.app.data

import `in`.org.creditbuddy.app.utils.RateLimiter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

data class OtpVerifyResult(
    val customToken: String?,
    val uid: String,
    val bound: Boolean,
    val merged: Boolean,
    val phone: String,
    val email: String
)

/**
 * Hardened OTP client:
 * - No secrets ship inside the Android APK.
 * - Routes OTP send/verify through HTTPS POST endpoints on https://panel.creditbuddy.org.in.
 * - When `authIdToken` is passed to `verifyOtpResult`, the server binds the verified phone
 *   directly onto that signed-in Firebase Auth user (single unified UID, never split accounts).
 */
object WhatsAppOtpRepository {
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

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
                    .header("User-Agent", "Creditbuddy-App/1.7.1")
                    .build()

                `in`.org.creditbuddy.app.okHttp.newCall(req).execute().use { res ->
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

    suspend fun verifyOtpResult(
        phoneNumber: String,
        enteredOtp: String,
        authIdToken: String? = null
    ): Result<OtpVerifyResult> {
        return withContext(Dispatchers.IO) {
            val cleanPhone = PlayReviewAccount.normalizePhone(phoneNumber)
            val trimmed = enteredOtp.trim()

            val base = serverBaseUrl.trim().trimEnd('/')
            if (!base.startsWith("https://")) {
                return@withContext Result.failure(Exception("Phone OTP server is not configured yet."))
            }

            try {
                val payload = JSONObject()
                    .put("phone", cleanPhone)
                    .put("otp", trimmed)
                    .toString()

                val reqBuilder = Request.Builder()
                    .url("$base/api/mobile/otp/verify")
                    .post(payload.toRequestBody(JSON_MEDIA))
                    .header("User-Agent", "Creditbuddy-App/1.7.1")

                if (!authIdToken.isNullOrBlank()) {
                    reqBuilder.header("Authorization", "Bearer $authIdToken")
                }

                `in`.org.creditbuddy.app.okHttp.newCall(reqBuilder.build()).execute().use { res ->
                    val body = res.body?.string().orEmpty()
                    val json = runCatching { JSONObject(body) }.getOrNull()
                    if (res.isSuccessful && json?.optBoolean("success") == true) {
                        val token = json.optString("customToken").ifBlank { null }
                        lastCustomToken = token
                        activePhone = null
                        Result.success(
                            OtpVerifyResult(
                                customToken = token,
                                uid = json.optString("uid"),
                                bound = json.optBoolean("bound", false),
                                merged = json.optBoolean("merged", false),
                                phone = json.optString("phone").ifBlank { cleanPhone },
                                email = json.optString("email")
                            )
                        )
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

    suspend fun verifyOtpWithServer(phoneNumber: String, enteredOtp: String): Result<String?> {
        return verifyOtpResult(phoneNumber, enteredOtp, null).map { it.customToken }
    }

    fun verifyOtp(phoneNumber: String, enteredOtp: String): Boolean = false

    fun clear() {
        activePhone = null
        lastCustomToken = null
    }
}
