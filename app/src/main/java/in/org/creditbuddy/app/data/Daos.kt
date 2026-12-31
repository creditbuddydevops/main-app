package `in`.org.creditbuddy.app.data

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class UserDao(private val dbHelper: AppDatabaseHelper) {
    private val userFlow = MutableStateFlow<UserEntity?>(null)

    fun getUserFlow(userId: String): Flow<UserEntity?> {
        refreshUser(userId)
        return userFlow.asStateFlow()
    }

    suspend fun getUser(userId: String): UserEntity? {
        if (userId.isBlank()) return null
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            "users",
            null,
            "id = ?",
            arrayOf(userId),
            null, null, null
        )
        var user: UserEntity? = null
        if (cursor.moveToFirst()) {
            val dobIdx = cursor.getColumnIndex("dob")
            val deviceIdIdx = cursor.getColumnIndex("deviceId")
            val deviceModelIdx = cursor.getColumnIndex("deviceModel")
            val isDarkThemeIdx = cursor.getColumnIndex("isDarkTheme")
            val lastLoginIdx = cursor.getColumnIndex("lastLoginTimestamp")

            user = UserEntity(
                id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
                phone = cursor.getString(cursor.getColumnIndexOrThrow("phone")),
                email = cursor.getString(cursor.getColumnIndexOrThrow("email")),
                dob = if (dobIdx != -1) cursor.getString(dobIdx) ?: "" else "",
                creditLimit = cursor.getDouble(cursor.getColumnIndexOrThrow("creditLimit")),
                activeBalance = cursor.getDouble(cursor.getColumnIndexOrThrow("activeBalance")),
                coins = cursor.getDouble(cursor.getColumnIndexOrThrow("coins")),
                oneDayLimit = cursor.getDouble(cursor.getColumnIndexOrThrow("oneDayLimit")),
                emergencyLimit = cursor.getDouble(cursor.getColumnIndexOrThrow("emergencyLimit")),
                kycJson = cursor.getString(cursor.getColumnIndexOrThrow("kycJson")),
                cibilScore = cursor.getInt(cursor.getColumnIndexOrThrow("cibilScore")),
                streakDays = cursor.getInt(cursor.getColumnIndexOrThrow("streakDays")),
                deviceId = if (deviceIdIdx != -1) cursor.getString(deviceIdIdx) ?: "" else "",
                deviceModel = if (deviceModelIdx != -1) cursor.getString(deviceModelIdx) ?: "" else "",
                isDarkTheme = if (isDarkThemeIdx != -1) cursor.getInt(isDarkThemeIdx) == 1 else true,
                lastLoginTimestamp = if (lastLoginIdx != -1) cursor.getLong(lastLoginIdx) else 0L
            )
        }
        cursor.close()
        userFlow.value = user
        return user
    }

    suspend fun insertOrUpdateUser(user: UserEntity) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("id", user.id)
            put("name", user.name)
            put("phone", user.phone)
            put("email", user.email)
            put("dob", user.dob)
            put("creditLimit", user.creditLimit)
            put("activeBalance", user.activeBalance)
            put("coins", user.coins)
            put("oneDayLimit", user.oneDayLimit)
            put("emergencyLimit", user.emergencyLimit)
            put("kycJson", user.kycJson)
            put("cibilScore", user.cibilScore)
            put("streakDays", user.streakDays)
            put("deviceId", user.deviceId)
            put("deviceModel", user.deviceModel)
            put("isDarkTheme", if (user.isDarkTheme) 1 else 0)
            put("lastLoginTimestamp", user.lastLoginTimestamp)
        }
        db.insertWithOnConflict("users", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        refreshUser(user.id)
    }

    suspend fun addCoins(userId: String, amount: Double) {
        val user = getUser(userId) ?: return
        insertOrUpdateUser(user.copy(coins = user.coins + amount))
    }

    suspend fun updateCreditLimit(userId: String, newLimit: Double) {
        val user = getUser(userId) ?: return
        insertOrUpdateUser(user.copy(creditLimit = newLimit))
    }

    suspend fun updateActiveBalance(userId: String, newBalance: Double) {
        val user = getUser(userId) ?: return
        insertOrUpdateUser(user.copy(activeBalance = newBalance))
    }

    suspend fun updateOneDayLimit(userId: String, newLimit: Double) {
        val user = getUser(userId) ?: return
        insertOrUpdateUser(user.copy(oneDayLimit = newLimit))
    }

    suspend fun updateThemePreference(userId: String, isDarkTheme: Boolean) {
        val user = getUser(userId) ?: return
        insertOrUpdateUser(user.copy(isDarkTheme = isDarkTheme))
    }

    suspend fun deleteAllUsers() {
        val db = dbHelper.writableDatabase
        db.delete("users", null, null)
        userFlow.value = null
    }

    private fun refreshUser(userId: String) {
        val db = dbHelper.readableDatabase
        val cursor = db.query("users", null, "id = ?", arrayOf(userId), null, null, null)
        if (cursor.moveToFirst()) {
            val dobIdx = cursor.getColumnIndex("dob")
            val deviceIdIdx = cursor.getColumnIndex("deviceId")
            val deviceModelIdx = cursor.getColumnIndex("deviceModel")
            val isDarkThemeIdx = cursor.getColumnIndex("isDarkTheme")
            val lastLoginIdx = cursor.getColumnIndex("lastLoginTimestamp")

            userFlow.value = UserEntity(
                id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
                phone = cursor.getString(cursor.getColumnIndexOrThrow("phone")),
                email = cursor.getString(cursor.getColumnIndexOrThrow("email")),
                dob = if (dobIdx != -1) cursor.getString(dobIdx) ?: "" else "",
                creditLimit = cursor.getDouble(cursor.getColumnIndexOrThrow("creditLimit")),
                activeBalance = cursor.getDouble(cursor.getColumnIndexOrThrow("activeBalance")),
                coins = cursor.getDouble(cursor.getColumnIndexOrThrow("coins")),
                oneDayLimit = cursor.getDouble(cursor.getColumnIndexOrThrow("oneDayLimit")),
                emergencyLimit = cursor.getDouble(cursor.getColumnIndexOrThrow("emergencyLimit")),
                kycJson = cursor.getString(cursor.getColumnIndexOrThrow("kycJson")),
                cibilScore = cursor.getInt(cursor.getColumnIndexOrThrow("cibilScore")),
                streakDays = cursor.getInt(cursor.getColumnIndexOrThrow("streakDays")),
                deviceId = if (deviceIdIdx != -1) cursor.getString(deviceIdIdx) ?: "" else "",
                deviceModel = if (deviceModelIdx != -1) cursor.getString(deviceModelIdx) ?: "" else "",
                isDarkTheme = if (isDarkThemeIdx != -1) cursor.getInt(isDarkThemeIdx) == 1 else true,
                lastLoginTimestamp = if (lastLoginIdx != -1) cursor.getLong(lastLoginIdx) else 0L
            )
        } else {
            userFlow.value = null
        }
        cursor.close()
    }
}

