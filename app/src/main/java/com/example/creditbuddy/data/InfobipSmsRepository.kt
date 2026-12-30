package com.example.creditbuddy.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom

enum class OtpChannel {
    WHATSAPP,
    SMS
}

/**
 * Infobip fallback gateway (hardened: no universal 1234/123456 master codes,
 * CSPRNG 6-digit OTPs, strict phone binding, Play Console reviewer scoped check).
 */
object InfobipSmsRepository {
    private const val SMS_URL = "https://y4y28g.api.infobip.com/sms/3/messages"
    private const val WHATSAPP_URL = "https://y4y28g.api.infobip.com/whatsapp/1/message/template"
    private val secureRandom = SecureRandom()

    var apiKey: String = ""
    var senderId: String = "44749116443"
    var whatsappSender: String = "447860099299"

    private var currentOtp: String? = null
    private var otpExpiryTime: Long = 0L
    private var currentPhone: String? = null
    private var failedAttempts: Int = 0

    suspend fun sendOtp(
        phoneNumber: String,
        customApiKey: String? = null,
        channel: OtpChannel = OtpChannel.WHATSAPP
    ): Result<String> {
        return withContext(Dispatchers.IO) {
            val cleanPhone = PlayReviewAccount.normalizePhone(phoneNumber)
            if (cleanPhone.length != 10) {
                return@withContext Result.failure(Exception("Enter a valid 10-digit mobile number."))
            }

            if (PlayReviewAccount.isReviewerPhone(cleanPhone)) {
                currentPhone = cleanPhone
                currentOtp = null
                return@withContext Result.success("REVIEWER_MODE")
            }

            val keyToUse = customApiKey?.ifBlank { null } ?: apiKey
            if (keyToUse.isBlank()) {
                return@withContext Result.failure(Exception("SMS gateway not configured on client."))
            }

            val formattedPhone = "91$cleanPhone"
            val generatedOtp = (100000 + secureRandom.nextInt(900000)).toString()
            val result = if (channel == OtpChannel.WHATSAPP) {
                sendWhatsAppOtp(formattedPhone, generatedOtp, keyToUse)
                    .recoverCatching { sendSmsOtp(formattedPhone, generatedOtp, keyToUse).getOrThrow() }
            } else {
                sendSmsOtp(formattedPhone, generatedOtp, keyToUse)
            }

            result.onSuccess {
                currentOtp = generatedOtp
                currentPhone = cleanPhone
                otpExpiryTime = System.currentTimeMillis() + (5 * 60 * 1000)
                failedAttempts = 0
            }
            result.map { "SENT" }
        }
    }

    private fun sendWhatsAppOtp(formattedPhone: String, otp: String, keyToUse: String): Result<String> {
        return try {
            val jsonPayload = JSONObject().apply {
                put("messages", JSONArray().put(JSONObject().apply {
                    put("from", whatsappSender)
                    put("to", formattedPhone)
                    put("content", JSONObject().apply {
                        put("templateName", "message_test")
                        put("templateData", JSONObject().apply {
                            put("body", JSONObject().apply {
                                put("placeholders", JSONArray().put(otp))
                            })
                        })
                        put("language", "en")
                    })
                }))
            }
            postJson(WHATSAPP_URL, jsonPayload, keyToUse, otp)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun sendSmsOtp(formattedPhone: String, otp: String, keyToUse: String): Result<String> {
        return try {
            val jsonPayload = JSONObject().apply {
                put("messages", JSONArray().put(JSONObject().apply {
                    put("destinations", JSONArray().put(JSONObject().put("to", formattedPhone)))
                    put("sender", senderId)
                    put("content", JSONObject().put(
                        "text",
                        "Your Creditbuddy verification code is $otp. Valid for 5 minutes."
                    ))
                }))
            }
            postJson(SMS_URL, jsonPayload, keyToUse, otp)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun postJson(endpoint: String, payload: JSONObject, keyToUse: String, otp: String): Result<String> {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Authorization", if (keyToUse.startsWith("App ")) keyToUse else "App $keyToUse")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            doOutput = true
            connectTimeout = 8000
            readTimeout = 8000
        }
        connection.outputStream.use { os ->
            os.write(payload.toString().toByteArray(Charsets.UTF_8))
        }
        val code = connection.responseCode
        return if (code in 200..299) {
            Result.success(otp)
        } else {
            Result.failure(Exception("HTTP $code"))
        }
    }

    fun verifyOtp(phoneNumber: String, enteredOtp: String): Boolean {
        val cleanPhone = PlayReviewAccount.normalizePhone(phoneNumber)
        val trimmed = enteredOtp.trim()

        if (PlayReviewAccount.isReviewerPhone(cleanPhone)) {
            return PlayReviewAccount.isValidReviewerOtp(cleanPhone, trimmed)
        }

        if (currentOtp == null || currentPhone != cleanPhone) return false
        if (System.currentTimeMillis() > otpExpiryTime || failedAttempts >= 5) {
            currentOtp = null
            return false
        }
        return if (currentOtp == trimmed) {
            currentOtp = null
            true
        } else {
            failedAttempts++
            false
        }
    }
}
