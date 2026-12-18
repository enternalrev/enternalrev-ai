package ai.enternalrev.assistant.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8B7BFF),
    onPrimary = Color(0xFF0B0B12),
    primaryContainer = Color(0xFF2A2350),
    onPrimaryContainer = Color(0xFFE5E0FF),
    secondary = Color(0xFF22D3EE),
    onSecondary = Color(0xFF06252B),
    background = Color(0xFF0B0B12),
    onBackground = Color(0xFFE8E6F0),
    surface = Color(0xFF12121C),
    onSurface = Color(0xFFE8E6F0),
    surfaceVariant = Color(0xFF1D1D2B),
    onSurfaceVariant = Color(0xFFB9B6CC),
    outline = Color(0xFF3A3850),
    errorContainer = Color(0xFF5A1F2B),
    onErrorContainer = Color(0xFFFFDADB),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF5B45E0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7E2FF),
    onPrimaryContainer = Color(0xFF1B0E5C),
    secondary = Color(0xFF0E7490),
    onSecondary = Color.White,
    background = Color(0xFFF7F6FB),
    onBackground = Color(0xFF1A1823),
    surface = Color.White,
    onSurface = Color(0xFF1A1823),
    surfaceVariant = Color(0xFFECEAF4),
    onSurfaceVariant = Color(0xFF4A4759),
    outline = Color(0xFFC9C5D8),
    errorContainer = Color(0xFFFFDADB),
    onErrorContainer = Color(0xFF41000A),
)

@Composable
fun EnternalrevTheme(theme: String, content: @Composable () -> Unit) {
    val dark = when (theme) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
}
