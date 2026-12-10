package com.glasswidgets.app.widget

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.glasswidgets.app.data.GlassStyle
import com.glasswidgets.app.data.PhotoShape
import com.glasswidgets.app.data.ResolvedGlassColors
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.cos
import kotlin.math.sin

object GlassBitmapRenderer {

    fun renderGlassPanel(
        widthPx: Int,
        heightPx: Int,
        colors: ResolvedGlassColors
    ): Bitmap {
        val w = widthPx.coerceAtLeast(120)
        val h = heightPx.coerceAtLeast(120)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val inset = 3f
        val rect = RectF(inset, inset, w - inset, h - inset)
        val radius = (colors.cornerRadiusDp * 2.4f).coerceAtMost(minOf(w, h) * 0.42f)

        val clipPath = Path().apply {
            addRoundRect(rect, radius, radius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        val baseAlpha = (colors.glassAlpha * 255).toInt().coerceIn(45, 244)
        val (topColor, bottomColor, orbStrength) = when (colors.glassStyle) {
            GlassStyle.OLED_BLACK -> Triple(
                Color.argb((baseAlpha + 24).coerceAtMost(248), 5, 5, 9),
                Color.argb((baseAlpha + 16).coerceAtMost(245), 2, 2, 5),
                0.45f
            )
            GlassStyle.NEON_TINT -> Triple(
                blendWithAlpha(colors.accentArgb, (baseAlpha * 0.46f).toInt().coerceIn(55, 140)),
                blendWithAlpha(colors.darkTintArgb, baseAlpha),
                1.35f
            )
            GlassStyle.CRYSTAL_CLEAR -> Triple(
                blendWithAlpha(Color.rgb(18, 20, 32), (baseAlpha * 0.58f).toInt().coerceIn(38, 130)),
                blendWithAlpha(Color.rgb(8, 10, 18), (baseAlpha * 0.52f).toInt().coerceIn(32, 120)),
                0.8f
            )
            GlassStyle.FROSTED -> Triple(
                blendWithAlpha(colors.darkTintArgb, (baseAlpha + 16).coerceAtMost(242)),
                blendWithAlpha(Color.rgb(8, 8, 16), (baseAlpha - 18).coerceAtLeast(45)),
                1.0f
            )
        }

        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                topColor, bottomColor, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, basePaint)

        val orbAlpha1 = ((if (colors.borderGlow) 86 else 42) * orbStrength).toInt().coerceIn(18, 145)
        val orbPaint1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.16f, h * 0.14f, maxOf(w, h) * 0.72f,
                intArrayOf(
                    blendWithAlpha(colors.accentArgb, orbAlpha1),
                    blendWithAlpha(colors.accentArgb, 14),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, orbPaint1)

        val orbAlpha2 = ((if (colors.borderGlow) 68 else 28) * orbStrength).toInt().coerceIn(12, 125)
        val orbPaint2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.88f, h * 0.90f, maxOf(w, h) * 0.65f,
                intArrayOf(
                    blendWithAlpha(colors.secondaryArgb, orbAlpha2),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, orbPaint2)

        // Specular frosted glass reflection
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h * 0.40f,
                Color.argb(if (colors.glassStyle == GlassStyle.OLED_BLACK) 24 else 46, 255, 255, 255),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, sheenPaint)

        canvas.restore()

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (colors.borderGlow) 3.6f else 2.2f
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(
                    blendWithAlpha(Color.WHITE, 140),
                    blendWithAlpha(colors.accentArgb, if (colors.borderGlow) 210 else 115),
                    blendWithAlpha(colors.secondaryArgb, if (colors.borderGlow) 155 else 80)
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)

        return bmp
    }

