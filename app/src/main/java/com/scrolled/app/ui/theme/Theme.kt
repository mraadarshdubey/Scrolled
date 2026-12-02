package com.scrolled.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrolled.app.R

/*
 * "Ink & Signal" — ScrollEd's visual system.
 * Warm paper neutrals and ink, one confident accent (Signal vermilion = stop/pause),
 * moss for earned time, ochre for points. Fraunces (serif) for display and numbers,
 * Figtree for interface text.
 */

object Fonts {
    val Display = FontFamily(
        Font(R.font.fraunces_medium, FontWeight.Medium),
        Font(R.font.fraunces_semibold, FontWeight.SemiBold),
    )
    val Text = FontFamily(
        Font(R.font.figtree_regular, FontWeight.Normal),
        Font(R.font.figtree_medium, FontWeight.Medium),
        Font(R.font.figtree_semibold, FontWeight.SemiBold),
        Font(R.font.figtree_bold, FontWeight.Bold),
    )
}

object Ink {
    val Paper = Color(0xFFF3EFE6)
    val PaperRaised = Color(0xFFFBF8F2)
    val PaperSunk = Color(0xFFE9E3D7)
    val Ink = Color(0xFF1A1814)
    val InkSoft = Color(0xFF6B655A)
    val Night = Color(0xFF12110E)
    val NightRaised = Color(0xFF1C1A16)
    val NightHigh = Color(0xFF26231E)
    val Chalk = Color(0xFFEDE7DC)
}

/**
 * Semantic accents used across screens. Names are kept stable for the code base;
 * the values belong to the Ink & Signal palette.
 */
object Brand {
    val Signal = Color(0xFFE0482D)   // stop / pause / primary action
    val Moss = Color(0xFF3E8A64)     // earned time, passed
    val Ochre = Color(0xFFC98A24)    // points, highlights
    val Slate = Color(0xFF55708C)    // neutral info
    val Plum = Color(0xFF8A5675)     // secondary data

    // Legacy accent names mapped onto the palette
    val Violet = Signal
    val Purple = Plum
    val Teal = Moss
    val Amber = Ochre
    val Rose = Signal
    val Sky = Slate

    /** Hero blocks are solid, editorial fills — no "AI gradient". */
    val hero: Brush = SolidColor(Ink.Ink)
    val heroUnlocked: Brush = SolidColor(Color(0xFF24553D))
    val warning: Brush = SolidColor(Signal)

    /** Five Study Reel moods: dark ink fading into one muted hue each. */
    val reelBackgrounds = listOf(
        Brush.verticalGradient(listOf(Color(0xFF14120F), Color(0xFF2A1712), Color(0xFF4A2116))), // ember
        Brush.verticalGradient(listOf(Color(0xFF111512), Color(0xFF1A2A21), Color(0xFF244332))), // moss
        Brush.verticalGradient(listOf(Color(0xFF121418), Color(0xFF1B2533), Color(0xFF283A52))), // slate
        Brush.verticalGradient(listOf(Color(0xFF15130F), Color(0xFF2B2213), Color(0xFF4A3714))), // ochre
        Brush.verticalGradient(listOf(Color(0xFF151214), Color(0xFF2A1B24), Color(0xFF452A3A))), // plum
    )
}

private val LightColors = lightColorScheme(
    primary = Color(0xFFD13F25),
    onPrimary = Color(0xFFFFF8F3),
    primaryContainer = Color(0xFFF6D8CD),
    onPrimaryContainer = Color(0xFF55150A),
    secondary = Color(0xFF2F6E50),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3E7DA),
    onSecondaryContainer = Color(0xFF0F2D1F),
    tertiary = Color(0xFFA8701A),
    onTertiary = Color.White,
    background = Ink.Paper,
    onBackground = Ink.Ink,
    surface = Ink.Paper,
    onSurface = Ink.Ink,
    surfaceVariant = Ink.PaperSunk,
    onSurfaceVariant = Ink.InkSoft,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F4ED),
    surfaceContainer = Ink.PaperRaised,
    surfaceContainerHigh = Color(0xFFEFEADF),
    surfaceContainerHighest = Ink.PaperSunk,
    outline = Color(0xFFBDB3A2),
    outlineVariant = Color(0xFFE0D8C9),
    error = Color(0xFFB3261E),
    inverseSurface = Ink.Ink,
    inverseOnSurface = Ink.Chalk,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFF6B4E),
    onPrimary = Color(0xFF2B0B04),
    primaryContainer = Color(0xFF4B1B11),
    onPrimaryContainer = Color(0xFFFFD8CC),
    secondary = Color(0xFF86C7A3),
    onSecondary = Color(0xFF0E2A1C),
    secondaryContainer = Color(0xFF1F4231),
    onSecondaryContainer = Color(0xFFCDEBD9),
    tertiary = Color(0xFFE5B45E),
    onTertiary = Color(0xFF2E1F02),
    background = Ink.Night,
    onBackground = Ink.Chalk,
    surface = Ink.Night,
    onSurface = Ink.Chalk,
    surfaceVariant = Color(0xFF2A2721),
    onSurfaceVariant = Color(0xFFA59E90),
    surfaceContainerLowest = Color(0xFF0D0C0A),
    surfaceContainerLow = Color(0xFF171511),
    surfaceContainer = Ink.NightRaised,
    surfaceContainerHigh = Ink.NightHigh,
    surfaceContainerHighest = Color(0xFF302C25),
    outline = Color(0xFF575146),
    outlineVariant = Color(0xFF2F2B25),
    error = Color(0xFFFF8A80),
    inverseSurface = Ink.Chalk,
    inverseOnSurface = Ink.Ink,
)

private fun display(size: Int, line: Int, weight: FontWeight = FontWeight.SemiBold, tracking: Double = -0.5) =
    TextStyle(fontFamily = Fonts.Display, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = tracking.sp)

private fun text(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, tracking: Double = 0.0) =
    TextStyle(fontFamily = Fonts.Text, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = tracking.sp)

private val AppTypography = Typography(
    displayLarge = display(56, 60, tracking = -1.5),
    displayMedium = display(44, 48, tracking = -1.0),
    displaySmall = display(36, 40, tracking = -0.8),
    headlineLarge = display(32, 38, tracking = -0.6),
    headlineMedium = display(27, 33, tracking = -0.4),
    headlineSmall = display(23, 29, FontWeight.Medium, tracking = -0.2),
    titleLarge = text(20, 26, FontWeight.SemiBold, -0.2),
    titleMedium = text(16, 22, FontWeight.SemiBold, -0.1),
    titleSmall = text(14, 20, FontWeight.SemiBold),
    bodyLarge = text(16, 24),
    bodyMedium = text(14, 21),
    bodySmall = text(12, 18),
    labelLarge = text(14, 18, FontWeight.SemiBold, 0.1),
    labelMedium = text(12, 16, FontWeight.Medium, 0.3),
    labelSmall = text(11, 14, FontWeight.SemiBold, 0.8),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ScrollEdTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
