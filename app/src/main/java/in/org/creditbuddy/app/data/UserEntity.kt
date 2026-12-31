package `in`.org.creditbuddy.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val creditLimit: Double = 1000.0,
    val activeBalance: Double = 0.0,
    val coins: Double = 600.0,
    val oneDayLimit: Double = 500.0,
    val emergencyLimit: Double = 3000.0,
    val kycJson: String = "{\"aadhaar\":\"XXXX-XXXX-1234\",\"isVerified\":true}",
    val cibilScore: Int = 765,
    val streakDays: Int = 1,
    val deviceId: String = "",
    val deviceModel: String = "",
    val isDarkTheme: Boolean = true,
    val lastLoginTimestamp: Long = 0L
)
