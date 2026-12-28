package com.example.ui.components

import android.graphics.Path
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class LandscapeLayerRole {
    SKY,
    CELESTIAL,
    CLOUD,
    MOUNTAIN,
    HILL,
    WATER,
    TRUNK,
    FOLIAGE,
    FOREGROUND
}

enum class MonthlyLandscape(val monthNumber: Int, val displayName: String) {
    SNOWY_ALPINE_PINES(1, "Snowy Alpine Pines"),
    TWILIGHT_BLOSSOM_LAKE(2, "Twilight Blossom Lake"),
    SPRING_CHERRY_ORCHARD(3, "Spring Cherry Orchard"),
    MISTY_RAINDROP_VALLEY(4, "Misty Raindrop Valley"),
    SUNLIT_WILDFLOWER_MEADOW(5, "Sunlit Wildflower Meadow"),
    GOLDEN_COASTAL_CLIFFS(6, "Golden Coastal Cliffs"),
    SUNSET_BEACH_PALMS(7, "Sunset Beach & Palms"),
    SUNFLOWER_VALLEY(8, "Sunflower Valley"),
    EARLY_AUTUMN_RIVER(9, "Early Autumn River"),
    AUTUMN_FOREST_LAKE(10, "Autumn Forest Lake"),
    MOONLIT_MISTY_PINES(11, "Moonlit Misty Pines"),
    WINTER_EVERGREEN_DUSK(12, "Winter Evergreen Dusk");

    companion object {
        fun forMonth(monthValue: Int): MonthlyLandscape {
            val normalized = ((monthValue - 1) % 12 + 12) % 12 + 1
            return entries.first { it.monthNumber == normalized }
        }
    }
}

data class ScenicLayerSpec(
    val role: LandscapeLayerRole,
    val buildPath: (width: Float, height: Float) -> Path,
    val washColorHex: Long,
    val washAlpha: Float,
    /** Palette arranged from sunlit/top colour to deep/shadowed colour. */
    val wordColorsHex: List<Long>,
    val wordScale: Float = 1f,
    val vertical: Boolean = false,
    val boldBias: Boolean = false,
    val drawOutlineAlpha: Float = 0.0f
)

data class LandscapeBlueprint(
    val landscape: MonthlyLandscape,
    val skyTopHex: Long,
    val skyHorizonHex: Long,
    val skyWordColorsHex: List<Long>,
    val layers: List<ScenicLayerSpec>
)

private fun ridgePath(
    width: Float,
    height: Float,
    points: List<Pair<Float, Float>>,
    bottomY: Float = 1.02f
): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(-width * 0.02f, height * bottomY)
    path.lineTo(points.first().first * width, points.first().second * height)
    for (i in 1 until points.size) {
        val (nx, ny) = points[i]
        path.lineTo(nx * width, ny * height)
    }
    path.lineTo(width * 1.02f, height * bottomY)
    path.close()
    return path
}

private fun smoothHillPath(
    width: Float,
    height: Float,
    points: List<Pair<Float, Float>>,
    bottomY: Float = 1.02f
): Path {
    val path = Path()
    if (points.size < 2) return path
    path.moveTo(-width * 0.02f, height * bottomY)
    path.lineTo(points.first().first * width, points.first().second * height)
    for (i in 0 until points.size - 1) {
        val (x1, y1) = points[i]
        val (x2, y2) = points[i + 1]
        val midX = (x1 + x2) / 2f
        val midY = (y1 + y2) / 2f
        path.quadTo(x1 * width, y1 * height, midX * width, midY * height)
    }
    val last = points.last()
    path.lineTo(last.first * width, last.second * height)
    path.lineTo(width * 1.02f, height * bottomY)
    path.close()
    return path
}

private fun cloudPath(cx: Float, cy: Float, w: Float, h: Float): (Float, Float) -> Path = { W, H ->
    val path = Path()
    val x = cx * W
    val y = cy * H
    val rx = w * W
    val ry = h * H
    path.addOval(RectF(x - rx * 0.45f, y - ry * 0.35f, x - rx * 0.02f, y + ry * 0.42f), Path.Direction.CW)
    path.addOval(RectF(x - rx * 0.24f, y - ry * 0.56f, x + rx * 0.22f, y + ry * 0.42f), Path.Direction.CW)
    path.addOval(RectF(x + rx * 0.04f, y - ry * 0.40f, x + rx * 0.48f, y + ry * 0.42f), Path.Direction.CW)
    path.addRoundRect(
        RectF(x - rx * 0.38f, y - ry * 0.05f, x + rx * 0.40f, y + ry * 0.42f),
        ry * 0.25f,
        ry * 0.25f,
        Path.Direction.CW
    )
    path
}

private fun sunOrbPath(cx: Float, cy: Float, rFrac: Float): (Float, Float) -> Path = { W, H ->
    val path = Path()
    val r = rFrac * minOf(W, H)
    path.addCircle(cx * W, cy * H, r, Path.Direction.CW)
    path
}

private fun crescentMoonPath(cx: Float, cy: Float, rFrac: Float): (Float, Float) -> Path = { W, H ->
    val r = rFrac * minOf(W, H)
    val mx = cx * W
    val my = cy * H
    val outer = Path().apply { addCircle(mx, my, r, Path.Direction.CW) }
    val inner = Path().apply { addCircle(mx + r * 0.42f, my - r * 0.16f, r * 0.86f, Path.Direction.CW) }
    val result = Path()
    if (!result.op(outer, inner, Path.Op.DIFFERENCE)) result.addPath(outer)
    result
}

private data class PineTreeDef(val x: Float, val baseY: Float, val h: Float, val w: Float)

private fun pineTrunksPath(trees: List<PineTreeDef>): (Float, Float) -> Path = { W, H ->
    val path = Path()
    for (t in trees) {
        val cx = t.x * W
        val bottom = t.baseY * H
        val top = (t.baseY - t.h * 0.42f) * H
        val halfBot = t.w * W * 0.10f
        val halfTop = t.w * W * 0.045f
        path.moveTo(cx - halfBot, bottom)
        path.lineTo(cx - halfTop, top)
        path.lineTo(cx + halfTop, top)
        path.lineTo(cx + halfBot, bottom)
        path.close()
    }
    path
}