class LoanDao(private val dbHelper: AppDatabaseHelper) {
    private val loansFlow = MutableStateFlow<List<LoanEntity>>(emptyList())

    fun getAllLoansFlow(): Flow<List<LoanEntity>> {
        refreshLoans()
        return loansFlow.asStateFlow()
    }

    suspend fun getAllLoans(): List<LoanEntity> {
        val db = dbHelper.readableDatabase
        val cursor = db.query("loans", null, null, null, null, null, "timestamp DESC")
        val list = mutableListOf<LoanEntity>()
        while (cursor.moveToNext()) {
            list.add(
                LoanEntity(
                    id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                    title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                    totalAmount = cursor.getDouble(cursor.getColumnIndexOrThrow("totalAmount")),
                    remainingAmount = cursor.getDouble(cursor.getColumnIndexOrThrow("remainingAmount")),
                    tenureMonths = cursor.getDouble(cursor.getColumnIndexOrThrow("tenureMonths")),
                    status = cursor.getString(cursor.getColumnIndexOrThrow("status")),
                    disbursedDate = cursor.getString(cursor.getColumnIndexOrThrow("disbursedDate")),
                    timestamp = cursor.getString(cursor.getColumnIndexOrThrow("timestamp")),
                    extendCount = cursor.getInt(cursor.getColumnIndexOrThrow("extendCount"))
                )
            )
        }
        cursor.close()
        loansFlow.value = list
        return list
    }

    suspend fun getLoanById(loanId: String): LoanEntity? {
        val list = getAllLoans()
        return list.find { it.id == loanId }
    }

