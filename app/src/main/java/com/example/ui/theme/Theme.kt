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

private fun resolvePrimaryAccent(accentTheme: String): Color = when (accentTheme) {
    "Indigo" -> ArfinIndigo
    "Emerald" -> ArfinEmerald
    "Amber" -> ArfinAmber
    "Cyan" -> MayaSkyBlue
    else -> MayaSkyBlue
}

val ArfinShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun ArfinAiTheme(
    themeMode: String = "Light",
    accentTheme: String = "Cyan",
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        "Dark" -> true
        "System" -> isSystemInDarkTheme()
        else -> false
    }

    val accent = resolvePrimaryAccent(accentTheme)

    val colorScheme = if (useDark) {
        val darkAccent = if (accent == MayaSkyBlue) ArfinCyan else accent
        darkColorScheme(
            primary = darkAccent,
            onPrimary = ArfinObsidian,
            primaryContainer = darkAccent.copy(alpha = 0.16f),
            onPrimaryContainer = darkAccent,
            secondary = ArfinIndigo,
            onSecondary = Color.White,
            secondaryContainer = ArfinCardDark,
            onSecondaryContainer = TextPrimaryDark,
            tertiary = ArfinViolet,
            background = ArfinObsidian,
            onBackground = TextPrimaryDark,
            surface = ArfinSurfaceDark,
            onSurface = TextPrimaryDark,
            surfaceVariant = ArfinCardDark,
            onSurfaceVariant = TextSecondaryDark,
            outline = ArfinBorderDark,
            error = ArfinCoral
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = MayaBannerBg,
            onPrimaryContainer = MayaNavyText,
            secondary = ArfinIndigo,
            onSecondary = Color.White,
            secondaryContainer = MayaCardElevated,
            onSecondaryContainer = MayaNavyText,
            tertiary = MayaOrbRose,
            background = MayaIceMid,
            onBackground = MayaNavyText,
            surface = MayaSurface,
            onSurface = MayaNavyText,
            surfaceVariant = MayaRecessedBg,
            onSurfaceVariant = MayaSlateText,
            outline = MayaBorderSoft,
            error = ArfinCoral
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = ArfinShapes,
        content = content
    )
}