private fun pineFoliagePath(trees: List<PineTreeDef>, tiers: Int = 4): (Float, Float) -> Path = { W, H ->
    val path = Path()
    for (t in trees) {
        val cx = t.x * W
        val crownTop = (t.baseY - t.h) * H
        val crownBottom = (t.baseY - t.h * 0.18f) * H
        val crownH = crownBottom - crownTop
        for (i in 0 until tiers) {
            val f0 = i.toFloat() / tiers
            val f1 = (i + 1).toFloat() / tiers
            val ty = crownTop + f0 * crownH * 0.82f
            val by = crownTop + f1 * crownH
            val halfW = t.w * W * (0.28f + f1 * 0.34f)
            val droop = crownH * 0.055f
            path.moveTo(cx, ty)
            path.lineTo(cx + halfW, by - droop * 0.3f)
            path.quadTo(cx + halfW * 0.45f, by + droop, cx, by - droop * 0.25f)
            path.quadTo(cx - halfW * 0.45f, by + droop, cx - halfW, by - droop * 0.3f)
            path.close()
        }
    }
    path
}

private data class DeciduousTreeDef(val x: Float, val baseY: Float, val h: Float, val canopyW: Float)

private fun deciduousTrunksPath(trees: List<DeciduousTreeDef>): (Float, Float) -> Path = { W, H ->
    val path = Path()
    for (t in trees) {
        val cx = t.x * W
        val bottom = t.baseY * H
        val forkY = (t.baseY - t.h * 0.46f) * H
        val twBot = t.canopyW * W * 0.095f
        val twMid = t.canopyW * W * 0.055f
        // Main tapered trunk
        path.moveTo(cx - twBot, bottom)
        path.quadTo(cx - twMid * 1.1f, (bottom + forkY) * 0.5f, cx - twMid, forkY)
        path.lineTo(cx + twMid, forkY)
        path.quadTo(cx + twMid * 1.1f, (bottom + forkY) * 0.5f, cx + twBot, bottom)
        path.close()

        // Left & right ascending branches
        val branchTipY = (t.baseY - t.h * 0.68f) * H
        val spread = t.canopyW * W * 0.24f
        val bw = twMid * 0.55f
        path.moveTo(cx - twMid * 0.4f, forkY + (bottom - forkY) * 0.14f)
        path.lineTo(cx - spread, branchTipY)
        path.lineTo(cx - spread + bw, branchTipY)
        path.lineTo(cx + twMid * 0.2f, forkY + (bottom - forkY) * 0.02f)
        path.close()

        path.moveTo(cx + twMid * 0.4f, forkY + (bottom - forkY) * 0.14f)
        path.lineTo(cx + spread, branchTipY + (bottom - forkY) * 0.05f)
        path.lineTo(cx + spread - bw, branchTipY + (bottom - forkY) * 0.05f)
        path.lineTo(cx - twMid * 0.2f, forkY + (bottom - forkY) * 0.02f)
        path.close()
    }
    path
}

private fun deciduousCanopiesPath(trees: List<DeciduousTreeDef>): (Float, Float) -> Path = { W, H ->
    val path = Path()
    for (t in trees) {
        val cx = t.x * W
        val cy = (t.baseY - t.h * 0.72f) * H
        val rx = t.canopyW * W * 0.52f
        val ry = t.h * H * 0.30f
        // Five overlapping asymmetric leaf puffs create a rich scalloped crown
        val puffs = listOf(
            Triple(0f, -0.30f, 0.58f),
            Triple(-0.46f, 0.02f, 0.48f),
            Triple(0.46f, 0.05f, 0.47f),
            Triple(-0.24f, 0.32f, 0.44f),
            Triple(0.24f, 0.30f, 0.44f)
        )
        for ((ox, oy, sr) in puffs) {
            val px = cx + ox * rx
            val py = cy + oy * ry
            path.addOval(RectF(px - rx * sr, py - ry * sr * 1.15f, px + rx * sr, py + ry * sr * 1.05f), Path.Direction.CW)
        }
    }
    path
}

private fun cypressRowPath(xs: List<Float>, baseY: Float, heights: List<Float>): (Float, Float) -> Path = { W, H ->
    val path = Path()
    xs.forEachIndexed { i, xFrac ->
        val hFrac = heights[i % heights.size]
        val cx = xFrac * W
        val by = baseY * H
        val ty = (baseY - hFrac) * H
        val rx = hFrac * H * 0.16f
        path.moveTo(cx, ty)
        path.cubicTo(cx + rx * 1.3f, ty + (by - ty) * 0.32f, cx + rx * 1.2f, by - (by - ty) * 0.12f, cx + rx * 0.35f, by)
        path.lineTo(cx - rx * 0.35f, by)
        path.cubicTo(cx - rx * 1.2f, by - (by - ty) * 0.12f, cx - rx * 1.3f, ty + (by - ty) * 0.32f, cx, ty)
        path.close()
    }
    path
}

private data class PalmDef(val baseX: Float, val baseY: Float, val topX: Float, val topY: Float, val frondLen: Float)

private fun palmTrunksPath(palms: List<PalmDef>): (Float, Float) -> Path = { W, H ->
    val path = Path()
    for (p in palms) {
        val bx = p.baseX * W
        val by = p.baseY * H
        val tx = p.topX * W
        val ty = p.topY * H
        val cx = (bx + tx) * 0.5f + (tx - bx) * 0.35f
        val cy = (by + ty) * 0.45f
        val bw = W * 0.018f
        val tw = W * 0.008f
        path.moveTo(bx - bw, by)
        path.quadTo(cx - bw * 0.7f, cy, tx - tw, ty)
        path.lineTo(tx + tw, ty)
        path.quadTo(cx + bw * 0.7f, cy, bx + bw, by)
        path.close()
    }
    path
}

private fun palmFrondsPath(palms: List<PalmDef>): (Float, Float) -> Path = { W, H ->
    val path = Path()
    val angles = listOf(-165.0, -135.0, -98.0, -45.0, -10.0, 22.0, 152.0)
    for (p in palms) {
        val tx = p.topX * W
        val ty = p.topY * H
        val len = p.frondLen * minOf(W, H)
        for (deg in angles) {
            val rad = deg * PI / 180.0
            val tipX = tx + (cos(rad) * len).toFloat()
            val tipY = ty + (sin(rad) * len * 0.65f + len * 0.24f).toFloat()
            val midX = (tx + tipX) * 0.5f
            val midY = minOf(ty, tipY) - len * 0.20f
            val thick = len * 0.14f
            path.moveTo(tx, ty)
            path.quadTo(midX, midY - thick, tipX, tipY)
            path.quadTo(midX, midY + thick * 1.15f, tx, ty)
            path.close()
        }
    }
    path
}

