package com.example.util

import androidx.compose.ui.graphics.Color

/**
 * Parses a hex color string (e.g. "#42E2FF") into a Compose Color.
 * Returns [fallback] if parsing fails.
 */
fun parseHexColor(hex: String, fallback: Color = Color.White): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (e: Exception) {
        fallback
    }
}
