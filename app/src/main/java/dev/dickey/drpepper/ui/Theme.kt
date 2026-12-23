package dev.dickey.drpepper.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Bubble fizz: dark cola, glowing cherry red, frosted cards. Dark only by design.
val FizzBg = Color(0xFF0A0608)
val FizzPanel = Color(0xFF171016)
val FizzCard = Color(0x0DFFFFFF)      // white 5%
val FizzLine = Color(0x1AFFFFFF)      // white 10%
val FizzText = Color(0xFFF4EEF0)
val FizzMuted = Color(0xFF9C8B91)
val FizzLabel = Color(0xFFC98F9C)
val FizzRed = Color(0xFFD31145)      // official Dr Pepper cherry
val FizzRedDeep = Color(0xFF8C002A)  // official Dr Pepper maroon
val FizzBarLow = Color(0xFF5A1220)

@Composable
fun PepperTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = FizzRed,
            onPrimary = Color.White,
            primaryContainer = Color(0xFF2A151B),
            onPrimaryContainer = FizzText,
            background = FizzBg,
            onBackground = FizzText,
            surface = FizzBg,
            onSurface = FizzText,
            surfaceVariant = FizzPanel,
            onSurfaceVariant = FizzMuted,
            outline = FizzLine
        ),
        content = content
    )
}