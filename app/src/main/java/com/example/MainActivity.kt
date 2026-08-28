package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.HabitCategory
import com.example.model.HabitWithProgress
import com.example.ui.HabitViewModel
import com.example.ui.components.AddEditHabitDialog
import com.example.ui.components.DateStrip
import com.example.ui.components.HabitCard
import com.example.ui.components.HabitDetailSheet
import com.example.ui.components.NotificationSettingsDialog
import com.example.ui.components.WeeklyAnalyticsScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {

    private val viewModel: HabitViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                HabitTrackerMainApp(viewModel = viewModel)
            }
        }
    }
}

enum class NavigationTab(val title: String) {
    DAILY("Daily Habits"),
    ANALYTICS("Weekly Progress"),
    REMINDERS("Notifications")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitTrackerMainApp(viewModel: HabitViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val habitsWithProgress by viewModel.habitsForSelectedDate.collectAsStateWithLifecycle()
    val selectedCategoryFilter by viewModel.selectedCategoryFilter.collectAsStateWithLifecycle()
    val weeklyAnalyticsData by viewModel.weeklyAnalytics.collectAsStateWithLifecycle()

    val isAddEditOpen by viewModel.isAddEditSheetOpen.collectAsStateWithLifecycle()
    val editingHabit by viewModel.editingHabit.collectAsStateWithLifecycle()
    val detailHabit by viewModel.detailHabit.collectAsStateWithLifecycle()
    val isNotificationSettingsOpen by viewModel.isNotificationSettingsOpen.collectAsStateWithLifecycle()

    // Handle snackbar messages
    LaunchedEffect(Unit) {
        viewModel.snackbarEvent.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            HabitTopBar(
                selectedTab = selectedTab,
                selectedDate = selectedDate,
                onOpenNotificationSettings = { viewModel.openNotificationSettings() }
            )
        },
        bottomBar = {
            HabitBottomNavigationBar(
                selectedTab = selectedTab,
                onTabSelected = { selectedTab = it }
            )
        },
        floatingActionButton = {
            if (selectedTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = { viewModel.openAddHabit() },
                    icon = { Icon(Icons.Default.Add, contentDescription = "Add Habit") },
                    text = { Text("New Habit", fontWeight = FontWeight.Bold) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_habit_fab")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> {
                    DailyHabitsScreen(
                        selectedDate = selectedDate,
                        habits = habitsWithProgress,
                        selectedCategory = selectedCategoryFilter,
                        onDateSelected = { viewModel.selectDate(it) },
                        onCategorySelected = { viewModel.setCategoryFilter(it) },
                        onToggleHabit = { viewModel.toggleHabitCompletion(it) },
                        onIncrementProgress = { viewModel.incrementHabitProgress(it) },
                        onDecrementProgress = { viewModel.decrementHabitProgress(it) },
                        onHabitClick = { viewModel.openHabitDetail(it) },
                        onAddNewHabit = { viewModel.openAddHabit() }
                    )
                }
                1 -> {
                    WeeklyAnalyticsScreen(
                        analyticsData = weeklyAnalyticsData,
                        onNavigateWeek = { viewModel.navigateAnalyticsWeek(it) },
                        onResetToCurrentWeek = { viewModel.resetAnalyticsWeekToCurrent() }
                    )
                }
                2 -> {
                    NotificationsTabScreen(
                        onOpenSettings = { viewModel.openNotificationSettings() },
                        onSendTestReminder = { title, msg -> viewModel.sendTestNotification(title, msg) }
                    )
                }
            }
        }
    }

    // Add / Edit Habit Sheet
    if (isAddEditOpen) {
        AddEditHabitDialog(
            habitToEdit = editingHabit,
            onDismiss = { viewModel.closeAddEdit() },
            onSave = { name, desc, cat, color, icon, days, count, unit, remEnabled, remH, remM, remText ->
                viewModel.saveHabit(name, desc, cat, color, icon, days, count, unit, remEnabled, remH, remM, remText)
            }
        )
    }

