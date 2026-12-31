package `in`.org.creditbuddy.app.data

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class FirestoreRepository(private val db: AppDatabase, context: Context) {
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val syncPrefs = context.applicationContext.getSharedPreferences("creditbuddy_sync_cache", Context.MODE_PRIVATE)

    private var userListener: ListenerRegistration? = null
    private var loansListener: ListenerRegistration? = null
    private var txListener: ListenerRegistration? = null

    private fun getUserId(): String? = auth.currentUser?.uid

    fun stopListening() {
        userListener?.remove()
        loansListener?.remove()
        txListener?.remove()
        userListener = null
        loansListener = null
        txListener = null
    }

    fun clearSyncCache() {
        syncPrefs.edit().clear().apply()
    }

    // Push User to Firestore (skips redundant writes when profile fingerprint unchanged & synced within 24h)
    suspend fun syncUserToCloud(user: UserEntity, force: Boolean = false) {
        val uid = user.id.ifBlank { getUserId() } ?: return
        if (PlayReviewAccount.isReviewerUid(uid)) return

        val cleanName = user.name.trim().take(120)
        val cleanPhone = user.phone.filter { it.isDigit() }.takeLast(10)
        val cleanEmail = user.email.trim().take(160)
        val cleanDob = user.dob.trim().take(16)
        val fingerprint = listOf(
            cleanName,
            cleanPhone,
            cleanEmail,
            cleanDob,
            user.deviceId.take(128),
            user.deviceModel.take(120),
            user.isDarkTheme.toString()
        ).joinToString("|")

        val now = System.currentTimeMillis()
        val lastFp = syncPrefs.getString("user_fp_$uid", null)
        val lastWriteMs = syncPrefs.getLong("user_write_ms_$uid", 0L)
        val oneDayMs = 24L * 60L * 60L * 1000L
        if (!force && fingerprint == lastFp && (now - lastWriteMs) < oneDayMs) {
            return
        }

        val docRef = firestore.collection("users").document(uid)
        try {
            val payload = hashMapOf<String, Any?>(
                "id" to uid,
                "uid" to uid,
                "deviceId" to user.deviceId.take(128),
                "deviceModel" to user.deviceModel.take(120),
                "isDarkTheme" to user.isDarkTheme,
                "lastLoginTimestamp" to user.lastLoginTimestamp,
                "lastSyncedAt" to now
            )
            // Only merge non-blank identity fields so a fresh login/device never erases cloud data
            if (cleanName.isNotBlank() && cleanName != "Member") payload["name"] = cleanName
            if (cleanPhone.length == 10) payload["phone"] = cleanPhone
            if (cleanEmail.contains("@")) payload["email"] = cleanEmail
            if (cleanDob.isNotBlank()) payload["dob"] = cleanDob

            docRef.set(payload, SetOptions.merge()).await()
            syncPrefs.edit()
                .putString("user_fp_$uid", fingerprint)
                .putLong("user_write_ms_$uid", now)
                .apply()
        } catch (_: Exception) {
            // Silently ignore rejected/offline sync without leaking stack traces to logcat
        }
    }

    // Push Loan to Firestore (blocked on server by firestore.rules until backend lending API is live)
    suspend fun syncLoanToCloud(loan: LoanEntity) {
        val uid = getUserId() ?: return
        if (PlayReviewAccount.isReviewerUid(uid)) return
        val loanMap = hashMapOf(
            "id" to loan.id,
            "title" to loan.title,
            "totalAmount" to loan.totalAmount,
            "remainingAmount" to loan.remainingAmount,
            "tenureMonths" to loan.tenureMonths,
            "status" to loan.status,
            "disbursedDate" to loan.disbursedDate,
            "timestamp" to loan.timestamp,
            "extendCount" to loan.extendCount
        )
        try {
            firestore.collection("users").document(uid)
                .collection("loans").document(loan.id)
                .set(loanMap, SetOptions.merge()).await()
        } catch (_: Exception) {
            // Server-only collection under strict rules
        }
    }

    // Push Transaction to Firestore (blocked on server by firestore.rules until backend lending API is live)
    suspend fun syncTransactionToCloud(tx: TransactionEntity) {
        val uid = getUserId() ?: return
        if (PlayReviewAccount.isReviewerUid(uid)) return
        val txMap = hashMapOf(
            "id" to tx.id,
            "loanId" to tx.loanId,
            "title" to tx.title,
            "date" to tx.date,
            "amount" to tx.amount,
            "type" to tx.type,
            "timestamp" to tx.timestamp
        )
        try {
            firestore.collection("users").document(uid)
                .collection("transactions").document(tx.id)
                .set(txMap, SetOptions.merge()).await()
        } catch (_: Exception) {
            // Server-only collection under strict rules
        }
    }

    // Single consolidated users/{uid} listener (also delivers admin state so no duplicate listener is attached!)
    fun listenToCloudSync(
        scope: CoroutineScope,
        onAdminState: (RemoteUserAdminState) -> Unit = {},
        onProfileLoaded: (UserEntity?) -> Unit = {}
    ) {
        stopListening()
        val uid = getUserId() ?: run {
            onProfileLoaded(null)
            return
        }
        if (PlayReviewAccount.isReviewerUid(uid)) {
            onProfileLoaded(null)
            return
        }

        var firstEmit = true

        // 1. Single user document listener (profile + admin frozen/banned/note state)
        userListener = firestore.collection("users").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    if (firstEmit) {
                        firstEmit = false
                        onProfileLoaded(null)
                    }
                    return@addSnapshotListener
                }
                if (!snapshot.exists()) {
                    if (firstEmit) {
                        firstEmit = false
                        onProfileLoaded(null)
                    }
                    return@addSnapshotListener
                }
                val data = snapshot.data ?: return@addSnapshotListener
                onAdminState(
                    RemoteUserAdminState(
                        isFrozen = snapshot.getBoolean("isFrozen") ?: false,
                        isBanned = snapshot.getBoolean("isBanned") ?: false,
                        adminNote = snapshot.getString("adminNote") ?: ""
                    )
                )

                val fbUser = auth.currentUser
                val authPhone = AuthManager.getLinkedPhone(fbUser)
                val authEmail = AuthManager.getLinkedEmail(fbUser)

                val remotePhone = (data["phone"] as? String ?: "").filter { it.isDigit() }.takeLast(10)
                val remoteEmail = (data["email"] as? String ?: "").trim()
                val remoteName = (data["name"] as? String ?: "").trim()

                val remoteUser = UserEntity(
                    id = uid,
                    name = remoteName.takeIf { it.isNotBlank() && it != "Member" }
                        ?: fbUser?.displayName?.takeIf { it.isNotBlank() && it != "Member" }
                        ?: "",
                    phone = authPhone.ifBlank { remotePhone },
                    email = authEmail.ifBlank { remoteEmail },
                    dob = (data["dob"] as? String ?: "").trim(),
                    creditLimit = (data["creditLimit"] as? Number)?.toDouble() ?: 0.0,
                    activeBalance = (data["activeBalance"] as? Number)?.toDouble() ?: 0.0,
                    coins = (data["coins"] as? Number)?.toDouble() ?: 0.0,
                    oneDayLimit = (data["oneDayLimit"] as? Number)?.toDouble() ?: 0.0,
                    emergencyLimit = (data["emergencyLimit"] as? Number)?.toDouble() ?: 0.0,
                    kycJson = data["kycJson"] as? String ?: "",
                    cibilScore = (data["cibilScore"] as? Number)?.toInt() ?: 0,
                    streakDays = (data["streakDays"] as? Number)?.toInt() ?: 0,
                    deviceId = data["deviceId"] as? String ?: "",
                    deviceModel = data["deviceModel"] as? String ?: "",
                    isDarkTheme = data["isDarkTheme"] as? Boolean ?: true,
                    lastLoginTimestamp = (data["lastLoginTimestamp"] as? Number)?.toLong() ?: 0L
                )

                // Record remote fingerprint so login doesn't write unchanged profile back to Firestore
                val fp = listOf(
                    remoteUser.name.trim().take(120),
                    remoteUser.phone.filter { it.isDigit() }.takeLast(10),
                    remoteUser.email.trim().take(160),
                    remoteUser.dob.trim().take(16),
                    remoteUser.deviceId.take(128),
                    remoteUser.deviceModel.take(120),
                    remoteUser.isDarkTheme.toString()
                ).joinToString("|")
                syncPrefs.edit().putString("user_fp_$uid", fp).apply()

                scope.launch(Dispatchers.IO) {
                    if (auth.currentUser?.uid != uid) return@launch
                    db.userDao().insertOrUpdateUser(remoteUser)
                    if (firstEmit) {
                        firstEmit = false
                        onProfileLoaded(remoteUser)
                    }
                }
            }

        // 2. Loans subcollection listener
        loansListener = firestore.collection("users").document(uid).collection("loans")
            .addSnapshotListener { querySnapshot, error ->
                if (error != null || querySnapshot == null) return@addSnapshotListener
                scope.launch(Dispatchers.IO) {
                    if (auth.currentUser?.uid != uid) return@launch
                    for (doc in querySnapshot.documents) {
                        val data = doc.data ?: continue
                        val loan = LoanEntity(
                            id = doc.id,
                            title = data["title"] as? String ?: "",
                            totalAmount = (data["totalAmount"] as? Number)?.toDouble() ?: 0.0,
                            remainingAmount = (data["remainingAmount"] as? Number)?.toDouble() ?: 0.0,
                            tenureMonths = (data["tenureMonths"] as? Number)?.toDouble() ?: 1.0,
                            status = data["status"] as? String ?: "active",
                            disbursedDate = data["disbursedDate"] as? String ?: "",
                            timestamp = data["timestamp"] as? String ?: "",
                            extendCount = (data["extendCount"] as? Number)?.toInt() ?: 0
                        )
                        db.loanDao().insertLoan(loan)
                    }
                }
            }

        // 3. Transactions subcollection listener
        txListener = firestore.collection("users").document(uid).collection("transactions")
            .addSnapshotListener { querySnapshot, error ->
                if (error != null || querySnapshot == null) return@addSnapshotListener
                scope.launch(Dispatchers.IO) {
                    if (auth.currentUser?.uid != uid) return@launch
                    for (doc in querySnapshot.documents) {
                        val data = doc.data ?: continue
                        val tx = TransactionEntity(
                            id = doc.id,
                            loanId = data["loanId"] as? String ?: "",
                            title = data["title"] as? String ?: "",
                            date = data["date"] as? String ?: "",
                            amount = (data["amount"] as? Number)?.toDouble() ?: 0.0,
                            type = data["type"] as? String ?: "disbursal",
                            timestamp = data["timestamp"] as? String ?: ""
                        )
                        db.transactionDao().insertTransaction(tx)
                    }
                }
            }
    }
}
