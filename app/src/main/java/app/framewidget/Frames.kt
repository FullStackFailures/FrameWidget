package app.framewidget

import android.graphics.*
import kotlin.math.*

data class FrameOption(val name: String, val group: String)

/**
 * Photo frames. Every frame draws the photo sharp and edge-to-edge inside its silhouette,
 * with anti-aliased edges. "Cards & borders" add real decoration (paper, shadow, gold, film...).
 */
object Frames {
    private val catalog: Map<String, List<String>> = linkedMapOf(
        "Cards & borders" to listOf(
            "Polaroid", "Postcard", "Paper Stack", "Gallery Mat", "Tint Mat", "Gilded Frame", "Film Frame",
            "Postage Stamp", "Ticket Stub", "Glass Border", "Neon Ring", "Floating Card", "Arch Window",
            "Medallion Ring", "Tint Ring", "Story Ring"
        ),
        "Fun shapes" to listOf("Heart", "Cloud", "Sunburst", "Daisy", "Leaf", "Blob"),
        "Basics" to listOf("Rounded Rectangle", "Squircle", "Square", "Circle", "Oval", "Capsule"),
        "Ornamental tiles" to listOf(
            "Moroccan Tile", "Persian Tile", "Royal Octagon", "Stepped Octagon", "Lotus Tile", "Eight-Point Medallion",
            "Soft Star Tile", "Deco Cushion", "Ornamental Cushion", "Beaded Tile", "Crown Tile", "Ogee Tile",
            "Pinwheel Tile", "Concave Octagon", "Rounded Diamond Tile", "Art Deco Diamond"
        ),
        "Wavy & scalloped" to listOf(
            "Scalloped Portrait", "Scalloped Landscape", "Deep Scallop", "Fine Scallop", "Double Scallop", "Wavy Portrait",
            "Wavy Landscape", "Ribbon Wave", "Fluted Portrait", "Fluted Landscape", "Cloud Scallop", "Scalloped Oval", "Scalloped Circle"
        ),
        "Vintage labels" to listOf(
            "Vintage Label", "Regal Label", "French Label", "Arch Label", "Cathedral Label", "Crest Label",
            "Ogee Portrait", "Ogee Landscape", "Double Ogee", "Cushion Label"
        ),
        "Floral medallions" to listOf(
            "Quatrefoil", "Quatrefoil Tall", "Quatrefoil Wide", "Lotus Medallion", "Petal Medallion", "Rosette",
            "Flower Scallop", "Four-Petal Cushion", "Eight-Petal Cushion", "Clover Medallion"
        ),
        "Bold geometry" to listOf(
            "Rounded Hexagon", "Ornamental Hexagon", "Soft Diamond", "Ornamental Diamond", "Concave Diamond",
            "Beveled Diamond", "Deco Shield", "Star-Cut Tile"
        )
    )

    val groups: List<String> = catalog.keys.toList()
    val names: List<String> = catalog.values.flatten()
    fun namesIn(group: String): List<String> = catalog[group].orEmpty()

