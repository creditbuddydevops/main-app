package `in`.org.creditbuddy.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import `in`.org.creditbuddy.app.data.*
import `in`.org.creditbuddy.app.utils.LoanMath
import `in`.org.creditbuddy.app.utils.RateLimiter
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import `in`.org.creditbuddy.app.telemetry.Telemetry
import java.text.SimpleDateFormat
import java.util.*

sealed class UiEvent {
    data class ShowToast(val message: String, val isSuccess: Boolean = true) : UiEvent()
}

class CreditbuddyViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val userDao = db.userDao()
    private val loanDao = db.loanDao()
    private val transactionDao = db.transactionDao()
    private val firestoreRepo = FirestoreRepository(db, application)
    val remoteConfig = RemoteConfigManager(application)

    val remoteAppConfig: StateFlow<RemoteAppConfig> = remoteConfig.appConfig
    val activeFestival: StateFlow<RemoteFestival?> = remoteConfig.activeFestival
    val remoteBanners: StateFlow<List<RemoteBanner>> = remoteConfig.banners
    val remoteAds: StateFlow<List<RemoteAdSlot>> = remoteConfig.ads
    val remoteLearnModules: StateFlow<List<RemoteLearnModule>> = remoteConfig.learnModules
    val remoteEarnConfig: StateFlow<RemoteEarnConfig> = remoteConfig.earnConfig
    val remoteBorrowConfig: StateFlow<RemoteBorrowConfig> = remoteConfig.borrowConfig
    val featureFlags: StateFlow<Map<String, Any?>> = remoteConfig.featureFlags
    val remoteUserAdminState: StateFlow<RemoteUserAdminState> = remoteConfig.userAdminState
    val userComplaints: StateFlow<List<UserComplaint>> = remoteConfig.complaints
    val hasJoinedWaitlist: StateFlow<Boolean> = remoteConfig.hasJoinedWaitlist

    val currentUserId = MutableStateFlow<String>(AuthManager.getCurrentUser()?.uid ?: "")
    val hasLoadedCloudProfile = MutableStateFlow<Boolean>(false)
    val authVersion = MutableStateFlow(0)
    @Volatile
    private var isMergingAccount = false

    fun isProfileBoundLocally(uid: String): Boolean {
        if (uid.isBlank()) return false
        return themePrefs.getBoolean("profile_bound_$uid", false)
    }

    private fun markProfileBound(uid: String, user: UserEntity) {
        if (uid.isBlank()) return
        val fbUser = AuthManager.getCurrentUser()?.takeIf { it.uid == uid }
        val hasPhone = AuthManager.getLinkedPhone(fbUser).length == 10
        val hasGoogleOrEmail = AuthManager.hasGoogleProvider(fbUser) || AuthManager.getLinkedEmail(fbUser).contains("@")
        if (hasPhone && hasGoogleOrEmail) {
            themePrefs.edit().putBoolean("profile_bound_$uid", true).apply()
        }
    }

    fun isWaitlistJoinedLocally(uid: String): Boolean =
        uid.isNotBlank() && themePrefs.getBoolean("waitlist_joined_$uid", false)

    private fun startCloudSync(uid: String) {
        firestoreRepo.stopListening()
        hasLoadedCloudProfile.value = false
        viewModelScope.launch {
            val refreshed = AuthManager.refreshCurrentUser()
            if (refreshed?.uid != uid) {
                hasLoadedCloudProfile.value = true
                return@launch
            }
            authVersion.value++
            firestoreRepo.listenToCloudSync(
                scope = viewModelScope,
                onAdminState = { admin -> remoteConfig.updateUserAdminState(admin) },
                onProfileLoaded = { loadedUser ->
                    if (loadedUser != null) {
                        markProfileBound(uid, loadedUser)
                    }
                    authVersion.value++
                    hasLoadedCloudProfile.value = true
                }
            )
            if (!isWaitlistJoinedLocally(uid)) {
                remoteConfig.listenToUserWaitlist(uid)
            }
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val userState: StateFlow<UserEntity> = currentUserId
        .flatMapLatest { uid ->
            if (uid.isNotBlank()) {
                userDao.getUserFlow(uid).map { existing ->
                    existing ?: UserEntity(id = uid)
                }
            } else {
                flowOf(UserEntity())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserEntity())

    val loansState: StateFlow<List<LoanEntity>> = loanDao.getAllLoansFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val transactionsState: StateFlow<List<TransactionEntity>> = transactionDao.getAllTransactionsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiEvent = MutableSharedFlow<UiEvent>()
    val uiEvent: SharedFlow<UiEvent> = _uiEvent.asSharedFlow()

    private val _timeOffsetMs = MutableStateFlow(0L)
    val timeOffsetMs: StateFlow<Long> = _timeOffsetMs.asStateFlow()

    private val themePrefs = application.getSharedPreferences("creditbuddy_prefs", android.content.Context.MODE_PRIVATE)
    val isDarkThemeState = MutableStateFlow(themePrefs.getBoolean("is_dark_theme", true))
    val isDarkTheme: StateFlow<Boolean> = isDarkThemeState.asStateFlow()
    private var hasHydratedThemeFromUser = false
    private var themePersistJob: kotlinx.coroutines.Job? = null

    val isReviewerAccount: StateFlow<Boolean> = currentUserId
        .map { PlayReviewAccount.isReviewerUid(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isAuthenticated: StateFlow<Boolean> = currentUserId
        .map { it.isNotBlank() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AuthManager.getCurrentUser() != null)

    private suspend fun isReadOnlyReviewer(): Boolean {
        if (PlayReviewAccount.isReviewerUid(currentUserId.value) || PlayReviewAccount.isReviewerUid(userState.value.id)) {
            _uiEvent.emit(UiEvent.ShowToast(PlayReviewAccount.READ_ONLY_MESSAGE, false))
            return true
        }
        return false
    }

    init {
        remoteConfig.startListening()
        val wasReviewer = themePrefs.getBoolean("is_reviewer_session", false)
        val initialUid = AuthManager.getCurrentUser()?.uid
        if (wasReviewer && initialUid.isNullOrBlank()) {
            viewModelScope.launch {
                userDao.insertOrUpdateUser(PlayReviewAccount.buildPreviewUser())
                currentUserId.value = PlayReviewAccount.REVIEWER_UID
                hasLoadedCloudProfile.value = true
            }
        } else if (!initialUid.isNullOrBlank()) {
            currentUserId.value = initialUid
            startCloudSync(initialUid)
            remoteConfig.listenToUserComplaints(initialUid)
        } else {
            hasLoadedCloudProfile.value = true
        }

        // Attach FirebaseAuth state listener for automatic reactive login handling
        com.google.firebase.auth.FirebaseAuth.getInstance().addAuthStateListener { firebaseAuth ->
            val u = firebaseAuth.currentUser
            if (!isMergingAccount && u != null && currentUserId.value != u.uid) {
                currentUserId.value = u.uid
                authVersion.value++
                startCloudSync(u.uid)
                remoteConfig.listenToUserComplaints(u.uid)
            }
        }

        viewModelScope.launch {
            userState.collect { user ->
                // Hydrate from DB only once (never overwrite an instant local toggle with stale Room/Firestore emits)
                if (user.id.isNotBlank() && !hasHydratedThemeFromUser) {
                    hasHydratedThemeFromUser = true
                    if (!themePrefs.contains("is_dark_theme")) {
                        isDarkThemeState.value = user.isDarkTheme
                        themePrefs.edit().putBoolean("is_dark_theme", user.isDarkTheme).apply()
                    }
                }
            }
        }
    }

    fun getCurrentSimulatedTimeMs(): Long {
        return System.currentTimeMillis() + _timeOffsetMs.value
    }

    fun getFormattedSimulatedDate(): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        return sdf.format(Date(getCurrentSimulatedTimeMs()))
    }

    fun toggleTheme() {
        val newTheme = !isDarkThemeState.value
        isDarkThemeState.value = newTheme
        themePrefs.edit().putBoolean("is_dark_theme", newTheme).apply()
        themePersistJob?.cancel()
        themePersistJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            kotlinx.coroutines.delay(350)
            val user = userState.value
            if (user.id.isNotBlank()) {
                userDao.updateThemePreference(user.id, newTheme)
                firestoreRepo.syncUserToCloud(user.copy(isDarkTheme = newTheme))
            }
        }
    }

    // --- Google & Phone Auth Handlers ---

    fun handleGoogleSignIn(idToken: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val deviceId = `in`.org.creditbuddy.app.utils.DeviceUtils.getDeviceId(getApplication())
            val deviceModel = `in`.org.creditbuddy.app.utils.DeviceUtils.getDeviceModel()

            val rateCheck = RateLimiter.canAttemptLogin(deviceId)
            if (!rateCheck.first) {
                _uiEvent.emit(UiEvent.ShowToast(rateCheck.second!!, false))
                onComplete(false)
                return@launch
            }

            val result = AuthManager.firebaseAuthWithGoogle(idToken)
            if (result.isSuccess) {
                val firebaseUser = result.getOrNull()
                if (firebaseUser != null) {
                    val uid = firebaseUser.uid
                    RateLimiter.recordSuccessfulLogin(deviceId)
                    val existingUser = userDao.getUser(uid)
                    val linkedPhone = AuthManager.getLinkedPhone(firebaseUser)
                    val linkedEmail = AuthManager.getLinkedEmail(firebaseUser)
                    val updatedUser = existingUser?.copy(
                        name = existingUser.name.takeIf { it.isNotBlank() && it != "Member" }
                            ?: firebaseUser.displayName?.takeIf { it.isNotBlank() && it != "Member" }.orEmpty(),
                        email = linkedEmail.ifBlank { existingUser.email },
                        phone = linkedPhone.ifBlank { existingUser.phone },
                        deviceId = deviceId,
                        deviceModel = deviceModel,
                        lastLoginTimestamp = System.currentTimeMillis()
                    ) ?: UserEntity(
                        id = uid,
                        name = firebaseUser.displayName?.takeIf { it.isNotBlank() && it != "Member" } ?: "",
                        email = linkedEmail,
                        phone = linkedPhone,
                        deviceId = deviceId,
                        deviceModel = deviceModel,
                        lastLoginTimestamp = System.currentTimeMillis()
                    )
                    themePrefs.edit().putBoolean("is_reviewer_session", false).apply()
                    hasLoadedCloudProfile.value = false
                    userDao.insertOrUpdateUser(updatedUser)
                    currentUserId.value = uid
                    authVersion.value++
                    firestoreRepo.syncUserToCloud(updatedUser)
                    startCloudSync(uid)
                    remoteConfig.listenToUserComplaints(uid)
                    val greeting = updatedUser.name.ifBlank { "to Creditbuddy" }
                    _uiEvent.emit(UiEvent.ShowToast("Welcome $greeting!"))
                    onComplete(true)
                } else {
                    onComplete(false)
                }
            } else {
                RateLimiter.recordFailedLoginAttempt(deviceId)
                _uiEvent.emit(UiEvent.ShowToast("Google sign-in failed. Please try again.", false))
                onComplete(false)
            }
        }
    }

    fun signOut(context: android.content.Context) {
        themePrefs.edit().putBoolean("is_reviewer_session", false).apply()
        firestoreRepo.stopListening()
        remoteConfig.clearUserAdminState()
        WhatsAppOtpRepository.clear()
        AuthManager.signOut(context)
        currentUserId.value = ""
        hasLoadedCloudProfile.value = false
        authVersion.value++
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            // H-09 fix: wipe local PII tables & exported statements on logout
            runCatching { db.clearAllLocalData() }
            runCatching {
                java.io.File(context.cacheDir, "exports").deleteRecursively()
                context.getSharedPreferences("telemetry_prefs", android.content.Context.MODE_PRIVATE)
                    .edit().remove("pending_crash").apply()
            }
        }
    }

    fun deleteAccountAndData(
        context: android.content.Context,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            val user = userState.value
            val fbUser = AuthManager.getCurrentUser()
            if (PlayReviewAccount.isReviewerUid(user.id) || PlayReviewAccount.isReviewerUid(fbUser?.uid)) {
                _uiEvent.emit(UiEvent.ShowToast(PlayReviewAccount.READ_ONLY_MESSAGE, false))
                onResult(false, PlayReviewAccount.READ_ONLY_MESSAGE)
                return@launch
            }
            if (fbUser == null) {
                val msg = "Session expired. Sign in again and retry account deletion."
                _uiEvent.emit(UiEvent.ShowToast(msg, false))
                onResult(false, msg)
                return@launch
            }

            val base = WhatsAppOtpRepository.serverBaseUrl.trim().trimEnd('/')
            if (!base.startsWith("https://")) {
                val msg = "Deletion service URL is unavailable."
                onResult(false, msg)
                return@launch
            }

            val apiResult = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val idToken = fbUser.getIdToken(true).let { task ->
                        com.google.android.gms.tasks.Tasks.await(task).token
                    }
                    if (idToken.isNullOrBlank()) {
                        return@withContext Pair(false, "Unable to verify your session. Sign in again.")
                    }
                    val bodyJson = org.json.JSONObject().put("confirm", "DELETE").toString()
                    val mediaType = "application/json; charset=utf-8".let { okhttp3.MediaType.Companion.run { it.toMediaType() } }
                    val req = okhttp3.Request.Builder()
                        .url("$base/api/mobile/account/delete")
                        .post(okhttp3.RequestBody.Companion.run { bodyJson.toRequestBody(mediaType) })
                        .header("Authorization", "Bearer $idToken")
                        .header("User-Agent", "Creditbuddy-App/1.7")
                        .build()

                    `in`.org.creditbuddy.app.okHttp.newCall(req).execute().use { res ->
                        val text = res.body?.string().orEmpty()
                        if (res.isSuccessful) {
                            Pair(true, null)
                        } else {
                            val errMsg = runCatching {
                                org.json.JSONObject(text).optString("error")
                            }.getOrNull()?.takeIf { it.isNotBlank() }
                                ?: "Could not delete account right now."
                            Pair(false, errMsg)
                        }
                    }
                } catch (_: Exception) {
                    Pair(false, "Network error while deleting account. Check your connection and retry.")
                }
            }

            if (apiResult.first) {
                themePrefs.edit().clear().apply()
                WhatsAppOtpRepository.clear()
                AuthManager.signOut(context)
                currentUserId.value = ""
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching { db.clearAllLocalData() }
                    runCatching { java.io.File(context.cacheDir, "exports").deleteRecursively() }
                    runCatching { `in`.org.creditbuddy.app.telemetry.Telemetry.clearLocalData(context) }
                    runCatching { `in`.org.creditbuddy.app.security.SecurityManager.clearEncryptedPrefs(context) }
                }
                _uiEvent.emit(UiEvent.ShowToast("Account and data permanently deleted."))
                onResult(true, null)
            } else {
                val err = apiResult.second ?: "Could not delete account right now."
                _uiEvent.emit(UiEvent.ShowToast(err, false))
                onResult(false, err)
            }
        }
    }

    fun handlePhoneAuthSuccess(phoneNumber: String, isReviewer: Boolean = false, onComplete: () -> Unit) {
        viewModelScope.launch {
            val cleanPhone = PlayReviewAccount.normalizePhone(phoneNumber)

            // Dedicated read-only Play Console reviewer sandbox (cannot mutate or write to Firestore)
            if (isReviewer || PlayReviewAccount.isReviewerPhone(cleanPhone)) {
                val preview = PlayReviewAccount.buildPreviewUser()
                themePrefs.edit().putBoolean("is_reviewer_session", true).apply()
                userDao.insertOrUpdateUser(preview)
                currentUserId.value = PlayReviewAccount.REVIEWER_UID
                _uiEvent.emit(UiEvent.ShowToast("Play Console review mode (read-only)", true))
                onComplete()
                return@launch
            }

            val deviceId = `in`.org.creditbuddy.app.utils.DeviceUtils.getDeviceId(getApplication())
            val deviceModel = `in`.org.creditbuddy.app.utils.DeviceUtils.getDeviceModel()
            val fbUser = AuthManager.getCurrentUser()
            val uid = fbUser?.uid ?: "phone_$cleanPhone"
            RateLimiter.recordSuccessfulLogin(deviceId)

            val linkedEmail = AuthManager.getLinkedEmail(fbUser)
            val existingUser = userDao.getUser(uid)
            val updatedUser = existingUser?.copy(
                phone = cleanPhone,
                email = linkedEmail.ifBlank { existingUser.email },
                deviceId = deviceId,
                deviceModel = deviceModel,
                lastLoginTimestamp = System.currentTimeMillis()
            ) ?: UserEntity(
                id = uid,
                name = fbUser?.displayName?.takeIf { it.isNotBlank() && it != "Member" } ?: "",
                phone = cleanPhone,
                email = linkedEmail,
                deviceId = deviceId,
                deviceModel = deviceModel,
                lastLoginTimestamp = System.currentTimeMillis()
            )
            themePrefs.edit().putBoolean("is_reviewer_session", false).apply()
            hasLoadedCloudProfile.value = false
            userDao.insertOrUpdateUser(updatedUser)
            currentUserId.value = uid
            authVersion.value++
            firestoreRepo.syncUserToCloud(updatedUser)
            startCloudSync(uid)
            remoteConfig.listenToUserComplaints(uid)
            _uiEvent.emit(UiEvent.ShowToast("Phone verified & bound to $deviceModel"))
            onComplete()
        }
    }

    fun bindPhoneToCurrentAccount(
        phoneNumber: String,
        otp: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        viewModelScope.launch {
            if (isReadOnlyReviewer()) {
                onResult(false, PlayReviewAccount.READ_ONLY_MESSAGE)
                return@launch
            }
            val fbUser = AuthManager.getCurrentUser()
            if (fbUser == null) {
                onResult(false, "Session expired. Sign in again and retry.")
                return@launch
            }
            val idToken = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    com.google.android.gms.tasks.Tasks.await(fbUser.getIdToken(true)).token
                }.getOrNull()
            }
            if (idToken.isNullOrBlank()) {
                onResult(false, "Unable to verify your current session. Retry.")
                return@launch
            }

            // Send Bearer ID token so server attaches phone directly onto this UID (never splits accounts!)
            val res = WhatsAppOtpRepository.verifyOtpResult(phoneNumber, otp, idToken)
            res.onSuccess { verify ->
                val refreshed = AuthManager.refreshCurrentUser()
                val verifiedPhone = AuthManager.getLinkedPhone(refreshed).ifBlank { verify.phone }
                val current = userState.value
                val updated = current.copy(
                    id = fbUser.uid,
                    phone = verifiedPhone,
                    email = current.email.ifBlank { verify.email.ifBlank { AuthManager.getLinkedEmail(refreshed) } }
                )
                userDao.insertOrUpdateUser(updated)
                markProfileBound(fbUser.uid, updated)
                authVersion.value++
                val toast = if (verify.merged) {
                    "Merged existing phone profile into your account!"
                } else {
                    "Mobile +91 $verifiedPhone bound to your account!"
                }
                _uiEvent.emit(UiEvent.ShowToast(toast))
                onResult(true, null)
            }.onFailure { err ->
                val msg = err.message ?: "Invalid or expired verification code."
                _uiEvent.emit(UiEvent.ShowToast(msg, false))
                onResult(false, msg)
            }
        }
    }

    fun bindGoogleEmailToCurrentAccount(idToken: String, onResult: (String?, String?) -> Unit) {
        viewModelScope.launch {
            if (isReadOnlyReviewer()) {
                onResult(null, PlayReviewAccount.READ_ONLY_MESSAGE)
                return@launch
            }
            // Link credential onto the CURRENT Firebase UID (never switch UIDs silently!)
            val result = AuthManager.linkGoogleToCurrentUser(idToken)
            if (result.isSuccess) {
                AuthManager.refreshCurrentUser()
                val fbUser = AuthManager.getCurrentUser()
                val linkedEmail = AuthManager.getLinkedEmail(fbUser)
                if (linkedEmail.isNotBlank()) {
                    val current = userState.value
                    val nextName = current.name.takeIf { it.isNotBlank() && it != "Member" }
                        ?: fbUser?.displayName?.takeIf { it.isNotBlank() && it != "Member" }.orEmpty()
                    val updated = current.copy(
                        name = nextName,
                        email = linkedEmail,
                        phone = AuthManager.getLinkedPhone(fbUser).ifBlank { current.phone }
                    )
                    userDao.insertOrUpdateUser(updated)
                    markProfileBound(updated.id, updated)
                    if (nextName.isNotBlank()) AuthManager.updateDisplayName(nextName)
                    firestoreRepo.syncUserToCloud(updated)
                    authVersion.value++
                    _uiEvent.emit(UiEvent.ShowToast("Google account ($linkedEmail) bound!"))
                    onResult(linkedEmail, null)
                } else {
                    onResult(null, "Could not read linked Google email.")
                }
                return@launch
            }

            // If this Google account already existed from the legacy split-account bug, merge on server into ONE UID!
            val exception = result.exceptionOrNull()
            if (exception is GoogleAccountCollisionException) {
                val fbUser = AuthManager.getCurrentUser()
                val base = WhatsAppOtpRepository.serverBaseUrl.trim().trimEnd('/')
                if (fbUser == null || !base.startsWith("https://")) {
                    val msg = "Could not merge accounts right now. Retry."
                    _uiEvent.emit(UiEvent.ShowToast(msg, false))
                    onResult(null, msg)
                    return@launch
                }

                isMergingAccount = true
                try {
                    val mergeResp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        val currentIdToken = runCatching {
                            com.google.android.gms.tasks.Tasks.await(fbUser.getIdToken(true)).token
                        }.getOrNull() ?: return@withContext Pair<org.json.JSONObject?, String?>(null, "Session expired. Sign in again.")

                        val mediaType = "application/json; charset=utf-8".let {
                            okhttp3.MediaType.Companion.run { it.toMediaType() }
                        }
                        val payload = org.json.JSONObject().put("idToken", exception.idToken).toString()
                        val req = okhttp3.Request.Builder()
                            .url("$base/api/mobile/account/link-google")
                            .post(okhttp3.RequestBody.Companion.run { payload.toRequestBody(mediaType) })
                            .header("Authorization", "Bearer $currentIdToken")
                            .header("User-Agent", "Creditbuddy-App/1.7.1")
                            .build()

                        `in`.org.creditbuddy.app.okHttp.newCall(req).execute().use { res ->
                            val text = res.body?.string().orEmpty()
                            val json = runCatching { org.json.JSONObject(text) }.getOrNull()
                            if (res.isSuccessful && json?.optBoolean("success") == true) {
                                Pair(json, null)
                            } else {
                                val err = json?.optString("error")?.takeIf { it.isNotBlank() }
                                    ?: "This Google account is already linked to another profile."
                                Pair(null, err)
                            }
                        }
                    }

                    val json = mergeResp.first
                    val customToken = json?.optString("customToken").orEmpty()
                    if (json != null && customToken.isNotBlank()) {
                        val signRes = runCatching {
                            com.google.android.gms.tasks.Tasks.await(
                                com.google.firebase.auth.FirebaseAuth.getInstance().signInWithCustomToken(customToken)
                            ).user
                        }.getOrNull()

                        val mergedUid = signRes?.uid ?: json.optString("uid")
                        val mergedEmail = json.optString("email").ifBlank { AuthManager.getLinkedEmail(signRes) }
                        val mergedPhone = json.optString("phone").ifBlank { AuthManager.getLinkedPhone(signRes) }
                        val prev = userState.value

                        firestoreRepo.stopListening()
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            runCatching { db.clearAllLocalData() }
                        }
                        val unifiedUser = UserEntity(
                            id = mergedUid,
                            name = prev.name.takeIf { it.isNotBlank() && it != "Member" }
                                ?: signRes?.displayName?.takeIf { it.isNotBlank() && it != "Member" }.orEmpty(),
                            email = mergedEmail,
                            phone = mergedPhone,
                            dob = prev.dob,
                            deviceId = prev.deviceId,
                            deviceModel = prev.deviceModel,
                            isDarkTheme = isDarkThemeState.value,
                            lastLoginTimestamp = System.currentTimeMillis()
                        )
                        userDao.insertOrUpdateUser(unifiedUser)
                        currentUserId.value = mergedUid
                        authVersion.value++
                        startCloudSync(mergedUid)
                        remoteConfig.listenToUserComplaints(mergedUid)
                        _uiEvent.emit(UiEvent.ShowToast("Phone & Google merged into one account!"))
                        onResult(mergedEmail, null)
                    } else {
                        val errMsg = mergeResp.second ?: "Could not link Google account."
                        _uiEvent.emit(UiEvent.ShowToast(errMsg, false))
                        onResult(null, errMsg)
                    }
                } catch (_: Exception) {
                    val errMsg = "Network error while linking Google account."
                    _uiEvent.emit(UiEvent.ShowToast(errMsg, false))
                    onResult(null, errMsg)
                } finally {
                    isMergingAccount = false
                }
                return@launch
            }

            val errMsg = exception?.message ?: "Could not link Google account"
            _uiEvent.emit(UiEvent.ShowToast(errMsg, false))
            onResult(null, errMsg)
        }
    }

    // --- Product Line Operations (with Rate Limiter & Firestore Sync) ---

    fun applyOneDayLoan(amount: Double) {
        viewModelScope.launch {
            if (isReadOnlyReviewer()) return@launch
            val rateCheck = RateLimiter.canApplyForLoan()
            if (!rateCheck.first) {
                _uiEvent.emit(UiEvent.ShowToast(rateCheck.second!!, false))
                return@launch
            }

            val user = userState.value
            if (user.coins < 550) {
                _uiEvent.emit(UiEvent.ShowToast("Requires at least 550 Buddy Coins to unlock One Day Loan!", false))
                return@launch
            }
            if (amount < 5 || amount > user.oneDayLimit) {
                _uiEvent.emit(UiEvent.ShowToast("Amount must be between ₹5 and ₹${user.oneDayLimit.toInt()}", false))
                return@launch
            }

            val loanId = "loan_${System.currentTimeMillis()}"
            val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(getCurrentSimulatedTimeMs()))

            val loan = LoanEntity(
                id = loanId,
                title = "One Day Loan",
                totalAmount = amount,
                remainingAmount = amount,
                tenureMonths = 0.03, // 1 Day
                status = "active",
                disbursedDate = dateStr,
                timestamp = System.currentTimeMillis().toString()
            )

            val tx = TransactionEntity(
                id = "tx_${System.currentTimeMillis()}",
                loanId = loanId,
                title = "One Day Loan Disbursal",
                date = dateStr,
                amount = amount,
                type = "disbursal",
                timestamp = System.currentTimeMillis().toString()
            )

            loanDao.insertLoan(loan)
            transactionDao.insertTransaction(tx)

            val updatedBalance = user.activeBalance + amount
            userDao.updateActiveBalance(user.id, updatedBalance)

            // Cloud Firestore Sync
            val updatedUser = user.copy(activeBalance = updatedBalance)
            firestoreRepo.syncUserToCloud(updatedUser)
            firestoreRepo.syncLoanToCloud(loan)
            firestoreRepo.syncTransactionToCloud(tx)

            Telemetry.track("loan_applied", mapOf("product" to "one_day", "amount" to amount))
            _uiEvent.emit(UiEvent.ShowToast("₹${amount.toInt()} One Day Loan disbursed instantly!"))
        }
    }

    fun applyPersonalLoan(amount: Double, tenureDays: Int, purpose: String, nbfcPartner: String) {
        viewModelScope.launch {
            if (isReadOnlyReviewer()) return@launch
            val rateCheck = RateLimiter.canApplyForLoan()
            if (!rateCheck.first) {
                _uiEvent.emit(UiEvent.ShowToast(rateCheck.second!!, false))
                return@launch
            }

            val user = userState.value
            val availableCredit = user.creditLimit - user.activeBalance
            if (amount > availableCredit) {
                _uiEvent.emit(UiEvent.ShowToast("Amount exceeds available credit limit (₹${availableCredit.toInt()})", false))
                return@launch
            }

            val loanId = "loan_${System.currentTimeMillis()}"
            val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(getCurrentSimulatedTimeMs()))
            val tenureMonths = if (tenureDays == 20) 0.67 else 1.0

            val loan = LoanEntity(
                id = loanId,
                title = "Personal Cash ($nbfcPartner - $purpose)",
                totalAmount = amount,
                remainingAmount = amount,
                tenureMonths = tenureMonths,
                status = "active",
                disbursedDate = dateStr,
                timestamp = System.currentTimeMillis().toString()
            )

            val interest = LoanMath.calculatePersonalInterest(amount, tenureDays)
            val netDisbursed = amount - interest

            val tx = TransactionEntity(
                id = "tx_${System.currentTimeMillis()}",
                loanId = loanId,
                title = "Personal Cash Disbursal (Net: ₹${netDisbursed.toInt()})",
                date = dateStr,
                amount = netDisbursed,
                type = "disbursal",
                timestamp = System.currentTimeMillis().toString()
            )

            loanDao.insertLoan(loan)
            transactionDao.insertTransaction(tx)

            val updatedBalance = user.activeBalance + amount
            userDao.updateActiveBalance(user.id, updatedBalance)

            // Cloud Firestore Sync
            val updatedUser = user.copy(activeBalance = updatedBalance)
            firestoreRepo.syncUserToCloud(updatedUser)
            firestoreRepo.syncLoanToCloud(loan)
            firestoreRepo.syncTransactionToCloud(tx)

            Telemetry.track("loan_applied", mapOf("product" to "personal", "amount" to amount, "tenureDays" to tenureDays, "nbfc" to nbfcPartner))
            _uiEvent.emit(UiEvent.ShowToast("₹${netDisbursed.toInt()} transferred to bank!"))
        }
    }

    fun applyEmergencyLoan(category: String, amount: Double) {
        viewModelScope.launch {
            if (isReadOnlyReviewer()) return@launch
            val rateCheck = RateLimiter.canApplyForLoan()
            if (!rateCheck.first) {
                _uiEvent.emit(UiEvent.ShowToast(rateCheck.second!!, false))
                return@launch
            }

            val user = userState.value
            val loanId = "loan_${System.currentTimeMillis()}"
            val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(getCurrentSimulatedTimeMs()))

            val loan = LoanEntity(
                id = loanId,
                title = "Emergency Loan ($category)",
                totalAmount = amount,
                remainingAmount = amount,
                tenureMonths = 1.0,
                status = "active",
                disbursedDate = dateStr,
                timestamp = System.currentTimeMillis().toString()
            )

            val tx = TransactionEntity(
                id = "tx_${System.currentTimeMillis()}",
                loanId = loanId,
                title = "Emergency Loan Disbursal",
                date = dateStr,
                amount = amount,
                type = "disbursal",
                timestamp = System.currentTimeMillis().toString()
            )

            loanDao.insertLoan(loan)
            transactionDao.insertTransaction(tx)

            val updatedBalance = user.activeBalance + amount
            userDao.updateActiveBalance(user.id, updatedBalance)

            // Cloud Firestore Sync
            val updatedUser = user.copy(activeBalance = updatedBalance)
            firestoreRepo.syncUserToCloud(updatedUser)
            firestoreRepo.syncLoanToCloud(loan)
            firestoreRepo.syncTransactionToCloud(tx)

            Telemetry.track("loan_applied", mapOf("product" to "emergency", "amount" to amount, "category" to category))
            _uiEvent.emit(UiEvent.ShowToast("Emergency Loan of ₹${amount.toInt()} approved & disbursed!"))
        }
    }

    fun repayLoan(loanId: String, repayAmount: Double) {
        viewModelScope.launch {
            if (isReadOnlyReviewer()) return@launch
            try {
                val loan = loanDao.getLoanById(loanId) ?: return@launch
                val user = userState.value
                val actualRepay = repayAmount.coerceAtMost(loan.remainingAmount)
                val newRemaining = loan.remainingAmount - actualRepay
                val isFullRepayment = newRemaining <= 0.01

                val updatedLoan = loan.copy(
                    remainingAmount = if (isFullRepayment) 0.0 else newRemaining,
                    status = if (isFullRepayment) "closed" else "active"
                )
                loanDao.updateLoan(updatedLoan)

                val newActiveBalance = (user.activeBalance - actualRepay).coerceAtLeast(0.0)
                userDao.updateActiveBalance(user.id, newActiveBalance)

                val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(getCurrentSimulatedTimeMs()))
                val tx = TransactionEntity(
                    id = "tx_${System.currentTimeMillis()}",
                    loanId = loanId,
                    title = "Repayment for ${loan.title}",
                    date = dateStr,
                    amount = actualRepay,
                    type = "repayment",
                    timestamp = System.currentTimeMillis().toString()
                )
                transactionDao.insertTransaction(tx)

                var updatedUser = user.copy(activeBalance = newActiveBalance)

                if (isFullRepayment) {
                    if (loan.title.contains("One Day")) {
                        val newLimit = (user.oneDayLimit + 500.0).coerceAtMost(1000.0)
                        userDao.updateOneDayLimit(user.id, newLimit)
                        updatedUser = updatedUser.copy(oneDayLimit = newLimit)
                        _uiEvent.emit(UiEvent.ShowToast("Loan cleared in full! One Day Limit increased to ₹${newLimit.toInt()} 🎉"))
                    } else {
                        val newLimit = (user.creditLimit + 500.0).coerceAtMost(10000.0)
                        userDao.updateCreditLimit(user.id, newLimit)
                        updatedUser = updatedUser.copy(creditLimit = newLimit)
                        _uiEvent.emit(UiEvent.ShowToast("Full Repayment Complete! Credit Limit boosted to ₹${newLimit.toInt()} 🚀"))
                    }
                } else {
                    _uiEvent.emit(UiEvent.ShowToast("Repayment of ₹${actualRepay.toInt()} recorded successfully!"))
                }

                // Cloud Firestore Sync
                firestoreRepo.syncUserToCloud(updatedUser)
                firestoreRepo.syncLoanToCloud(updatedLoan)
                firestoreRepo.syncTransactionToCloud(tx)

                Telemetry.track("repayment_completed", mapOf("loanId" to loanId, "amount" to actualRepay, "isFull" to isFullRepayment))
            } catch (e: Exception) {
                Telemetry.error("PAYMENT", "Checkout failed", e, mapOf("loanId" to loanId, "amount" to repayAmount))
                _uiEvent.emit(UiEvent.ShowToast("Payment processing error: ${e.message}", false))
            }
        }
    }

    fun extendLoan(loanId: String, extendDays: Int = 10, useCoins: Boolean = false) {
        viewModelScope.launch {
            if (isReadOnlyReviewer()) return@launch
            val loan = loanDao.getLoanById(loanId) ?: return@launch
            if (loan.extendCount >= 2) {
                _uiEvent.emit(UiEvent.ShowToast("Maximum of 2 extensions allowed per loan!", false))
                return@launch
            }

            val penalty = LoanMath.calculateExtensionPenalty(loan.remainingAmount, extendDays)
            var user = userState.value

            if (useCoins) {
                if (user.coins < penalty) {
                    _uiEvent.emit(UiEvent.ShowToast("Insufficient Buddy Coins to cover penalty! Need ₹${penalty.toInt()}", false))
                    return@launch
                }
                userDao.addCoins(user.id, -penalty)
                user = user.copy(coins = user.coins - penalty)
            }

            val newRemaining = loan.remainingAmount + (if (useCoins) 0.0 else penalty)
            val updatedLoan = loan.copy(
                remainingAmount = newRemaining,
                extendCount = loan.extendCount + 1
            )
            loanDao.updateLoan(updatedLoan)

            val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(getCurrentSimulatedTimeMs()))
            val tx = TransactionEntity(
                id = "tx_${System.currentTimeMillis()}",
                loanId = loanId,
                title = "Loan Extension (+10 Days ${if (useCoins) "Waived via Coins" else "Fee: ₹" + penalty.toInt()})",
                date = dateStr,
                amount = if (useCoins) 0.0 else penalty,
                type = "extension",
                timestamp = System.currentTimeMillis().toString()
            )
            transactionDao.insertTransaction(tx)

            // Cloud Firestore Sync
            firestoreRepo.syncUserToCloud(user)
            firestoreRepo.syncLoanToCloud(updatedLoan)
            firestoreRepo.syncTransactionToCloud(tx)

            _uiEvent.emit(UiEvent.ShowToast("Loan extended by 10 days successfully!"))
        }
    }

    fun advanceTime(hours: Int = 0, days: Int = 0) {
        val isDebug = (getApplication<Application>().applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (!isDebug) return
        val addMs = (hours * 3600000L) + (days * 86400000L)
        _timeOffsetMs.value += addMs
        checkAutoDeductOneDayLoans()
        viewModelScope.launch {
            _uiEvent.emit(UiEvent.ShowToast("Time advanced by ${if (days > 0) "$days d " else ""}${hours} h"))
        }
    }

    private fun checkAutoDeductOneDayLoans() {
        viewModelScope.launch {
            val activeLoans = loanDao.getAllLoans().filter { it.status == "active" && it.title.contains("One Day") }
            val user = userState.value

            for (loan in activeLoans) {
                if (user.coins >= loan.remainingAmount) {
                    userDao.addCoins(user.id, -loan.remainingAmount)
                    val updatedLoan = loan.copy(remainingAmount = 0.0, status = "closed")
                    loanDao.updateLoan(updatedLoan)

                    val newActiveBalance = (user.activeBalance - loan.remainingAmount).coerceAtLeast(0.0)
                    userDao.updateActiveBalance(user.id, newActiveBalance)

                    val newOneDayLimit = (user.oneDayLimit + 500.0).coerceAtMost(1000.0)
                    userDao.updateOneDayLimit(user.id, newOneDayLimit)

                    val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(getCurrentSimulatedTimeMs()))
                    val tx = TransactionEntity(
                        id = "tx_${System.currentTimeMillis()}",
                        loanId = loan.id,
                        title = "Midnight Auto-Deduction via Coins",
                        date = dateStr,
                        amount = loan.remainingAmount,
                        type = "repayment",
                        timestamp = System.currentTimeMillis().toString()
                    )
                    transactionDao.insertTransaction(tx)

                    val updatedUser = user.copy(
                        coins = user.coins - loan.remainingAmount,
                        activeBalance = newActiveBalance,
                        oneDayLimit = newOneDayLimit
                    )

                    // Cloud Firestore Sync
                    firestoreRepo.syncUserToCloud(updatedUser)
                    firestoreRepo.syncLoanToCloud(updatedLoan)
                    firestoreRepo.syncTransactionToCloud(tx)

                    _uiEvent.emit(UiEvent.ShowToast("One Day Loan auto-deducted from Buddy Coins! Limit boosted to ₹${newOneDayLimit.toInt()}"))
                }
            }
        }
    }

    fun earnCoins(amount: Double, reason: String) {
        viewModelScope.launch {
            if (isReadOnlyReviewer()) return@launch
            val rateCheck = RateLimiter.canClaimCoins()
            if (!rateCheck.first) {
                _uiEvent.emit(UiEvent.ShowToast(rateCheck.second!!, false))
                return@launch
            }

            val user = userState.value
            userDao.addCoins(user.id, amount)
            val updatedUser = user.copy(coins = user.coins + amount)
            firestoreRepo.syncUserToCloud(updatedUser)

            _uiEvent.emit(UiEvent.ShowToast("+$amount Buddy Coins earned for $reason! 🪙"))
        }
    }

    fun updateUserProfile(
        name: String,
        email: String,
        phone: String,
        kycJson: String,
        dob: String = userState.value.dob
    ) {
        viewModelScope.launch {
            if (isReadOnlyReviewer()) return@launch
            val current = userState.value
            val fbUser = AuthManager.getCurrentUser()
            val cleanName = name.trim().takeIf { it.isNotBlank() && it != "Member" } ?: current.name
            val cleanEmail = AuthManager.getLinkedEmail(fbUser).ifBlank { email.trim().ifBlank { current.email } }
            val cleanPhone = AuthManager.getLinkedPhone(fbUser).ifBlank {
                phone.filter { it.isDigit() }.takeLast(10).ifBlank { current.phone }
            }
            val cleanDob = dob.trim().ifBlank { current.dob }
            val updatedUser = current.copy(
                name = cleanName,
                email = cleanEmail,
                phone = cleanPhone,
                dob = cleanDob,
                kycJson = kycJson
            )
            userDao.insertOrUpdateUser(updatedUser)
            markProfileBound(updatedUser.id, updatedUser)
            if (cleanName.isNotBlank() && cleanName != "Member") {
                AuthManager.updateDisplayName(cleanName)
            }
            firestoreRepo.syncUserToCloud(updatedUser)
            authVersion.value++
            _uiEvent.emit(UiEvent.ShowToast("Profile saved"))
        }
    }

    fun submitComplaint(
        category: String,
        subject: String,
        description: String,
        onComplete: (Boolean) -> Unit
    ) {
        val user = userState.value
        val fbUid = AuthManager.getCurrentUser()?.uid
        if (PlayReviewAccount.isReviewerUid(user.id) || PlayReviewAccount.isReviewerUid(fbUid)) {
            viewModelScope.launch {
                _uiEvent.emit(UiEvent.ShowToast(PlayReviewAccount.READ_ONLY_MESSAGE, false))
                onComplete(false)
            }
            return
        }
        if (fbUid.isNullOrBlank()) {
            viewModelScope.launch {
                _uiEvent.emit(UiEvent.ShowToast("Session expired. Please sign out and sign in again to submit a ticket.", false))
                onComplete(false)
            }
            return
        }
        remoteConfig.submitComplaint(
            userId = fbUid,
            userEmail = user.email,
            userName = user.name,
            category = category,
            subject = subject,
            description = description
        ) { ok, msg ->
            viewModelScope.launch {
                _uiEvent.emit(UiEvent.ShowToast(msg, ok))
                onComplete(ok)
            }
        }
    }

    fun joinWaitlist(productType: String = "all", onComplete: (Boolean) -> Unit = {}) {
        val user = userState.value
        val fbUid = AuthManager.getCurrentUser()?.uid
        if (PlayReviewAccount.isReviewerUid(user.id) || PlayReviewAccount.isReviewerUid(fbUid)) {
            viewModelScope.launch {
                _uiEvent.emit(UiEvent.ShowToast(PlayReviewAccount.READ_ONLY_MESSAGE, false))
                onComplete(false)
            }
            return
        }
        if (fbUid.isNullOrBlank()) {
            viewModelScope.launch {
                _uiEvent.emit(UiEvent.ShowToast("Session expired. Please sign out and sign in again.", false))
                onComplete(false)
            }
            return
        }
        remoteConfig.joinWaitlist(
            userId = fbUid,
            email = user.email,
            phone = user.phone,
            productType = productType
        ) { ok, msg ->
            if (ok) {
                themePrefs.edit().putBoolean("waitlist_joined_$fbUid", true).apply()
            }
            viewModelScope.launch {
                _uiEvent.emit(UiEvent.ShowToast(msg, ok))
                onComplete(ok)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        firestoreRepo.stopListening()
        remoteConfig.clear()
    }

    fun resetDatabase() {
        val isDebug = (getApplication<Application>().applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (!isDebug) return
        viewModelScope.launch {
            if (isReadOnlyReviewer()) return@launch
            loanDao.deleteAllLoans()
            transactionDao.deleteAllTransactions()
            val current = userState.value
            val uid = current.id.ifBlank { AuthManager.getCurrentUser()?.uid ?: "user_default" }
            val resetUser = UserEntity(
                id = uid,
                name = current.name.ifBlank { "Member" },
                phone = current.phone,
                email = current.email,
                creditLimit = 0.0,
                activeBalance = 0.0,
                coins = 0.0,
                oneDayLimit = 0.0,
                emergencyLimit = 0.0,
                kycJson = "",
                cibilScore = 0,
                streakDays = 0
            )
            userDao.insertOrUpdateUser(resetUser)
            _timeOffsetMs.value = 0L
            firestoreRepo.syncUserToCloud(resetUser)
            _uiEvent.emit(UiEvent.ShowToast("Account data reset to initial state"))
        }
    }
}
