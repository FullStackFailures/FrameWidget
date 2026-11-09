package app.framewidget
import android.graphics.*
import kotlin.math.*

object Frames {
    val names = listOf("Rounded", "Squircle", "Circle", "Arch", "Polaroid", "Flower", "Heart", "Star")

    fun render(src: Bitmap, w: Int, h: Int, frame: String, d: Float): Bitmap {
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        if (frame == "Polaroid") { polaroid(c, src, w, h, d); return out }
        val m = 4f * d
        val full = RectF(m, m, w - m, h - m)
        val s = min(full.width(), full.height())
        val sq = RectF(full.centerX() - s / 2, full.centerY() - s / 2, full.centerX() + s / 2, full.centerY() + s / 2)
        var box = sq
        var fx: PathEffect? = null
        val p = Path()
        when (frame) {
            "Rounded" -> { box = full; p.addRoundRect(full, 26f * d, 26f * d, Path.Direction.CW) }
            "Squircle" -> { box = full; p.addPath(poly(full, 360) { t -> val n = 4.0
                Pair(sign(cos(t)) * abs(cos(t)).pow(2 / n), sign(sin(t)) * abs(sin(t)).pow(2 / n)) }) }
            "Circle" -> p.addOval(sq, Path.Direction.CW)
            "Arch" -> { box = full; val r = min(full.width() / 2, full.height())
                p.moveTo(full.left, full.bottom); p.lineTo(full.left, full.top + r)
                p.arcTo(RectF(full.centerX() - r, full.top, full.centerX() + r, full.top + 2 * r), 180f, 180f)
                p.lineTo(full.right, full.bottom); p.close(); fx = CornerPathEffect(14f * d) }
            "Flower" -> p.addPath(poly(sq, 720) { t -> val r = 0.90 + 0.10 * cos(8 * t); Pair(r * cos(t), r * sin(t)) })
            "Heart" -> p.addPath(poly(sq, 360) { t ->
                val x = 16 * sin(t).pow(3)
                val y = 13 * cos(t) - 5 * cos(2 * t) - 2 * cos(3 * t) - cos(4 * t)
                Pair(x / 16, -(y + 2.5) / 14.5) })
            "Star" -> { p.addPath(poly(sq, 10) { t -> val k = Math.round(t / (2 * PI) * 10).toInt()
                val r = if (k % 2 == 0) 1.0 else 0.52; val a = (k * 36 - 90) * PI / 180
                Pair(r * cos(a), r * sin(a)) }); fx = CornerPathEffect(s * 0.07f) }
        }
        drawMasked(c, src, p, box, fx)
        return out
    }

    // sample a parametric shape into a closed path inside rect r; f(t) returns unit coords (-1..1)
    private fun poly(r: RectF, n: Int, f: (Double) -> Pair<Double, Double>): Path {
        val p = Path()
        for (i in 0 until n) {
            val (x, y) = f(2 * PI * i / n)
            val px = (r.centerX() + x * r.width() / 2).toFloat(); val py = (r.centerY() + y * r.height() / 2).toFloat()
            if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
        }
        p.close(); return p
    }

    private fun crop(src: Bitmap, aspect: Float): Rect {
        val sa = src.width.toFloat() / src.height
        return if (sa > aspect) { val nw = (src.height * aspect).toInt(); val x = (src.width - nw) / 2; Rect(x, 0, x + nw, src.height) }
        else { val nh = (src.width / aspect).toInt(); val y = (src.height - nh) / 2; Rect(0, y, src.width, y + nh) }
    }

    private fun drawMasked(c: Canvas, src: Bitmap, path: Path, box: RectF, fx: PathEffect?) {
        val sc = c.saveLayer(0f, 0f, c.width.toFloat(), c.height.toFloat(), null)
        c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { pathEffect = fx })
        val p2 = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN) }
        c.drawBitmap(src, crop(src, box.width() / box.height()), box, p2)
        c.restoreToCount(sc)
    }

    private fun polaroid(c: Canvas, src: Bitmap, w: Int, h: Int, d: Float) {
        val m = 14f * d
        val card = RectF(m, m, w - m, h - m)
        c.save(); c.rotate(-3f, w / 2f, h / 2f)
        c.drawRoundRect(card, 6f * d, 6f * d, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; setShadowLayer(8f * d, 0f, 3f * d, 0x55000000) })
        val pad = 9f * d
        val photo = RectF(card.left + pad, card.top + pad, card.right - pad, card.bottom - 34f * d)
        val path = Path().apply { addRoundRect(photo, 2f * d, 2f * d, Path.Direction.CW) }
        drawMasked(c, src, path, photo, null)
        c.restore()
    }
}
