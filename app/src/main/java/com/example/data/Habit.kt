package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val description: String,
    val category: String, // Health, Mind, Fitness, Learning, Creative, Cozy
    val streak: Int = 0,
    val lastCompletedTimestamp: Long = 0L,
    val reminderTime: String? = null, // "HH:mm"
    val isNotificationEnabled: Boolean = true,
    val isActive: Boolean = true
) {
    fun isCompletedToday(): Boolean {
        if (lastCompletedTimestamp == 0L) return false
        val lastDate = Instant.ofEpochMilli(lastCompletedTimestamp)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        val today = LocalDate.now()
        return lastDate == today
    }
}