private fun meanderingRiverPath(
    topY: Float,
    bottomY: Float,
    topCenterX: Float,
    midCenterX: Float,
    bottomCenterX: Float,
    topHalfW: Float,
    bottomHalfW: Float
): (Float, Float) -> Path = { W, H ->
    val path = Path()
    val ty = topY * H
    val by = bottomY * H
    val my = (ty + by) * 0.5f
    path.moveTo((topCenterX - topHalfW) * W, ty)
    path.quadTo((midCenterX - topHalfW * 2.2f) * W, my, (bottomCenterX - bottomHalfW) * W, by)
    path.lineTo((bottomCenterX + bottomHalfW) * W, by)
    path.quadTo((midCenterX + topHalfW * 2.2f) * W, my, (topCenterX + topHalfW) * W, ty)
    path.close()
    path
}

private fun waterBandPath(topY: Float, bottomY: Float = 1.02f): (Float, Float) -> Path = { W, H ->
    Path().apply {
        addRect(-W * 0.02f, topY * H, W * 1.02f, bottomY * H, Path.Direction.CW)
    }
}

fun landscapeBlueprintFor(monthValue: Int): LandscapeBlueprint {
    return when (MonthlyLandscape.forMonth(monthValue)) {
        MonthlyLandscape.SNOWY_ALPINE_PINES -> LandscapeBlueprint(
            landscape = MonthlyLandscape.SNOWY_ALPINE_PINES,
            skyTopHex = 0xFFB8D4F0,
            skyHorizonHex = 0xFFEAF3FC,
            skyWordColorsHex = listOf(0xFF6B9AC4, 0xFF84B0D6, 0xFF4F82B2),
            layers = listOf(
                ScenicLayerSpec(
                    role = LandscapeLayerRole.CLOUD,
                    buildPath = cloudPath(0.28f, 0.22f, 0.26f, 0.11f),
                    washColorHex = 0xFFFFFFFF, washAlpha = 0.52f,
                    wordColorsHex = listOf(0xFF7B9FC0, 0xFF94B4D1), wordScale = 0.85f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.CLOUD,
                    buildPath = cloudPath(0.76f, 0.18f, 0.22f, 0.09f),
                    washColorHex = 0xFFFFFFFF, washAlpha = 0.48f,
                    wordColorsHex = listOf(0xFF7B9FC0, 0xFF94B4D1), wordScale = 0.80f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.MOUNTAIN,
                    buildPath = { W, H -> ridgePath(W, H, listOf(-0.02f to 0.62f, 0.16f to 0.30f, 0.32f to 0.48f, 0.50f to 0.24f, 0.68f to 0.46f, 0.84f to 0.28f, 1.02f to 0.56f)) },
                    washColorHex = 0xFF89A9C9, washAlpha = 0.45f,
                    wordColorsHex = listOf(0xFFEBF4FC, 0xFF6688AB, 0xFF436385, 0xFF2D4A6B),
                    wordScale = 0.88f, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.HILL,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.68f, 0.25f to 0.58f, 0.56f to 0.66f, 0.82f to 0.56f, 1.02f to 0.68f)) },
                    washColorHex = 0xFFD9E9F7, washAlpha = 0.56f,
                    wordColorsHex = listOf(0xFF7695B5, 0xFF517090, 0xFF395674),
                    wordScale = 0.90f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.TRUNK,
                    buildPath = pineTrunksPath(listOf(
                        PineTreeDef(0.11f, 0.88f, 0.44f, 0.16f),
                        PineTreeDef(0.24f, 0.84f, 0.34f, 0.13f),
                        PineTreeDef(0.75f, 0.86f, 0.38f, 0.14f),
                        PineTreeDef(0.89f, 0.90f, 0.48f, 0.17f)
                    )),
                    washColorHex = 0xFF5C4033, washAlpha = 0.58f,
                    wordColorsHex = listOf(0xFF5E4032, 0xFF422A1E, 0xFF704E3E),
                    wordScale = 0.68f, vertical = true, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOLIAGE,
                    buildPath = pineFoliagePath(listOf(
                        PineTreeDef(0.11f, 0.88f, 0.44f, 0.16f),
                        PineTreeDef(0.24f, 0.84f, 0.34f, 0.13f),
                        PineTreeDef(0.75f, 0.86f, 0.38f, 0.14f),
                        PineTreeDef(0.89f, 0.90f, 0.48f, 0.17f)
                    ), tiers = 5),
                    washColorHex = 0xFF214E47, washAlpha = 0.52f,
                    wordColorsHex = listOf(0xFFDCEBF5, 0xFF2D6A5F, 0xFF1F544B, 0xFF133A34),
                    wordScale = 0.78f, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOREGROUND,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.84f, 0.30f to 0.78f, 0.64f to 0.86f, 1.02f to 0.80f)) },
                    washColorHex = 0xFFEBF4FC, washAlpha = 0.64f,
                    wordColorsHex = listOf(0xFF5D80A6, 0xFF3E6188, 0xFF7A9BC0),
                    wordScale = 0.92f
                )
            )
        )

        MonthlyLandscape.TWILIGHT_BLOSSOM_LAKE -> LandscapeBlueprint(
            landscape = MonthlyLandscape.TWILIGHT_BLOSSOM_LAKE,
            skyTopHex = 0xFFE6C2E8,
            skyHorizonHex = 0xFFFFDCE8,
            skyWordColorsHex = listOf(0xFF9F6BA8, 0xFFC06FA0, 0xFF7E5291),
            layers = listOf(
                ScenicLayerSpec(
                    role = LandscapeLayerRole.CELESTIAL,
                    buildPath = sunOrbPath(0.50f, 0.36f, 0.13f),
                    washColorHex = 0xFFFFF4D6, washAlpha = 0.68f,
                    wordColorsHex = listOf(0xFFE58C7D, 0xFFD46A8E, 0xFFEF9E66),
                    wordScale = 0.76f, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.HILL,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.56f, 0.24f to 0.44f, 0.50f to 0.54f, 0.78f to 0.42f, 1.02f to 0.56f), bottomY = 0.64f) },
                    washColorHex = 0xFFA27AA8, washAlpha = 0.44f,
                    wordColorsHex = listOf(0xFF784E8A, 0xFF5C3A6E, 0xFF8F629E),
                    wordScale = 0.88f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.WATER,
                    buildPath = waterBandPath(0.59f, 1.02f),
                    washColorHex = 0xFFE4B8D8, washAlpha = 0.52f,
                    wordColorsHex = listOf(0xFFD66A9E, 0xFF8E63A6, 0xFFC77AB0, 0xFF6A4E8C),
                    wordScale = 0.88f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.TRUNK,
                    buildPath = deciduousTrunksPath(listOf(
                        DeciduousTreeDef(0.16f, 0.66f, 0.40f, 0.20f),
                        DeciduousTreeDef(0.84f, 0.68f, 0.44f, 0.22f)
                    )),
                    washColorHex = 0xFF56323C, washAlpha = 0.58f,
                    wordColorsHex = listOf(0xFF5C313A, 0xFF3E1F28, 0xFF73424B),
                    wordScale = 0.66f, vertical = true, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOLIAGE,
                    buildPath = deciduousCanopiesPath(listOf(
                        DeciduousTreeDef(0.16f, 0.66f, 0.40f, 0.20f),
                        DeciduousTreeDef(0.84f, 0.68f, 0.44f, 0.22f)
                    )),
                    washColorHex = 0xFFEB75A9, washAlpha = 0.48f,
                    wordColorsHex = listOf(0xFFF699C2, 0xFFDB3E86, 0xFFB8246A, 0xFF8C1C54),
                    wordScale = 0.78f, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOREGROUND,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.86f, 0.28f to 0.90f, 0.72f to 0.88f, 1.02f to 0.82f)) },
                    washColorHex = 0xFF6B3C63, washAlpha = 0.40f,
                    wordColorsHex = listOf(0xFF7D3466, 0xFF4D2144, 0xFFA34B80),
                    wordScale = 0.84f
                )
            )
        )

        MonthlyLandscape.SPRING_CHERRY_ORCHARD -> LandscapeBlueprint(
            landscape = MonthlyLandscape.SPRING_CHERRY_ORCHARD,
            skyTopHex = 0xFFAAD8FA,
            skyHorizonHex = 0xFFF2F9FF,
            skyWordColorsHex = listOf(0xFF5B99CC, 0xFF7BB3E0, 0xFF4581B8),
            layers = listOf(
                ScenicLayerSpec(
                    role = LandscapeLayerRole.CLOUD,
                    buildPath = cloudPath(0.52f, 0.19f, 0.28f, 0.10f),
                    washColorHex = 0xFFFFFFFF, washAlpha = 0.56f,
                    wordColorsHex = listOf(0xFF76A9D1, 0xFF9AC2E0), wordScale = 0.82f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.HILL,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.58f, 0.28f to 0.46f, 0.62f to 0.56f, 1.02f to 0.44f)) },
                    washColorHex = 0xFF8FD18E, washAlpha = 0.48f,
                    wordColorsHex = listOf(0xFF469E52, 0xFF2F8040, 0xFF61B36A),
                    wordScale = 0.90f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.HILL,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.68f, 0.36f to 0.60f, 0.72f to 0.68f, 1.02f to 0.60f)) },
                    washColorHex = 0xFF6DBE6B, washAlpha = 0.52f,
                    wordColorsHex = listOf(0xFF2D853D, 0xFF1F662E, 0xFF4CA358),
                    wordScale = 0.92f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.WATER,
                    buildPath = meanderingRiverPath(0.58f, 1.02f, 0.52f, 0.46f, 0.50f, 0.03f, 0.16f),
                    washColorHex = 0xFFF5D8C6, washAlpha = 0.58f,
                    wordColorsHex = listOf(0xFFC47A8F, 0xFF9E6B5C, 0xFFD98DA2),
                    wordScale = 0.82f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.TRUNK,
                    buildPath = deciduousTrunksPath(listOf(
                        DeciduousTreeDef(0.18f, 0.82f, 0.46f, 0.24f),
                        DeciduousTreeDef(0.79f, 0.78f, 0.42f, 0.22f)
                    )),
                    washColorHex = 0xFF694436, washAlpha = 0.60f,
                    wordColorsHex = listOf(0xFF663F31, 0xFF472A20, 0xFF7D5242),
                    wordScale = 0.68f, vertical = true, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOLIAGE,
                    buildPath = deciduousCanopiesPath(listOf(
                        DeciduousTreeDef(0.18f, 0.82f, 0.46f, 0.24f),
                        DeciduousTreeDef(0.79f, 0.78f, 0.42f, 0.22f)
                    )),
                    washColorHex = 0xFFFFB7D1, washAlpha = 0.54f,
                    wordColorsHex = listOf(0xFFE86A98, 0xFFC93D75, 0xFFAD2860, 0xFFF288AF),
                    wordScale = 0.78f, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOREGROUND,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.88f, 0.22f to 0.84f, 0.80f to 0.84f, 1.02f to 0.88f)) },
                    washColorHex = 0xFF4AA158, washAlpha = 0.45f,
                    wordColorsHex = listOf(0xFF1F6E32, 0xFFD94A82, 0xFF2B803F),
                    wordScale = 0.84f
                )
            )
        )

        MonthlyLandscape.MISTY_RAINDROP_VALLEY -> LandscapeBlueprint(
            landscape = MonthlyLandscape.MISTY_RAINDROP_VALLEY,
            skyTopHex = 0xFF9EB4C9,
            skyHorizonHex = 0xFFDFEAF2,
            skyWordColorsHex = listOf(0xFF4E6C8A, 0xFF6B88A3, 0xFF3E5A75),
            layers = listOf(
                ScenicLayerSpec(
                    role = LandscapeLayerRole.CLOUD,
                    buildPath = cloudPath(0.32f, 0.20f, 0.36f, 0.13f),
                    washColorHex = 0xFF6E89A3, washAlpha = 0.34f,
                    wordColorsHex = listOf(0xFF3D5A75, 0xFF567491), wordScale = 0.86f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.MOUNTAIN,
                    buildPath = { W, H -> ridgePath(W, H, listOf(-0.02f to 0.56f, 0.22f to 0.36f, 0.45f to 0.52f, 0.72f to 0.32f, 1.02f to 0.54f)) },
                    washColorHex = 0xFF6A8D9E, washAlpha = 0.44f,
                    wordColorsHex = listOf(0xFF3F6B7A, 0xFF2F5361, 0xFF5A8594),
                    wordScale = 0.90f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.HILL,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.66f, 0.32f to 0.56f, 0.72f to 0.66f, 1.02f to 0.58f)) },
                    washColorHex = 0xFF5EA38C, washAlpha = 0.46f,
                    wordColorsHex = listOf(0xFF28735E, 0xFF1C5445, 0xFF3C8C74),
                    wordScale = 0.88f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.WATER,
                    buildPath = meanderingRiverPath(0.60f, 1.02f, 0.55f, 0.38f, 0.56f, 0.04f, 0.22f),
                    washColorHex = 0xFF7CB8D4, washAlpha = 0.54f,
                    wordColorsHex = listOf(0xFF24759C, 0xFF195878, 0xFF3B8EB5),
                    wordScale = 0.84f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.TRUNK,
                    buildPath = deciduousTrunksPath(listOf(
                        DeciduousTreeDef(0.16f, 0.82f, 0.44f, 0.20f),
                        DeciduousTreeDef(0.84f, 0.80f, 0.40f, 0.20f)
                    )),
                    washColorHex = 0xFF4F3E32, washAlpha = 0.56f,
                    wordColorsHex = listOf(0xFF4D3B2E, 0xFF36281F),
                    wordScale = 0.66f, vertical = true, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOLIAGE,
                    buildPath = deciduousCanopiesPath(listOf(
                        DeciduousTreeDef(0.16f, 0.82f, 0.44f, 0.20f),
                        DeciduousTreeDef(0.84f, 0.80f, 0.40f, 0.20f)
                    )),
                    washColorHex = 0xFF3E9E89, washAlpha = 0.46f,
                    wordColorsHex = listOf(0xFF56B8A2, 0xFF207A67, 0xFF145446, 0xFF2F8C78),
                    wordScale = 0.78f, boldBias = true
                )
            )
        )

        MonthlyLandscape.SUNLIT_WILDFLOWER_MEADOW -> LandscapeBlueprint(
            landscape = MonthlyLandscape.SUNLIT_WILDFLOWER_MEADOW,
            skyTopHex = 0xFF7EC5F5,
            skyHorizonHex = 0xFFEAF7FF,
            skyWordColorsHex = listOf(0xFF2B7AB8, 0xFF4C96CC, 0xFF1F6399),
            layers = listOf(
                ScenicLayerSpec(
                    role = LandscapeLayerRole.CELESTIAL,
                    buildPath = sunOrbPath(0.80f, 0.20f, 0.11f),
                    washColorHex = 0xFFFFE57F, washAlpha = 0.72f,
                    wordColorsHex = listOf(0xFFD9820B, 0xFFB86600, 0xFFEBA015),
                    wordScale = 0.74f, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.CLOUD,
                    buildPath = cloudPath(0.26f, 0.20f, 0.26f, 0.10f),
                    washColorHex = 0xFFFFFFFF, washAlpha = 0.56f,
                    wordColorsHex = listOf(0xFF5B99C4, 0xFF7FB3D9), wordScale = 0.82f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.HILL,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.62f, 0.30f to 0.48f, 0.64f to 0.58f, 1.02f to 0.48f)) },
                    washColorHex = 0xFF7BC96F, washAlpha = 0.50f,
                    wordColorsHex = listOf(0xFF3E9435, 0xFF2B7325, 0xFF5EB052),
                    wordScale = 0.90f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.TRUNK,
                    buildPath = deciduousTrunksPath(listOf(
                        DeciduousTreeDef(0.22f, 0.78f, 0.48f, 0.26f),
                        DeciduousTreeDef(0.68f, 0.74f, 0.36f, 0.18f)
                    )),
                    washColorHex = 0xFF6B4730, washAlpha = 0.60f,
                    wordColorsHex = listOf(0xFF63402A, 0xFF42291A, 0xFF7A5238),
                    wordScale = 0.68f, vertical = true, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOLIAGE,
                    buildPath = deciduousCanopiesPath(listOf(
                        DeciduousTreeDef(0.22f, 0.78f, 0.48f, 0.26f),
                        DeciduousTreeDef(0.68f, 0.74f, 0.36f, 0.18f)
                    )),
                    washColorHex = 0xFF4CAF50, washAlpha = 0.50f,
                    wordColorsHex = listOf(0xFF78C23B, 0xFF2E8B32, 0xFF1D6622, 0xFF4AA336),
                    wordScale = 0.78f, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOREGROUND,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.78f, 0.34f to 0.74f, 0.70f to 0.80f, 1.02f to 0.74f)) },
                    washColorHex = 0xFF9ED977, washAlpha = 0.52f,
                    wordColorsHex = listOf(0xFF2A7A2C, 0xFFD93B78, 0xFFCC8500, 0xFF7A39EA),
                    wordScale = 0.82f, boldBias = true
                )
            )
        )

        MonthlyLandscape.GOLDEN_COASTAL_CLIFFS -> LandscapeBlueprint(
            landscape = MonthlyLandscape.GOLDEN_COASTAL_CLIFFS,
            skyTopHex = 0xFF6DBFF2,
            skyHorizonHex = 0xFFFFEFC7,
            skyWordColorsHex = listOf(0xFF2E79B0, 0xFF4A92C4, 0xFFD1862C),
            layers = listOf(
                ScenicLayerSpec(
                    role = LandscapeLayerRole.CELESTIAL,
                    buildPath = sunOrbPath(0.64f, 0.34f, 0.12f),
                    washColorHex = 0xFFFFD95C, washAlpha = 0.76f,
                    wordColorsHex = listOf(0xFFD96D00, 0xFFB85200, 0xFFEB9814),
                    wordScale = 0.74f, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.WATER,
                    buildPath = waterBandPath(0.50f, 1.02f),
                    washColorHex = 0xFF26A6C9, washAlpha = 0.54f,
                    wordColorsHex = listOf(0xFF0E6C8A, 0xFF0A4F6B, 0xFF1F8AA8, 0xFFD4963A),
                    wordScale = 0.88f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.HILL,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.52f, 0.18f to 0.56f, 0.34f to 0.68f, 0.44f to 1.02f)) },
                    washColorHex = 0xFFC7A474, washAlpha = 0.54f,
                    wordColorsHex = listOf(0xFF7D5D38, 0xFF5C4226, 0xFF99754A),
                    wordScale = 0.86f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.TRUNK,
                    buildPath = pineTrunksPath(listOf(
                        PineTreeDef(0.11f, 0.56f, 0.30f, 0.11f),
                        PineTreeDef(0.24f, 0.60f, 0.25f, 0.09f)
                    )),
                    washColorHex = 0xFF5C3B28, washAlpha = 0.58f,
                    wordColorsHex = listOf(0xFF593824, 0xFF3B2315),
                    wordScale = 0.64f, vertical = true, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOLIAGE,
                    buildPath = pineFoliagePath(listOf(
                        PineTreeDef(0.11f, 0.56f, 0.30f, 0.11f),
                        PineTreeDef(0.24f, 0.60f, 0.25f, 0.09f)
                    ), tiers = 4),
                    washColorHex = 0xFF2B6E47, washAlpha = 0.52f,
                    wordColorsHex = listOf(0xFF4CA35D, 0xFF24663E, 0xFF16472A),
                    wordScale = 0.74f, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOREGROUND,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.52f, 0.16f to 0.52f, 0.36f to 0.62f, 0.38f to 0.68f, -0.02f to 0.62f), bottomY = 0.68f) },
                    washColorHex = 0xFF5BB054, washAlpha = 0.54f,
                    wordColorsHex = listOf(0xFF287528, 0xFF409138),
                    wordScale = 0.76f
                )
            )
        )

        MonthlyLandscape.SUNSET_BEACH_PALMS -> LandscapeBlueprint(
            landscape = MonthlyLandscape.SUNSET_BEACH_PALMS,
            skyTopHex = 0xFF8C55A8,
            skyHorizonHex = 0xFFFFB27D,
            skyWordColorsHex = listOf(0xFFD94A78, 0xFF6B3E8C, 0xFFE6783E),
            layers = listOf(
                ScenicLayerSpec(
                    role = LandscapeLayerRole.CELESTIAL,
                    buildPath = sunOrbPath(0.50f, 0.48f, 0.14f),
                    washColorHex = 0xFFFFDF73, washAlpha = 0.78f,
                    wordColorsHex = listOf(0xFFD94336, 0xFFCC6800, 0xFFEB8A1C),
                    wordScale = 0.76f, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.WATER,
                    buildPath = waterBandPath(0.54f, 0.84f),
                    washColorHex = 0xFFD97288, washAlpha = 0.52f,
                    wordColorsHex = listOf(0xFF7A3A78, 0xFFBD486D, 0xFFE07F3E, 0xFF4D2966),
                    wordScale = 0.88f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOREGROUND,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.78f, 0.34f to 0.82f, 0.74f to 0.78f, 1.02f to 0.84f)) },
                    washColorHex = 0xFFE6B685, washAlpha = 0.62f,
                    wordColorsHex = listOf(0xFF9C5F30, 0xFF7A4420, 0xFFB87842),
                    wordScale = 0.88f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.TRUNK,
                    buildPath = palmTrunksPath(listOf(
                        PalmDef(0.14f, 0.94f, 0.25f, 0.34f, 0.28f),
                        PalmDef(0.86f, 0.92f, 0.75f, 0.38f, 0.26f)
                    )),
                    washColorHex = 0xFF4F2B36, washAlpha = 0.68f,
                    wordColorsHex = listOf(0xFF4D2532, 0xFF331722, 0xFF663442),
                    wordScale = 0.64f, vertical = true, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOLIAGE,
                    buildPath = palmFrondsPath(listOf(
                        PalmDef(0.14f, 0.94f, 0.25f, 0.34f, 0.28f),
                        PalmDef(0.86f, 0.92f, 0.75f, 0.38f, 0.26f)
                    )),
                    washColorHex = 0xFF284F4A, washAlpha = 0.56f,
                    wordColorsHex = listOf(0xFF1F634D, 0xFF124034, 0xFF347D5B),
                    wordScale = 0.72f, boldBias = true
                )
            )
        )

        MonthlyLandscape.SUNFLOWER_VALLEY -> LandscapeBlueprint(
            landscape = MonthlyLandscape.SUNFLOWER_VALLEY,
            skyTopHex = 0xFF8CCBF0,
            skyHorizonHex = 0xFFFFF4D6,
            skyWordColorsHex = listOf(0xFF3A82B5, 0xFF5A9CC9, 0xFFD99636),
            layers = listOf(
                ScenicLayerSpec(
                    role = LandscapeLayerRole.CELESTIAL,
                    buildPath = sunOrbPath(0.22f, 0.22f, 0.10f),
                    washColorHex = 0xFFFFE169, washAlpha = 0.74f,
                    wordColorsHex = listOf(0xFFD97706, 0xFFB45309), wordScale = 0.74f, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.HILL,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.58f, 0.30f to 0.44f, 0.64f to 0.56f, 1.02f to 0.46f)) },
                    washColorHex = 0xFF8DB565, washAlpha = 0.52f,
                    wordColorsHex = listOf(0xFF547D32, 0xFF3C5E22, 0xFF6B9444),
                    wordScale = 0.90f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOLIAGE,
                    buildPath = cypressRowPath(listOf(0.56f, 0.62f, 0.68f, 0.74f, 0.80f), 0.66f, listOf(0.30f, 0.24f, 0.34f, 0.28f, 0.22f)),
                    washColorHex = 0xFF2D5936, washAlpha = 0.56f,
                    wordColorsHex = listOf(0xFF285C33, 0xFF1A4022, 0xFF3D7A45),
                    wordScale = 0.70f, vertical = true, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.HILL,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.68f, 0.36f to 0.60f, 0.74f to 0.70f, 1.02f to 0.62f)) },
                    washColorHex = 0xFFE3B84F, washAlpha = 0.54f,
                    wordColorsHex = listOf(0xFFB37400, 0xFF8C5600, 0xFFD49212),
                    wordScale = 0.88f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOREGROUND,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.82f, 0.28f to 0.76f, 0.66f to 0.84f, 1.02f to 0.76f)) },
                    washColorHex = 0xFFD99829, washAlpha = 0.56f,
                    wordColorsHex = listOf(0xFF7D4500, 0xFF477328, 0xFFBF6D00, 0xFF5C3100),
                    wordScale = 0.84f, boldBias = true
                )
            )
        )

        MonthlyLandscape.EARLY_AUTUMN_RIVER -> LandscapeBlueprint(
            landscape = MonthlyLandscape.EARLY_AUTUMN_RIVER,
            skyTopHex = 0xFFA2C8E8,
            skyHorizonHex = 0xFFFFEBCC,
            skyWordColorsHex = listOf(0xFF4E7CA3, 0xFF7097B8, 0xFFC77F44),
            layers = listOf(
                ScenicLayerSpec(
                    role = LandscapeLayerRole.HILL,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.56f, 0.26f to 0.42f, 0.60f to 0.54f, 1.02f to 0.44f)) },
                    washColorHex = 0xFFC49D6A, washAlpha = 0.48f,
                    wordColorsHex = listOf(0xFF8C6239, 0xFF6B4726, 0xFFA8784A),
                    wordScale = 0.90f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.HILL,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.68f, 0.34f to 0.58f, 0.72f to 0.68f, 1.02f to 0.60f)) },
                    washColorHex = 0xFF919E57, washAlpha = 0.50f,
                    wordColorsHex = listOf(0xFF57662A, 0xFF3F4D1C, 0xFF738239),
                    wordScale = 0.88f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.WATER,
                    buildPath = meanderingRiverPath(0.56f, 1.02f, 0.48f, 0.56f, 0.46f, 0.03f, 0.19f),
                    washColorHex = 0xFF6EAAD1, washAlpha = 0.56f,
                    wordColorsHex = listOf(0xFF286C96, 0xFF1A4F73, 0xFF468AB5),
                    wordScale = 0.84f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.TRUNK,
                    buildPath = deciduousTrunksPath(listOf(
                        DeciduousTreeDef(0.17f, 0.84f, 0.46f, 0.22f),
                        DeciduousTreeDef(0.83f, 0.80f, 0.42f, 0.21f)
                    )),
                    washColorHex = 0xFF5C3A29, washAlpha = 0.60f,
                    wordColorsHex = listOf(0xFF5C3724, 0xFF3D2216, 0xFF734832),
                    wordScale = 0.66f, vertical = true, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOLIAGE,
                    buildPath = deciduousCanopiesPath(listOf(
                        DeciduousTreeDef(0.17f, 0.84f, 0.46f, 0.22f),
                        DeciduousTreeDef(0.83f, 0.80f, 0.42f, 0.21f)
                    )),
                    washColorHex = 0xFFD98A36, washAlpha = 0.52f,
                    wordColorsHex = listOf(0xFFD9821E, 0xFFC2531D, 0xFF9E3219, 0xFFB86B1A),
                    wordScale = 0.78f, boldBias = true
                )
            )
        )

        MonthlyLandscape.AUTUMN_FOREST_LAKE -> LandscapeBlueprint(
            landscape = MonthlyLandscape.AUTUMN_FOREST_LAKE,
            skyTopHex = 0xFF99B2CC,
            skyHorizonHex = 0xFFFFD8A8,
            skyWordColorsHex = listOf(0xFF4D6B8A, 0xFFB86E3B, 0xFF6B85A1),
            layers = listOf(
                ScenicLayerSpec(
                    role = LandscapeLayerRole.MOUNTAIN,
                    buildPath = { W, H -> ridgePath(W, H, listOf(-0.02f to 0.54f, 0.20f to 0.36f, 0.44f to 0.48f, 0.66f to 0.32f, 0.86f to 0.46f, 1.02f to 0.52f), bottomY = 0.62f) },
                    washColorHex = 0xFF8C7A8A, washAlpha = 0.44f,
                    wordColorsHex = listOf(0xFF6E576B, 0xFF523E4F, 0xFF876C82),
                    wordScale = 0.88f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.WATER,
                    buildPath = waterBandPath(0.60f, 1.02f),
                    washColorHex = 0xFF829CB5, washAlpha = 0.54f,
                    wordColorsHex = listOf(0xFF2E5C80, 0xFFBA5628, 0xFF9C3522, 0xFF3E4E6E),
                    wordScale = 0.88f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.TRUNK,
                    buildPath = deciduousTrunksPath(listOf(
                        DeciduousTreeDef(0.14f, 0.66f, 0.42f, 0.20f),
                        DeciduousTreeDef(0.32f, 0.64f, 0.34f, 0.16f),
                        DeciduousTreeDef(0.72f, 0.65f, 0.38f, 0.19f),
                        DeciduousTreeDef(0.88f, 0.67f, 0.44f, 0.21f)
                    )),
                    washColorHex = 0xFF4D2E1E, washAlpha = 0.64f,
                    wordColorsHex = listOf(0xFF4F2E1E, 0xFF331B10, 0xFF693E2A),
                    wordScale = 0.62f, vertical = true, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOLIAGE,
                    buildPath = deciduousCanopiesPath(listOf(
                        DeciduousTreeDef(0.14f, 0.66f, 0.42f, 0.20f),
                        DeciduousTreeDef(0.32f, 0.64f, 0.34f, 0.16f),
                        DeciduousTreeDef(0.72f, 0.65f, 0.38f, 0.19f),
                        DeciduousTreeDef(0.88f, 0.67f, 0.44f, 0.21f)
                    )),
                    washColorHex = 0xFFD95826, washAlpha = 0.52f,
                    wordColorsHex = listOf(0xFFD98A16, 0xFFCC441A, 0xFF9E1F1F, 0xFF7D1919),
                    wordScale = 0.74f, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOREGROUND,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.88f, 0.24f to 0.92f, 0.76f to 0.90f, 1.02f to 0.86f)) },
                    washColorHex = 0xFF8C3B1F, washAlpha = 0.52f,
                    wordColorsHex = listOf(0xFF6E2712, 0xFFA84C1C, 0xFF4D1A0B),
                    wordScale = 0.82f
                )
            )
        )

        MonthlyLandscape.MOONLIT_MISTY_PINES -> LandscapeBlueprint(
            landscape = MonthlyLandscape.MOONLIT_MISTY_PINES,
            skyTopHex = 0xFF282D54,
            skyHorizonHex = 0xFF63608A,
            skyWordColorsHex = listOf(0xFFAEB5E6, 0xFF8991CC, 0xFFD1C6F0),
            layers = listOf(
                ScenicLayerSpec(
                    role = LandscapeLayerRole.CELESTIAL,
                    buildPath = crescentMoonPath(0.74f, 0.24f, 0.13f),
                    washColorHex = 0xFFFFF2B8, washAlpha = 0.82f,
                    wordColorsHex = listOf(0xFFFFF4C4, 0xFFE8D174, 0xFFC7A844),
                    wordScale = 0.70f, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.CLOUD,
                    buildPath = cloudPath(0.32f, 0.26f, 0.30f, 0.10f),
                    washColorHex = 0xFF8E91BA, washAlpha = 0.34f,
                    wordColorsHex = listOf(0xFFC2C6E8, 0xFF9EA4D1), wordScale = 0.82f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.MOUNTAIN,
                    buildPath = { W, H -> ridgePath(W, H, listOf(-0.02f to 0.62f, 0.22f to 0.38f, 0.44f to 0.52f, 0.70f to 0.36f, 1.02f to 0.58f), bottomY = 0.72f) },
                    washColorHex = 0xFF424670, washAlpha = 0.56f,
                    wordColorsHex = listOf(0xFF9DA3CF, 0xFF7B81B5, 0xFF5D6296),
                    wordScale = 0.88f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.WATER,
                    buildPath = waterBandPath(0.68f, 1.02f),
                    washColorHex = 0xFF2D3359, washAlpha = 0.62f,
                    wordColorsHex = listOf(0xFF9EA6DB, 0xFFD9C77E, 0xFF6B73AB),
                    wordScale = 0.86f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.TRUNK,
                    buildPath = pineTrunksPath(listOf(
                        PineTreeDef(0.10f, 0.88f, 0.46f, 0.15f),
                        PineTreeDef(0.24f, 0.84f, 0.36f, 0.12f),
                        PineTreeDef(0.37f, 0.78f, 0.28f, 0.10f),
                        PineTreeDef(0.84f, 0.88f, 0.44f, 0.15f)
                    )),
                    washColorHex = 0xFF261E2B, washAlpha = 0.70f,
                    wordColorsHex = listOf(0xFF9989A6, 0xFF70607D),
                    wordScale = 0.62f, vertical = true, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOLIAGE,
                    buildPath = pineFoliagePath(listOf(
                        PineTreeDef(0.10f, 0.88f, 0.46f, 0.15f),
                        PineTreeDef(0.24f, 0.84f, 0.36f, 0.12f),
                        PineTreeDef(0.37f, 0.78f, 0.28f, 0.10f),
                        PineTreeDef(0.84f, 0.88f, 0.44f, 0.15f)
                    ), tiers = 5),
                    washColorHex = 0xFF172C3D, washAlpha = 0.66f,
                    wordColorsHex = listOf(0xFF7BA1C2, 0xFF4B7599, 0xFF8BC4C9, 0xFF335978),
                    wordScale = 0.76f, boldBias = true
                )
            )
        )

        MonthlyLandscape.WINTER_EVERGREEN_DUSK -> LandscapeBlueprint(
            landscape = MonthlyLandscape.WINTER_EVERGREEN_DUSK,
            skyTopHex = 0xFF7D78B8,
            skyHorizonHex = 0xFFFFD6DF,
            skyWordColorsHex = listOf(0xFF4B478A, 0xFF8A5991, 0xFFB86B89),
            layers = listOf(
                ScenicLayerSpec(
                    role = LandscapeLayerRole.CELESTIAL,
                    buildPath = sunOrbPath(0.50f, 0.40f, 0.13f),
                    washColorHex = 0xFFFFEAB5, washAlpha = 0.74f,
                    wordColorsHex = listOf(0xFFD97254, 0xFFCC5882, 0xFFEB983D),
                    wordScale = 0.74f, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.HILL,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.62f, 0.28f to 0.52f, 0.56f to 0.60f, 0.82f to 0.50f, 1.02f to 0.62f)) },
                    washColorHex = 0xFFD9DCEB, washAlpha = 0.56f,
                    wordColorsHex = listOf(0xFF6B6E99, 0xFF4E507A, 0xFF8285B0),
                    wordScale = 0.88f
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.TRUNK,
                    buildPath = pineTrunksPath(listOf(
                        PineTreeDef(0.12f, 0.88f, 0.46f, 0.16f),
                        PineTreeDef(0.27f, 0.84f, 0.36f, 0.13f),
                        PineTreeDef(0.73f, 0.84f, 0.38f, 0.14f),
                        PineTreeDef(0.88f, 0.89f, 0.48f, 0.17f)
                    )),
                    washColorHex = 0xFF52352C, washAlpha = 0.64f,
                    wordColorsHex = listOf(0xFF59382E, 0xFF3B221B, 0xFF70483C),
                    wordScale = 0.64f, vertical = true, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOLIAGE,
                    buildPath = pineFoliagePath(listOf(
                        PineTreeDef(0.12f, 0.88f, 0.46f, 0.16f),
                        PineTreeDef(0.27f, 0.84f, 0.36f, 0.13f),
                        PineTreeDef(0.73f, 0.84f, 0.38f, 0.14f),
                        PineTreeDef(0.88f, 0.89f, 0.48f, 0.17f)
                    ), tiers = 5),
                    washColorHex = 0xFF1F4E46, washAlpha = 0.56f,
                    wordColorsHex = listOf(0xFFE6ECF7, 0xFF2B6E60, 0xFF1A5247, 0xFF123B34),
                    wordScale = 0.76f, boldBias = true
                ),
                ScenicLayerSpec(
                    role = LandscapeLayerRole.FOREGROUND,
                    buildPath = { W, H -> smoothHillPath(W, H, listOf(-0.02f to 0.82f, 0.36f to 0.76f, 0.70f to 0.84f, 1.02f to 0.78f)) },
                    washColorHex = 0xFFF2F0FA, washAlpha = 0.64f,
                    wordColorsHex = listOf(0xFF626594, 0xFF8C5482, 0xFF474A75),
                    wordScale = 0.88f
                )
            )
        )
    }
}
