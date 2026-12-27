package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.data.Priority

// Brand constants (Light: pastel rose-pink, Dark: deeper rose-pink)
val CobaltAccent = Color(0xFFD14A82)
val CobaltAccentDark = Color(0xFFC8427C)
val CobaltDeep = Color(0xFFA93264)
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
val LightMutedInk = Color(0xFF7A616E)
val LightSubtleInk = Color(0xFFA9919D)
val LightHairlineDivider = Color(0xFFF2DFE7)

val LightRagRedFill = Color(0xFFFFDAD6)
val LightRagRedBorder = Color(0xFFF4B8B1)
val LightRagRedDot = Color(0xFFE05246)
val LightRagRedMuted = Color(0xFFFFECEA)

val LightRagAmberFill = Color(0xFFFFF1C2)
val LightRagAmberBorder = Color(0xFFEBD182)
val LightRagAmberDot = Color(0xFFD99300)
val LightRagAmberMuted = Color(0xFFFFF8DF)

val LightRagGreenFill = Color(0xFFD8F3DC)
val LightRagGreenBorder = Color(0xFFA7DEB0)
val LightRagGreenDot = Color(0xFF1F9D55)
val LightRagGreenMuted = Color(0xFFECFAEE)

// Dark palette tokens (deep plum-charcoal + soft dark RAG tints)
val DarkAppCanvas = Color(0xFF110C0F)
val DarkPureCard = Color(0xFF1C1419)
val DarkSoftPillBorder = Color(0xFF38242F)
val DarkPrimaryInk = Color(0xFFF7EEF2)
val DarkMutedInk = Color(0xFFB59DA8)
val DarkSubtleInk = Color(0xFF7F6672)
val DarkHairlineDivider = Color(0xFF2E1E27)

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
    dockFillTop = Color(0xFAFFFFFF),
    dockFillBottom = Color(0xF0FCE7EF),
    dockBorder = Color(0xFFE7BACD),
    dockInactiveIcon = Color(0xFF4B3541),
    dockShadowAmbient = Color(0x3D3A1728),
    dockShadowSpot = Color(0x523A1728),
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
    dockFillTop = Color(0xDE251720),
    dockFillBottom = Color(0xCC170E13),
    dockBorder = Color(0x45F29CC0),
    dockInactiveIcon = Color(0xFFCDB5C0),
    dockShadowAmbient = Color(0x70000000),
    dockShadowSpot = Color(0x94000000),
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
