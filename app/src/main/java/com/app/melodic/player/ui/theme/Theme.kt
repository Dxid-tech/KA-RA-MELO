package com.app.melodic.player.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.melodic.player.R

val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val DmSans = FontFamily(
    Font(R.font.dm_sans, FontWeight.Normal),
    Font(R.font.dm_sans, FontWeight.Medium),
    Font(R.font.dm_sans, FontWeight.SemiBold),
    Font(R.font.dm_sans, FontWeight.Bold)
)

val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold)
)

val ObsidianBg = Color(0xFF070708)
val ObsidianSurface = Color(0xFF101216)
val ObsidianSurfaceHigh = Color(0xFF181B22)
val ObsidianSurfaceHighest = Color(0xFF21252F)
val ObsidianBorder = Color(0xFF262B37)
val TextPrimary = Color(0xFFF5F7FA)
val TextSecondary = Color(0xFFA0A7B5)
val TextMuted = Color(0xFF6B7280)
val DangerRed = Color(0xFFEF4444)
val LiveEmerald = Color(0xFF10B981)

@Immutable
data class MelodicExtendedColors(
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val surfaceElevated: Color,
    val surfaceCard: Color,
    val divider: Color,
    val liveBadge: Color,
    val textMuted: Color
)

val LocalMelodicColors = staticCompositionLocalOf {
    MelodicExtendedColors(
        accent = Color(0xFFF59E0B),
        onAccent = Color(0xFF070708),
        accentSoft = Color(0x28F59E0B),
        surfaceElevated = ObsidianSurfaceHigh,
        surfaceCard = ObsidianSurface,
        divider = ObsidianBorder,
        liveBadge = LiveEmerald,
        textMuted = TextMuted
    )
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFFF59E0B)): Color {
    return runCatching {
        val cleaned = hex.trim().removePrefix("#")
        val value = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color(0xFF000000L or value)
            8 -> Color(value)
            else -> fallback
        }
    }.getOrDefault(fallback)
}

val MelodicTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    titleSmall = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = DmSans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 12.sp
    )
)

val MelodicShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MelodicTheme(
    accentHex: String = "#F59E0B",
    content: @Composable () -> Unit
) {
    val accent = parseHexColor(accentHex)
    val onAccent = if (accent.luminance() > 0.45f) Color(0xFF070708) else Color(0xFFFFFFFF)

    val colorScheme = darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accent.copy(alpha = 0.22f),
        onPrimaryContainer = TextPrimary,
        secondary = accent.copy(alpha = 0.85f),
        onSecondary = onAccent,
        secondaryContainer = ObsidianSurfaceHigh,
        onSecondaryContainer = TextPrimary,
        tertiary = LiveEmerald,
        onTertiary = Color(0xFF04140D),
        background = ObsidianBg,
        onBackground = TextPrimary,
        surface = ObsidianSurface,
        onSurface = TextPrimary,
        surfaceVariant = ObsidianSurfaceHigh,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = ObsidianBg,
        surfaceContainerLow = Color(0xFF0C0D11),
        surfaceContainer = ObsidianSurface,
        surfaceContainerHigh = ObsidianSurfaceHigh,
        surfaceContainerHighest = ObsidianSurfaceHighest,
        outline = ObsidianBorder,
        outlineVariant = ObsidianBorder.copy(alpha = 0.6f),
        error = DangerRed,
        onError = Color.White
    )

    val extended = MelodicExtendedColors(
        accent = accent,
        onAccent = onAccent,
        accentSoft = accent.copy(alpha = 0.16f),
        surfaceElevated = ObsidianSurfaceHigh,
        surfaceCard = ObsidianSurface,
        divider = ObsidianBorder,
        liveBadge = LiveEmerald,
        textMuted = TextMuted
    )

    CompositionLocalProvider(LocalMelodicColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MelodicTypography,
            shapes = MelodicShapes,
            content = content
        )
    }
}
