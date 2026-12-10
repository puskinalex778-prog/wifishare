package com.glasswidgets.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.glasswidgets.app.data.ResolvedGlassColors

@Composable
fun GlassWidgetsTheme(
    colors: ResolvedGlassColors,
    content: @Composable () -> Unit
) {
    val accent = Color(colors.accentArgb)
    val secondary = Color(colors.secondaryArgb)
    val darkSurface = Color(0xFF0A0A12)

    val scheme = darkColorScheme(
        primary = accent,
        onPrimary = Color(0xFF0A0A12),
        secondary = secondary,
        onSecondary = Color(0xFF0A0A12),
        background = darkSurface,
        onBackground = Color(0xFFF8FAFC),
        surface = Color(0xFF131320),
        onSurface = Color(0xFFF8FAFC),
        surfaceVariant = Color(0xFF1B1B2E),
        onSurfaceVariant = Color(0xFFCBD5E1),
        outline = accent.copy(alpha = 0.35f)
    )

    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}
