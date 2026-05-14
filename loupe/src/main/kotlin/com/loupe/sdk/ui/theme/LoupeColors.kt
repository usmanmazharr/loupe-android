package com.loupe.sdk.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Stable
data class LoupeColors(
    // Surface
    val background: Color,
    val cardBackground: Color,
    val surface: Color,
    val hairline: Color,

    // Foreground
    val ink: Color,
    val fog: Color,
    val mist: Color,

    // Accent
    val accent: Color,
    val accentSoft: Color,

    // Semantic status
    val success: Color,
    val warning: Color,
    val danger: Color,
    val critical: Color,

    // JSON syntax
    val jsonKey: Color,
    val jsonString: Color,
    val jsonNumber: Color,
    val jsonBool: Color,
    val jsonNull: Color,

    val isDark: Boolean
)

val LightLoupeColors = LoupeColors(
    background = Color(0xFFFAFAFC),
    cardBackground = Color(0xFFFFFFFF),
    surface = Color(0xFFF2F3F7),
    hairline = Color(0xFFE6E8EE),
    ink = Color(0xFF0F1115),
    fog = Color(0xFF6E7280),
    mist = Color(0xFF9CA3AF),
    accent = Color(0xFF1B4DFF),
    accentSoft = Color(0x1A1B4DFF),
    success = Color(0xFF1F9D55),
    warning = Color(0xFFB58100),
    danger = Color(0xFFC24545),
    critical = Color(0xFF8B1E1E),
    jsonKey = Color(0xFF6E40A0),
    jsonString = Color(0xFF1F7A2D),
    jsonNumber = Color(0xFF1B4DFF),
    jsonBool = Color(0xFFB55A00),
    jsonNull = Color(0xFF6E7280),
    isDark = false
)

val DarkLoupeColors = LoupeColors(
    background = Color(0xFF0E0F13),
    cardBackground = Color(0xFF16181D),
    surface = Color(0xFF1B1E24),
    hairline = Color(0xFF22252B),
    ink = Color(0xFFF4F5F7),
    fog = Color(0xFF9099A8),
    mist = Color(0xFF666D78),
    accent = Color(0xFF1B4DFF),
    accentSoft = Color(0x2E5E7BFF),
    success = Color(0xFF4FBE7A),
    warning = Color(0xFFE0AC4A),
    danger = Color(0xFFE07070),
    critical = Color(0xFFC95757),
    jsonKey = Color(0xFFB18EE0),
    jsonString = Color(0xFF6FCB7E),
    jsonNumber = Color(0xFF6F8FFF),
    jsonBool = Color(0xFFE0995C),
    jsonNull = Color(0xFF9099A8),
    isDark = true
)

val LocalLoupeColors = staticCompositionLocalOf { LightLoupeColors }

@Composable
fun loupeColors(): LoupeColors = LocalLoupeColors.current

fun statusColor(code: Int?, colors: LoupeColors): Color = when {
    code == null       -> colors.fog
    code in 200..<300  -> colors.success
    code in 300..<400  -> colors.warning
    code in 400..<500  -> colors.danger
    code in 500..<600  -> colors.critical
    else               -> colors.fog
}

fun methodColor(method: String, colors: LoupeColors): Color = when (method.uppercase()) {
    "GET"     -> colors.accent
    "POST"    -> colors.success
    "PUT"     -> colors.warning
    "PATCH"   -> Color(0xFFC97A00)
    "DELETE"  -> colors.danger
    "HEAD"    -> Color(0xFF5B4DBE)
    "OPTIONS" -> Color(0xFF7A5BBE)
    else      -> colors.fog
}
