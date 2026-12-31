package `in`.org.creditbuddy.app.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class FirestoreRepository(private val db: AppDatabase) {
    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private fun getUserId(): String? = auth.currentUser?.uid

    // Push User to Firestore (respects C-03 hardened firestore.rules: updates only mutable profile/theme fields)
    suspend fun syncUserToCloud(user: UserEntity) {
        val uid = user.id.ifBlank { getUserId() } ?: return
        if (PlayReviewAccount.isReviewerUid(uid)) return
        val docRef = firestore.collection("users").document(uid)
        try {
            val exists = docRef.get().await().exists()
            if (!exists) {
                // C-02 fix: only write non-privileged profile fields on create; financial limits, balances, coins, cibil, and KYC flags are server-provisioned
                val initialMap = hashMapOf<String, Any?>(
                    "id" to uid,
                    "uid" to uid,
                    "name" to user.name.take(120),
                    "phone" to user.phone.take(24),
                    "email" to user.email.take(160),
                    "deviceId" to user.deviceId.take(128),
                    "deviceModel" to user.deviceModel.take(120),
                    "isDarkTheme" to user.isDarkTheme,
                    "lastLoginTimestamp" to user.lastLoginTimestamp,
                    "lastSyncedAt" to System.currentTimeMillis()
                )
                docRef.set(initialMap).await()
            } else {
                val profileUpdate = hashMapOf<String, Any?>(
                    "name" to user.name.take(120),
                    "phone" to user.phone.take(24),
                    "email" to user.email.take(160),
                    "deviceId" to user.deviceId.take(128),
                    "deviceModel" to user.deviceModel.take(120),
                    "isDarkTheme" to user.isDarkTheme,
                    "lastLoginTimestamp" to user.lastLoginTimestamp,
                    "lastSyncedAt" to System.currentTimeMillis()
                )
                docRef.set(profileUpdate, SetOptions.merge()).await()
            }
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

    // Attach Real-Time Snapshot Listeners from Cloud Firestore to local Room DB
    fun listenToCloudSync(scope: CoroutineScope, onProfileLoaded: (UserEntity?) -> Unit = {}) {
        val uid = getUserId() ?: run {
            onProfileLoaded(null)
            return
        }
        if (PlayReviewAccount.isReviewerUid(uid)) {
            onProfileLoaded(null)
            return
        }

        var firstEmit = true

        // 1. User document listener
        firestore.collection("users").document(uid)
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

                val remoteUser = UserEntity(
                    id = data["id"] as? String ?: uid,
                    name = (data["name"] as? String ?: "").trim(),
                    phone = (data["phone"] as? String ?: "").trim(),
                    email = (data["email"] as? String ?: "").trim(),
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

                scope.launch(Dispatchers.IO) {
                    db.userDao().insertOrUpdateUser(remoteUser)
                    if (firstEmit) {
                        firstEmit = false
                        onProfileLoaded(remoteUser)
                    }
                }
            }

        // 2. Loans subcollection listener
        firestore.collection("users").document(uid).collection("loans")
            .addSnapshotListener { querySnapshot, error ->
                if (error != null || querySnapshot == null) return@addSnapshotListener
                scope.launch(Dispatchers.IO) {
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
        firestore.collection("users").document(uid).collection("transactions")
            .addSnapshotListener { querySnapshot, error ->
                if (error != null || querySnapshot == null) return@addSnapshotListener
                scope.launch(Dispatchers.IO) {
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
