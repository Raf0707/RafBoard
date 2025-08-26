package raf.console.keyboard.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// --- Монохромные цвета (яркие чёрные/серые) ---
private val Black900 = Color(0xFF000000) // чистый чёрный
private val Black800 = Color(0xFF0D0D0D)
private val Black700 = Color(0xFF141414)
private val Gray100  = Color(0xFFF6F6F6) // почти белый
private val Gray150  = Color(0xFFEDEDED)
private val Gray200  = Color(0xFFE6E6E6)
private val Gray300  = Color(0xFFD9D9D9)
private val White    = Color(0xFFFFFFFF)

// Светлая монохромная схема
private val LightColorScheme = lightColorScheme(
    primary = Black900,
    onPrimary = White,
    primaryContainer = Black800,
    onPrimaryContainer = White,

    secondary = Black700,
    onSecondary = White,
    secondaryContainer = Black800,
    onSecondaryContainer = White,

    background = Gray100,
    onBackground = Black900,

    surface = White,
    onSurface = Black900,
    surfaceVariant = Gray150,
    onSurfaceVariant = Black900,

    outline = Black800,
    outlineVariant = Gray300,

    tertiary = Black900,
    onTertiary = White,

    error = Black900,      // тоже монохром
    onError = White,
    errorContainer = Black800,
    onErrorContainer = White
)

// Тёмная монохромная схема
private val DarkColorScheme = darkColorScheme(
    primary = White,
    onPrimary = Black900,
    primaryContainer = Gray200,
    onPrimaryContainer = Black900,

    secondary = Gray300,
    onSecondary = Black900,
    secondaryContainer = Gray200,
    onSecondaryContainer = Black900,

    background = Black900,
    onBackground = White,

    surface = Black800,
    onSurface = White,
    surfaceVariant = Black700,
    onSurfaceVariant = White,

    outline = Gray200,
    outlineVariant = Black700,

    tertiary = White,
    onTertiary = Black900,

    error = White,
    onError = Black900,
    errorContainer = Gray200,
    onErrorContainer = Black900
)

@Composable
fun RafBoardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // динамические цвета отключены
    content: @Composable () -> Unit
) {
    // dynamicColor намеренно НЕ используем, чтобы всегда оставаться в ч/б теме
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        // если есть Shapes — добавь: shapes = Shapes,
        content = content
    )
}
