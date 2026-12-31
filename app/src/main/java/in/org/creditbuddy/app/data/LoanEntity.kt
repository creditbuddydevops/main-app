package `in`.org.creditbuddy.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "loans")
data class LoanEntity(
    @PrimaryKey val id: String,
    val title: String, // 'One Day Loan', 'Personal Cash Loan', 'Emergency Medical Loan'
    val totalAmount: Double,
    val remainingAmount: Double,
    val tenureMonths: Double, // 0.03 for 1 day, 0.67 for 20 days, 1.0 for 30 days
    val status: String, // 'active', 'closed', 'review'
    val disbursedDate: String,
    val timestamp: String,
    val extendCount: Int = 0
)
