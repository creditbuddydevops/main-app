package `in`.org.creditbuddy.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val dob: String = "",
    val creditLimit: Double = 0.0,
    val activeBalance: Double = 0.0,
    val coins: Double = 0.0,
    val oneDayLimit: Double = 0.0,
    val emergencyLimit: Double = 0.0,
    val kycJson: String = "",
    val cibilScore: Int = 0,
    val streakDays: Int = 0,
    val deviceId: String = "",
    val deviceModel: String = "",
    val isDarkTheme: Boolean = true,
    val lastLoginTimestamp: Long = 0L
)
