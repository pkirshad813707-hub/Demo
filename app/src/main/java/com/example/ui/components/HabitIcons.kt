package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

object HabitIcons {
    val iconList = listOf(
        "water" to Icons.Default.LocalDrink,
        "run" to Icons.Default.DirectionsRun,
        "meditation" to Icons.Default.SelfImprovement,
        "book" to Icons.Default.Book,
        "bolt" to Icons.Default.FlashOn,
        "bed" to Icons.Default.Bed,
        "food" to Icons.Default.Restaurant,
        "gym" to Icons.Default.FitnessCenter,
        "mind" to Icons.Default.Psychology,
        "heart" to Icons.Default.Favorite,
        "sun" to Icons.Default.WbSunny,
        "spa" to Icons.Default.Spa,
        "music" to Icons.Default.MusicNote,
        "check" to Icons.Default.CheckCircle,
        "star" to Icons.Default.Star
    )

    fun getIcon(name: String): ImageVector {
        return iconList.firstOrNull { it.first == name }?.second ?: Icons.Default.CheckCircle
    }
}