    fun render(src: Bitmap, w: Int, h: Int, frame: String, d: Float): Bitmap {
        val width = w.coerceAtLeast(1)
        val height = h.coerceAtLeast(1)
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        if (drawStyled(canvas, src, width.toFloat(), height.toFloat(), d, frame)) return out

        val margin = max(2f, 2.5f * d)
        val full = RectF(margin, margin, (width - margin).coerceAtLeast(margin + 1f), (height - margin).coerceAtLeast(margin + 1f))
        val shortSide = min(full.width(), full.height()).coerceAtLeast(1f)
        val square = RectF(full.centerX() - shortSide / 2f, full.centerY() - shortSide / 2f,
            full.centerX() + shortSide / 2f, full.centerY() + shortSide / 2f)
        var photoBounds = full

        fun fitAspect(r: RectF, aspect: Float): RectF {
            val a = aspect.coerceAtLeast(0.1f)
            return if (r.width() / r.height() > a) {
                val nw = r.height() * a
                RectF(r.centerX() - nw / 2f, r.top, r.centerX() + nw / 2f, r.bottom)
            } else {
                val nh = r.width() / a
                RectF(r.left, r.centerY() - nh / 2f, r.right, r.centerY() + nh / 2f)
            }
        }

        val path = when (frame) {
            "Rounded Rectangle" -> Path().apply { addRoundRect(full, shortSide * 0.13f, shortSide * 0.13f, Path.Direction.CW) }
            "Squircle" -> superellipse(full, 4.4, 0.0, 8)
            "Square" -> Path().apply { addRect(square, Path.Direction.CW) }.also { photoBounds = square }
            "Circle" -> Path().apply { addOval(square, Path.Direction.CW) }.also { photoBounds = square }
            "Oval" -> Path().apply { addOval(full, Path.Direction.CW) }
            "Capsule" -> Path().apply { addRoundRect(full, shortSide / 2f, shortSide / 2f, Path.Direction.CW) }

            "Heart" -> heart(square).also { photoBounds = square }
            "Cloud" -> { photoBounds = fitAspect(full, 1.25f); cloud(photoBounds) }
            "Sunburst" -> starPath(square, 12, 0.84f, 0.12f).also { photoBounds = square }
            "Daisy" -> poly(square, 720) { t -> val a = t - PI / 2.0; val r = 0.78 + 0.22 * cos(6.0 * t); Pair(r * cos(a), r * sin(a)) }.also { photoBounds = square }
            "Leaf" -> Path().apply {
                val big = shortSide * 0.5f; val sm = shortSide * 0.10f
                addRoundRect(full, floatArrayOf(big, big, sm, sm, big, big, sm, sm), Path.Direction.CW)
            }
            "Blob" -> poly(square, 720) { t ->
                val r = 0.88 + 0.055 * cos(2.0 * t + 0.6) + 0.045 * cos(3.0 * t + 1.9) + 0.025 * cos(5.0 * t)
                Pair(r * cos(t), r * sin(t))
            }.also { photoBounds = square }

            "Moroccan Tile" -> superellipse(full, 3.0, 0.075, 8, PI / 8.0)
            "Persian Tile" -> superellipse(full, 3.8, 0.060, 8, 0.0)
            "Royal Octagon" -> roundedPolygon(full, 8, 0.17)
            "Stepped Octagon" -> superellipse(full, 5.0, 0.040, 8, PI / 8.0)
            "Lotus Tile" -> superellipse(full, 2.7, 0.085, 8, 0.0)
            "Eight-Point Medallion" -> starPath(full, 8, 0.88f, 0.17f)
            "Soft Star Tile" -> starPath(full, 8, 0.82f, 0.23f)
            "Deco Cushion" -> superellipse(full, 5.0, 0.050, 4, PI / 4.0)
            "Ornamental Cushion" -> superellipse(full, 5.8, 0.045, 8, 0.0)
            "Beaded Tile" -> superellipse(full, 6.0, 0.026, 16, 0.0)
            "Crown Tile" -> superellipse(full, 4.2, 0.068, 8, PI / 4.0)
            "Ogee Tile" -> superellipse(full, 5.4, 0.060, 4, PI / 4.0)
            "Pinwheel Tile" -> starPath(full, 8, 0.91f, 0.11f, PI / 8.0)
            "Concave Octagon" -> superellipse(full, 3.8, -0.060, 8, 0.0)
            "Rounded Diamond Tile" -> roundedPolygon(square, 4, 0.24).also { photoBounds = square }
            "Art Deco Diamond" -> starPath(square, 4, 0.76f, 0.22f).also { photoBounds = square }

            "Scalloped Portrait" -> { photoBounds = fitAspect(full, 0.76f); superellipse(photoBounds, 5.4, 0.045, 12) }
            "Scalloped Landscape" -> { photoBounds = fitAspect(full, 1.42f); superellipse(photoBounds, 5.4, 0.045, 12) }
            "Deep Scallop" -> superellipse(full, 5.5, 0.070, 8)
            "Fine Scallop" -> superellipse(full, 5.8, 0.026, 20)
            "Double Scallop" -> superellipse(full, 5.2, 0.045, 16, PI / 16.0)
            "Wavy Portrait" -> { photoBounds = fitAspect(full, 0.78f); superellipse(photoBounds, 5.7, 0.052, 8, PI / 8.0) }
            "Wavy Landscape" -> { photoBounds = fitAspect(full, 1.42f); superellipse(photoBounds, 5.7, 0.052, 8, PI / 8.0) }
            "Ribbon Wave" -> superellipse(full, 5.2, 0.065, 4, PI / 2.0)
            "Fluted Portrait" -> { photoBounds = fitAspect(full, 0.76f); superellipse(photoBounds, 5.8, 0.028, 20) }
            "Fluted Landscape" -> { photoBounds = fitAspect(full, 1.42f); superellipse(photoBounds, 5.8, 0.028, 20) }
            "Cloud Scallop" -> superellipse(full, 2.8, 0.075, 6, PI / 6.0)
            "Scalloped Oval" -> superellipse(full, 2.0, 0.045, 16)
            "Scalloped Circle" -> superellipse(square, 2.0, 0.050, 16).also { photoBounds = square }

            "Vintage Label" -> superellipse(full, 5.8, 0.052, 8, PI / 8.0)
            "Regal Label" -> superellipse(full, 4.6, 0.070, 8, PI / 4.0)
            "French Label" -> superellipse(full, 5.2, 0.045, 12)
            "Arch Label" -> archPath(full, 0.52f, true)
            "Cathedral Label" -> pointedArch(full)
            "Crest Label" -> crestPath(full)
            "Ogee Portrait" -> { photoBounds = fitAspect(full, 0.78f); superellipse(photoBounds, 5.4, 0.065, 4, PI / 4.0) }
            "Ogee Landscape" -> { photoBounds = fitAspect(full, 1.44f); superellipse(photoBounds, 5.4, 0.065, 4, PI / 4.0) }
            "Double Ogee" -> superellipse(full, 5.0, 0.075, 8, PI / 8.0)
            "Cushion Label" -> superellipse(full, 6.0, 0.043, 4, 0.0)

            "Quatrefoil" -> superellipse(full, 2.5, 0.055, 4)
            "Quatrefoil Tall" -> { photoBounds = fitAspect(full, 0.78f); superellipse(photoBounds, 2.5, 0.060, 4) }
            "Quatrefoil Wide" -> { photoBounds = fitAspect(full, 1.42f); superellipse(photoBounds, 2.5, 0.060, 4) }
            "Lotus Medallion" -> superellipse(full, 2.7, 0.095, 8)
            "Petal Medallion" -> superellipse(full, 2.2, 0.105, 8, PI / 8.0)
            "Rosette" -> superellipse(full, 2.15, 0.075, 12)
            "Flower Scallop" -> superellipse(full, 2.5, 0.085, 8, PI / 8.0)
            "Four-Petal Cushion" -> superellipse(full, 5.0, 0.075, 4, PI / 4.0)
            "Eight-Petal Cushion" -> superellipse(full, 5.0, 0.052, 8)
            "Clover Medallion" -> superellipse(full, 2.8, 0.070, 4, PI / 4.0)

            "Rounded Hexagon" -> roundedPolygon(full, 6, 0.22)
            "Ornamental Hexagon" -> superellipse(full, 3.4, 0.052, 6, PI / 6.0)
            "Soft Diamond" -> roundedPolygon(square, 4, 0.32).also { photoBounds = square }
            "Ornamental Diamond" -> superellipse(square, 2.1, 0.085, 4, PI / 4.0).also { photoBounds = square }
            "Concave Diamond" -> superellipse(square, 2.0, -0.085, 4).also { photoBounds = square }
            "Beveled Diamond" -> roundedPolygon(square, 4, 0.12).also { photoBounds = square }
            "Deco Shield" -> shieldPath(full, 0.55f)
            "Star-Cut Tile" -> starPath(full, 8, 0.92f, 0.10f, PI / 8.0)
            else -> Path().apply { addRoundRect(full, shortSide * 0.13f, shortSide * 0.13f, Path.Direction.CW) }
        }
        drawMasked(canvas, src, path, photoBounds)
        return out
    }

