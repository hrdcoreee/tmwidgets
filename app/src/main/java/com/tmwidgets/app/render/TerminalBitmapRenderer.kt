package com.tmwidgets.app.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.tmwidgets.app.model.FontScalePreset
import com.tmwidgets.app.tui.ResolvedTerminalPalette
import com.tmwidgets.app.tui.TerminalDocument
import com.tmwidgets.app.tui.TerminalTheme
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class TerminalRenderOptions(
    val palette: ResolvedTerminalPalette,
    val opacity: Float,
    val fontScale: FontScalePreset,
    val regularTypeface: Typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL),
    val boldTypeface: Typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD),
    val crtEnabled: Boolean = false,
    val crtScanlines: Boolean = true,
    val crtGlow: Boolean = true
)

object TerminalBitmapRenderer {

    private const val MIN_WIDTH_PX = 200
    private const val MIN_HEIGHT_PX = 120
    private const val MAX_WIDTH_PX = 1080
    private const val MAX_HEIGHT_PX = 900
    private const val LINE_SPACING_FACTOR = 1.16f

    fun render(
        document: TerminalDocument,
        theme: TerminalTheme,
        opacity: Float,
        fontScale: FontScalePreset,
        widthPx: Int,
        heightPx: Int,
        cornerRadiusPx: Float = 24f
    ): Bitmap = render(
        document = document,
        options = TerminalRenderOptions(
            palette = theme.toResolvedPalette(),
            opacity = opacity,
            fontScale = fontScale
        ),
        widthPx = widthPx,
        heightPx = heightPx,
        cornerRadiusPx = cornerRadiusPx
    )

