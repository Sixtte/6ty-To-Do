package com.example.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.ui.components.ConstellationLayout
import kotlin.math.hypot

/**
 * Off-screen Canvas renderer producing a rounded midnight bitmap of the user's
 * all-time Gratitude Galaxy for the standalone home screen widget.
 */
object GratitudeGalaxyBitmapRenderer {

    fun render(
        layout: ConstellationLayout,
        widthPx: Int,
        heightPx: Int,
        density: Float
    ): Bitmap {
        val safeW = widthPx.coerceIn(220, 1024)
        val safeH = heightPx.coerceIn(120, 768)
        val scale = density.coerceIn(1f, 3f)

        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cornerRadius = 24f * scale
        val bounds = RectF(0f, 0f, safeW.toFloat(), safeH.toFloat())
        val clipPath = Path().apply {
            addRoundRect(bounds, cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        // 1. Deep midnight vertical gradient sky
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, safeH.toFloat(),
                intArrayOf(
                    Color.parseColor("#080C1C"),
                    Color.parseColor("#111632"),
                    Color.parseColor("#1D152E")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(bounds, bgPaint)

        val maxDim = maxOf(safeW, safeH).toFloat()
        val minDim = minOf(safeW, safeH).toFloat()

        // 2. Soft cool indigo nebula glow (upper-left)
        drawRadialGlow(
            canvas = canvas,
            cx = safeW * 0.24f,
            cy = safeH * 0.28f,
            radius = maxDim * 0.56f,
            colors = intArrayOf(
                Color.argb(48, 0x4C, 0x68, 0xC8),
                Color.TRANSPARENT
            )
        )

        // 3. Soft warm rose-violet nebula glow (lower-right)
        drawRadialGlow(
            canvas = canvas,
            cx = safeW * 0.78f,
            cy = safeH * 0.68f,
            radius = maxDim * 0.50f,
            colors = intArrayOf(
                Color.argb(52, 0xB5, 0x5A, 0x9A),
                Color.TRANSPARENT
            )
        )

        // 4. Warm galactic core glow slightly above the bottom HUD text
        val coreX = safeW * 0.50f
        val coreY = safeH * 0.44f
        drawRadialGlow(
            canvas = canvas,
            cx = coreX,
            cy = coreY,
            radius = minDim * 0.62f,
            colors = intArrayOf(
                Color.argb(66, 0xFF, 0xE9, 0xC6),
                Color.argb(28, 0xE0, 0x8C, 0xB8),
                Color.TRANSPARENT
            )
        )

        // 5. Word-derived stardust motes
        val motePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (mote in layout.stardust) {
            val rgb = mote.colorHex.toInt() and 0x00FFFFFF
            val alpha = (mote.baseAlpha * 255f).toInt().coerceIn(24, 230)
            motePaint.color = (alpha shl 24) or rgb
            val cx = mote.normalizedX * safeW
            val cy = mapGalaxyY(mote.normalizedY, safeH.toFloat())
            val r = (mote.radiusDp * 0.75f * scale).coerceAtLeast(1.1f)
            canvas.drawCircle(cx, cy, r, motePaint)
        }

        if (layout.stars.isEmpty()) {
            drawGuidingStar(canvas, coreX, safeH * 0.39f, scale)
        } else {
            // 6. Delicate spiral arm connecting filaments
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeWidth = (0.85f * scale).coerceAtLeast(1.2f)
                strokeCap = Paint.Cap.ROUND
            }
            for ((fromIdx, toIdx) in layout.connections) {
                val from = layout.stars.getOrNull(fromIdx) ?: continue
                val to = layout.stars.getOrNull(toIdx) ?: continue
                val x1 = from.normalizedX * safeW
                val y1 = mapGalaxyY(from.normalizedY, safeH.toFloat())
                val x2 = to.normalizedX * safeW
                val y2 = mapGalaxyY(to.normalizedY, safeH.toFloat())
                if (hypot(x2 - x1, y2 - y1) < 1f) continue
                linePaint.shader = LinearGradient(
                    x1, y1, x2, y2,
                    intArrayOf(
                        withAlpha(from.glowColorHex, 52),
                        Color.argb(42, 0xD9, 0xE3, 0xFF),
                        withAlpha(to.glowColorHex, 52)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawLine(x1, y1, x2, y2, linePaint)
            }

            // 7. Mood-tinted glowing memory stars
            val corePaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val flarePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeWidth = (1.0f * scale).coerceAtLeast(1.3f)
                strokeCap = Paint.Cap.ROUND
            }
            for (star in layout.stars) {
                val cx = star.normalizedX * safeW
                val cy = mapGalaxyY(star.normalizedY, safeH.toFloat())
                val r = (star.baseRadiusDp * 0.85f * scale).coerceIn(2.6f, 9.5f * scale)
                val haloR = r * 4.1f

                drawRadialGlow(
                    canvas = canvas,
                    cx = cx,
                    cy = cy,
                    radius = haloR,
                    colors = intArrayOf(
                        withAlpha(star.glowColorHex, (150 * star.brightness).toInt().coerceIn(80, 210)),
                        withAlpha(star.glowColorHex, (52 * star.brightness).toInt().coerceIn(24, 90)),
                        Color.TRANSPARENT
                    )
                )

                if (star.hasFlare) {
                    val flareLen = r * 2.5f
                    flarePaint.color = withAlpha(star.glowColorHex, (140 * star.brightness).toInt().coerceIn(70, 190))
                    canvas.drawLine(cx - flareLen, cy, cx + flareLen, cy, flarePaint)
                    canvas.drawLine(cx, cy - flareLen, cx, cy + flareLen, flarePaint)
                }

                corePaint.color = withAlpha(star.glowColorHex, 232)
                canvas.drawCircle(cx, cy, r * 1.12f, corePaint)

                corePaint.color = Color.parseColor("#FFFCF2")
                canvas.drawCircle(cx, cy, r * 0.72f, corePaint)
            }
        }

        // 8. Soft bottom scrim for crisp white HUD text legibility
        val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, safeH * 0.42f, 0f, safeH.toFloat(),
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(120, 0x08, 0x0C, 0x1C),
                    Color.argb(215, 0x08, 0x0C, 0x1C)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, safeH * 0.42f, safeW.toFloat(), safeH.toFloat(), scrimPaint)

        // 9. Delicate inner rim border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (1.2f * scale).coerceAtLeast(1.5f)
            color = Color.argb(46, 0xFF, 0xFF, 0xFF)
        }
        val inset = borderPaint.strokeWidth / 2f
        canvas.drawRoundRect(
            RectF(inset, inset, safeW - inset, safeH - inset),
            cornerRadius,
            cornerRadius,
            borderPaint
        )

        canvas.restore()
        return bitmap
    }

    /** Slightly lifts the starfield center so stars breathe nicely above the bottom text scrim. */
    private fun mapGalaxyY(normalizedY: Float, height: Float): Float {
        return height * (0.08f + normalizedY * 0.74f)
    }

    private fun drawGuidingStar(canvas: Canvas, cx: Float, cy: Float, scale: Float) {
        val ringRadius = 18f * scale
        drawRadialGlow(
            canvas = canvas,
            cx = cx,
            cy = cy,
            radius = ringRadius * 2.1f,
            colors = intArrayOf(
                Color.argb(40, 0xFF, 0xF3, 0xD6),
                Color.TRANSPARENT
            )
        )
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.3f * scale
            color = Color.argb(135, 0xDC, 0xE6, 0xFF)
            pathEffect = DashPathEffect(floatArrayOf(6f * scale, 6f * scale), 0f)
        }
        canvas.drawCircle(cx, cy, ringRadius, ringPaint)

        val arm = 7.5f * scale
        val crossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 1.4f * scale
            strokeCap = Paint.Cap.ROUND
            color = Color.argb(190, 0xFF, 0xF3, 0xD6)
        }
        canvas.drawLine(cx - arm, cy, cx + arm, cy, crossPaint)
        canvas.drawLine(cx, cy - arm, cx, cy + arm, crossPaint)
    }

    private fun drawRadialGlow(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        colors: IntArray
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(cx, cy, radius.coerceAtLeast(1f), colors, null, Shader.TileMode.CLAMP)
        }
        canvas.drawCircle(cx, cy, radius, paint)
    }

    private fun withAlpha(argbLong: Long, alpha: Int): Int {
        val rgb = argbLong.toInt() and 0x00FFFFFF
        return (alpha.coerceIn(0, 255) shl 24) or rgb
    }
}
