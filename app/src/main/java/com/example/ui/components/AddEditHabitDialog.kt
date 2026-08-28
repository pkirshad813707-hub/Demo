package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.HabitCategory
import com.example.model.HabitEntity

val habitColors = listOf(
    0xFF6750A4, // Royal Violet
    0xFF006874, // Deep Teal
    0xFF006A4E, // Emerald Spruce
    0xFF5A5D8B, // Slate Indigo
    0xFFB3261E, // Rose Red
    0xFF4A58A9, // Classic Blue
    0xFF386A20, // Forest Green
    0xFF7D5260, // Mulberry
    0xFF705B2E  // Warm Ochre
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditHabitDialog(
    habitToEdit: HabitEntity?,
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(habitToEdit) { mutableStateOf(habitToEdit?.name ?: "") }
    var description by remember(habitToEdit) { mutableStateOf(habitToEdit?.description ?: "") }
    var selectedCategory by remember(habitToEdit) {
        mutableStateOf(
            try {
                HabitCategory.valueOf(habitToEdit?.category ?: HabitCategory.HEALTH.name)
            } catch (e: Exception) {
                HabitCategory.HEALTH
            }
        )
    }
    var selectedColorHex by remember(habitToEdit) { mutableLongStateOf(habitToEdit?.colorHex ?: 0xFF6750A4) }
    var selectedIconName by remember(habitToEdit) { mutableStateOf(habitToEdit?.iconName ?: "water") }
    var targetDaysMask by remember(habitToEdit) { mutableIntStateOf(habitToEdit?.targetDaysMask ?: 127) }
    var targetCount by remember(habitToEdit) { mutableIntStateOf(habitToEdit?.targetCount ?: 1) }
    var unit by remember(habitToEdit) { mutableStateOf(habitToEdit?.unit ?: "times") }
    var isReminderEnabled by remember(habitToEdit) { mutableStateOf(habitToEdit?.isReminderEnabled ?: false) }
    var reminderHour by remember(habitToEdit) { mutableIntStateOf(habitToEdit?.reminderHour ?: 8) }
    var reminderMinute by remember(habitToEdit) { mutableIntStateOf(habitToEdit?.reminderMinute ?: 30) }
    var reminderText by remember(habitToEdit) { mutableStateOf(habitToEdit?.reminderText ?: "") }

    var isError by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("add_edit_habit_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (habitToEdit == null) "New Daily Habit" else "Edit Habit",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_sheet_button")) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Habit Name Input
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    if (it.isNotBlank()) isError = false
                },
                label = { Text("Habit Title *") },
                placeholder = { Text("e.g. Drink 2L Water, Read 20 pages...") },
                isError = isError,
                supportingText = if (isError) {
                    { Text("Please enter a habit title") }
                } else null,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_name_input"),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Description / Cue Input
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Motivation or Cue (Optional)") },
                placeholder = { Text("e.g. Right after waking up, before morning coffee") },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("habit_desc_input"),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Category Selector
            Text(
                text = "Category",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HabitCategory.values().forEach { category ->
                    val isSelected = selectedCategory == category
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedCategory = category
                            selectedColorHex = category.colorHex
                            selectedIconName = category.defaultIcon
                        },
                        label = { Text(category.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(category.colorHex).copy(alpha = 0.2f),
                            selectedLabelColor = Color(category.colorHex)
                        ),
                        modifier = Modifier.testTag("category_chip_${category.name}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Icon & Color Selection
            Text(
                text = "Icon & Theme Color",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Icons Row
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HabitIcons.iconList.forEach { (iconKey, iconVector) ->
                    val isSelected = selectedIconName == iconKey
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) Color(selectedColorHex).copy(alpha = 0.25f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                            .border(
                                width = if (isSelected) 2.dp else 0.dp,
                                color = if (isSelected) Color(selectedColorHex) else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedIconName = iconKey }
                            .testTag("icon_option_$iconKey")
                    ) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = iconKey,
                            tint = if (isSelected) Color(selectedColorHex) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Color Palette Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                habitColors.forEach { colorVal ->
                    val isSelected = selectedColorHex == colorVal
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(colorVal))
                            .clickable { selectedColorHex = colorVal }
                            .testTag("color_option_$colorVal")
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Target Frequency Days (Mon..Sun)
            Text(
                text = "Target Days",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            val dayNames = listOf("Mon" to 1, "Tue" to 2, "Wed" to 3, "Thu" to 4, "Fri" to 5, "Sat" to 6, "Sun" to 7)
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                dayNames.forEach { (name, dayNum) ->
                    val bit = 1 shl (dayNum - 1)
                    val isDaySelected = (targetDaysMask and bit) != 0

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (isDaySelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                            .clickable {
                                targetDaysMask = if (isDaySelected) {
                                    (targetDaysMask and bit.inv()).coerceAtLeast(1) // Keep at least one day
                                } else {
                                    targetDaysMask or bit
                                }
                            }
                            .testTag("target_day_$dayNum")
                    ) {
                        Text(
                            text = name.take(1),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isDaySelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Daily Target Count & Unit
            Text(
                text = "Daily Target",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Stepper
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    IconButton(
                        onClick = { if (targetCount > 1) targetCount-- },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Remove, contentDescription = "Decrease")
                    }
                    Text(
                        text = "$targetCount",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    IconButton(
                        onClick = { targetCount++ },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Increase")
                    }
                }

                // Quick Unit selector chips
                val units = listOf("times", "glasses", "pages", "mins", "km")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    units.forEach { u ->
                        FilterChip(
                            selected = unit == u,
                            onClick = { unit = u },
                            label = { Text(u, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("unit_chip_$u")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Notification Reminder Switch & Time Picker
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Daily Reminder",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Send push notification on scheduled days",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = isReminderEnabled,
                            onCheckedChange = { isReminderEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.primary,
                                checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("reminder_toggle_switch")
                        )
                    }

                    if (isReminderEnabled) {
                        Spacer(modifier = Modifier.height(14.dp))

                        // Time Selector Controls
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccessTime,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )

                            // Quick preset times
                            val presets = listOf(
                                "07:00 AM" to (7 to 0),
                                "08:30 AM" to (8 to 30),
                                "12:30 PM" to (12 to 30),
                                "06:00 PM" to (18 to 0),
                                "09:00 PM" to (21 to 0)
                            )

                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                presets.forEach { (label, timePair) ->
                                    val isSelectedTime = reminderHour == timePair.first && reminderMinute == timePair.second
                                    FilterChip(
                                        selected = isSelectedTime,
                                        onClick = {
                                            reminderHour = timePair.first
                                            reminderMinute = timePair.second
                                        },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = reminderText,
                            onValueChange = { reminderText = it },
                            label = { Text("Custom Reminder Prompt") },
                            placeholder = { Text("e.g. Time for your 20-page reading session! 📖") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reminder_prompt_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Action Buttons
            Button(
                onClick = {
                    if (name.isBlank()) {
                        isError = true
                        return@Button
                    }
                    onSave(
                        name.trim(),
                        description.trim(),
                        selectedCategory.name,
                        selectedColorHex,
                        selectedIconName,
                        targetDaysMask,
                        targetCount,
                        unit,
                        isReminderEnabled,
                        reminderHour,
                        reminderMinute,
                        reminderText.trim()
                    )
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_habit_button")
            ) {
                Text(
                    text = if (habitToEdit == null) "Create Habit" else "Save Changes",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
