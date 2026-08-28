package com.example.data

import com.example.model.CategoryWeeklyStat
import com.example.model.DayProgress
import com.example.model.HabitCategory
import com.example.model.HabitEntity
import com.example.model.HabitLogEntity
import com.example.model.HabitWeeklyPerformance
import com.example.model.HabitWithProgress
import com.example.model.WeeklyAnalyticsData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

class HabitRepository(private val habitDao: HabitDao) {

    val allActiveHabits: Flow<List<HabitEntity>> = habitDao.getAllActiveHabits()

    fun getLogsForDate(dateString: String): Flow<List<HabitLogEntity>> {
        return habitDao.getLogsForDate(dateString)
    }

    fun getHabitWithProgressForDate(dateString: String): Flow<List<HabitWithProgress>> {
        val targetDate = LocalDate.parse(dateString, DATE_FORMATTER)
        val dayOfWeekIndex = targetDate.dayOfWeek.value // 1..7 (Mon..Sun)

        return combine(
            habitDao.getAllActiveHabits(),
            habitDao.getLogsForDate(dateString)
        ) { habits, logs ->
            val logMap = logs.associateBy { it.habitId }
            habits.map { habit ->
                val log = logMap[habit.id]
                // Compute current streak and best streak
                val (currentStreak, bestStreak) = calculateStreakSync(habit.id, targetDate)
                val totalCompletions = calculateTotalCompletionsSync(habit.id)
                val weeklyRate = calculatePast7DaysRateSync(habit, targetDate)

                HabitWithProgress(
                    habit = habit,
                    log = log,
                    currentStreak = currentStreak,
                    bestStreak = bestStreak,
                    totalCompletions = totalCompletions,
                    weeklyCompletionRate = weeklyRate
                )
            }
        }.flowOn(Dispatchers.IO)
    }

    suspend fun toggleHabitCompletion(habitId: Long, dateString: String) = withContext(Dispatchers.IO) {
        val habit = habitDao.getHabitById(habitId) ?: return@withContext
        val existingLog = habitDao.getLogForHabitAndDate(habitId, dateString)

        if (existingLog == null) {
            val newLog = HabitLogEntity(
                habitId = habitId,
                dateString = dateString,
                completedCount = habit.targetCount,
                isCompleted = true,
                completedTimestamp = System.currentTimeMillis()
            )
            habitDao.insertOrUpdateLog(newLog)
        } else {
            val isNowCompleted = !existingLog.isCompleted
            val newCount = if (isNowCompleted) habit.targetCount else 0
            val updatedLog = existingLog.copy(
                isCompleted = isNowCompleted,
                completedCount = newCount,
                completedTimestamp = System.currentTimeMillis()
            )
            habitDao.insertOrUpdateLog(updatedLog)
        }
    }

    suspend fun incrementHabitProgress(habitId: Long, dateString: String) = withContext(Dispatchers.IO) {
        val habit = habitDao.getHabitById(habitId) ?: return@withContext
        val existingLog = habitDao.getLogForHabitAndDate(habitId, dateString)
        val currentCount = existingLog?.completedCount ?: 0
        val newCount = (currentCount + 1).coerceAtMost(habit.targetCount + 10)
        val isCompleted = newCount >= habit.targetCount

        val logToSave = existingLog?.copy(
            completedCount = newCount,
            isCompleted = isCompleted,
            completedTimestamp = System.currentTimeMillis()
        ) ?: HabitLogEntity(
            habitId = habitId,
            dateString = dateString,
            completedCount = newCount,
            isCompleted = isCompleted,
            completedTimestamp = System.currentTimeMillis()
        )

        habitDao.insertOrUpdateLog(logToSave)
    }

    suspend fun decrementHabitProgress(habitId: Long, dateString: String) = withContext(Dispatchers.IO) {
        val habit = habitDao.getHabitById(habitId) ?: return@withContext
        val existingLog = habitDao.getLogForHabitAndDate(habitId, dateString) ?: return@withContext
        val newCount = (existingLog.completedCount - 1).coerceAtLeast(0)
        val isCompleted = newCount >= habit.targetCount

        val updatedLog = existingLog.copy(
            completedCount = newCount,
            isCompleted = isCompleted
        )
        habitDao.insertOrUpdateLog(updatedLog)
    }

