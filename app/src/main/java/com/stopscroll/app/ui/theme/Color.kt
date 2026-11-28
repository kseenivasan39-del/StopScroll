package com.stopscroll.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// 2026 Cyberpunk-Zen / Deep Space Aesthetic
val CharcoalVoid = Color(0xFF08070E)
val CharcoalSurface = Color(0xFF100E1C)
val CharcoalSurfaceElevated = Color(0xFF18152B)
val CharcoalGlass = Color(0x33221C3E)
val GlassBorder = Color(0x2BFFFFFF)
val GlowBorder = Color(0x409E7BFF)

// Vibrant 2026 Neon Gradients & Accents
val ElectricViolet = Color(0xFF8B5CF6)
val DeepViolet = Color(0xFF6D28D9)
val NeonCyan = Color(0xFF06B6D4)
val LaserCyan = Color(0xFF22D3EE)
val BioluminescentMint = Color(0xFF10B981)
val EmeraldGlow = Color(0xFF34D399)
val SunsetAmber = Color(0xFFF59E0B)
val CrimsonPulse = Color(0xFFF43F5E)

// Typography & Text
val TextPureWhite = Color(0xFFFFFFFF)
val TextSoftSecondary = Color(0xFF94A3B8)
val TextMutedTertiary = Color(0xFF64748B)

// Light Mode Palette
val LightBackground = Color(0xFFF8FAFC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceElevated = Color(0xFFF1F5F9)
val LightSurfaceStroke = Color(0xFFE2E8F0)
val DarkText = Color(0xFF0F172A)
val DarkMutedText = Color(0xFF64748B)

// Backwards compatibility aliases for screens
val VioletPrimary = ElectricViolet
val VioletPrimaryDark = DeepViolet
val VioletLight = LaserCyan
val CyanSecondary = NeonCyan
val CyanLight = LaserCyan
val MintAccent = BioluminescentMint
val MintLight = EmeraldGlow
val AmberWarning = SunsetAmber
val RoseDanger = CrimsonPulse
val CharcoalBackground = CharcoalVoid
val DarkSurface = CharcoalSurface
val DarkSurfaceElevated = CharcoalSurfaceElevated
val DarkSurfaceStroke = GlassBorder
val SoftWhiteText = TextPureWhite
val SoftMutedText = TextSoftSecondary

// 2026 Branded Multi-Stop Gradient Brushes
val HeroGradient = Brush.linearGradient(
    listOf(Color(0xFF8B5CF6), Color(0xFF06B6D4))
)

val GlowCardBrush = Brush.radialGradient(
    colors = listOf(Color(0x268B5CF6), Color(0x0506B6D4), Color.Transparent),
    radius = 600f
)

val AuroraBorderBrush = Brush.horizontalGradient(
    listOf(Color(0x808B5CF6), Color(0x4006B6D4), Color(0x1A10B981))
)