    fun renderShapedPhoto(
        photoPath: String?,
        shape: PhotoShape,
        caption: String,
        colors: ResolvedGlassColors,
        dimPercent: Int = 0,
        sizePx: Int = 520
    ): Bitmap {
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val srcBitmap = photoPath?.takeIf { File(it).exists() }?.let {
            BitmapFactory.decodeFile(it)
        }

        if (srcBitmap == null) {
            val bg = renderGlassPanel(sizePx, sizePx, colors)
            canvas.drawBitmap(bg, 0f, 0f, null)
            bg.recycle()

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = blendWithAlpha(colors.accentArgb, 240)
                textSize = sizePx * 0.082f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("Нажмите для выбора", sizePx / 2f, sizePx * 0.47f, textPaint)

            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(185, 226, 232, 240)
                textSize = sizePx * 0.055f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("фотографии из галереи", sizePx / 2f, sizePx * 0.56f, subPaint)
            return out
        }

        val pad = 10f
        if (shape == PhotoShape.POLAROID) {
            val bg = renderGlassPanel(sizePx, sizePx, colors)
            canvas.drawBitmap(bg, 0f, 0f, null)
            bg.recycle()

            val photoRect = RectF(sizePx * 0.07f, sizePx * 0.07f, sizePx * 0.93f, sizePx * 0.78f)
            val pPath = Path().apply { addRoundRect(photoRect, 22f, 22f, Path.Direction.CW) }
            drawCroppedPhotoInPath(canvas, srcBitmap, photoRect, pPath, dimPercent)

            val capText = caption.ifBlank { "Момент ✦" }
            val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(240, 248, 250, 252)
                textSize = sizePx * 0.066f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            }
            canvas.drawText(capText.take(26), sizePx / 2f, sizePx * 0.90f, capPaint)
        } else {
            val rect = RectF(pad, pad, sizePx - pad, sizePx - pad)
            val path = when (shape) {
                PhotoShape.CIRCLE -> Path().apply { addOval(rect, Path.Direction.CW) }
                PhotoShape.HEART -> createHeartPath(rect)
                PhotoShape.ARCH -> createArchPath(rect)
                PhotoShape.HEXAGON -> createHexagonPath(rect)
                else -> {
                    val r = (colors.cornerRadiusDp * 2.4f).coerceAtMost(sizePx * 0.25f)
                    Path().apply { addRoundRect(rect, r, r, Path.Direction.CW) }
                }
            }

            drawCroppedPhotoInPath(canvas, srcBitmap, rect, path, dimPercent)

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = if (colors.borderGlow) 6f else 3.5f
                shader = LinearGradient(
                    0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                    blendWithAlpha(Color.WHITE, 175),
                    blendWithAlpha(colors.accentArgb, 225),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawPath(path, borderPaint)

            if (caption.isNotBlank()) {
                val pillRect = RectF(sizePx * 0.10f, sizePx * 0.80f, sizePx * 0.90f, sizePx * 0.92f)
                val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(175, 10, 10, 18)
                }
                canvas.drawRoundRect(pillRect, 24f, 24f, pillPaint)
                val capPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = sizePx * 0.054f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText(caption.take(22), sizePx / 2f, sizePx * 0.88f, capPaint)
            }
        }

