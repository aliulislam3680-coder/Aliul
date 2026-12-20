package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// MedXAliul AI Premium Dark Navy, Purple & Electric-Blue Palette
val MedxNavyDeep = Color(0xFF070B19)
val MedxNavySurface = Color(0xFF0D1428)
val MedxNavyElevated = Color(0xFF131C36)
val MedxNavyCard = Color(0xFF172242)
val MedxNavyStroke = Color(0xFF26345E)
val MedxNavyStrokeBright = Color(0xFF3A4E8C)

val MedxElectricBlue = Color(0xFF38BDF8)
val MedxCobalt = Color(0xFF3B82F6)
val MedxRoyalViolet = Color(0xFF8B5CF6)
val MedxAmethyst = Color(0xFFA855F7)
val MedxCyanGlow = Color(0xFF22D3EE)
val MedxMagentaAccent = Color(0xFFD946EF)

val MedxEmerald = Color(0xFF10B981)
val MedxAmber = Color(0xFFF59E0B)
val MedxRose = Color(0xFFF43F5E)

val MedxTextPrimary = Color(0xFFF4F7FF)
val MedxTextSecondary = Color(0xFFB4C2E0)
val MedxTextMuted = Color(0xFF7B8BB2)

// Subject accent colors
val PhysicsAccent = Color(0xFF38BDF8)
val ChemistryAccent = Color(0xFFA855F7)
val BiologyAccent = Color(0xFF10B981)
val WarningAccent = Color(0xFFF59E0B)

// Reusable Brand Gradients
val MedxPrimaryGradient = Brush.linearGradient(
    colors = listOf(MedxCobalt, MedxRoyalViolet, MedxAmethyst)
)

val MedxElectricGradient = Brush.linearGradient(
    colors = listOf(MedxElectricBlue, MedxCobalt, MedxRoyalViolet)
)

val MedxCardGlowGradient = Brush.verticalGradient(
    colors = listOf(MedxNavyElevated, MedxNavySurface)
)

val MedxHeroOverlayGradient = Brush.horizontalGradient(
    colors = listOf(
        MedxNavyDeep.copy(alpha = 0.96f),
        MedxNavyDeep.copy(alpha = 0.78f),
        MedxNavyDeep.copy(alpha = 0.25f)
    )
)

val MedxBackgroundBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF060A17),
        Color(0xFF0A1024),
        Color(0xFF080D1D)
    )
)
