package `in`.org.creditbuddy.app.theme

import androidx.compose.ui.graphics.Color

// Core reference palette (exact swatches)
val BrandPurple = Color(0xFFC575F8)       // Electric Lavender
val BrandPurpleDeep = Color(0xFF9B42D8)   // High-contrast accessible purple on light surfaces
val BrandLime = Color(0xFFD8FF54)         // Acid Lime
val BrandLimeDark = Color(0xFF3E5900)     // Accessible dark olive-lime ink on light surfaces
val BrandCarbon = Color(0xFF181818)       // Primary dark canvas
val BrandWhite = Color(0xFFFFFFFF)        // Pure white card/accent surface

// Neutral scale
val CanvasLight = Color(0xFFF5F5F3)       // Tinted off-white light canvas
val SurfaceDark = Color(0xFF212121)       // Elevated dark surface card
val SurfaceDarkAlt = Color(0xFF2A2A2A)    // Nested dark chip/input surface
val BorderDark = Color(0xFF2F2F2F)        // Subtle 1dp dark border
val BorderLight = Color(0xFFE4E4E0)       // Subtle 1dp light border
val TextMutedDark = Color(0xFFA3A3A3)     // Secondary text on #181818 (AA contrast)
val TextMutedLight = Color(0xFF5A5A5A)    // Secondary text on #F5F5F3 / #FFFFFF (AA contrast)
val InkDark = Color(0xFF181818)           // Primary ink on light/lime/purple cards

// Flat categorical chart hues (matched to spending donut reference)
val ChartLime = Color(0xFFD8FF54)
val ChartPurple = Color(0xFFC575F8)
val ChartPink = Color(0xFFFF5CA8)
val ChartOrange = Color(0xFFFB923C)
val ChartBlue = Color(0xFF60A5FA)

// Semantic tokens
val SemanticSuccess = Color(0xFF84CC16)
val SemanticWarning = Color(0xFFF59E0B)
val SemanticDanger = Color(0xFFEF4444)
val SemanticDangerSoft = Color(0xFFFF6B57)
val EmergencyRed = Color(0xFFFF4D4F)      // Punchy flat red for Emergency Medical cards
val SemanticInfo = Color(0xFF60A5FA)

// Backward-compatible aliases used across legacy components & screens
val PaletteCream = BrandWhite
val PaletteInk = BrandCarbon
val PaletteBackgroundDark = BrandCarbon
val PaletteSurfaceDark = SurfaceDark
val PaletteCardBorderDark = BorderDark

val PaletteLime = BrandLime
val PaletteLimeDark = BrandLimeDark
val PalettePurple = BrandPurple
val PalettePurpleLight = Color(0xFFD7A1FA)
val PaletteCoral = SemanticDangerSoft
val PaletteGold = Color(0xFFFACC15)

val Neutral50 = Color(0xFFFAFAFA)
val Neutral100 = Color(0xFFF5F5F3)
val Neutral300 = Color(0xFFD4D4D0)
val Neutral400 = TextMutedDark
val Neutral600 = TextMutedLight
val Neutral800 = SurfaceDarkAlt
val Neutral900 = SurfaceDark