        srcBitmap.recycle()
        return out
    }

    fun renderCalendarBitmap(
        colors: ResolvedGlassColors,
        widthPx: Int = 560,
        heightPx: Int = 520
    ): Bitmap {
        val bmp = renderGlassPanel(widthPx, heightPx, colors)
        val canvas = Canvas(bmp)

        val today = LocalDate.now()
        val ym = YearMonth.from(today)
        val monthsRu = arrayOf(
            "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
            "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
        )
        val headerText = "${monthsRu[ym.monthValue - 1]} ${ym.year}"

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.accentArgb
            textSize = heightPx * 0.082f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(headerText, widthPx * 0.07f, heightPx * 0.145f, headerPaint)

        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = blendWithAlpha(colors.accentArgb, 75)
            strokeWidth = 2f
        }
        canvas.drawLine(widthPx * 0.06f, heightPx * 0.19f, widthPx * 0.94f, heightPx * 0.19f, divPaint)

        val daysOfWeek = arrayOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
        val colWidth = (widthPx * 0.88f) / 7f
        val startX = widthPx * 0.06f

        val dowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = heightPx * 0.052f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        for (i in 0..6) {
            dowPaint.color = if (i >= 5) blendWithAlpha(colors.secondaryArgb, 230) else Color.argb(180, 203, 213, 225)
            val cx = startX + colWidth * (i + 0.5f)
            canvas.drawText(daysOfWeek[i], cx, heightPx * 0.275f, dowPaint)
        }

        val firstDayOffset = ym.atDay(1).dayOfWeek.value - 1
        val daysInMonth = ym.lengthOfMonth()
        val rows = ((firstDayOffset + daysInMonth + 6) / 7).coerceAtLeast(5)
        val gridTop = heightPx * 0.34f
        val rowHeight = (heightPx * 0.60f) / rows

        val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = heightPx * 0.058f
            textAlign = Paint.Align.CENTER
        }
        val todayCirclePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.accentArgb }
        val todayGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = blendWithAlpha(colors.accentArgb, 78) }

        for (day in 1..daysInMonth) {
            val slot = firstDayOffset + (day - 1)
            val col = slot % 7
            val row = slot / 7
            val cx = startX + colWidth * (col + 0.5f)
            val cy = gridTop + rowHeight * (row + 0.5f)

            if (day == today.dayOfMonth) {
                val r = minOf(colWidth, rowHeight) * 0.42f
                canvas.drawCircle(cx, cy, r * 1.25f, todayGlowPaint)
                canvas.drawCircle(cx, cy, r, todayCirclePaint)
                dayPaint.color = Color.rgb(12, 12, 20)
                dayPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            } else {
                dayPaint.color = if (col >= 5) blendWithAlpha(colors.secondaryArgb, 235) else Color.argb(238, 241, 245, 249)
                dayPaint.typeface = Typeface.DEFAULT
            }
            val baseline = cy - (dayPaint.descent() + dayPaint.ascent()) / 2f
            canvas.drawText(day.toString(), cx, baseline, dayPaint)
        }

        return bmp
    }

    fun renderBatteryRing(
        percent: Int,
        isCharging: Boolean,
        colors: ResolvedGlassColors,
        sizePx: Int = 220
    ): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val stroke = sizePx * 0.10f
        val rect = RectF(stroke, stroke, sizePx - stroke, sizePx - stroke)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            color = Color.argb(48, 255, 255, 255)
        }
        canvas.drawOval(rect, trackPaint)

        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
            shader = LinearGradient(
                0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                colors.accentArgb, colors.secondaryArgb, Shader.TileMode.CLAMP
            )
        }
        val sweep = (percent.coerceIn(0, 100) / 100f) * 360f
        canvas.drawArc(rect, -90f, sweep, false, arcPaint)

        val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = sizePx * 0.25f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val text = "$percent%"
        val y = sizePx / 2f - (pctPaint.descent() + pctPaint.ascent()) / 2f - (if (isCharging) sizePx * 0.05f else 0f)
        canvas.drawText(text, sizePx / 2f, y, pctPaint)

        if (isCharging) {
            val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colors.accentArgb
                textSize = sizePx * 0.14f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("⚡", sizePx / 2f, sizePx * 0.76f, boltPaint)
        }
        return bmp
    }

    private fun drawCroppedPhotoInPath(
        canvas: Canvas,
        src: Bitmap,
        dst: RectF,
        path: Path,
        dimPercent: Int
    ) {
        val layerId = canvas.saveLayer(dst, null)
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawPath(path, maskPaint)

        val scale = maxOf(dst.width() / src.width.toFloat(), dst.height() / src.height.toFloat())
        val scaledW = src.width * scale
        val scaledH = src.height * scale
        val left = dst.centerX() - scaledW / 2f
        val top = dst.centerY() - scaledH / 2f
        val drawRect = RectF(left, top, left + scaledW, top + scaledH)

        val imgPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        }
        canvas.drawBitmap(src, null, drawRect, imgPaint)

        if (dimPercent > 0) {
            val dimAlpha = (dimPercent.coerceIn(0, 60) * 2.55f).toInt()
            val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(dimAlpha, 6, 6, 14)
                xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
            }
            canvas.drawRect(dst, dimPaint)
        }
        canvas.restoreToCount(layerId)
    }

    private fun createHeartPath(rect: RectF): Path {
        val w = rect.width()
        val h = rect.height()
        val x = rect.left
        val y = rect.top
        return Path().apply {
            moveTo(x + w / 2f, y + h * 0.92f)
            cubicTo(x + w * 0.05f, y + h * 0.64f, x + w * 0.02f, y + h * 0.24f, x + w * 0.27f, y + h * 0.14f)
            cubicTo(x + w * 0.42f, y + h * 0.08f, x + w * 0.50f, y + h * 0.22f, x + w * 0.50f, y + h * 0.30f)
            cubicTo(x + w * 0.50f, y + h * 0.22f, x + w * 0.58f, y + h * 0.08f, x + w * 0.73f, y + h * 0.14f)
            cubicTo(x + w * 0.98f, y + h * 0.24f, x + w * 0.95f, y + h * 0.64f, x + w / 2f, y + h * 0.92f)
            close()
        }
    }

    private fun createArchPath(rect: RectF): Path {
        val r = rect.width() / 2f
        val bottomR = rect.width() * 0.08f
        return Path().apply {
            addRoundRect(
                rect,
                floatArrayOf(r, r, r, r, bottomR, bottomR, bottomR, bottomR),
                Path.Direction.CW
            )
        }
    }

    private fun createHexagonPath(rect: RectF): Path {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val r = minOf(rect.width(), rect.height()) * 0.48f
        return Path().apply {
            for (i in 0..5) {
                val angle = Math.toRadians((60.0 * i) - 90.0)
                val px = cx + (r * cos(angle)).toFloat()
                val py = cy + (r * sin(angle)).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
    }

    fun blendWithAlpha(argb: Int, alpha: Int): Int {
        return Color.argb(
            alpha.coerceIn(0, 255),
            Color.red(argb),
            Color.green(argb),
            Color.blue(argb)
        )
    }
}
