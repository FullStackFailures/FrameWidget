package app.framewidget

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView

/** Small set of building blocks shared by both screens, so the app looks consistent. */
object UiKit {
    const val BG = 0xFFF6F5FB.toInt()
    const val SURFACE = Color.WHITE
    const val INK = 0xFF1B1D2E.toInt()
    const val MUTED = 0xFF6F7285.toInt()
    const val BRAND = 0xFF5B4DFF.toInt()
    const val BRAND_DARK = 0xFF4638E0.toInt()
    const val TINT = 0xFFEEECFF.toInt()
    const val BORDER = 0xFFE5E4F0.toInt()

    fun dp(c: Context, v: Int): Int = (v * c.resources.displayMetrics.density + 0.5f).toInt()

    fun shape(context: Context, color: Int, radius: Int, stroke: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(context, radius).toFloat()
            if (stroke != null) setStroke(dp(context, 1), stroke)
        }

    fun text(c: Context, value: String, size: Float = 15f, color: Int = INK, bold: Boolean = false): TextView =
        TextView(c).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    fun card(c: Context, padding: Int = 16): LinearLayout = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(c, padding), dp(c, padding), dp(c, padding), dp(c, padding))
        background = shape(c, SURFACE, 18, BORDER)
    }

    fun button(c: Context, title: String, primary: Boolean = false, onClick: () -> Unit): TextView =
        TextView(c).apply {
            text = title
            textSize = 14f
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(if (primary) Color.WHITE else BRAND_DARK)
            setPadding(dp(c, 16), dp(c, 13), dp(c, 16), dp(c, 13))
            background = shape(c, if (primary) BRAND else TINT, 14)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }

    fun chip(c: Context, title: String, selected: Boolean, onClick: () -> Unit): TextView =
        TextView(c).apply {
            text = title
            textSize = 13f
            setTypeface(typeface, if (selected) Typeface.BOLD else Typeface.NORMAL)
            setTextColor(if (selected) Color.WHITE else INK)
            gravity = Gravity.CENTER
            setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8))
            background = shape(c, if (selected) BRAND else SURFACE, 50, if (selected) null else BORDER)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }

    /** A horizontally scrolling row; add chips to the returned [LinearLayout]. */
    fun chipRow(c: Context): Pair<HorizontalScrollView, LinearLayout> {
        val row = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
        val scroll = HorizontalScrollView(c).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            addView(row)
        }
        return Pair(scroll, row)
    }

    fun sectionTitle(c: Context, title: String): TextView =
        text(c, title, 17f, INK, true).apply { setPadding(0, dp(c, 22), 0, dp(c, 10)) }

    fun space(c: Context, height: Int): View = View(c).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(c, height))
    }

    fun formatInterval(seconds: Long): String = when {
        seconds >= 3600L && seconds % 3600L == 0L -> "${seconds / 3600L} hr"
        seconds >= 60L && seconds % 60L == 0L -> "${seconds / 60L} min"
        else -> "$seconds sec"
    }
}