    // ------------------------------------------------------------------ drawing helpers

    /** Sharp, anti-aliased photo clipped to [path]; the photo is center-cropped to fill [bounds]. */
    private fun drawMasked(canvas: Canvas, src: Bitmap, path: Path, bounds: RectF) {
        if (bounds.width() < 1f || bounds.height() < 1f) return
        val layer = canvas.saveLayer(0f, 0f, canvas.width.toFloat(), canvas.height.toFloat(), null)
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG))
        val photoPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        photoPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(src, crop(src, bounds.width() / bounds.height()), bounds, photoPaint)
        canvas.restoreToCount(layer)
    }

    private fun crop(source: Bitmap, aspect: Float): Rect {
        val sourceAspect = source.width.toFloat() / source.height.toFloat()
        return if (sourceAspect > aspect) {
            val croppedWidth = (source.height * aspect).roundToInt().coerceIn(1, source.width)
            val left = ((source.width - croppedWidth) / 2).coerceAtLeast(0)
            Rect(left, 0, left + croppedWidth, source.height)
        } else {
            val croppedHeight = (source.width / aspect).roundToInt().coerceIn(1, source.height)
            val top = ((source.height - croppedHeight) / 2).coerceAtLeast(0)
            Rect(0, top, source.width, top + croppedHeight)
        }
    }

    private fun rr(r: RectF, radius: Float): Path = Path().apply { addRoundRect(r, radius, radius, Path.Direction.CW) }

    private fun shadowPaint(fill: Int, d: Float, blur: Float = 8f, dy: Float = 3f, alpha: Int = 0x55): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fill
            setShadowLayer(blur * d, 0f, dy * d, alpha shl 24)
        }

    private fun strokePaint(strokeColor: Int, width: Float): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = width; color = strokeColor }

    /** Average colour of the photo, blended toward white by [mix] (0 = pure average, 1 = white). */
    private fun tintColor(src: Bitmap, mix: Float): Int {
        val one = Bitmap.createScaledBitmap(src, 1, 1, true)
        val px = one.getPixel(0, 0)
        if (one !== src) one.recycle()
        fun blend(v: Int) = (v * (1f - mix) + 255f * mix).roundToInt().coerceIn(0, 255)
        return Color.rgb(blend(Color.red(px)), blend(Color.green(px)), blend(Color.blue(px)))
    }

    // ------------------------------------------------------------------ decorated frames

    private fun drawStyled(c: Canvas, src: Bitmap, w: Float, h: Float, d: Float, frame: String): Boolean {
        when (frame) {
            "Polaroid" -> card(c, src, w, h, d, 12f, 8f, 30f, -3f, 4f)
            "Postcard" -> card(c, src, w, h, d, 11f, 6f, 6f, 2f, 3f)
            "Paper Stack" -> paperStack(c, src, w, h, d)
            "Gallery Mat" -> mat(c, src, w, h, d, Color.WHITE, 10f, 12f, 3f, true)
            "Tint Mat" -> mat(c, src, w, h, d, tintColor(src, 0.72f), 22f, 9f, 15f, false)
            "Gilded Frame" -> gilded(c, src, w, h, d)
            "Film Frame" -> film(c, src, w, h, d)
            "Postage Stamp" -> stamp(c, src, w, h, d)
            "Ticket Stub" -> ticket(c, src, w, h, d)
            "Glass Border" -> glass(c, src, w, h, d)
            "Neon Ring" -> neon(c, src, w, h, d)
            "Floating Card" -> floating(c, src, w, h, d)
            "Arch Window" -> archWindow(c, src, w, h, d)
            "Medallion Ring" -> medallion(c, src, w, h, d, Color.WHITE, 7f)
            "Tint Ring" -> medallion(c, src, w, h, d, tintColor(src, 0.55f), 9f)
            "Story Ring" -> story(c, src, w, h, d)
            else -> return false
        }
        return true
    }

    private fun card(c: Canvas, src: Bitmap, w: Float, h: Float, d: Float,
                     margin: Float, pad: Float, bottom: Float, rot: Float, radius: Float) {
        val m = margin * d
        val sheet = RectF(m, m, w - m, h - m)
        c.save()
        c.rotate(rot, w / 2f, h / 2f)
        c.drawRoundRect(sheet, radius * d, radius * d, shadowPaint(Color.WHITE, d))
        val photo = RectF(sheet.left + pad * d, sheet.top + pad * d, sheet.right - pad * d, sheet.bottom - bottom * d)
        drawMasked(c, src, rr(photo, 2f * d), photo)
        c.restore()
    }

    private fun paperStack(c: Canvas, src: Bitmap, w: Float, h: Float, d: Float) {
        val m = 16f * d
        val base = RectF(m, m, w - m, h - m)
        fun page(rot: Float) {
            c.save()
            c.rotate(rot, w / 2f, h / 2f)
            val r = RectF(base)
            r.inset(3f * d, 3f * d)
            c.drawRoundRect(r, 5f * d, 5f * d, shadowPaint(Color.WHITE, d, 5f, 2f, 0x44))
            c.restore()
        }
        page(-5f)
        page(4f)
        val front = RectF(base)
        front.inset(4f * d, 4f * d)
        c.drawRoundRect(front, 5f * d, 5f * d, shadowPaint(Color.WHITE, d, 7f, 2.5f, 0x55))
        val photo = RectF(front)
        photo.inset(6f * d, 6f * d)
        drawMasked(c, src, rr(photo, 2.5f * d), photo)
    }

    private fun mat(c: Canvas, src: Bitmap, w: Float, h: Float, d: Float, matColor: Int,
                    outerR: Float, matW: Float, innerR: Float, line: Boolean) {
        val m = 8f * d
        val outer = RectF(m, m, w - m, h - m)
        c.drawRoundRect(outer, outerR * d, outerR * d, shadowPaint(matColor, d, 7f, 2.5f, 0x44))
        val inset = min(matW * d, min(outer.width(), outer.height()) * 0.22f)
        val photo = RectF(outer)
        photo.inset(inset, inset)
        drawMasked(c, src, rr(photo, innerR * d), photo)
        if (line) c.drawRoundRect(photo, innerR * d, innerR * d, strokePaint(0x33000000, max(1f, 0.8f * d)))
    }

    private fun gilded(c: Canvas, src: Bitmap, w: Float, h: Float, d: Float) {
        val m = 8f * d
        val outer = RectF(m, m, w - m, h - m)
        val goldShader = LinearGradient(outer.left, outer.top, outer.right, outer.bottom,
            intArrayOf(0xFFF9E8A6.toInt(), 0xFFC99A2E.toInt(), 0xFFFBE9A0.toInt(), 0xFF8E6A14.toInt()),
            floatArrayOf(0f, 0.35f, 0.62f, 1f), Shader.TileMode.CLAMP)
        val gold = Paint(Paint.ANTI_ALIAS_FLAG)
        gold.shader = goldShader
        gold.setShadowLayer(7f * d, 0f, 3f * d, 0x66000000)
        c.drawRoundRect(outer, 5f * d, 5f * d, gold)
        val band = min(11f * d, min(outer.width(), outer.height()) * 0.2f)
        val hairline = RectF(outer)
        hairline.inset(1.5f * d, 1.5f * d)
        c.drawRoundRect(hairline, 4f * d, 4f * d, strokePaint(0x88FFFFFF.toInt(), max(1f, d)))
        val inner = RectF(outer)
        inner.inset(band, band)
        drawMasked(c, src, rr(inner, 1.5f * d), inner)
        c.drawRect(inner, strokePaint(0x99000000.toInt(), max(1.2f, 1.6f * d)))
    }

    private fun film(c: Canvas, src: Bitmap, w: Float, h: Float, d: Float) {
        val m = 6f * d
        val outer = RectF(m, m, w - m, h - m)
        c.drawRoundRect(outer, 9f * d, 9f * d, shadowPaint(0xFF121212.toInt(), d, 6f, 2f, 0x55))
        val strip = min(15f * d, outer.height() * 0.2f)
        val side = 7f * d
        val photo = RectF(outer.left + side, outer.top + strip, outer.right - side, outer.bottom - strip)
        drawMasked(c, src, rr(photo, 2f * d), photo)
        val hole = Paint(Paint.ANTI_ALIAS_FLAG)
        hole.color = 0xFFEDEDED.toInt()
        val hw = strip * 0.42f
        val hh = strip * 0.5f
        val step = hw * 2.1f
        var x = outer.left + side
        while (x + hw <= outer.right - side) {
            val topY = outer.top + (strip - hh) / 2f
            val botY = outer.bottom - strip + (strip - hh) / 2f
            c.drawRoundRect(RectF(x, topY, x + hw, topY + hh), hw * 0.25f, hw * 0.25f, hole)
            c.drawRoundRect(RectF(x, botY, x + hw, botY + hh), hw * 0.25f, hw * 0.25f, hole)
            x += step
        }
    }

    private fun stamp(c: Canvas, src: Bitmap, w: Float, h: Float, d: Float) {
        val m = 8f * d
        val rect = RectF(m, m, w - m, h - m)
        val paper = Path()
        paper.addRect(rect, Path.Direction.CW)
        val holes = Path()
        val rad = 3.2f * d
        val gap = 11f * d
        val nx = max(2, (rect.width() / gap).roundToInt())
        val ny = max(2, (rect.height() / gap).roundToInt())
        for (i in 0..nx) {
            val x = rect.left + rect.width() * i / nx
            holes.addCircle(x, rect.top, rad, Path.Direction.CW)
            holes.addCircle(x, rect.bottom, rad, Path.Direction.CW)
        }
        for (j in 0..ny) {
            val y = rect.top + rect.height() * j / ny
            holes.addCircle(rect.left, y, rad, Path.Direction.CW)
            holes.addCircle(rect.right, y, rad, Path.Direction.CW)
        }
        paper.op(holes, Path.Op.DIFFERENCE)
        c.drawPath(paper, shadowPaint(Color.WHITE, d, 6f, 2.5f, 0x44))
        val photo = RectF(rect)
        photo.inset(10f * d, 10f * d)
        val photoPath = Path()
        photoPath.addRect(photo, Path.Direction.CW)
        drawMasked(c, src, photoPath, photo)
        c.drawRect(photo, strokePaint(0x33000000, max(1f, 0.8f * d)))
    }

    private fun ticket(c: Canvas, src: Bitmap, w: Float, h: Float, d: Float) {
        val m = 7f * d
        val r = RectF(m, m, w - m, h - m)
        val lineX = r.left + r.width() * 0.74f
        val notch = min(10f * d, r.height() * 0.16f)
        val path = rr(r, 14f * d)
        val cut = Path()
        cut.addCircle(lineX, r.top, notch, Path.Direction.CW)
        cut.addCircle(lineX, r.bottom, notch, Path.Direction.CW)
        path.op(cut, Path.Op.DIFFERENCE)
        c.drawPath(path, shadowPaint(Color.WHITE, d, 6f, 2.5f, 0x55))
        drawMasked(c, src, path, r)
        if (r.width() > 120f * d) {
            val dash = strokePaint(0xB3FFFFFF.toInt(), max(1.2f, 1.6f * d))
            dash.pathEffect = DashPathEffect(floatArrayOf(5f * d, 5f * d), 0f)
            c.drawLine(lineX, r.top + notch + 3f * d, lineX, r.bottom - notch - 3f * d, dash)
        }
    }

    private fun glass(c: Canvas, src: Bitmap, w: Float, h: Float, d: Float) {
        val m = 6f * d
        val r = RectF(m, m, w - m, h - m)
        val rad = min(26f * d, min(r.width(), r.height()) * 0.22f)
        c.drawRoundRect(r, rad, rad, shadowPaint(Color.WHITE, d, 6f, 2.5f, 0x44))
        drawMasked(c, src, rr(r, rad), r)
        val bw = 5f * d
        val bandRect = RectF(r)
        bandRect.inset(bw / 2f, bw / 2f)
        c.drawRoundRect(bandRect, rad - bw / 2f, rad - bw / 2f, strokePaint(0x59FFFFFF, bw))
        val hair = RectF(r)
        hair.inset(0.6f * d, 0.6f * d)
        c.drawRoundRect(hair, rad, rad, strokePaint(0xCCFFFFFF.toInt(), max(1f, 1.2f * d)))
        val gloss = Paint(Paint.ANTI_ALIAS_FLAG)
        gloss.shader = LinearGradient(0f, r.top, 0f, r.top + r.height() * 0.45f, 0x40FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
        c.save()
        c.clipPath(rr(RectF(r.left + bw, r.top + bw, r.right - bw, r.bottom - bw), rad - bw))
        c.drawRect(r.left, r.top, r.right, r.top + r.height() * 0.45f, gloss)
        c.restore()
    }

    private fun neon(c: Canvas, src: Bitmap, w: Float, h: Float, d: Float) {
        val m = 10f * d
        val ring = RectF(m, m, w - m, h - m)
        val rad = min(24f * d, min(ring.width(), ring.height()) * 0.22f)
        val sw = 3.5f * d
        val grad = LinearGradient(ring.left, ring.top, ring.right, ring.bottom,
            intArrayOf(0xFFFF3CAC.toInt(), 0xFF784BA0.toInt(), 0xFF2B86C5.toInt()), null, Shader.TileMode.CLAMP)
        val glow = strokePaint(Color.WHITE, sw * 1.8f)
        glow.shader = grad
        glow.alpha = 150
        glow.maskFilter = BlurMaskFilter(7f * d, BlurMaskFilter.Blur.NORMAL)
        c.drawRoundRect(ring, rad, rad, glow)
        val line = strokePaint(Color.WHITE, sw)
        line.shader = grad
        c.drawRoundRect(ring, rad, rad, line)
        val photo = RectF(ring)
        photo.inset(sw + 3f * d, sw + 3f * d)
        drawMasked(c, src, rr(photo, max(2f, rad - sw - 3f * d)), photo)
    }

    private fun floating(c: Canvas, src: Bitmap, w: Float, h: Float, d: Float) {
        val r = RectF(12f * d, 10f * d, w - 12f * d, h - 14f * d)
        val rad = min(22f * d, min(r.width(), r.height()) * 0.2f)
        c.drawRoundRect(r, rad, rad, shadowPaint(Color.WHITE, d, 9f, 4f, 0x66))
        drawMasked(c, src, rr(r, rad), r)
    }

    private fun archWindow(c: Canvas, src: Bitmap, w: Float, h: Float, d: Float) {
        val m = 9f * d
        val area = RectF(m, m, w - m, h - m)
        val aw = min(area.width(), area.height() * 0.8f)
        val outer = RectF(area.centerX() - aw / 2f, area.top, area.centerX() + aw / 2f, area.bottom)
        c.drawPath(archShape(outer, 8f * d), shadowPaint(Color.WHITE, d, 7f, 2.5f, 0x44))
        val band = min(7f * d, min(outer.width(), outer.height()) * 0.12f)
        val inner = RectF(outer)
        inner.inset(band, band)
        drawMasked(c, src, archShape(inner, 4f * d), inner)
    }

    private fun archShape(r: RectF, bottomR: Float): Path {
        val p = Path()
        val rad = min(r.width() / 2f, r.height() * 0.5f)
        p.moveTo(r.left, r.bottom - bottomR)
        p.lineTo(r.left, r.top + rad)
        p.arcTo(RectF(r.centerX() - rad, r.top, r.centerX() + rad, r.top + 2f * rad), 180f, 180f)
        p.lineTo(r.right, r.top + rad)
        p.lineTo(r.right, r.bottom - bottomR)
        p.quadTo(r.right, r.bottom, r.right - bottomR, r.bottom)
        p.lineTo(r.left + bottomR, r.bottom)
        p.quadTo(r.left, r.bottom, r.left, r.bottom - bottomR)
        p.close()
        return p
    }

    private fun medallion(c: Canvas, src: Bitmap, w: Float, h: Float, d: Float, ringColor: Int, ringW: Float) {
        val m = 9f * d
        val s = (min(w, h) - 2f * m).coerceAtLeast(2f)
        val outer = RectF(w / 2f - s / 2f, h / 2f - s / 2f, w / 2f + s / 2f, h / 2f + s / 2f)
        c.drawOval(outer, shadowPaint(ringColor, d, 7f, 2.5f, 0x55))
        val inset = min(ringW * d, s * 0.16f)
        val photo = RectF(outer)
        photo.inset(inset, inset)
        val circle = Path()
        circle.addOval(photo, Path.Direction.CW)
        drawMasked(c, src, circle, photo)
        c.drawOval(photo, strokePaint(0x22000000, max(1f, 0.8f * d)))
    }

    private fun story(c: Canvas, src: Bitmap, w: Float, h: Float, d: Float) {
        val m = 8f * d
        val s = (min(w, h) - 2f * m).coerceAtLeast(2f)
        val outer = RectF(w / 2f - s / 2f, h / 2f - s / 2f, w / 2f + s / 2f, h / 2f + s / 2f)
        val sw = min(5f * d, s * 0.07f)
        val sweep = SweepGradient(w / 2f, h / 2f,
            intArrayOf(0xFFFFD600.toInt(), 0xFFFF7A00.toInt(), 0xFFFF0069.toInt(), 0xFFD300C5.toInt(), 0xFF7638FA.toInt(), 0xFFFFD600.toInt()), null)
        val ringRect = RectF(outer)
        ringRect.inset(sw / 2f, sw / 2f)
        val ringPaint = strokePaint(Color.WHITE, sw)
        ringPaint.shader = sweep
        c.drawOval(ringRect, ringPaint)
        val gap = min(3.5f * d, s * 0.05f)
        val photo = RectF(outer)
        photo.inset(sw + gap, sw + gap)
        val circle = Path()
        circle.addOval(photo, Path.Direction.CW)
        drawMasked(c, src, circle, photo)
    }

    // ------------------------------------------------------------------ silhouettes

    private fun heart(r: RectF): Path = poly(r, 360) { t ->
        val x = 16.0 * sin(t).pow(3)
        val y = 13.0 * cos(t) - 5.0 * cos(2.0 * t) - 2.0 * cos(3.0 * t) - cos(4.0 * t)
        Pair(x / 16.0, -(y + 2.5) / 14.5)
    }

    private fun cloud(r: RectF): Path {
        val unit = Path()
        unit.addRoundRect(RectF(0.06f, 0.50f, 0.94f, 0.92f), 0.21f, 0.21f, Path.Direction.CW)
        val bumps = Path()
        bumps.addCircle(0.28f, 0.56f, 0.22f, Path.Direction.CW)
        bumps.addCircle(0.50f, 0.38f, 0.30f, Path.Direction.CW)
        bumps.addCircle(0.74f, 0.55f, 0.22f, Path.Direction.CW)
        unit.op(bumps, Path.Op.UNION)
        val m = Matrix()
        m.setScale(r.width(), r.height())
        m.postTranslate(r.left, r.top)
        unit.transform(m)
        return unit
    }

    private fun superellipse(r: RectF, exponent: Double, ripple: Double, lobes: Int, phase: Double = 0.0): Path {
        val norm = 1.0 / (1.0 + abs(ripple))
        return poly(r, 720) { t ->
            val c = cos(t - PI / 2.0)
            val s = sin(t - PI / 2.0)
            val wobble = (1.0 + ripple * cos(lobes * t + phase)) * norm
            Pair(sign(c) * abs(c).pow(2.0 / exponent) * wobble, sign(s) * abs(s).pow(2.0 / exponent) * wobble)
        }
    }

    private fun poly(r: RectF, count: Int, f: (Double) -> Pair<Double, Double>): Path {
        val p = Path()
        for (i in 0 until count) {
            val (x, y) = f(2.0 * PI * i / count)
            val px = (r.centerX() + x * r.width() / 2.0).toFloat()
            val py = (r.centerY() + y * r.height() / 2.0).toFloat()
            if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
        }
        p.close()
        return p
    }

    private fun roundedPolygon(r: RectF, sides: Int, cornerFraction: Double): Path {
        val points = (0 until sides).map { index ->
            val angle = 2.0 * PI * index / sides - PI / 2.0
            PointF((r.centerX() + cos(angle) * r.width() / 2.0).toFloat(),
                (r.centerY() + sin(angle) * r.height() / 2.0).toFloat())
        }
        return roundedPoints(points, min(r.width(), r.height()) * cornerFraction.toFloat() * 0.42f)
    }

    private fun starPath(r: RectF, points: Int, inner: Float, rounding: Float, phase: Double = 0.0): Path {
        val vertices = ArrayList<PointF>(points * 2)
        for (i in 0 until points * 2) {
            val angle = PI * i / points - PI / 2.0 + phase
            val radius = if (i % 2 == 0) 1.0 else inner.toDouble()
            vertices += PointF((r.centerX() + cos(angle) * r.width() * 0.5 * radius).toFloat(),
                (r.centerY() + sin(angle) * r.height() * 0.5 * radius).toFloat())
        }
        return roundedPoints(vertices, min(r.width(), r.height()) * rounding * 0.22f)
    }

    private fun roundedPoints(points: List<PointF>, radiusPx: Float): Path {
        val p = Path()
        if (points.size < 3) return p
        points.forEachIndexed { i, cur ->
            val prev = points[(i - 1 + points.size) % points.size]
            val next = points[(i + 1) % points.size]
            val d1 = hypot((prev.x - cur.x).toDouble(), (prev.y - cur.y).toDouble()).toFloat().coerceAtLeast(1f)
            val d2 = hypot((next.x - cur.x).toDouble(), (next.y - cur.y).toDouble()).toFloat().coerceAtLeast(1f)
            val f1 = min(0.30f, radiusPx / d1)
            val f2 = min(0.30f, radiusPx / d2)
            val sx = cur.x + (prev.x - cur.x) * f1
            val sy = cur.y + (prev.y - cur.y) * f1
            val ex = cur.x + (next.x - cur.x) * f2
            val ey = cur.y + (next.y - cur.y) * f2
            if (i == 0) p.moveTo(sx, sy) else p.lineTo(sx, sy)
            p.quadTo(cur.x, cur.y, ex, ey)
        }
        p.close()
        return p
    }

    private fun archPath(r: RectF, widthFraction: Float, soft: Boolean): Path {
        val p = Path()
        val aw = r.width() * widthFraction.coerceIn(0.3f, 1f)
        val left = r.centerX() - aw / 2f
        val right = r.centerX() + aw / 2f
        val radius = min(aw / 2f, r.height() * 0.47f)
        p.moveTo(r.left, r.bottom)
        p.lineTo(r.left, r.top + radius)
        p.lineTo(left, r.top + radius)
        if (soft) {
            p.cubicTo(left, r.top + radius * 0.32f, r.centerX() - radius * 0.55f, r.top, r.centerX(), r.top)
            p.cubicTo(r.centerX() + radius * 0.55f, r.top, right, r.top + radius * 0.32f, right, r.top + radius)
        } else {
            p.arcTo(RectF(r.centerX() - radius, r.top, r.centerX() + radius, r.top + radius * 2f), 180f, 180f)
        }
        p.lineTo(r.right, r.top + radius)
        p.lineTo(r.right, r.bottom)
        p.close()
        return p
    }

    private fun pointedArch(r: RectF): Path {
        val p = Path()
        val apexY = r.top + r.height() * 0.025f
        p.moveTo(r.left, r.bottom)
        p.lineTo(r.left, r.top + r.height() * 0.48f)
        p.cubicTo(r.left, r.top + r.height() * 0.24f, r.centerX() - r.width() * 0.18f, apexY, r.centerX(), apexY)
        p.cubicTo(r.centerX() + r.width() * 0.18f, apexY, r.right, r.top + r.height() * 0.24f, r.right, r.top + r.height() * 0.48f)
        p.lineTo(r.right, r.bottom)
        p.close()
        return p
    }

    private fun crestPath(r: RectF): Path {
        val p = Path()
        p.moveTo(r.left, r.top + r.height() * 0.90f)
        p.lineTo(r.left, r.top + r.height() * 0.34f)
        p.cubicTo(r.left, r.top + r.height() * 0.10f, r.left + r.width() * 0.17f, r.top, r.centerX(), r.top + r.height() * 0.07f)
        p.cubicTo(r.right - r.width() * 0.17f, r.top, r.right, r.top + r.height() * 0.10f, r.right, r.top + r.height() * 0.34f)
        p.lineTo(r.right, r.top + r.height() * 0.90f)
        p.cubicTo(r.right - r.width() * 0.12f, r.bottom - r.height() * 0.10f, r.centerX() + r.width() * 0.12f, r.bottom - r.height() * 0.02f, r.centerX(), r.bottom)
        p.cubicTo(r.centerX() - r.width() * 0.12f, r.bottom - r.height() * 0.02f, r.left + r.width() * 0.12f, r.bottom - r.height() * 0.10f, r.left, r.top + r.height() * 0.90f)
        p.close()
        return p
    }

    private fun shieldPath(r: RectF, shoulder: Float): Path {
        val p = Path()
        p.moveTo(r.left + r.width() * 0.08f, r.top + r.height() * 0.10f)
        p.cubicTo(r.left + r.width() * 0.25f, r.top - r.height() * 0.01f, r.centerX() - r.width() * 0.18f, r.top + r.height() * shoulder, r.centerX(), r.top + r.height() * 0.13f)
        p.cubicTo(r.centerX() + r.width() * 0.18f, r.top + r.height() * shoulder, r.right - r.width() * 0.25f, r.top - r.height() * 0.01f, r.right - r.width() * 0.08f, r.top + r.height() * 0.10f)
        p.lineTo(r.right, r.top + r.height() * 0.68f)
        p.cubicTo(r.right - r.width() * 0.10f, r.bottom - r.height() * 0.12f, r.centerX() + r.width() * 0.12f, r.bottom - r.height() * 0.03f, r.centerX(), r.bottom)
        p.cubicTo(r.centerX() - r.width() * 0.12f, r.bottom - r.height() * 0.03f, r.left + r.width() * 0.10f, r.bottom - r.height() * 0.12f, r.left, r.top + r.height() * 0.68f)
        p.close()
        return p
    }

    /** Sample scene used for frame previews when the widget has no photo selected yet. */
    fun previewSource(width: Int = 360, height: Int = 260): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val sky = Paint(Paint.ANTI_ALIAS_FLAG)
        sky.shader = LinearGradient(0f, 0f, 0f, height.toFloat(),
            intArrayOf(0xFF5B4DFF.toInt(), 0xFFC74BD0.toInt(), 0xFFFF9A6B.toInt()), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), sky)
        val glow = Paint(Paint.ANTI_ALIAS_FLAG)
        glow.color = 0x47FFE6A0
        canvas.drawCircle(width * 0.70f, height * 0.30f, height * 0.17f, glow)
        val sun = Paint(Paint.ANTI_ALIAS_FLAG)
        sun.color = 0xFFFFE6A0.toInt()
        canvas.drawCircle(width * 0.70f, height * 0.30f, height * 0.10f, sun)
        val back = Path()
        back.moveTo(0f, height * 0.66f)
        back.cubicTo(width * 0.18f, height * 0.44f, width * 0.36f, height * 0.46f, width * 0.50f, height * 0.62f)
        back.cubicTo(width * 0.62f, height * 0.76f, width * 0.80f, height * 0.50f, width.toFloat(), height * 0.62f)
        back.lineTo(width.toFloat(), height.toFloat())
        back.lineTo(0f, height.toFloat())
        back.close()
        val backPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        backPaint.color = 0xFF6B5CF0.toInt()
        canvas.drawPath(back, backPaint)
        val front = Path()
        front.moveTo(0f, height * 0.78f)
        front.cubicTo(width * 0.2f, height * 0.68f, width * 0.40f, height * 0.74f, width * 0.58f, height * 0.80f)
        front.cubicTo(width * 0.76f, height * 0.86f, width * 0.90f, height * 0.76f, width.toFloat(), height * 0.76f)
        front.lineTo(width.toFloat(), height.toFloat())
        front.lineTo(0f, height.toFloat())
        front.close()
        val frontPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        frontPaint.color = 0xFF2A2A86.toInt()
        canvas.drawPath(front, frontPaint)
        return bmp
    }
}
