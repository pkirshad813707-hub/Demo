package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.data.AppDatabase
import com.example.data.HabitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class HabitActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_MARK_COMPLETE) {
            val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
            val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)

            if (notificationId != -1) {
                NotificationManagerCompat.from(context).cancel(notificationId)
            }

            if (habitId > 0) {
                CoroutineScope(Dispatchers.IO).launch {
                    val db = AppDatabase.getDatabase(context)
                    val repo = HabitRepository(db.habitDao())
                    val todayStr = LocalDate.now().format(HabitRepository.DATE_FORMATTER)
                    repo.toggleHabitCompletion(habitId, todayStr)
                }
            }
        }
    }

    companion object {
        const val ACTION_MARK_COMPLETE = "com.example.ACTION_MARK_COMPLETE"
        const val EXTRA_HABIT_ID = "extra_habit_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
