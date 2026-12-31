package `in`.org.creditbuddy.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class AppDatabaseHelper(context: Context) : SQLiteOpenHelper(context, "creditbuddy_local.db", null, 3) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS users (
                id TEXT PRIMARY KEY,
                name TEXT,
                phone TEXT,
                email TEXT,
                dob TEXT DEFAULT '',
                creditLimit REAL,
                activeBalance REAL,
                coins REAL,
                oneDayLimit REAL,
                emergencyLimit REAL,
                kycJson TEXT,
                cibilScore INTEGER,
                streakDays INTEGER,
                deviceId TEXT,
                deviceModel TEXT,
                isDarkTheme INTEGER,
                lastLoginTimestamp INTEGER
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS loans (
                id TEXT PRIMARY KEY,
                title TEXT,
                totalAmount REAL,
                remainingAmount REAL,
                tenureMonths REAL,
                status TEXT,
                disbursedDate TEXT,
                timestamp TEXT,
                extendCount INTEGER
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS transactions (
                id TEXT PRIMARY KEY,
                loanId TEXT,
                title TEXT,
                date TEXT,
                amount REAL,
                type TEXT,
                timestamp TEXT
            )
        """.trimIndent())
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            try {
                db.execSQL("ALTER TABLE users ADD COLUMN deviceId TEXT DEFAULT ''")
                db.execSQL("ALTER TABLE users ADD COLUMN deviceModel TEXT DEFAULT ''")
                db.execSQL("ALTER TABLE users ADD COLUMN isDarkTheme INTEGER DEFAULT 1")
                db.execSQL("ALTER TABLE users ADD COLUMN lastLoginTimestamp INTEGER DEFAULT 0")
            } catch (e: Exception) {
                db.execSQL("DROP TABLE IF EXISTS users")
                db.execSQL("DROP TABLE IF EXISTS loans")
                db.execSQL("DROP TABLE IF EXISTS transactions")
                onCreate(db)
            }
        }
        if (oldVersion < 3) {
            try {
                db.execSQL("ALTER TABLE users ADD COLUMN dob TEXT DEFAULT ''")
            } catch (_: Exception) {
                // Column may already exist on fresh v3 installs
            }
        }
    }
}

class AppDatabase(context: Context) {
    private val dbHelper = AppDatabaseHelper(context.applicationContext)

    val userDaoInstance = UserDao(dbHelper)
    val loanDaoInstance = LoanDao(dbHelper)
    val transactionDaoInstance = TransactionDao(dbHelper)

    fun userDao(): UserDao = userDaoInstance
    fun loanDao(): LoanDao = loanDaoInstance
    fun transactionDao(): TransactionDao = transactionDaoInstance

    suspend fun clearAllLocalData() {
        userDaoInstance.deleteAllUsers()
        loanDaoInstance.deleteAllLoans()
        transactionDaoInstance.deleteAllTransactions()
    }

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = AppDatabase(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }
}