    suspend fun insertHabit(habit: HabitEntity): Long = withContext(Dispatchers.IO) {
        habitDao.insertHabit(habit)
    }

    suspend fun updateHabit(habit: HabitEntity) = withContext(Dispatchers.IO) {
        habitDao.updateHabit(habit)
    }

    suspend fun deleteHabit(habitId: Long) = withContext(Dispatchers.IO) {
        habitDao.deleteLogsForHabit(habitId)
        habitDao.deleteHabitById(habitId)
    }

    suspend fun getHabitById(id: Long): HabitEntity? = withContext(Dispatchers.IO) {
        habitDao.getHabitById(id)
    }

    suspend fun getHabitsWithReminders(): List<HabitEntity> = withContext(Dispatchers.IO) {
        habitDao.getHabitsWithReminders()
    }

    fun getWeeklyAnalytics(weekStartDate: LocalDate): Flow<WeeklyAnalyticsData> {
        val startOfWeek = weekStartDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val endOfWeek = startOfWeek.plusDays(6)
        val startString = startOfWeek.format(DATE_FORMATTER)
        val endString = endOfWeek.format(DATE_FORMATTER)

        return combine(
            habitDao.getAllActiveHabits(),
            habitDao.getLogsForDateRange(startString, endString)
        ) { habits, logs ->
            val logsByDateAndHabit = logs.groupBy { it.dateString }
                .mapValues { entry -> entry.value.associateBy { it.habitId } }

            val today = LocalDate.now()
            val isCurrentWeek = !today.isBefore(startOfWeek) && !today.isAfter(endOfWeek)

            val dailyProgressList = mutableListOf<DayProgress>()
            var totalWeekScheduled = 0
            var totalWeekCompleted = 0

            // 7 Days: Mon(1) to Sun(7)
            for (i in 0..6) {
                val currentDay = startOfWeek.plusDays(i.toLong())
                val currentDayStr = currentDay.format(DATE_FORMATTER)
                val dayOfWeekNum = currentDay.dayOfWeek.value // 1..7
                val isToday = currentDay == today
                val isFuture = currentDay.isAfter(today)

                val scheduledHabitsToday = habits.filter { it.isScheduledForDayOfWeek(dayOfWeekNum) }
                val scheduledCount = scheduledHabitsToday.size

                val dayLogs = logsByDateAndHabit[currentDayStr] ?: emptyMap()
                var completedTodayCount = 0
                for (h in scheduledHabitsToday) {
                    val log = dayLogs[h.id]
                    if (log != null && (log.isCompleted || log.completedCount >= h.targetCount)) {
                        completedTodayCount++
                    }
                }

                val rate = if (scheduledCount > 0) {
                    completedTodayCount.toFloat() / scheduledCount.toFloat()
                } else 0f

                if (!isFuture) {
                    totalWeekScheduled += scheduledCount
                    totalWeekCompleted += completedTodayCount
                }

                val dayNameShort = currentDay.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }

                dailyProgressList.add(
                    DayProgress(
                        dateString = currentDayStr,
                        dayNameShort = dayNameShort,
                        dayOfMonth = currentDay.dayOfMonth,
                        isToday = isToday,
                        isFuture = isFuture,
                        scheduledHabitsCount = scheduledCount,
                        completedHabitsCount = completedTodayCount,
                        completionPercentage = rate
                    )
                )
            }

            val overallRate = if (totalWeekScheduled > 0) {
                (totalWeekCompleted.toFloat() / totalWeekScheduled.toFloat()).coerceIn(0f, 1f)
            } else 0f

            // Habit-by-habit weekly performance
            val habitPerformances = habits.map { habit ->
                val dayCompletions = (0..6).map { dayIdx ->
                    val dayDate = startOfWeek.plusDays(dayIdx.toLong())
                    val dayDateStr = dayDate.format(DATE_FORMATTER)
                    val log = logsByDateAndHabit[dayDateStr]?.get(habit.id)
                    log != null && (log.isCompleted || log.completedCount >= habit.targetCount)
                }

                val scheduledDaysCount = (0..6).count { dayIdx ->
                    val dayDate = startOfWeek.plusDays(dayIdx.toLong())
                    habit.isScheduledForDayOfWeek(dayDate.dayOfWeek.value) && !dayDate.isAfter(today)
                }

                val completedDaysCount = (0..6).count { dayIdx ->
                    val dayDate = startOfWeek.plusDays(dayIdx.toLong())
                    habit.isScheduledForDayOfWeek(dayDate.dayOfWeek.value) && dayCompletions[dayIdx]
                }

                val habitRate = if (scheduledDaysCount > 0) {
                    completedDaysCount.toFloat() / scheduledDaysCount.toFloat()
                } else 0f

                val (currStreak, _) = calculateStreakSync(habit.id, today)

                HabitWeeklyPerformance(
                    habit = habit,
                    dayCompletions = dayCompletions,
                    completedDaysCount = completedDaysCount,
                    scheduledDaysCount = scheduledDaysCount,
                    weeklyRate = habitRate,
                    currentStreak = currStreak
                )
            }

            // Category Stats
            val categoryStatsMap = mutableMapOf<String, Pair<Int, Int>>() // CatName -> (Scheduled, Completed)
            habits.forEach { habit ->
                val cat = habit.category
                var sched = 0
                var comp = 0
                (0..6).forEach { dayIdx ->
                    val dayDate = startOfWeek.plusDays(dayIdx.toLong())
                    if (!dayDate.isAfter(today) && habit.isScheduledForDayOfWeek(dayDate.dayOfWeek.value)) {
                        sched++
                        val dayDateStr = dayDate.format(DATE_FORMATTER)
                        val log = logsByDateAndHabit[dayDateStr]?.get(habit.id)
                        if (log != null && (log.isCompleted || log.completedCount >= habit.targetCount)) {
                            comp++
                        }
                    }
                }
                val existing = categoryStatsMap[cat] ?: Pair(0, 0)
                categoryStatsMap[cat] = Pair(existing.first + sched, existing.second + comp)
            }

            val categoryStats = categoryStatsMap.map { (catName, pair) ->
                val catEnum = try { HabitCategory.valueOf(catName) } catch (e: Exception) { HabitCategory.CUSTOM }
                val rate = if (pair.first > 0) pair.second.toFloat() / pair.first.toFloat() else 0f
                CategoryWeeklyStat(
                    categoryName = catEnum.displayName,
                    colorHex = catEnum.colorHex,
                    totalScheduled = pair.first,
                    totalCompleted = pair.second,
                    completionRate = rate
                )
            }.sortedByDescending { it.completionRate }

            // Find best day
            val bestDay = dailyProgressList.filter { !it.isFuture && it.scheduledHabitsCount > 0 }
                .maxByOrNull { it.completionPercentage }

            // Find best streak habit
            val bestStreakHabit = habitPerformances.maxByOrNull { it.currentStreak }

            val consistencyScore = (overallRate * 100).toInt()

            val insightMessage = generateWeeklyInsight(overallRate, bestDay?.dayNameShort, habitPerformances.size, totalWeekCompleted)

            val weekLabel = "${startOfWeek.format(DISPLAY_DATE_FORMATTER)} – ${endOfWeek.format(DISPLAY_DATE_FORMATTER)}"

            WeeklyAnalyticsData(
                weekStartDateString = startString,
                weekEndDateString = endString,
                weekLabel = weekLabel,
                isCurrentWeek = isCurrentWeek,
                totalScheduled = totalWeekScheduled,
                totalCompleted = totalWeekCompleted,
                overallCompletionRate = overallRate,
                dailyProgressList = dailyProgressList,
                habitPerformances = habitPerformances,
                categoryStats = categoryStats,
                bestDayName = bestDay?.dayNameShort,
                bestStreakHabitName = bestStreakHabit?.habit?.name,
                bestStreakCount = bestStreakHabit?.currentStreak ?: 0,
                completionConsistencyScore = consistencyScore,
                keyInsightMessage = insightMessage
            )
        }.flowOn(Dispatchers.IO)
    }

    private fun generateWeeklyInsight(rate: Float, bestDay: String?, totalHabits: Int, completions: Int): String {
        return when {
            rate >= 0.85f -> "🔥 Outstanding discipline! You achieved ${(rate * 100).toInt()}% of your scheduled habits this week. Keep the momentum going!"
            rate >= 0.65f -> "✨ Solid consistency this week with $completions completed sessions. Your strongest performance was on ${bestDay ?: "mid-week"}!"
            rate >= 0.40f -> "🌱 Good progress building your habits. Try setting consistent morning reminders to lock in your daily routines."
            completions > 0 -> "💪 Every small step counts! You completed $completions habits. Focus on 1 or 2 core habits to build a lasting streak."
            else -> "🎯 Ready to crush your goals? Start today by checking off your first habit!"
        }
    }

    private fun calculateStreakSync(habitId: Long, asOfDate: LocalDate): Pair<Int, Int> {
        val allLogs = try {
            habitDao.getLogsForHabitSync(habitId).associateBy { it.dateString }
        } catch (e: Exception) {
            emptyMap()
        }

        var currentStreak = 0
        var checkDate = asOfDate

        // If today isn't completed yet, streak might be from yesterday
        val todayLog = allLogs[asOfDate.format(DATE_FORMATTER)]
        if (todayLog != null && todayLog.isCompleted) {
            currentStreak++
            checkDate = checkDate.minusDays(1)
        } else {
            // Check yesterday
            val yesterday = asOfDate.minusDays(1)
            val yesterdayLog = allLogs[yesterday.format(DATE_FORMATTER)]
            if (yesterdayLog != null && yesterdayLog.isCompleted) {
                checkDate = yesterday
            } else {
                checkDate = asOfDate.minusDays(100) // broken
            }
        }

        while (true) {
            val log = allLogs[checkDate.format(DATE_FORMATTER)]
            if (log != null && log.isCompleted) {
                currentStreak++
                checkDate = checkDate.minusDays(1)
            } else {
                break
            }
        }

        // Best streak calculation
        var maxStreak = currentStreak
        var tempStreak = 0
        val sortedDates = allLogs.filter { it.value.isCompleted }.keys.sorted()
        var prevDate: LocalDate? = null
        for (dateStr in sortedDates) {
            val date = LocalDate.parse(dateStr, DATE_FORMATTER)
            if (prevDate != null && ChronoUnit.DAYS.between(prevDate, date) == 1L) {
                tempStreak++
            } else {
                tempStreak = 1
            }
            if (tempStreak > maxStreak) {
                maxStreak = tempStreak
            }
            prevDate = date
        }

        return Pair(currentStreak, maxStreak)
    }

    private fun calculateTotalCompletionsSync(habitId: Long): Int {
        return try {
            habitDao.getLogsForHabitSync(habitId).count { it.isCompleted }
        } catch (e: Exception) {
            0
        }
    }

    private fun calculatePast7DaysRateSync(habit: HabitEntity, asOfDate: LocalDate): Float {
        var scheduled = 0
        var completed = 0
        for (i in 0..6) {
            val d = asOfDate.minusDays(i.toLong())
            if (habit.isScheduledForDayOfWeek(d.dayOfWeek.value)) {
                scheduled++
                val log = habitDao.getLogForHabitAndDateSync(habit.id, d.format(DATE_FORMATTER))
                if (log != null && log.isCompleted) {
                    completed++
                }
            }
        }
        return if (scheduled > 0) completed.toFloat() / scheduled.toFloat() else 0f
    }

    suspend fun seedInitialHabitsIfEmpty() = withContext(Dispatchers.IO) {
        val count = habitDao.getAllHabits()
        // We check if empty by querying
        val list = habitDao.getHabitsWithReminders() // or direct query
        // Let's seed 4 starter habits with realistic logs for the past 7 days so analytics immediately looks awesome
        val active = habitDao.getLogsForDateSync(LocalDate.now().format(DATE_FORMATTER))
        // Let's query if habits table has any records
        val all = habitDao.getHabitById(1)
        if (all == null) {
            val habit1 = HabitEntity(
                name = "Morning Hydration",
                description = "Drink 8 glasses of fresh water throughout the day",
                category = HabitCategory.HEALTH.name,
                colorHex = 0xFF6750A4,
                iconName = "water",
                targetDaysMask = 127,
                targetCount = 8,
                unit = "glasses",
                isReminderEnabled = true,
                reminderHour = 8,
                reminderMinute = 30,
                reminderText = "💧 Start your morning with a glass of water!"
            )
            val id1 = habitDao.insertHabit(habit1)

            val habit2 = HabitEntity(
                name = "Mindful Meditation",
                description = "15 minutes of calm breathing & mindfulness",
                category = HabitCategory.MINDFULNESS.name,
                colorHex = 0xFF006A4E,
                iconName = "meditation",
                targetDaysMask = 127,
                targetCount = 15,
                unit = "mins",
                isReminderEnabled = true,
                reminderHour = 7,
                reminderMinute = 45,
                reminderText = "🧘 Take a deep breath and center your mind."
            )
            val id2 = habitDao.insertHabit(habit2)

            val habit3 = HabitEntity(
                name = "Daily Reading",
                description = "Read 20 pages of non-fiction or literature",
                category = HabitCategory.LEARNING.name,
                colorHex = 0xFFB3261E,
                iconName = "book",
                targetDaysMask = 127,
                targetCount = 20,
                unit = "pages",
                isReminderEnabled = true,
                reminderHour = 21,
                reminderMinute = 0,
                reminderText = "📖 Wind down your evening with some great reading."
            )
            val id3 = habitDao.insertHabit(habit3)

            val habit4 = HabitEntity(
                name = "Cardio & Workout",
                description = "30 minutes run, cycling or strength training",
                category = HabitCategory.FITNESS.name,
                colorHex = 0xFF006874,
                iconName = "run",
                targetDaysMask = 62, // Mon-Fri
                targetCount = 30,
                unit = "mins",
                isReminderEnabled = true,
                reminderHour = 17,
                reminderMinute = 30,
                reminderText = "🏃 Time to get active and boost your energy!"
            )
            val id4 = habitDao.insertHabit(habit4)

            // Seed past logs for previous 6 days to give immediate realistic weekly analytics
            val today = LocalDate.now()
            for (daysAgo in 1..6) {
                val d = today.minusDays(daysAgo.toLong())
                val dStr = d.format(DATE_FORMATTER)

                // Habit 1: consistently completed
                habitDao.insertOrUpdateLog(
                    HabitLogEntity(habitId = id1, dateString = dStr, completedCount = 8, isCompleted = true)
                )

                // Habit 2: completed on most days
                if (daysAgo != 3) {
                    habitDao.insertOrUpdateLog(
                        HabitLogEntity(habitId = id2, dateString = dStr, completedCount = 15, isCompleted = true)
                    )
                }

                // Habit 3: completed 4 of 6 days
                if (daysAgo % 2 == 0 || daysAgo == 1) {
                    habitDao.insertOrUpdateLog(
                        HabitLogEntity(habitId = id3, dateString = dStr, completedCount = 20, isCompleted = true)
                    )
                }

                // Habit 4: completed on weekdays
                if (d.dayOfWeek.value in 1..5 && daysAgo != 4) {
                    habitDao.insertOrUpdateLog(
                        HabitLogEntity(habitId = id4, dateString = dStr, completedCount = 30, isCompleted = true)
                    )
                }
            }

            // Also mark 2 habits completed today for instant gratification
            val todayStr = today.format(DATE_FORMATTER)
            habitDao.insertOrUpdateLog(
                HabitLogEntity(habitId = id1, dateString = todayStr, completedCount = 4, isCompleted = false)
            )
            habitDao.insertOrUpdateLog(
                HabitLogEntity(habitId = id2, dateString = todayStr, completedCount = 15, isCompleted = true)
            )
        }
    }

    companion object {
        val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        val DISPLAY_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d")
    }
}