    fun measureLineToCharRatio(regularTypeface: Typeface): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = regularTypeface
            textSize = 100f
        }
        val refCharW = paint.measureText("M").coerceAtLeast(1f)
        val fm = paint.fontMetrics
        val refLineH = (fm.descent - fm.ascent) * LINE_SPACING_FACTOR
        return (refLineH / refCharW).coerceIn(1.2f, 2.8f)
    }

    fun render(
        document: TerminalDocument,
        options: TerminalRenderOptions,
        widthPx: Int,
        heightPx: Int,
        cornerRadiusPx: Float = 24f
    ): Bitmap {
        val (safeW, safeH) = clampDimensions(widthPx, heightPx)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.TRANSPARENT)

        val palette = options.palette
        val alpha = (options.opacity.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(
                alpha,
                Color.red(palette.background),
                Color.green(palette.background),
                Color.blue(palette.background)
            )
            style = Paint.Style.FILL
        }

        val defaultRadius = cornerRadiusPx.coerceAtMost(min(safeW, safeH) / 6f)
        val bgRect: RectF

        if (document.lines.isNotEmpty() && document.columns > 0) {
            val padX = (safeW * 0.025f).coerceIn(6f, 20f)
            val padY = (safeH * 0.035f).coerceIn(6f, 20f)
            val availW = (safeW - padX * 2f).coerceAtLeast(10f)
            val availH = (safeH - padY * 2f).coerceAtLeast(10f)

            val refSize = 100f
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                typeface = options.regularTypeface
                textSize = refSize
            }
            val refCharW = paint.measureText("M").coerceAtLeast(1f)
            val refMetrics = paint.fontMetrics
            val refLineH = (refMetrics.descent - refMetrics.ascent) * LINE_SPACING_FACTOR

            val maxSizeByWidth = (availW / (document.columns * refCharW)) * refSize
            val maxSizeByHeight = (availH / (document.lines.size * refLineH)) * refSize
            val fittedSize = min(maxSizeByWidth, maxSizeByHeight)
            val finalSize = (fittedSize * options.fontScale.factor.coerceAtMost(1.0f)).coerceAtLeast(8f)

            paint.textSize = finalSize
            val cellWidth = paint.measureText("M").coerceAtLeast(1f)
            val fm = paint.fontMetrics
            val glyphHeight = fm.descent - fm.ascent
            val lineHeight = glyphHeight * LINE_SPACING_FACTOR
            val totalGridW = document.columns * cellWidth
            val totalGridH = document.lines.size * lineHeight

            val startX = (safeW - totalGridW) / 2f
            val startY = (safeH - totalGridH) / 2f

            // Hug the rendered TUI grid snugly so dense/odd launcher grids never show dead background slabs
            val winPadX = (cellWidth * 0.75f).coerceIn(8f, 20f)
            val winPadY = (lineHeight * 0.35f).coerceIn(8f, 18f)
            bgRect = RectF(
                (startX - winPadX).coerceAtLeast(0f),
                (startY - winPadY).coerceAtLeast(0f),
                (startX + totalGridW + winPadX).coerceAtMost(safeW.toFloat()),
                (startY + totalGridH + winPadY).coerceAtMost(safeH.toFloat())
            )
            val radius = defaultRadius.coerceAtMost(min(bgRect.width(), bgRect.height()) / 6f)
            canvas.drawRoundRect(bgRect, radius, radius, bgPaint)

            val baseOffsetFromTop = -fm.ascent + (lineHeight - glyphHeight) / 2f
            val glowRadius = (finalSize * 0.24f).coerceIn(2f, 8f)

            for ((rowIndex, line) in document.lines.withIndex()) {
                val baselineY = startY + rowIndex * lineHeight + baseOffsetFromTop
                var col = 0
                for (span in line.spans) {
                    if (span.text.isEmpty()) continue
                    val spanColor = palette.colorFor(span.role)
                    paint.color = spanColor
                    paint.typeface = if (span.bold) options.boldTypeface else options.regularTypeface
                    paint.textScaleX = 1f

                    if (options.crtEnabled && options.crtGlow) {
                        val glowColor = Color.argb(
                            175,
                            Color.red(spanColor),
                            Color.green(spanColor),
                            Color.blue(spanColor)
                        )
                        paint.setShadowLayer(glowRadius, 0f, 0f, glowColor)
                    } else {
                        paint.clearShadowLayer()
                    }

                    if (isPureAsciiOrSimple(span.text)) {
                        val x = startX + col * cellWidth
                        canvas.drawText(span.text, x, baselineY, paint)
                        col += span.text.length
                    } else {
                        for (ch in span.text) {
                            val x = startX + col * cellWidth
                            if (ch == ' ') {
                                col++
                                continue
                            }
                            if (isBlockGlyph(ch)) {
                                drawBlockGlyph(canvas, ch, x, startY + rowIndex * lineHeight, cellWidth, lineHeight, paint)
                            } else if (isBoxDrawingGlyph(ch)) {
                                drawBoxGlyph(canvas, ch, x, startY + rowIndex * lineHeight, cellWidth, lineHeight, paint)
                            } else if (isLowerBarGlyph(ch)) {
                                drawLowerBarGlyph(canvas, ch, x, startY + rowIndex * lineHeight, cellWidth, lineHeight, paint)
                            } else {
                                val s = ch.toString()
                                val measured = paint.measureText(s)
                                if (measured > cellWidth * 1.02f && measured > 0f) {
                                    paint.textScaleX = cellWidth / measured
                                    canvas.drawText(s, x, baselineY, paint)
                                    paint.textScaleX = 1f
                                } else {
                                    val offset = (cellWidth - measured) / 2f
                                    canvas.drawText(s, x + offset, baselineY, paint)
                                }
                            }
                            col++
                        }
                    }
                }
            }
            paint.clearShadowLayer()

            if (options.crtEnabled) {
                applyCrtOverlay(canvas, bgRect, radius, palette, options.crtScanlines)
            }
        } else {
            bgRect = RectF(0f, 0f, safeW.toFloat(), safeH.toFloat())
            canvas.drawRoundRect(bgRect, defaultRadius, defaultRadius, bgPaint)
            if (options.crtEnabled) {
                applyCrtOverlay(canvas, bgRect, defaultRadius, palette, options.crtScanlines)
            }
        }

        return bitmap
    }

    private fun applyCrtOverlay(
        canvas: Canvas,
        bgRect: RectF,
        radius: Float,
        palette: ResolvedTerminalPalette,
        scanlines: Boolean
    ) {
        val clipPath = Path().apply {
            addRoundRect(bgRect, radius, radius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        if (scanlines) {
            val scanPaint = Paint().apply {
                color = Color.argb(42, 0, 0, 0)
                strokeWidth = 1.5f
                style = Paint.Style.STROKE
            }
            var y = bgRect.top
            while (y < bgRect.bottom) {
                canvas.drawLine(bgRect.left, y, bgRect.right, y, scanPaint)
                y += 4f
            }
        }

        val cx = bgRect.centerX()
        val cy = bgRect.centerY()
        val vignetteRadius = max(bgRect.width(), bgRect.height()) * 0.72f
        val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                vignetteRadius,
                intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(72, 0, 0, 0)),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(bgRect, vignettePaint)

        val bezelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(
                90,
                Color.red(palette.border),
                Color.green(palette.border),
                Color.blue(palette.border)
            )
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(
            RectF(bgRect.left + 1.5f, bgRect.top + 1.5f, bgRect.right - 1.5f, bgRect.bottom - 1.5f),
            radius,
            radius,
            bezelPaint
        )
        canvas.restore()
    }

    private fun clampDimensions(widthPx: Int, heightPx: Int): Pair<Int, Int> {
        var w = widthPx.coerceAtLeast(MIN_WIDTH_PX).toFloat()
        var h = heightPx.coerceAtLeast(MIN_HEIGHT_PX).toFloat()
        val scale = min(MAX_WIDTH_PX / w, MAX_HEIGHT_PX / h)
        if (scale < 1f) {
            w *= scale
            h *= scale
        }
        return w.roundToInt().coerceAtLeast(MIN_WIDTH_PX) to
            h.roundToInt().coerceAtLeast(MIN_HEIGHT_PX)
    }

    private fun isPureAsciiOrSimple(text: String): Boolean {
        for (ch in text) {
            if (isBlockGlyph(ch) || isBoxDrawingGlyph(ch) || isLowerBarGlyph(ch) || ch.code > 0x04FF) {
                return false
            }
        }
        return true
    }

    private fun isBlockGlyph(ch: Char): Boolean =
        ch == '█' || ch == '▀' || ch == '▄' || ch == '░' || ch == '▒' || ch == '▓'

    private fun isLowerBarGlyph(ch: Char): Boolean =
        ch in '\u2581'..'\u2587'

    private fun isBoxDrawingGlyph(ch: Char): Boolean =
        ch in '\u2500'..'\u257F'

    private fun drawLowerBarGlyph(
        canvas: Canvas,
        ch: Char,
        left: Float,
        top: Float,
        w: Float,
        h: Float,
        paint: Paint
    ) {
        val prevStyle = paint.style
        paint.style = Paint.Style.FILL
        val level = (ch.code - '\u2580'.code).coerceIn(1, 7)
        val frac = level / 8f
        val barTop = top + h * (1f - frac)
        canvas.drawRect(left + w * 0.1f, barTop, left + w * 0.9f, top + h, paint)
        paint.style = prevStyle
    }

    private fun drawBlockGlyph(
        canvas: Canvas,
        ch: Char,
        left: Float,
        top: Float,
        w: Float,
        h: Float,
        paint: Paint
    ) {
        val prevStyle = paint.style
        val prevAlpha = paint.alpha
        paint.style = Paint.Style.FILL
        val overlap = 0.6f
        when (ch) {
            '█' -> canvas.drawRect(left - overlap * 0.5f, top - overlap * 0.5f, left + w + overlap * 0.5f, top + h + overlap * 0.5f, paint)
            '▀' -> canvas.drawRect(left - overlap * 0.5f, top - overlap * 0.5f, left + w + overlap * 0.5f, top + h * 0.52f, paint)
            '▄' -> canvas.drawRect(left - overlap * 0.5f, top + h * 0.48f, left + w + overlap * 0.5f, top + h + overlap * 0.5f, paint)
            '░' -> {
                paint.alpha = (prevAlpha * 0.28f).roundToInt()
                canvas.drawRect(left + w * 0.08f, top + h * 0.08f, left + w * 0.92f, top + h * 0.92f, paint)
            }
            '▒' -> {
                paint.alpha = (prevAlpha * 0.55f).roundToInt()
                canvas.drawRect(left + w * 0.04f, top + h * 0.04f, left + w * 0.96f, top + h * 0.96f, paint)
            }
            '▓' -> {
                paint.alpha = (prevAlpha * 0.8f).roundToInt()
                canvas.drawRect(left, top, left + w, top + h, paint)
            }
        }
        paint.style = prevStyle
        paint.alpha = prevAlpha
    }

    private fun drawBoxGlyph(
        canvas: Canvas,
        ch: Char,
        left: Float,
        top: Float,
        w: Float,
        h: Float,
        paint: Paint
    ) {
        val prevStyle = paint.style
        val prevStroke = paint.strokeWidth
        val prevCap = paint.strokeCap
        val stroke = (min(w, h) * 0.16f).coerceIn(2.0f, 5.0f)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = stroke
        paint.strokeCap = Paint.Cap.SQUARE

        val cx = left + w / 2f
        val cy = top + h / 2f
        val right = left + w + 0.5f
        val bottom = top + h + 0.5f
        val l = left - 0.5f
        val t = top - 0.5f
        val dOff = stroke * 1.15f

        when (ch) {
            '─' -> canvas.drawLine(l, cy, right, cy, paint)
            '│' -> canvas.drawLine(cx, t, cx, bottom, paint)
            '┌' -> {
                canvas.drawLine(cx, cy, right, cy, paint)
                canvas.drawLine(cx, cy, cx, bottom, paint)
            }
            '┐' -> {
                canvas.drawLine(l, cy, cx, cy, paint)
                canvas.drawLine(cx, cy, cx, bottom, paint)
            }
            '└' -> {
                canvas.drawLine(cx, t, cx, cy, paint)
                canvas.drawLine(cx, cy, right, cy, paint)
            }
            '┘' -> {
                canvas.drawLine(cx, t, cx, cy, paint)
                canvas.drawLine(l, cy, cx, cy, paint)
            }
            '├' -> {
                canvas.drawLine(cx, t, cx, bottom, paint)
                canvas.drawLine(cx, cy, right, cy, paint)
            }
            '┤' -> {
                canvas.drawLine(cx, t, cx, bottom, paint)
                canvas.drawLine(l, cy, cx, cy, paint)
            }
            '┴' -> {
                canvas.drawLine(l, cy, right, cy, paint)
                canvas.drawLine(cx, t, cx, cy, paint)
            }
            '┬' -> {
                canvas.drawLine(l, cy, right, cy, paint)
                canvas.drawLine(cx, cy, cx, bottom, paint)
            }
            '┼' -> {
                canvas.drawLine(l, cy, right, cy, paint)
                canvas.drawLine(cx, t, cx, bottom, paint)
            }
            '╭' -> {
                val r = min(w, h) * 0.4f
                canvas.drawArc(RectF(cx, cy, cx + 2 * r, cy + 2 * r), 180f, 90f, false, paint)
                canvas.drawLine(cx + r, cy, right, cy, paint)
                canvas.drawLine(cx, cy + r, cx, bottom, paint)
            }
            '╮' -> {
                val r = min(w, h) * 0.4f
                canvas.drawArc(RectF(cx - 2 * r, cy, cx, cy + 2 * r), 270f, 90f, false, paint)
                canvas.drawLine(l, cy, cx - r, cy, paint)
                canvas.drawLine(cx, cy + r, cx, bottom, paint)
            }
            '╰' -> {
                val r = min(w, h) * 0.4f
                canvas.drawArc(RectF(cx, cy - 2 * r, cx + 2 * r, cy), 90f, 90f, false, paint)
                canvas.drawLine(cx + r, cy, right, cy, paint)
                canvas.drawLine(cx, t, cx, cy - r, paint)
            }
            '╯' -> {
                val r = min(w, h) * 0.4f
                canvas.drawArc(RectF(cx - 2 * r, cy - 2 * r, cx, cy), 0f, 90f, false, paint)
                canvas.drawLine(l, cy, cx - r, cy, paint)
                canvas.drawLine(cx, t, cx, cy - r, paint)
            }
            '═' -> {
                canvas.drawLine(l, cy - dOff, right, cy - dOff, paint)
                canvas.drawLine(l, cy + dOff, right, cy + dOff, paint)
            }
            '║' -> {
                canvas.drawLine(cx - dOff, t, cx - dOff, bottom, paint)
                canvas.drawLine(cx + dOff, t, cx + dOff, bottom, paint)
            }
            '╔' -> {
                canvas.drawLine(cx - dOff, cy - dOff, right, cy - dOff, paint)
                canvas.drawLine(cx + dOff, cy + dOff, right, cy + dOff, paint)
                canvas.drawLine(cx - dOff, cy - dOff, cx - dOff, bottom, paint)
                canvas.drawLine(cx + dOff, cy + dOff, cx + dOff, bottom, paint)
            }
            '╗' -> {
                canvas.drawLine(l, cy - dOff, cx + dOff, cy - dOff, paint)
                canvas.drawLine(l, cy + dOff, cx - dOff, cy + dOff, paint)
                canvas.drawLine(cx + dOff, cy - dOff, cx + dOff, bottom, paint)
                canvas.drawLine(cx - dOff, cy + dOff, cx - dOff, bottom, paint)
            }
            '╚' -> {
                canvas.drawLine(cx - dOff, t, cx - dOff, cy + dOff, paint)
                canvas.drawLine(cx + dOff, t, cx + dOff, cy - dOff, paint)
                canvas.drawLine(cx - dOff, cy + dOff, right, cy + dOff, paint)
                canvas.drawLine(cx + dOff, cy - dOff, right, cy - dOff, paint)
            }
            '╝' -> {
                canvas.drawLine(cx + dOff, t, cx + dOff, cy + dOff, paint)
                canvas.drawLine(cx - dOff, t, cx - dOff, cy - dOff, paint)
                canvas.drawLine(l, cy + dOff, cx + dOff, cy + dOff, paint)
                canvas.drawLine(l, cy - dOff, cx - dOff, cy - dOff, paint)
            }
            '╠' -> {
                canvas.drawLine(cx - dOff, t, cx - dOff, bottom, paint)
                canvas.drawLine(cx + dOff, t, cx + dOff, cy - dOff, paint)
                canvas.drawLine(cx + dOff, cy + dOff, cx + dOff, bottom, paint)
                canvas.drawLine(cx + dOff, cy - dOff, right, cy - dOff, paint)
                canvas.drawLine(cx + dOff, cy + dOff, right, cy + dOff, paint)
            }
            '╣' -> {
                canvas.drawLine(cx + dOff, t, cx + dOff, bottom, paint)
                canvas.drawLine(cx - dOff, t, cx - dOff, cy - dOff, paint)
                canvas.drawLine(cx - dOff, cy + dOff, cx - dOff, bottom, paint)
                canvas.drawLine(l, cy - dOff, cx - dOff, cy - dOff, paint)
                canvas.drawLine(l, cy + dOff, cx - dOff, cy + dOff, paint)
            }
            '╷' -> canvas.drawLine(cx, cy, cx, bottom, paint)
            '╵' -> canvas.drawLine(cx, t, cx, cy, paint)
            else -> {
                paint.style = prevStyle
                val s = ch.toString()
                val m = paint.measureText(s)
                val fm = paint.fontMetrics
                canvas.drawText(s, left + (w - m) / 2f, top + (h - (fm.descent - fm.ascent)) / 2f - fm.ascent, paint)
            }
        }

        paint.style = prevStyle
        paint.strokeWidth = prevStroke
        paint.strokeCap = prevCap
    }
}
