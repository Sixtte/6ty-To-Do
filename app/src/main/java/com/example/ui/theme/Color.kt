package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.data.Priority

// Brand constants (Light: pastel rose-pink, Dark: deeper rose-pink)
val CobaltAccent = Color(0xFFC23B74)
val CobaltAccentDark = Color(0xFFC23B74)
val CobaltDeep = Color(0xFF9E2B5C)
val PeriwinkleWave = Color(0xFFF5A9C7)
val BrandTeal = Color(0xFF1BB89A)
val BrandTealDark = Color(0xFF28D1AE)
val BrandEmerald = Color(0xFF0E7C6B)
val BrandGlowMint = Color(0xFF4BE3B9)
val LightToastPink = Color(0xFFFFA3C5)
val DarkToastPink = Color(0xFFF08CB7)

// Light palette tokens (soft pastel pink canvas + crisp white cards)
val LightAppCanvas = Color(0xFFFDF2F6)
val LightPureCard = Color(0xFFFFFFFF)
val LightSoftPillBorder = Color(0xFFF0D7E1)
val LightPrimaryInk = Color(0xFF261820)
val LightMutedInk = Color(0xFF664F5C)
val LightSubtleInk = Color(0xFF755C69)
val LightHairlineDivider = Color(0xFFEED7E1)

val LightRagRedFill = Color(0xFFFFDAD6)
val LightRagRedBorder = Color(0xFFF0B0A8)
val LightRagRedDot = Color(0xFFD43F34)
val LightRagRedMuted = Color(0xFFFFECEA)

val LightRagAmberFill = Color(0xFFFFF1C2)
val LightRagAmberBorder = Color(0xFFE5C870)
val LightRagAmberDot = Color(0xFFA66C00)
val LightRagAmberMuted = Color(0xFFFFF8DF)

val LightRagGreenFill = Color(0xFFD8F3DC)
val LightRagGreenBorder = Color(0xFF9BD7A5)
val LightRagGreenDot = Color(0xFF1B874A)
val LightRagGreenMuted = Color(0xFFECFAEE)

// Dark palette tokens (deep plum-charcoal + soft dark RAG tints)
val DarkAppCanvas = Color(0xFF110C0F)
val DarkPureCard = Color(0xFF1C1419)
val DarkSoftPillBorder = Color(0xFF3E2935)
val DarkPrimaryInk = Color(0xFFF7EEF2)
val DarkMutedInk = Color(0xFFC2ACB7)
val DarkSubtleInk = Color(0xFF9E8592)
val DarkHairlineDivider = Color(0xFF33222C)

val DarkRagRedFill = Color(0xFF3A1E22)
val DarkRagRedBorder = Color(0xFF69333A)
val DarkRagRedDot = Color(0xFFFF6D64)
val DarkRagRedMuted = Color(0xFF2B191C)

val DarkRagAmberFill = Color(0xFF362A13)
val DarkRagAmberBorder = Color(0xFF695121)
val DarkRagAmberDot = Color(0xFFF7BE42)
val DarkRagAmberMuted = Color(0xFF282012)

val DarkRagGreenFill = Color(0xFF143124)
val DarkRagGreenBorder = Color(0xFF285F47)
val DarkRagGreenDot = Color(0xFF3ED88D)
val DarkRagGreenMuted = Color(0xFF12241C)

