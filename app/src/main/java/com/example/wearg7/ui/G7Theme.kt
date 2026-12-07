package com.example.wearg7.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material.Colors
import androidx.wear.compose.material.MaterialTheme

@Composable
fun G7Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colors = Colors(
            primary = Color(0xFFE8EDF2),
            primaryVariant = Color(0xFFCDD5DD),
            secondary = Color(0xFF8FB7FF),
            secondaryVariant = Color(0xFF6C98E8),
            background = Color(0xFF0B0D10),
            surface = Color(0xFF171B21),
            error = Color(0xFFFF7B72),
            onPrimary = Color(0xFF111418),
            onSecondary = Color(0xFF08111F),
            onBackground = Color(0xFFF5F7FA),
            onSurface = Color(0xFFF5F7FA),
            onSurfaceVariant = Color(0xFFB7BEC8),
            onError = Color(0xFF220807),
        ),
        content = content,
    )
}
