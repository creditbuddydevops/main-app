package com.example.creditbuddy.data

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

    // Push User to Firestore
    suspend fun syncUserToCloud(user: UserEntity) {
        val uid = user.id.ifBlank { getUserId() } ?: return
        if (PlayReviewAccount.isReviewerUid(uid)) return
        val userMap = hashMapOf<String, Any?>(
            "id" to uid,
            "uid" to uid,
            "name" to user.name,
            "phone" to user.phone,
            "email" to user.email,
            "creditLimit" to user.creditLimit,
            "activeBalance" to user.activeBalance,
            "coins" to user.coins,
            "oneDayLimit" to user.oneDayLimit,
            "emergencyLimit" to user.emergencyLimit,
            "kycJson" to user.kycJson,
            "cibilScore" to user.cibilScore,
            "streakDays" to user.streakDays,
            "deviceId" to user.deviceId,
            "deviceModel" to user.deviceModel,
            "isDarkTheme" to user.isDarkTheme,
            "lastLoginTimestamp" to user.lastLoginTimestamp,
            "lastSyncedAt" to System.currentTimeMillis()
        )
        try {
            val json = org.json.JSONObject(user.kycJson)
            if (json.has("dob")) userMap["dob"] = json.getString("dob")
            if (json.has("nameAsPerPan")) userMap["nameAsPerPan"] = json.getString("nameAsPerPan")
            if (json.has("isPhoneVerified")) userMap["isPhoneVerified"] = json.getBoolean("isPhoneVerified")
        } catch (e: Exception) {
            // Ignore json parse error
        }
        try {
            firestore.collection("users").document(uid)
                .set(userMap, SetOptions.merge()).await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Push Loan to Firestore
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
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Push Transaction to Firestore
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
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Attach Real-Time Snapshot Listeners from Cloud Firestore to local Room DB
    fun listenToCloudSync(scope: CoroutineScope) {
        val uid = getUserId() ?: return
        if (PlayReviewAccount.isReviewerUid(uid)) return

        // 1. User document listener
        firestore.collection("users").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || !snapshot.exists()) return@addSnapshotListener
                val data = snapshot.data ?: return@addSnapshotListener

                val remoteUser = UserEntity(
                    id = data["id"] as? String ?: uid,
                    name = data["name"] as? String ?: "",
                    phone = data["phone"] as? String ?: "",
                    email = data["email"] as? String ?: "",
                    creditLimit = (data["creditLimit"] as? Number)?.toDouble() ?: 1000.0,
                    activeBalance = (data["activeBalance"] as? Number)?.toDouble() ?: 0.0,
                    coins = (data["coins"] as? Number)?.toDouble() ?: 600.0,
                    oneDayLimit = (data["oneDayLimit"] as? Number)?.toDouble() ?: 500.0,
                    emergencyLimit = (data["emergencyLimit"] as? Number)?.toDouble() ?: 3000.0,
                    kycJson = data["kycJson"] as? String ?: "",
                    cibilScore = (data["cibilScore"] as? Number)?.toInt() ?: 765,
                    streakDays = (data["streakDays"] as? Number)?.toInt() ?: 1,
                    deviceId = data["deviceId"] as? String ?: "",
                    deviceModel = data["deviceModel"] as? String ?: "",
                    isDarkTheme = data["isDarkTheme"] as? Boolean ?: true,
                    lastLoginTimestamp = (data["lastLoginTimestamp"] as? Number)?.toLong() ?: 0L
                )

                scope.launch(Dispatchers.IO) {
                    db.userDao().insertOrUpdateUser(remoteUser)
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
