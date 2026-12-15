package app.framewidget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.CornerPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathEffect
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

object Frames {
    val names = listOf("Rounded", "Squircle", "Circle", "Arch", "Polaroid", "Flower", "Heart", "Star")

    fun render(src: Bitmap, width: Int, height: Int, frame: String, density: Float): Bitmap {
        val safeWidth = width.coerceAtLeast(1)
        val safeHeight = height.coerceAtLeast(1)
        val output = Bitmap.createBitmap(safeWidth, safeHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val style = frame.takeIf { it in names } ?: "Rounded"

        if (style == "Polaroid") {
            polaroid(canvas, src, safeWidth, safeHeight, density)
            return output
        }

        val margin = 4f * density
        val full = RectF(margin, margin, safeWidth - margin, safeHeight - margin)
        val side = min(full.width(), full.height())
        val square = RectF(
            full.centerX() - side / 2f,
            full.centerY() - side / 2f,
            full.centerX() + side / 2f,
            full.centerY() + side / 2f
        )
        var imageBox = square
        var pathEffect: PathEffect? = null
        val path = Path()

        when (style) {
            "Rounded" -> {
                imageBox = full
                path.addRoundRect(full, 26f * density, 26f * density, Path.Direction.CW)
            }
            "Squircle" -> {
                imageBox = full
                path.addPath(
                    polygon(full, 360) { angle ->
                        val exponent = 0.5
                        Pair(
                            sign(cos(angle)) * abs(cos(angle)).pow(exponent),
                            sign(sin(angle)) * abs(sin(angle)).pow(exponent)
                        )
                    }
                )
            }
            "Circle" -> path.addOval(square, Path.Direction.CW)
            "Arch" -> {
                imageBox = full
                val radius = min(full.width() / 2f, full.height())
                path.moveTo(full.left, full.bottom)
                path.lineTo(full.left, full.top + radius)
                path.arcTo(
                    RectF(
                        full.centerX() - radius,
                        full.top,
                        full.centerX() + radius,
                        full.top + radius * 2f
                    ),
                    180f,
                    180f
                )
                path.lineTo(full.right, full.bottom)
                path.close()
                pathEffect = CornerPathEffect(14f * density)
            }
            "Flower" -> path.addPath(
                polygon(square, 720) { angle ->
                    val radius = 0.90 + 0.10 * cos(8 * angle)
                    Pair(radius * cos(angle), radius * sin(angle))
                }
            )
            "Heart" -> path.addPath(
                polygon(square, 360) { angle ->
                    val x = 16 * sin(angle).pow(3)
                    val y = 13 * cos(angle) - 5 * cos(2 * angle) -
                        2 * cos(3 * angle) - cos(4 * angle)
                    Pair(x / 16, -(y + 2.5) / 14.5)
                }
            )
            "Star" -> {
                path.addPath(
                    polygon(square, 10) { angle ->
                        val point = (angle / (2 * PI) * 10).toInt()
                        val radius = if (point % 2 == 0) 1.0 else 0.52
                        val theta = (point * 36 - 90) * PI / 180
                        Pair(radius * cos(theta), radius * sin(theta))
                    }
                )
                pathEffect = CornerPathEffect(side * 0.07f)
            }
        }

        drawMasked(canvas, src, path, imageBox, pathEffect)
        return output
    }

    private fun polygon(
        rect: RectF,
        pointCount: Int,
        pointAt: (Double) -> Pair<Double, Double>
    ): Path {
        val path = Path()
        for (index in 0 until pointCount) {
            val (x, y) = pointAt(2 * PI * index / pointCount)
            val px = (rect.centerX() + x * rect.width() / 2f).toFloat()
            val py = (rect.centerY() + y * rect.height() / 2f).toFloat()
            if (index == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        return path
    }

    private fun crop(source: Bitmap, aspectRatio: Float): Rect {
        val sourceRatio = source.width.toFloat() / source.height
        return if (sourceRatio > aspectRatio) {
            val newWidth = (source.height * aspectRatio).toInt().coerceAtLeast(1)
            val left = (source.width - newWidth) / 2
            Rect(left, 0, left + newWidth, source.height)
        } else {
            val newHeight = (source.width / aspectRatio).toInt().coerceAtLeast(1)
            val top = (source.height - newHeight) / 2
            Rect(0, top, source.width, top + newHeight)
        }
    }

    private fun drawMasked(
        canvas: Canvas,
        source: Bitmap,
        path: Path,
        imageBox: RectF,
        effect: PathEffect?
    ) {
        val layer = canvas.saveLayer(0f, 0f, canvas.width.toFloat(), canvas.height.toFloat(), null)
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { pathEffect = effect })
        val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        }
        canvas.drawBitmap(
            source,
            crop(source, imageBox.width() / imageBox.height()),
            imageBox,
            imagePaint
        )
        imagePaint.xfermode = null
        canvas.restoreToCount(layer)
    }

    private fun polaroid(canvas: Canvas, source: Bitmap, width: Int, height: Int, density: Float) {
        val margin = 14f * density
        val card = RectF(margin, margin, width - margin, height - margin)
        canvas.save()
        canvas.rotate(-3f, width / 2f, height / 2f)
        canvas.drawRoundRect(
            card,
            6f * density,
            6f * density,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                setShadowLayer(8f * density, 0f, 3f * density, 0x55000000)
            }
        )
        val padding = 9f * density
        val photo = RectF(
            card.left + padding,
            card.top + padding,
            card.right - padding,
            card.bottom - 34f * density
        )
        val photoPath = Path().apply {
            addRoundRect(photo, 2f * density, 2f * density, Path.Direction.CW)
        }
        drawMasked(canvas, source, photoPath, photo, null)
        canvas.restore()
    }
}
