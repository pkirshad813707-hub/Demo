package com.example.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "habit_logs",
    indices = [
        Index(value = ["habitId", "dateString"], unique = true),
        Index(value = ["dateString"])
    ]
)
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val habitId: Long,
    val dateString: String, // format "YYYY-MM-DD"
    val completedCount: Int = 0,
    val isCompleted: Boolean = false,
    val notes: String = "",
    val completedTimestamp: Long = System.currentTimeMillis()
)

data class HabitWithProgress(
    val habit: HabitEntity,
    val log: HabitLogEntity?,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val totalCompletions: Int = 0,
    val weeklyCompletionRate: Float = 0f
) {
    val isCompletedToday: Boolean
        get() = log?.isCompleted == true || (log?.completedCount ?: 0) >= habit.targetCount

    val progressPercent: Float
        get() {
            val count = log?.completedCount ?: 0
            if (habit.targetCount <= 0) return 0f
            return (count.toFloat() / habit.targetCount.toFloat()).coerceIn(0f, 1f)
        }
}
