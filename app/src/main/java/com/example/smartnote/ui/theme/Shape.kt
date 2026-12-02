package com.example.smartnote.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),   // button, chip, ô nhập
    medium = RoundedCornerShape(16.dp),  // card
    large = RoundedCornerShape(18.dp)    // bottom sheet, dialog
)