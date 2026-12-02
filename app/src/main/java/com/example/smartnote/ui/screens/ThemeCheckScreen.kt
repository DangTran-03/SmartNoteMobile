package com.example.smartnote.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.smartnote.ui.theme.LightBlue
import com.example.smartnote.ui.theme.Spacing

@Composable
fun ThemeCheckScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color.White, LightBlue)))
            .statusBarsPadding()
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md)
    ) {
        Text("Smart_note", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Your ideas, smarter and simpler.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text("Ghi chú mẫu", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Card nền trắng, bo góc, bóng nhẹ.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Button(
            onClick = {},
            modifier = Modifier.fillMaxWidth().height(Spacing.minTouchTarget),
            shape = MaterialTheme.shapes.small
        ) {
            Text("Nút chính", style = MaterialTheme.typography.labelLarge)
        }
    }
}