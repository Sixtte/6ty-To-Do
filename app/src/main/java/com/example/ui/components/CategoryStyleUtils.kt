package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.graphics.toColorInt
import com.example.data.CategoryIconOption

fun categoryIconVector(option: CategoryIconOption): ImageVector = when (option) {
    CategoryIconOption.FOLDER -> Icons.Rounded.FolderOpen
    CategoryIconOption.WORK -> Icons.Rounded.Work
    CategoryIconOption.HOME -> Icons.Rounded.Home
    CategoryIconOption.FITNESS -> Icons.Rounded.FitnessCenter
    CategoryIconOption.SHOPPING -> Icons.Rounded.ShoppingCart
    CategoryIconOption.HEART -> Icons.Rounded.Favorite
    CategoryIconOption.STAR -> Icons.Rounded.Star
    CategoryIconOption.BOOK -> Icons.Rounded.Book
}

fun parseCategoryColor(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        Color(hex.toColorInt())
    } catch (_: Exception) {
        fallback
    }
}
