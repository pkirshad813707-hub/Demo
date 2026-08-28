package com.example.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class HabitCategory(val displayName: String, val defaultIcon: String, val colorHex: Long) {
    HEALTH("Health & Body", "water", 0xFF6750A4),
    FITNESS("Fitness & Workout", "run", 0xFF006874),
    MINDFULNESS("Mindfulness & Calm", "meditation", 0xFF006A4E),
    PRODUCTIVITY("Productivity & Work", "bolt", 0xFF5A5D8B),
    LEARNING("Learning & Books", "book", 0xFFB3261E),
    SLEEP("Sleep & Recovery", "bed", 0xFF4A58A9),
    NUTRITION("Nutrition & Diet", "food", 0xFF386A20),
    CUSTOM("Other / Custom", "star", 0xFF705B2E)
}

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val description: String = "",
    val category: String = HabitCategory.HEALTH.name,
    val colorHex: Long = 0xFF6750A4,
    val iconName: String = "check",
    val targetDaysMask: Int = 127, // 7-bit mask: Mon(1), Tue(2), Wed(4), Thu(8), Fri(16), Sat(32), Sun(64) => 127 = every day
    val targetCount: Int = 1, // e.g. 1 time, or 8 glasses
    val unit: String = "times", // "times", "glasses", "pages", "mins", "km"
    val isReminderEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val reminderText: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false
) {
    fun isScheduledForDayOfWeek(dayOfWeek1To7: Int): Boolean {
        // 1 = Monday, 7 = Sunday
        val bit = 1 shl (dayOfWeek1To7 - 1)
        return (targetDaysMask and bit) != 0
    }
}
