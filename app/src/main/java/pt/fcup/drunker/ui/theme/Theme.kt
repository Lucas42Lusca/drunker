package pt.fcup.drunker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Cores da marca Drunker: âmbar (cerveja) + vinho.
private val LightColors = lightColorScheme(
    primary = Color(0xFF8A4B08),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDDB8),
    onPrimaryContainer = Color(0xFF2D1600),
    secondary = Color(0xFF8E2C48),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFD9E1),
    onSecondaryContainer = Color(0xFF3B0716),
    background = Color(0xFFFFFBF6),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF1E3D3),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB86E),
    onPrimary = Color(0xFF4A2800),
    primaryContainer = Color(0xFF693C00),
    onPrimaryContainer = Color(0xFFFFDDB8),
    secondary = Color(0xFFFFB1C3),
    onSecondary = Color(0xFF5C1130),
    secondaryContainer = Color(0xFF7A2742),
    onSecondaryContainer = Color(0xFFFFD9E1),
)

@Composable
fun DrunkerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = Typography(),
        content = content,
    )
}
