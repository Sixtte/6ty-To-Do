package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.data.Priority

// Brand constants (shared across Light & Dark)
val CobaltAccent = Color(0xFF1E6FFF)
val CobaltAccentDark = Color(0xFF3E84FF)
val CobaltDeep = Color(0xFF1447C8)
val PeriwinkleWave = Color(0xFF8EA8FF)
val BrandTeal = Color(0xFF1BB89A)
val BrandTealDark = Color(0xFF28D1AE)
val BrandEmerald = Color(0xFF0E7C6B)
val BrandGlowMint = Color(0xFF4BE3B9)

// Light palette tokens (matching PRD v1.0)
val LightAppCanvas = Color(0xFFF2F6FA)
val LightPureCard = Color(0xFFFFFFFF)
val LightSoftPillBorder = Color(0xFFE3EAF2)
val LightPrimaryInk = Color(0xFF18202B)
val LightMutedInk = Color(0xFF6B7686)
val LightSubtleInk = Color(0xFF9AA5B4)
val LightHairlineDivider = Color(0xFFE5ECF3)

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

// Dark palette tokens (high-contrast calm night slate + soft dark RAG tints)
val DarkAppCanvas = Color(0xFF0D131A)
val DarkPureCard = Color(0xFF161F2A)
val DarkSoftPillBorder = Color(0xFF263343)
val DarkPrimaryInk = Color(0xFFEDF2F7)
val DarkMutedInk = Color(0xFF98A6B8)
val DarkSubtleInk = Color(0xFF627285)
val DarkHairlineDivider = Color(0xFF222E3D)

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
    }

    fun mutedFillFor(priority: Priority): Color = when (priority) {
        Priority.RED -> ragRedMuted
        Priority.AMBER -> ragAmberMuted
        Priority.GREEN -> ragGreenMuted
    }

    fun borderFor(priority: Priority): Color = when (priority) {
        Priority.RED -> ragRedBorder
        Priority.AMBER -> ragAmberBorder
        Priority.GREEN -> ragGreenBorder
    }

    fun dotFor(priority: Priority): Color = when (priority) {
        Priority.RED -> ragRedDot
        Priority.AMBER -> ragAmberDot
        Priority.GREEN -> ragGreenDot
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
    dockFillBottom = Color(0xF0E5EEF8),
    dockBorder = Color(0xFFB5C6DC),
    dockInactiveIcon = Color(0xFF2E3B4E),
    dockShadowAmbient = Color(0x3D142238),
    dockShadowSpot = Color(0x52142238),
    toastBg = LightPrimaryInk,
    toastFg = Color.White,
    toastAction = BrandGlowMint,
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
    dockFillTop = Color(0xDE1D2937),
    dockFillBottom = Color(0xCC131B25),
    dockBorder = Color(0x3DFFFFFF),
    dockInactiveIcon = Color(0xFFB3C0CF),
    dockShadowAmbient = Color(0x66000000),
    dockShadowSpot = Color(0x88000000),
    toastBg = Color(0xFF233041),
    toastFg = DarkPrimaryInk,
    toastAction = BrandGlowMint,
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
