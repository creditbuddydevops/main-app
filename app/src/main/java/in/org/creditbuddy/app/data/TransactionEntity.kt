package `in`.org.creditbuddy.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey val id: String,
    val loanId: String,
    val title: String,
    val date: String,
    val amount: Double,
    val type: String, // 'disbursal', 'repayment', 'extension'
    val timestamp: String
)