@Immutable
data class SixtyColorPalette(
    val isDark: Boolean,
    val canvas: Color,
    val card: Color,
    val pillBorder: Color,
    val cobalt: Color,
    val teal: Color,
    val ink: Color,
    val mutedInk: Color,
    val subtleInk: Color,
    val divider: Color,
    val dockFillTop: Color,
    val dockFillBottom: Color,
    val dockBorder: Color,
    val dockInactiveIcon: Color,
    val dockShadowAmbient: Color,
    val dockShadowSpot: Color,
    val toastBg: Color,
    val toastFg: Color,
    val toastAction: Color,
    val ragRedFill: Color,
    val ragRedBorder: Color,
    val ragRedDot: Color,
    val ragRedMuted: Color,
    val ragAmberFill: Color,
    val ragAmberBorder: Color,
    val ragAmberDot: Color,
    val ragAmberMuted: Color,
    val ragGreenFill: Color,
    val ragGreenBorder: Color,
    val ragGreenDot: Color,
    val ragGreenMuted: Color,
    val ragInk: Color
) {
    fun fillFor(priority: Priority): Color = when (priority) {
        Priority.RED -> ragRedFill
        Priority.AMBER -> ragAmberFill
        Priority.GREEN -> ragGreenFill
        Priority.NONE -> card
    }

    fun mutedFillFor(priority: Priority): Color = when (priority) {
        Priority.RED -> ragRedMuted
        Priority.AMBER -> ragAmberMuted
        Priority.GREEN -> ragGreenMuted
        Priority.NONE -> card
    }

    fun borderFor(priority: Priority): Color = when (priority) {
        Priority.RED -> ragRedBorder
        Priority.AMBER -> ragAmberBorder
        Priority.GREEN -> ragGreenBorder
        Priority.NONE -> pillBorder
    }

    fun dotFor(priority: Priority): Color = when (priority) {
        Priority.RED -> ragRedDot
        Priority.AMBER -> ragAmberDot
        Priority.GREEN -> ragGreenDot
        Priority.NONE -> subtleInk
    }
}

val LightSixtyPalette = SixtyColorPalette(
    isDark = false,
    canvas = LightAppCanvas,
    card = LightPureCard,
    pillBorder = LightSoftPillBorder,
    cobalt = CobaltAccent,
    teal = BrandTeal,
    ink = LightPrimaryInk,
    mutedInk = LightMutedInk,
    subtleInk = LightSubtleInk,
    divider = LightHairlineDivider,
    dockFillTop = Color(0xEBFFFFFF),
    dockFillBottom = Color(0xE0F9EDF2),
    dockBorder = Color(0xFFE4CAD6),
    dockInactiveIcon = Color(0xFF4A3541),
    dockShadowAmbient = Color.Transparent,
    dockShadowSpot = Color.Transparent,
    toastBg = LightPrimaryInk,
    toastFg = Color.White,
    toastAction = LightToastPink,
    ragRedFill = LightRagRedFill,
    ragRedBorder = LightRagRedBorder,
    ragRedDot = LightRagRedDot,
    ragRedMuted = LightRagRedMuted,
    ragAmberFill = LightRagAmberFill,
    ragAmberBorder = LightRagAmberBorder,
    ragAmberDot = LightRagAmberDot,
    ragAmberMuted = LightRagAmberMuted,
    ragGreenFill = LightRagGreenFill,
    ragGreenBorder = LightRagGreenBorder,
    ragGreenDot = LightRagGreenDot,
    ragGreenMuted = LightRagGreenMuted,
    ragInk = LightPrimaryInk
)

val DarkSixtyPalette = SixtyColorPalette(
    isDark = true,
    canvas = DarkAppCanvas,
    card = DarkPureCard,
    pillBorder = DarkSoftPillBorder,
    cobalt = CobaltAccentDark,
    teal = BrandTealDark,
    ink = DarkPrimaryInk,
    mutedInk = DarkMutedInk,
    subtleInk = DarkSubtleInk,
    divider = DarkHairlineDivider,
    dockFillTop = Color(0xD9241820),
    dockFillBottom = Color(0xCC191116),
    dockBorder = Color(0x38F4B6D0),
    dockInactiveIcon = Color(0xFFCBB6C1),
    dockShadowAmbient = Color.Transparent,
    dockShadowSpot = Color.Transparent,
    toastBg = Color(0xFF2C1B24),
    toastFg = DarkPrimaryInk,
    toastAction = DarkToastPink,
    ragRedFill = DarkRagRedFill,
    ragRedBorder = DarkRagRedBorder,
    ragRedDot = DarkRagRedDot,
    ragRedMuted = DarkRagRedMuted,
    ragAmberFill = DarkRagAmberFill,
    ragAmberBorder = DarkRagAmberBorder,
    ragAmberDot = DarkRagAmberDot,
    ragAmberMuted = DarkRagAmberMuted,
    ragGreenFill = DarkRagGreenFill,
    ragGreenBorder = DarkRagGreenBorder,
    ragGreenDot = DarkRagGreenDot,
    ragGreenMuted = DarkRagGreenMuted,
    ragInk = DarkPrimaryInk
)