    suspend fun insertLoan(loan: LoanEntity) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("id", loan.id)
            put("title", loan.title)
            put("totalAmount", loan.totalAmount)
            put("remainingAmount", loan.remainingAmount)
            put("tenureMonths", loan.tenureMonths)
            put("status", loan.status)
            put("disbursedDate", loan.disbursedDate)
            put("timestamp", loan.timestamp)
            put("extendCount", loan.extendCount)
        }
        db.insertWithOnConflict("loans", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        refreshLoans()
    }

    suspend fun updateLoan(loan: LoanEntity) {
        insertLoan(loan)
    }

    suspend fun deleteAllLoans() {
        val db = dbHelper.writableDatabase
        db.delete("loans", null, null)
        refreshLoans()
    }

    private fun refreshLoans() {
        val db = dbHelper.readableDatabase
        val cursor = db.query("loans", null, null, null, null, null, "timestamp DESC")
        val list = mutableListOf<LoanEntity>()
        while (cursor.moveToNext()) {
            list.add(
                LoanEntity(
                    id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                    title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                    totalAmount = cursor.getDouble(cursor.getColumnIndexOrThrow("totalAmount")),
                    remainingAmount = cursor.getDouble(cursor.getColumnIndexOrThrow("remainingAmount")),
                    tenureMonths = cursor.getDouble(cursor.getColumnIndexOrThrow("tenureMonths")),
                    status = cursor.getString(cursor.getColumnIndexOrThrow("status")),
                    disbursedDate = cursor.getString(cursor.getColumnIndexOrThrow("disbursedDate")),
                    timestamp = cursor.getString(cursor.getColumnIndexOrThrow("timestamp")),
                    extendCount = cursor.getInt(cursor.getColumnIndexOrThrow("extendCount"))
                )
            )
        }
        cursor.close()
        loansFlow.value = list
    }
}

class TransactionDao(private val dbHelper: AppDatabaseHelper) {
    private val transactionsFlow = MutableStateFlow<List<TransactionEntity>>(emptyList())

    fun getAllTransactionsFlow(): Flow<List<TransactionEntity>> {
        refreshTransactions()
        return transactionsFlow.asStateFlow()
    }

    suspend fun getAllTransactions(): List<TransactionEntity> {
        val db = dbHelper.readableDatabase
        val cursor = db.query("transactions", null, null, null, null, null, "timestamp DESC")
        val list = mutableListOf<TransactionEntity>()
        while (cursor.moveToNext()) {
            list.add(
                TransactionEntity(
                    id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                    loanId = cursor.getString(cursor.getColumnIndexOrThrow("loanId")),
                    title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                    date = cursor.getString(cursor.getColumnIndexOrThrow("date")),
                    amount = cursor.getDouble(cursor.getColumnIndexOrThrow("amount")),
                    type = cursor.getString(cursor.getColumnIndexOrThrow("type")),
                    timestamp = cursor.getString(cursor.getColumnIndexOrThrow("timestamp"))
                )
            )
        }
        cursor.close()
        transactionsFlow.value = list
        return list
    }

    suspend fun insertTransaction(tx: TransactionEntity) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put("id", tx.id)
            put("loanId", tx.loanId)
            put("title", tx.title)
            put("date", tx.date)
            put("amount", tx.amount)
            put("type", tx.type)
            put("timestamp", tx.timestamp)
        }
        db.insertWithOnConflict("transactions", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        refreshTransactions()
    }

    suspend fun deleteAllTransactions() {
        val db = dbHelper.writableDatabase
        db.delete("transactions", null, null)
        refreshTransactions()
    }

    private fun refreshTransactions() {
        val db = dbHelper.readableDatabase
        val cursor = db.query("transactions", null, null, null, null, null, "timestamp DESC")
        val list = mutableListOf<TransactionEntity>()
        while (cursor.moveToNext()) {
            list.add(
                TransactionEntity(
                    id = cursor.getString(cursor.getColumnIndexOrThrow("id")),
                    loanId = cursor.getString(cursor.getColumnIndexOrThrow("loanId")),
                    title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
                    date = cursor.getString(cursor.getColumnIndexOrThrow("date")),
                    amount = cursor.getDouble(cursor.getColumnIndexOrThrow("amount")),
                    type = cursor.getString(cursor.getColumnIndexOrThrow("type")),
                    timestamp = cursor.getString(cursor.getColumnIndexOrThrow("timestamp"))
                )
            )
        }
        cursor.close()
        transactionsFlow.value = list
    }
}
