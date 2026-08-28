package com.example.model

data class DayProgress(
    val dateString: String,
    val dayNameShort: String, // "Mon", "Tue", etc.
    val dayOfMonth: Int,
    val isToday: Boolean,
    val isFuture: Boolean,
    val scheduledHabitsCount: Int,
    val completedHabitsCount: Int,
    val completionPercentage: Float // 0f..1f
)

data class HabitWeeklyPerformance(
    val habit: HabitEntity,
    val dayCompletions: List<Boolean>, // 7 booleans for Mon..Sun
    val completedDaysCount: Int,
    val scheduledDaysCount: Int,
    val weeklyRate: Float, // 0f..1f
    val currentStreak: Int
)

data class CategoryWeeklyStat(
    val categoryName: String,
    val colorHex: Long,
    val totalScheduled: Int,
    val totalCompleted: Int,
    val completionRate: Float
)

data class WeeklyAnalyticsData(
    val weekStartDateString: String, // "2026-08-24"
    val weekEndDateString: String,   // "2026-08-30"
    val weekLabel: String,           // "Aug 24 – Aug 30, 2026"
    val isCurrentWeek: Boolean,
    val totalScheduled: Int,
    val totalCompleted: Int,
    val overallCompletionRate: Float, // 0f..1f
    val dailyProgressList: List<DayProgress>, // Mon..Sun (7 items)
    val habitPerformances: List<HabitWeeklyPerformance>,
    val categoryStats: List<CategoryWeeklyStat>,
    val bestDayName: String?,
    val bestStreakHabitName: String?,
    val bestStreakCount: Int,
    val completionConsistencyScore: Int, // 0..100
    val keyInsightMessage: String
)
