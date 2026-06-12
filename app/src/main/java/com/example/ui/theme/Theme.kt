package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = NeonGreen,
    secondary = GlowingCyan,
    background = MidnightBlue,
    surface = SlateCharcoal,
    onPrimary = PureWhite,
    onBackground = PureWhite,
    onSurface = AshGray
)

private val LightColorScheme = DarkColorScheme // Force dark elegant theme

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force dark theme for glassmorphism
    dynamicColor: Boolean = false, // Disable dynamic colors
    content: @Composable () -> Unit,
) {
    val colorScheme = DarkColorScheme

    MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
