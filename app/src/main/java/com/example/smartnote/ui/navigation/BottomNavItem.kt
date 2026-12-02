package com.example.smartnote.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector

data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

val bottomNavItems = listOf(
    BottomNavItem(Routes.HOME, "Home", Icons.Outlined.Home),
    BottomNavItem(Routes.NOTES, "Ghi chú", Icons.Outlined.Description),
    BottomNavItem(Routes.SEARCH, "Tìm", Icons.Outlined.Search),
    BottomNavItem(Routes.CATEGORIES, "Danh mục", Icons.Outlined.Category),
    BottomNavItem(Routes.SETTINGS, "Cài đặt", Icons.Outlined.Settings)
)