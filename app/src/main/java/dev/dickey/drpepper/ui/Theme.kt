package dev.dickey.drpepper.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import dev.dickey.drpepper.data.ThemeMode

/** Accent picker, in order. Dr Pepper red (#A6192E) is the default for this app. */
val Accents = linkedMapOf(
    "Dr Pepper" to Color(0xFFA6192E),
    "Gold" to Color(0xFFE9B949),
    "Orange" to Color(0xFFF08A4B),
    "Red" to Color(0xFFE5646E),
    "Pink" to Color(0xFFE883B5),
    "Purple" to Color(0xFFA98BFF),
    "Blue" to Color(0xFF5B9BF5),
    "Teal" to Color(0xFF3CC4B5),
    "Green" to Color(0xFF6CC56F)
)

private fun scheme(dark: Boolean, accent: Color): androidx.compose.material3.ColorScheme {
    // Dark red needs white text; the bright accents keep black.
    val onAccent = if (accent == Color(0xFFA6192E)) Color.White else Color.Black
    return if (dark) darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = Color(0xFF141414),
        onPrimaryContainer = Color(0xFFF2F2F2),
        background = Color(0xFF000000),
        onBackground = Color(0xFFF2F2F2),
        surface = Color(0xFF0E0E0E),
        onSurface = Color(0xFFF2F2F2),
        surfaceVariant = Color(0xFF141414),
        onSurfaceVariant = Color(0xFFA6A6A6),
        outline = Color(0xFF1A1A1A)
    ) else lightColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = Color(0xFFFFF3D6),
        onPrimaryContainer = Color(0xFF161616),
        background = Color(0xFFF1F1EE),
        onBackground = Color(0xFF161616),
        surface = Color(0xFFF9F9F7),
        onSurface = Color(0xFF161616),
        surfaceVariant = Color(0xFFFFFFFF),
        onSurfaceVariant = Color(0xFF575757),
        outline = Color(0xFFE4E4E0)
    )
}

@Composable
fun PepperTheme(mode: ThemeMode = ThemeMode.DARK, accentName: String = "Dr Pepper", content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(colorScheme = scheme(dark, Accents[accentName] ?: Accents.getValue("Dr Pepper")), content = content)
}