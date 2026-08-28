package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Calendar

class HabitReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
        val habitName = intent.getStringExtra(EXTRA_HABIT_NAME) ?: "Habit Reminder"
        val reminderText = intent.getStringExtra(EXTRA_HABIT_TEXT) ?: "Time for $habitName!"
        val daysMask = intent.getIntExtra(EXTRA_HABIT_DAYS_MASK, 127)

        // Check if habit is scheduled for today
        val dayOfWeekToday = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        // Calendar.MONDAY is 2, SUNDAY is 1. Convert to 1..7 (Mon=1, Sun=7)
        val day1To7 = when (dayOfWeekToday) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }

        val bit = 1 shl (day1To7 - 1)
        val isScheduledToday = (daysMask and bit) != 0

        if (isScheduledToday) {
            HabitNotificationHelper.sendImmediateTestReminder(
                context = context,
                title = "⏰ Habit Time: $habitName",
                message = reminderText,
                habitId = habitId
            )
        }

        // Reschedule for next day
        if (habitId > 0) {
            CoroutineScope(Dispatchers.IO).launch {
                val db = AppDatabase.getDatabase(context)
                val habit = db.habitDao().getHabitById(habitId)
                if (habit != null && habit.isReminderEnabled && !habit.isArchived) {
                    HabitNotificationHelper.scheduleHabitReminder(context, habit)
                }
            }
        }
    }

    companion object {
        const val EXTRA_HABIT_ID = "extra_habit_id"
        const val EXTRA_HABIT_NAME = "extra_habit_name"
        const val EXTRA_HABIT_TEXT = "extra_habit_text"
        const val EXTRA_HABIT_DAYS_MASK = "extra_habit_days_mask"
    }
}
