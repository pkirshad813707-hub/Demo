package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.HabitRepository
import com.example.notification.HabitNotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class HabitApp : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var repository: HabitRepository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this

        database = AppDatabase.getDatabase(this)
        repository = HabitRepository(database.habitDao())

        HabitNotificationHelper.createNotificationChannel(this)

        // Seed initial habits if database is empty & schedule existing reminders
        CoroutineScope(Dispatchers.IO).launch {
            repository.seedInitialHabitsIfEmpty()
            val habitsWithReminders = repository.getHabitsWithReminders()
            for (habit in habitsWithReminders) {
                HabitNotificationHelper.scheduleHabitReminder(this@HabitApp, habit)
            }
        }
    }

    companion object {
        lateinit var instance: HabitApp
            private set
    }
}
