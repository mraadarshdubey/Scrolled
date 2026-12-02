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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Brand {
    val Violet = Color(0xFF6C4DF6)
    val Purple = Color(0xFF8B5CF6)
    val Teal = Color(0xFF14B8A6)
    val Amber = Color(0xFFF59E0B)
    val Rose = Color(0xFFF43F5E)
    val Sky = Color(0xFF38BDF8)

    val hero = Brush.linearGradient(listOf(Violet, Purple, Teal))
    val heroUnlocked = Brush.linearGradient(listOf(Color(0xFF0EA5E9), Teal, Color(0xFF22C55E)))
    val warning = Brush.linearGradient(listOf(Color(0xFFF97316), Rose))

    /** Backgrounds cycled through the Study Reels feed. */
    val reelBackgrounds = listOf(
        Brush.verticalGradient(listOf(Color(0xFF2E1065), Color(0xFF6C4DF6), Color(0xFF0E0B1A))),
        Brush.verticalGradient(listOf(Color(0xFF042F2E), Color(0xFF0F766E), Color(0xFF0E0B1A))),
        Brush.verticalGradient(listOf(Color(0xFF431407), Color(0xFFC2410C), Color(0xFF0E0B1A))),
        Brush.verticalGradient(listOf(Color(0xFF0C1E4A), Color(0xFF2563EB), Color(0xFF0E0B1A))),
        Brush.verticalGradient(listOf(Color(0xFF4A044E), Color(0xFFC026D3), Color(0xFF0E0B1A))),
    )
}

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA594FF),
    onPrimary = Color(0xFF1A0F4D),
    primaryContainer = Color(0xFF3B2A99),
    onPrimaryContainer = Color(0xFFE6E0FF),
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF003731),
    secondaryContainer = Color(0xFF134E48),
    onSecondaryContainer = Color(0xFFB2F5EA),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF3D2A00),
    background = Color(0xFF0E0B1A),
    onBackground = Color(0xFFECE9F7),
    surface = Color(0xFF0E0B1A),
    onSurface = Color(0xFFECE9F7),
    surfaceVariant = Color(0xFF221D38),
    onSurfaceVariant = Color(0xFFB9B3D1),
    surfaceContainerLowest = Color(0xFF0A0814),
    surfaceContainerLow = Color(0xFF141026),
    surfaceContainer = Color(0xFF18142C),
    surfaceContainerHigh = Color(0xFF1F1A36),
    surfaceContainerHighest = Color(0xFF2A2442),
    outline = Color(0xFF4A4466),
    outlineVariant = Color(0xFF2E2847),
    error = Color(0xFFFF6B81),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF5B3BE8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6E0FF),
    onPrimaryContainer = Color(0xFF1A0F4D),
    secondary = Color(0xFF0D9488),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF003731),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    background = Color(0xFFF7F5FF),
    onBackground = Color(0xFF17132A),
    surface = Color(0xFFF7F5FF),
    onSurface = Color(0xFF17132A),
    surfaceVariant = Color(0xFFE9E5F7),
    onSurfaceVariant = Color(0xFF5A5470),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFBFAFF),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF1EEFC),
    surfaceContainerHighest = Color(0xFFE9E5F7),
    outline = Color(0xFFB7B0CF),
    outlineVariant = Color(0xFFE2DDF2),
    error = Color(0xFFDC2645),
)

private val base = Typography()

private val AppTypography = Typography(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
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
