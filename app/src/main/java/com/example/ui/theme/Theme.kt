package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode(val label: String) {
    AUTO("Automático"),
    LIGHT("Claro"),
    DARK("Oscuro")
}

private val LightColorScheme = lightColorScheme(
    primary = NavyPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7F5),
    onPrimaryContainer = NavyPrimaryLight,
    secondary = BronzeAccentLight,
    onSecondary = Color.White,
    secondaryContainer = BronzeContainerLight,
    onSecondaryContainer = Color(0xFF47310D),
    tertiary = LegalEmerald,
    onTertiary = Color.White,
    tertiaryContainer = LegalEmeraldContainerLight,
    onTertiaryContainer = LegalEmerald,
    background = IvoryBackground,
    onBackground = InkTextPrimary,
    surface = WhitePaperCard,
    onSurface = InkTextPrimary,
    surfaceVariant = ParchmentSurface,
    onSurfaceVariant = InkTextSecondary,
    outline = SubtleBorderLight,
    outlineVariant = Color(0xFFE7E2D6),
    error = ProceduralCrimson,
    onError = Color.White,
    errorContainer = ProceduralCrimsonContainerLight,
    onErrorContainer = ProceduralCrimson
)

private val DarkColorScheme = darkColorScheme(
    primary = NavyPrimaryDark,
    onPrimary = OnNavyPrimaryDark,
    primaryContainer = MidnightElevated,
    onPrimaryContainer = Color(0xFFD8E7FA),
    secondary = BronzeAccentDark,
    onSecondary = Color(0xFF281B05),
    secondaryContainer = BronzeContainerDark,
    onSecondaryContainer = BronzeAccentDark,
    tertiary = Color(0xFF6CD1A0),
    onTertiary = Color(0xFF0A2E1D),
    tertiaryContainer = LegalEmeraldContainerDark,
    onTertiaryContainer = Color(0xFF9EE6C2),
    background = MidnightBackground,
    onBackground = IvoryTextDark,
    surface = MidnightSurface,
    onSurface = IvoryTextDark,
    surfaceVariant = MidnightElevated,
    onSurfaceVariant = MutedSlateTextDark,
    outline = SubtleBorderDark,
    outlineVariant = Color(0xFF1B2E47),
    error = Color(0xFFFF8989),
    onError = Color(0xFF4A0F0F),
    errorContainer = ProceduralCrimsonContainerDark,
    onErrorContainer = Color(0xFFFFC9C9)
)

val LexiaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun LexiaParaguayTheme(
    themeMode: ThemeMode = ThemeMode.AUTO,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.AUTO -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme,
        typography = LexiaTypography,
        shapes = LexiaShapes,
        content = content
    )
}