    // Detail Sheet
    detailHabit?.let { item ->
        HabitDetailSheet(
            habitWithProgress = item,
            onDismiss = { viewModel.closeHabitDetail() },
            onEdit = {
                viewModel.closeHabitDetail()
                viewModel.openEditHabit(item.habit)
            },
            onDelete = {
                viewModel.deleteHabit(item.habit.id)
            },
            onSendTestReminder = {
                viewModel.sendTestNotification(
                    "⏰ ${item.habit.name} Reminder",
                    item.habit.reminderText.ifBlank { "Time to check in on ${item.habit.name}!" }
                )
            }
        )
    }

    // Notification Settings Dialog
    if (isNotificationSettingsOpen) {
        NotificationSettingsDialog(
            onDismiss = { viewModel.closeNotificationSettings() },
            onSendTestNotification = { title, msg -> viewModel.sendTestNotification(title, msg) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitTopBar(
    selectedTab: Int,
    selectedDate: LocalDate,
    onOpenNotificationSettings: () -> Unit
) {
    TopAppBar(
        title = {
            Column {
                Text(
                    text = when (selectedTab) {
                        0 -> "Habit Tracker"
                        1 -> "Weekly Analytics"
                        else -> "Notification Alerts"
                    },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (selectedTab == 0) {
                    val dateFormatted = selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMMM d"))
                    Text(
                        text = dateFormatted,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        actions = {
            IconButton(
                onClick = onOpenNotificationSettings,
                modifier = Modifier.testTag("top_bar_notification_icon")
            ) {
                Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = "Notification Settings",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
        )
    )
}

@Composable
fun HabitBottomNavigationBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("bottom_nav_bar")
    ) {
        NavigationBarItem(
            selected = selectedTab == 0,
            onClick = { onTabSelected(0) },
            icon = {
                Icon(
                    imageVector = if (selectedTab == 0) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                    contentDescription = "Daily Habits"
                )
            },
            label = { Text("Daily Habits", style = MaterialTheme.typography.labelSmall) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer
            ),
            modifier = Modifier.testTag("tab_daily")
        )

        NavigationBarItem(
            selected = selectedTab == 1,
            onClick = { onTabSelected(1) },
            icon = {
                Icon(
                    imageVector = if (selectedTab == 1) Icons.Filled.BarChart else Icons.Outlined.BarChart,
                    contentDescription = "Weekly Progress"
                )
            },
            label = { Text("Weekly Analytics", style = MaterialTheme.typography.labelSmall) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer
            ),
            modifier = Modifier.testTag("tab_analytics")
        )

        NavigationBarItem(
            selected = selectedTab == 2,
            onClick = { onTabSelected(2) },
            icon = {
                Icon(
                    imageVector = if (selectedTab == 2) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                    contentDescription = "Notifications"
                )
            },
            label = { Text("Reminders", style = MaterialTheme.typography.labelSmall) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer
            ),
            modifier = Modifier.testTag("tab_reminders")
        )
    }
}

@Composable
fun DailyHabitsScreen(
    selectedDate: LocalDate,
    habits: List<HabitWithProgress>,
    selectedCategory: String?,
    onDateSelected: (LocalDate) -> Unit,
    onCategorySelected: (String?) -> Unit,
    onToggleHabit: (Long) -> Unit,
    onIncrementProgress: (Long) -> Unit,
    onDecrementProgress: (Long) -> Unit,
    onHabitClick: (HabitWithProgress) -> Unit,
    onAddNewHabit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val completedCount = habits.count { it.isCompletedToday }
    val totalCount = habits.size
    val completionRatio = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("daily_habits_list"),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Date Strip
        item {
            DateStrip(
                selectedDate = selectedDate,
                onDateSelected = onDateSelected
            )
        }

        // Daily Progress Banner Card
        item {
            PaddingBox {
                DailyProgressHeaderCard(
                    completedCount = completedCount,
                    totalCount = totalCount,
                    completionRatio = completionRatio,
                    selectedDate = selectedDate
                )
            }
        }

        // Category Filter Chips
        item {
            CategoryFilterBar(
                selectedCategory = selectedCategory,
                onCategorySelected = onCategorySelected
            )
        }

        // Habits List
        if (habits.isEmpty()) {
            item {
                EmptyHabitsPlaceholder(onAddNewHabit = onAddNewHabit)
            }
        } else {
            items(habits, key = { it.habit.id }) { item ->
                PaddingBox {
                    HabitCard(
                        habitWithProgress = item,
                        onToggleComplete = { onToggleHabit(item.habit.id) },
                        onIncrementProgress = { onIncrementProgress(item.habit.id) },
                        onDecrementProgress = { onDecrementProgress(item.habit.id) },
                        onClick = { onHabitClick(item) }
                    )
                }
            }
        }
    }
}

@Composable
fun PaddingBox(content: @Composable () -> Unit) {
    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
        content()
    }
}

@Composable
fun DailyProgressHeaderCard(
    completedCount: Int,
    totalCount: Int,
    completionRatio: Float,
    selectedDate: LocalDate
) {
    val isToday = selectedDate == LocalDate.now()

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(18.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isToday) "Today's Focus" else "Habits Overview",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (totalCount == 0) "No habits scheduled"
                    else if (completedCount == totalCount && totalCount > 0) "🎉 All done! Perfect day completed!"
                    else "$completedCount of $totalCount habits completed",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 12.dp)
            ) {
                Text(
                    text = "${(completionRatio * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun CategoryFilterBar(
    selectedCategory: String?,
    onCategorySelected: (String?) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { onCategorySelected(null) },
                label = { Text("All") },
                modifier = Modifier.testTag("filter_chip_all")
            )
        }

        items(HabitCategory.values()) { cat ->
            FilterChip(
                selected = selectedCategory == cat.name,
                onClick = { onCategorySelected(cat.name) },
                label = { Text(cat.displayName.substringBefore(" &")) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(cat.colorHex).copy(alpha = 0.2f),
                    selectedLabelColor = Color(cat.colorHex)
                ),
                modifier = Modifier.testTag("filter_chip_${cat.name}")
            )
        }
    }
}

@Composable
fun EmptyHabitsPlaceholder(onAddNewHabit: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 40.dp, bottom = 40.dp, start = 24.dp, end = 24.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Icon(
                imageVector = Icons.Default.TaskAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "No Habits Found",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Build good habits and track your daily consistency with reminders.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        FloatingActionButton(
            onClick = onAddNewHabit,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(imageVector = Icons.Default.Add, contentDescription = "Add Habit")
        }
    }
}

@Composable
fun NotificationsTabScreen(
    onOpenSettings: () -> Unit,
    onSendTestReminder: (String, String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("notifications_tab_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Daily Habit Reminders",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Never miss a streak with smart push alerts",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Reminders are scheduled for each individual habit at your selected time. When notifications arrive, you can also mark them complete directly from the notification tray.",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    ExtendedFloatingActionButton(
                        onClick = onOpenSettings,
                        icon = { Icon(Icons.Default.Notifications, contentDescription = null) },
                        text = { Text("Configure & Test Alerts") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.fillMaxWidth().testTag("open_alert_settings_button")
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Quick Test Push Notifications",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSendTestReminder(
                                    "💧 Morning Hydration Reminder",
                                    "Time to drink a fresh glass of water and stay energized!"
                                )
                            }
                            .testTag("sample_water_reminder")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text(
                                text = "💧",
                                fontSize = 24.sp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Send Hydration Reminder",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Tap to trigger instant reminder banner",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSendTestReminder(
                                    "🧘 Mindful Breathing Reminder",
                                    "Center your thoughts with 15 minutes of mindfulness."
                                )
                            }
                            .testTag("sample_meditation_reminder")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text(
                                text = "🧘",
                                fontSize = 24.sp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Send Mindfulness Reminder",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Tap to trigger instant reminder banner",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
