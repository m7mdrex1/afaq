package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Theme switch (dark = default). Colors below are getters that read this snapshot state, so
 * every composable using them recomposes when the user flips the theme.
 */
object AfaqPalette {
  var light by mutableStateOf(false)
}

/** Secondary surfaces (chips, tracks, inner boxes) used across screens. */
val SurfaceAlt: Color get() = if (AfaqPalette.light) Color(0xFFEDF1F7) else Color(0xFF1E283D)
val SurfaceChip: Color get() = if (AfaqPalette.light) Color(0xFFE6ECF6) else Color(0xFF233250)
val SurfaceInner: Color get() = if (AfaqPalette.light) Color(0xFFF1F4F9) else Color(0xFF161E2E)


// Sakeen Luxury Deep Navy Palette (from Reference Design)
val SakeenNavyDark: Color get() = if (AfaqPalette.light) Color(0xFFF3F5FA) else Color(0xFF0E131F)
val SakeenNavyDeep: Color get() = if (AfaqPalette.light) Color(0xFFFFFFFF) else Color(0xFF0B0F19)
val SakeenCardBg: Color get() = if (AfaqPalette.light) Color(0xFFFFFFFF) else Color(0xFF161D2C)
val SakeenCardBorder: Color get() = if (AfaqPalette.light) Color(0xFFE1E6EF) else Color(0xFF222B3D)
val SakeenCardHover: Color get() = if (AfaqPalette.light) Color(0xFFEEF2F8) else Color(0xFF1B2436)

// Sakeen Primary Accent (Cornflower Blue from Mockup)
val SakeenBlue = Color(0xFF5B8DEF)
val SakeenBlueLight = Color(0xFF7AA6F8)
val SakeenBlueDark = Color(0xFF3B6DCF)
val SakeenBlueContainer: Color get() = if (AfaqPalette.light) Color(0xFFE3ECFD) else Color(0xFF1C273E)

// Warm Sun & Maghrib Accents
val SakeenGold = Color(0xFFF59E0B)
val SakeenAmber = Color(0xFFFBBF24)
val SakeenCoral = Color(0xFFF97316)
val SakeenEmerald = Color(0xFF10B981)
/** Rest-period check marks; readable in both themes without changing Afaq's primary accent. */
val RestPink: Color get() = if (AfaqPalette.light) Color(0xFFB52268) else Color(0xFFFF92C2)

// Typography & State Colors
val TextWhite: Color get() = if (AfaqPalette.light) Color(0xFF111827) else Color(0xFFFFFFFF)
val TextMuted: Color get() = if (AfaqPalette.light) Color(0xFF5B6576) else Color(0xFF8E9BAE)
val TextSubtle: Color get() = if (AfaqPalette.light) Color(0xFF7B8698) else Color(0xFF627188)
val IconMuted: Color get() = if (AfaqPalette.light) Color(0xFF6B7585) else Color(0xFF7E8C9F)

// Legacy Aliases for backward compatibility
val EmeraldLight = SakeenEmerald
val EmeraldMedium = Color(0xFF10B981)
val GoldLight = SakeenGold
val GoldPrimary = SakeenAmber
val MidnightDark: Color get() = SakeenNavyDark
val MidnightCard: Color get() = SakeenCardBg
val MidnightCardBorder: Color get() = SakeenCardBorder
