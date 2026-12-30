# Creditbuddy Android App — Security Audit Pointer

The full cross-repo Phase 1–5 audit and remediation report covering both `credbud_app` (Kotlin Android) and `credbud_ecosystem` (Next.js 14 Control Panel) is maintained on branch `security-audit` in:

`credbud_ecosystem/SECURITY_AUDIT.md`

## Phase 4 Fixes Applied on `credbud_app` (`security-audit`)
- `be1b203` (**C-03, L-03**): Synced hardened `firestore.rules` (locks financial/limit/coin/CIBIL/KYC/role/`loans`/`transactions` writes; bounds complaints, waitlist, telemetry; adds `isReviewer()`) and deleted conflicting `telemetry/firestore.rules`.
- `a89ffd3` (**C-02, H-11, M-07**): Removed hardcoded Renflair API key from `WhatsAppOtpRepository.kt`, switched OTP auth to HTTPS POST against configurable `serverBaseUrl` + Firebase Custom Token flow, replaced raw Google Sign-In exception text, and changed `consentVerified` default to `false`.
- `3b8f058` (**H-06, H-09, C-04, L-03**): Used `org.json.JSONObject` for `kycJson`, restricted `FirestoreRepository.syncUserToCloud` updates on existing docs to mutable profile/theme fields, wiped local SQLite DB + `cacheDir/exports` + crash cache on `signOut()`, gated `resetDatabase()` to debug builds, and read `appVersionCode` dynamically from `PackageManager`.
- `48d4767` (**H-09, H-10, M-10**): Added `android:dataExtractionRules="@xml/data_extraction_rules"` with explicit `<exclude>` rules, narrowed `file_paths.xml` to `exports/`, scrubbed crash messages/stack traces before persisting to `SharedPreferences`, moved KFS PDF/CSV exports into `cacheDir/exports/`, and added formula-injection CSV escaping.
- `3a98a1b` (**H-01, L-04, L-06**): Added `keystore.properties` / `RELEASE_*` env release signing config (with explicit warning on local debug fallback), ignored `keystore.properties`, gated telemetry crash/test triggers to debug builds, and stripped `printStackTrace()` calls.

## Still Open on Android
- **C-04**: Move loan/repayment/coin math to server APIs/Cloud Functions before launching live borrowing.
- **C-02 / H-03**: Set `WhatsAppOtpRepository.serverBaseUrl` after HTTPS dashboard deployment and remove `PlayReviewAccount.REVIEWER_OTP` from client code once server-side reviewer token minting is active.
- **H-01**: Provide an out-of-repo release keystore and test R8 (`isMinifyEnabled = true`) on a real device.
- **H-09**: Encrypt `creditbuddy_local.db` (SQLCipher + Android Keystore) before storing real KYC.
- **H-11**: Implement account/data deletion flow, pre-consent telemetry gating, and verified legal entity / GRO contact strings.
- **M-09**: Migrate security prefs to `EncryptedSharedPreferences` and integrate Firebase App Check (Play Integrity).

## Verification
- Clean release build `.\gradlew.bat :app:assembleRelease` succeeded (`BUILD SUCCESSFUL in 2m 22s`, `lintVitalRelease` passed).
- On-device runtime QA and Firestore Emulator tests are **not verified**.
