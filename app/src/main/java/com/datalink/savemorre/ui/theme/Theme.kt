package com.datalink.savemorre.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ── Brand Colors ──────────────────────────────────────────────────────────────
val BgDark          = Color(0xFF0A0F0D)
val BgCard          = Color(0xFF111A15)
val BgCardHover     = Color(0xFF162019)
val BorderColor     = Color(0xFF1E2E22)
val BorderLight     = Color(0xFF2A3D2F)
val AccentGreen     = Color(0xFF22C55E)
val AccentDim       = Color(0xFF16A34A)
val AccentGlow      = Color(0x2622C55E)
val TextPrimary     = Color(0xFFE8F5EC)
val TextSecondary   = Color(0xFF7A9E82)
val TextMuted       = Color(0xFF4A6650)
val DangerRed       = Color(0xFFEF4444)
val WarningAmber    = Color(0xFFF59E0B)
val InfoBlue        = Color(0xFF3B82F6)
val PurpleAccent    = Color(0xFF8B5CF6)

// ── Dark Color Scheme ─────────────────────────────────────────────────────────
private val DarkColorScheme = darkColorScheme(
    primary          = AccentGreen,
    onPrimary        = Color.Black,
    primaryContainer = Color(0xFF162019),
    secondary        = TextSecondary,
    onSecondary      = TextPrimary,
    background       = BgDark,
    onBackground     = TextPrimary,
    surface          = BgCard,
    onSurface        = TextPrimary,
    surfaceVariant   = BgCardHover,
    outline          = BorderColor,
    error            = DangerRed,
    onError          = Color.White,
)

// ── Typography ────────────────────────────────────────────────────────────────
val SaveMorreTypography = Typography(
    displayLarge  = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 32.sp, color = TextPrimary),
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold,      fontSize = 26.sp, color = TextPrimary),
    headlineMedium= TextStyle(fontWeight = FontWeight.Bold,      fontSize = 20.sp, color = TextPrimary),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold,  fontSize = 17.sp, color = TextPrimary),
    titleLarge    = TextStyle(fontWeight = FontWeight.Bold,      fontSize = 16.sp, color = TextPrimary),
    titleMedium   = TextStyle(fontWeight = FontWeight.SemiBold,  fontSize = 14.sp, color = TextPrimary),
    bodyLarge     = TextStyle(fontWeight = FontWeight.Normal,    fontSize = 15.sp, color = TextPrimary),
    bodyMedium    = TextStyle(fontWeight = FontWeight.Normal,    fontSize = 13.sp, color = TextSecondary),
    bodySmall     = TextStyle(fontWeight = FontWeight.Normal,    fontSize = 11.sp, color = TextMuted),
    labelLarge    = TextStyle(fontWeight = FontWeight.SemiBold,  fontSize = 13.sp, color = TextPrimary),
    labelSmall    = TextStyle(fontWeight = FontWeight.Medium,    fontSize = 10.sp, color = TextMuted),
)

// ── Shapes ────────────────────────────────────────────────────────────────────
val SaveMorreShapes = Shapes(
    small        = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    medium       = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    large        = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    extraLarge   = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
)

// ── Theme ─────────────────────────────────────────────────────────────────────
@Composable
fun SaveMorreTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography  = SaveMorreTypography,
        shapes      = SaveMorreShapes,
        content     = content
    )
}
