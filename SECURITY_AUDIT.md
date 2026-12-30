# Creditbuddy Android App — Security Audit Pointer

The full cross-repo Phase 1–3 audit covering both `credbud_app` (Kotlin Android) and `credbud_ecosystem` (Next.js 14 Control Panel) is maintained on branch `security-audit` in:

`credbud_ecosystem/SECURITY_AUDIT.md`

Key Android-specific findings requiring approval before Phase 4 fixes:
- **C-02 (Critical):** Hardcoded Renflair API key in `WhatsAppOtpRepository.kt:19` (git `0979f71`), GET query key/OTP leak, client-side OTP auth, synthetic `phone_*` UID (`CreditbuddyViewModel.kt:241`).
- **C-03 (Critical):** `firestore.rules` permits owner writes to financial limits, balances, coins, CIBIL, KYC, `loans`, `transactions`, `waitlist.status`, and unbounded telemetry.
- **C-04 (Critical):** Client-side loan/repayment/coin math, unlimited emergency loan, `advanceTime()`, and `resetDatabase()` debt wipe.
- **H-01 (High):** Release APK signed with debug keystore & `isMinifyEnabled = false` (`app/build.gradle.kts:29-35`).
- **H-03 (High):** Hardcoded Play Console review phone/OTP in `PlayReviewAccount.kt:18-19` (`0979f71`).
- **H-06 (High):** Raw string interpolation JSON injection into `kycJson` (`Navigation.kt:447`, `CreditbuddyViewModel.kt:299`) + unverified email binding.
- **H-09 (High):** Unencrypted `creditbuddy_local.db`, no local DB wipe on `signOut()`, unscrubbed crash prefs, persistent KFS PDF/CSV in `cacheDir`.
- **H-10 (High):** Missing `android:dataExtractionRules` in Manifest + overly broad `file_paths.xml`.
- **H-11 (High):** DPDP Act & RBI Digital Lending gaps (no account deletion, pre-checked consent, pre-consent telemetry, placeholder NBFC/GRO strings).
- **M-08 (Medium):** 6 `ACTION_VIEW` call sites bypass `SecurityManager.openSafeHttpsUrl` allowing `http://`.
- **M-09 (Medium):** Plain `SharedPreferences` security toggles; no Play Integrity / App Check.
- **M-10 (Medium):** CSV formula injection in `TransactionScreen.kt:350-360`.
- **L-03 / L-04 / L-06 (Low):** Hardcoded `appVersionCode = 8`, conflicting `telemetry/firestore.rules`, unused/redundant Gradle deps, release debug triggers & `printStackTrace()`, tracked `google-services.json`, untracked `Creditbuddy.apk`.

Nothing has been modified yet — waiting for approval to start Phase 4.
