package com.example.creditbuddy.data

/**
 * Dedicated read-only reviewer account for Google Play Console app verification.
 *
 * Credentials (rotated — replaces old 1234 / 123456 backdoors):
 *   Phone : +91 9876504321
 *   OTP   : 482916
 *
 * SECURITY:
 * - This OTP ONLY works for the exact phone number above (never for real users).
 * - The reviewer session is strictly READ-ONLY: cannot apply/repay/extend loans,
 *   earn/claim coins, modify profile/KYC, submit complaints, join waitlists, or
 *   write anything to Firestore.
 */
object PlayReviewAccount {
    const val REVIEWER_UID = "play_reviewer_readonly"
    const val REVIEWER_PHONE = "9876504321"
    const val REVIEWER_OTP = "482916"
    const val REVIEWER_EMAIL = "reviewer@creditbuddy.in"
    const val REVIEWER_NAME = "Play Reviewer"
    const val READ_ONLY_MESSAGE = "Read-only review account: actions are disabled."

    fun normalizePhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length > 10) digits.takeLast(10) else digits
    }

    fun isReviewerPhone(rawPhone: String): Boolean {
        return normalizePhone(rawPhone) == REVIEWER_PHONE
    }

    fun isValidReviewerOtp(rawPhone: String, rawOtp: String): Boolean {
        return isReviewerPhone(rawPhone) && rawOtp.trim() == REVIEWER_OTP
    }

    fun isReviewerUid(uid: String?): Boolean {
        return uid == REVIEWER_UID
    }

    fun buildPreviewUser(): UserEntity {
        return UserEntity(
            id = REVIEWER_UID,
            name = REVIEWER_NAME,
            phone = REVIEWER_PHONE,
            email = REVIEWER_EMAIL,
            creditLimit = 1000.0,
            activeBalance = 0.0,
            coins = 600.0,
            oneDayLimit = 500.0,
            emergencyLimit = 3000.0,
            kycJson = "{\"nameAsPerPan\":\"Play Reviewer\",\"isPhoneVerified\":true,\"isEmailBound\":true,\"authProvider\":\"reviewer_readonly\",\"isReadOnly\":true}",
            cibilScore = 765,
            streakDays = 3,
            deviceId = "play_console_sandbox",
            deviceModel = "Review Sandbox",
            lastLoginTimestamp = System.currentTimeMillis()
        )
    }
}
