package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.HabitApp
import com.example.data.HabitRepository
import com.example.model.HabitEntity
import com.example.model.HabitWithProgress
import com.example.model.WeeklyAnalyticsData
import com.example.notification.HabitNotificationHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

@OptIn(ExperimentalCoroutinesApi::class)
class HabitViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: HabitRepository = (application as HabitApp).repository

    // Current active tracking date
    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    // Filter by Category
    private val _selectedCategoryFilter = MutableStateFlow<String?>(null)
    val selectedCategoryFilter: StateFlow<String?> = _selectedCategoryFilter.asStateFlow()

    // Week start for Weekly Analytics
    private val _selectedAnalyticsWeekStart = MutableStateFlow(
        LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    )
    val selectedAnalyticsWeekStart: StateFlow<LocalDate> = _selectedAnalyticsWeekStart.asStateFlow()

    // Dialog & Sheet States
    private val _isAddEditSheetOpen = MutableStateFlow(false)
    val isAddEditSheetOpen: StateFlow<Boolean> = _isAddEditSheetOpen.asStateFlow()

    private val _editingHabit = MutableStateFlow<HabitEntity?>(null)
    val editingHabit: StateFlow<HabitEntity?> = _editingHabit.asStateFlow()

    private val _detailHabit = MutableStateFlow<HabitWithProgress?>(null)
    val detailHabit: StateFlow<HabitWithProgress?> = _detailHabit.asStateFlow()

    private val _isNotificationSettingsOpen = MutableStateFlow(false)
    val isNotificationSettingsOpen: StateFlow<Boolean> = _isNotificationSettingsOpen.asStateFlow()

    // Snackbar events
    private val _snackbarEvent = MutableSharedFlow<String>()
    val snackbarEvent = _snackbarEvent.asSharedFlow()

    // Active habits with progress for selected date
    val habitsForSelectedDate: StateFlow<List<HabitWithProgress>> = combine(
        _selectedDate.flatMapLatest { date ->
            val dateStr = date.format(HabitRepository.DATE_FORMATTER)
            repository.getHabitWithProgressForDate(dateStr)
        },
        _selectedCategoryFilter
    ) { habitList, categoryFilter ->
        val dayOfWeekIndex = _selectedDate.value.dayOfWeek.value
        val filtered = if (categoryFilter == null) habitList else habitList.filter { it.habit.category == categoryFilter }
        // Prioritize habits scheduled for today
        filtered.sortedWith(
            compareByDescending<HabitWithProgress> { it.habit.isScheduledForDayOfWeek(dayOfWeekIndex) }
                .thenBy { it.isCompletedToday }
                .thenBy { it.habit.name }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Weekly Analytics Flow
    val weeklyAnalytics: StateFlow<WeeklyAnalyticsData?> = _selectedAnalyticsWeekStart
        .flatMapLatest { weekStart ->
            repository.getWeeklyAnalytics(weekStart)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun setCategoryFilter(category: String?) {
        _selectedCategoryFilter.value = category
    }

    fun navigateAnalyticsWeek(weeksOffset: Long) {
        _selectedAnalyticsWeekStart.value = _selectedAnalyticsWeekStart.value.plusWeeks(weeksOffset)
    }

    fun resetAnalyticsWeekToCurrent() {
        _selectedAnalyticsWeekStart.value = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }

    fun toggleHabitCompletion(habitId: Long) {
        viewModelScope.launch {
            val dateStr = _selectedDate.value.format(HabitRepository.DATE_FORMATTER)
            repository.toggleHabitCompletion(habitId, dateStr)
        }
    }

    fun incrementHabitProgress(habitId: Long) {
        viewModelScope.launch {
            val dateStr = _selectedDate.value.format(HabitRepository.DATE_FORMATTER)
            repository.incrementHabitProgress(habitId, dateStr)
        }
    }

    fun decrementHabitProgress(habitId: Long) {
        viewModelScope.launch {
            val dateStr = _selectedDate.value.format(HabitRepository.DATE_FORMATTER)
            repository.decrementHabitProgress(habitId, dateStr)
        }
    }

    fun openAddHabit() {
        _editingHabit.value = null
        _isAddEditSheetOpen.value = true
    }

    fun openEditHabit(habit: HabitEntity) {
        _editingHabit.value = habit
        _isAddEditSheetOpen.value = true
    }

    fun closeAddEdit() {
        _editingHabit.value = null
        _isAddEditSheetOpen.value = false
    }

    fun openHabitDetail(item: HabitWithProgress) {
        _detailHabit.value = item
    }

    fun closeHabitDetail() {
        _detailHabit.value = null
    }

    fun openNotificationSettings() {
        _isNotificationSettingsOpen.value = true
    }

    fun closeNotificationSettings() {
        _isNotificationSettingsOpen.value = false
    }

    fun saveHabit(
        name: String,
        description: String,
        category: String,
        colorHex: Long,
        iconName: String,
        targetDaysMask: Int,
        targetCount: Int,
        unit: String,
        isReminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int,
        reminderText: String
    ) {
        viewModelScope.launch {
            val editing = _editingHabit.value
            val context = getApplication<Application>()

            if (editing != null) {
                val updated = editing.copy(
                    name = name,
                    description = description,
                    category = category,
                    colorHex = colorHex,
                    iconName = iconName,
                    targetDaysMask = targetDaysMask,
                    targetCount = targetCount,
                    unit = unit,
                    isReminderEnabled = isReminderEnabled,
                    reminderHour = reminderHour,
                    reminderMinute = reminderMinute,
                    reminderText = reminderText
                )
                repository.updateHabit(updated)
                HabitNotificationHelper.scheduleHabitReminder(context, updated)
                _snackbarEvent.emit("Habit updated successfully")
            } else {
                val newHabit = HabitEntity(
                    name = name,
                    description = description,
                    category = category,
                    colorHex = colorHex,
                    iconName = iconName,
                    targetDaysMask = targetDaysMask,
                    targetCount = targetCount,
                    unit = unit,
                    isReminderEnabled = isReminderEnabled,
                    reminderHour = reminderHour,
                    reminderMinute = reminderMinute,
                    reminderText = reminderText
                )
                val id = repository.insertHabit(newHabit)
                val insertedWithId = newHabit.copy(id = id)
                HabitNotificationHelper.scheduleHabitReminder(context, insertedWithId)
                _snackbarEvent.emit("New habit created")
            }
            closeAddEdit()
        }
    }

    fun deleteHabit(habitId: Long) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            HabitNotificationHelper.cancelHabitReminder(context, habitId)
            repository.deleteHabit(habitId)
            closeHabitDetail()
            closeAddEdit()
            _snackbarEvent.emit("Habit deleted")
        }
    }

    fun sendTestNotification(title: String? = null, message: String? = null) {
        val context = getApplication<Application>()
        HabitNotificationHelper.sendImmediateTestReminder(
            context = context,
            title = title ?: "🌟 Daily Habit Reminder",
            message = message ?: "Time to check in on your habits and keep your streak alive! 🎯"
        )
        viewModelScope.launch {
            _snackbarEvent.emit("Test notification sent!")
        }
    }
}
