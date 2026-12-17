package ru.home.tools.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.home.tools.R
import ru.home.tools.model.Building

// Brick & slate: warm accent for "repair and tools", cool neutral for everything else.
private val Brick = Color(0xFFB0401F)

private val LightColors = lightColorScheme(
    primary = Brick,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDBCF),
    onPrimaryContainer = Color(0xFF3A0B00),
    inversePrimary = Color(0xFFFFB59C),
    secondary = Color(0xFF4C5B63),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE6EC),
    onSecondaryContainer = Color(0xFF16232A),
    tertiary = Color(0xFF7A5D00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE08B),
    onTertiaryContainer = Color(0xFF261A00),
    background = Color(0xFFF7F6F4),
    onBackground = Color(0xFF1E1B19),
    surface = Color(0xFFF7F6F4),
    onSurface = Color(0xFF1E1B19),
    surfaceVariant = Color(0xFFE9E4E0),
    onSurfaceVariant = Color(0xFF55504C),
    surfaceTint = Brick,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF2F0ED),
    surfaceContainer = Color(0xFFECE9E6),
    surfaceContainerHigh = Color(0xFFE6E3DF),
    surfaceContainerHighest = Color(0xFFE0DCD8),
    outline = Color(0xFF857E79),
    outlineVariant = Color(0xFFD6D0CB),
    error = Color(0xFFBA1A1A),
    inverseSurface = Color(0xFF33302D),
    inverseOnSurface = Color(0xFFF5F0EC),
)

/** Status colours from the spec: available is green, busy is grey — never themed. */
object StatusColors {
    val free = Color(0xFF2E7D4F)
    val freeContainer = Color(0xFFD6EFDD)
    val busy = Color(0xFF6E6965)
    val busyContainer = Color(0xFFE6E2DF)
    val warning = Color(0xFF9A5B00)
    val warningContainer = Color(0xFFFFE3BF)
    val danger = Color(0xFFB3261E)
    val dangerContainer = Color(0xFFF9DEDC)
}

/** Every building has its own colour, like metro lines — easy to spot on cards and on the yard map. */
fun Building.color(): Color = when (this) {
    Building.K1 -> Color(0xFFD9542B)
    Building.K2 -> Color(0xFFE0A100)
    Building.K3 -> Color(0xFF2F9E5E)
    Building.K4 -> Color(0xFF2B7BD6)
    Building.K5 -> Color(0xFF8A56D6)
    Building.K6 -> Color(0xFFD94B8C)
}

private fun golos(weight: Int) =
    Font(R.font.golos, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

// Two weights only, as the spec says: regular for text, medium for headings and accents.
val Golos = FontFamily(golos(400), golos(500))

private fun style(size: Int, line: Int, medium: Boolean = false, spacing: Double = 0.0) = TextStyle(
    fontFamily = Golos,
    fontWeight = if (medium) FontWeight.Medium else FontWeight.Normal,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing.sp,
)

private val AppTypography = Typography(
    displaySmall = style(34, 40, medium = true, spacing = -0.5),
    headlineLarge = style(30, 36, medium = true, spacing = -0.4),
    headlineMedium = style(26, 32, medium = true, spacing = -0.2),
    headlineSmall = style(22, 28, medium = true),
    titleLarge = style(20, 26, medium = true),
    titleMedium = style(16, 22, medium = true, spacing = 0.1),
    titleSmall = style(14, 20, medium = true, spacing = 0.1),
    bodyLarge = style(16, 24),
    bodyMedium = style(14, 20),
    bodySmall = style(12, 16, spacing = 0.2),
    labelLarge = style(14, 20, medium = true, spacing = 0.1),
    labelMedium = style(12, 16, medium = true, spacing = 0.3),
    labelSmall = style(11, 14, medium = true, spacing = 0.4),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun HomeToolsTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, typography = AppTypography, shapes = AppShapes, content = content)
}

