package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class LedgerSemanticColors(
    val positive: Color,
    val positiveContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroAccent: Color,
    val heroContent: Color,
    val heroMuted: Color,
    val tableHeaderBg: Color,
    val tableZebraRow: Color
)

private val LightSemanticColors = LedgerSemanticColors(
    positive = EmeraldBright,
    positiveContainer = Color(0xFFDDF2E8),
    warning = AmberWarning,
    warningContainer = Color(0xFFFDF0DB),
    heroStart = EmeraldDeep,
    heroEnd = Color(0xFF174E3B),
    heroAccent = AntiqueGoldSoft,
    heroContent = Color(0xFFFFFFFF),
    heroMuted = Color(0xFFBDD4CA),
    tableHeaderBg = Color(0xFFEDEBE3),
    tableZebraRow = Color(0xFFFAF9F5)
)

private val DarkSemanticColors = LedgerSemanticColors(
    positive = EmeraldDarkPrimary,
    positiveContainer = Color(0xFF163D2F),
    warning = Color(0xFFF2B665),
    warningContainer = Color(0xFF423015),
    heroStart = Color(0xFF0E2B21),
    heroEnd = Color(0xFF164334),
    heroAccent = GoldDarkSecondary,
    heroContent = Color(0xFFF4F6F4),
    heroMuted = Color(0xFF9FB8AD),
    tableHeaderBg = Color(0xFF1A2B24),
    tableZebraRow = Color(0xFF15241E)
)

val LocalLedgerColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = EmeraldOnContainerLight,
    secondary = AntiqueGold,
    onSecondary = Color.White,
    secondaryContainer = GoldContainerLight,
    onSecondaryContainer = GoldOnContainerLight,
    tertiary = SlateTeal,
    onTertiary = Color.White,
    background = IvoryBackground,
    onBackground = InkPrimary,
    surface = IvorySurface,
    onSurface = InkPrimary,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = IvorySurfaceLow,
    surfaceContainer = Color(0xFFF2F0E8),
    surfaceContainerHigh = Color(0xFFECE9DF),
    outline = IvoryOutline,
    outlineVariant = IvoryOutlineVariant,
    error = TerracottaError,
    onError = Color.White,
    errorContainer = TerracottaContainerLight,
    onErrorContainer = Color(0xFF4E110C)
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldDarkPrimary,
    onPrimary = Color(0xFF052016),
    primaryContainer = EmeraldDarkContainer,
    onPrimaryContainer = Color(0xFFC5F2DF),
    secondary = GoldDarkSecondary,
    onSecondary = Color(0xFF2D2005),
    secondaryContainer = GoldDarkContainer,
    onSecondaryContainer = Color(0xFFF7E2B2),
    tertiary = Color(0xFF96B8AA),
    onTertiary = Color(0xFF11241C),
    background = PineBackgroundDark,
    onBackground = InkLightPrimary,
    surface = PineSurfaceDark,
    onSurface = InkLightPrimary,
    surfaceVariant = PineSurfaceVariantDark,
    onSurfaceVariant = InkLightSecondary,
    surfaceContainerLowest = Color(0xFF0D1813),
    surfaceContainerLow = Color(0xFF14231D),
    surfaceContainer = Color(0xFF182A23),
    surfaceContainerHigh = PineSurfaceHighDark,
    outline = PineOutlineDark,
    outlineVariant = Color(0xFF243830),
    error = Color(0xFFF09289),
    onError = Color(0xFF4B0C06),
    errorContainer = Color(0xFF6B1E17),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val FinLedgerShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FinLedgerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalLedgerColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FinLedgerTypography,
            shapes = FinLedgerShapes,
            content = content
        )
    }
}
