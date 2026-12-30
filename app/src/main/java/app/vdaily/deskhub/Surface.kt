package app.vdaily.deskhub

import android.content.Context
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.roundToInt

internal const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
internal const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
internal const val INK = -1
internal const val MUTED = 0xffd4d9ee.toInt()
internal const val ACCENT = 0xffa5f6f0.toInt()

internal fun Context.dp(n: Int) = (resources.displayMetrics.density * n).roundToInt()
internal fun layout(w: Int, h: Int, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight)

internal fun Context.stack(horizontal: Boolean = false) = LinearLayout(this).apply {
    orientation = if (horizontal) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
    gravity = Gravity.CENTER
}

internal fun Context.label(value: String, size: Float = 15f, color: Int = INK,
                           medium: Boolean = false) = TextView(this).apply {
    text = value
    textSize = size
    setTextColor(color)
    gravity = Gravity.CENTER
    includeFontPadding = false
    if (medium) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
}

internal fun Context.surface(radius: Int, top: Int, bottom: Int = top, line: Int = 0) =
    GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(top, bottom)).apply {
        cornerRadius = dp(radius).toFloat()
        if (line != 0) setStroke(dp(1).coerceAtLeast(1), line)
    }

internal fun Context.glass(radius: Int) =
    surface(radius, 0x60ffffff, 0x24def2ff, 0x78ffffff)

internal fun Context.control(radius: Int = 20, rest: Drawable? = null) = StateListDrawable().apply {
    addState(intArrayOf(android.R.attr.state_pressed), surface(radius, 0x5fffffff))
    addState(intArrayOf(android.R.attr.state_focused), surface(radius, 0x38ffffff, 0x22ffffff, ACCENT))
    addState(intArrayOf(), rest ?: surface(radius, Color.TRANSPARENT))
}

internal fun Context.symbol(icon: Int, title: String, tap: () -> Unit) = ImageButton(this).apply {
    contentDescription = title
    background = control(24)
    setImageResource(icon)
    setOnClickListener { tap() }
}

internal fun Context.icon(app: DesktopApp, size: Int, image: ImageView) {
    val drawable = app.icon.constantState?.newDrawable(resources)?.mutate() ?: app.icon
    image.scaleType = ImageView.ScaleType.FIT_CENTER
    image.setImageDrawable(drawable)
    if (drawable is AdaptiveIconDrawable) {
        // Preserve the app's artwork and the OEM mask. Round sharp outer corners.
        image.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, view.width * 0.24f)
            }
        }
        image.clipToOutline = true
    } else {
        // Give legacy transparent glyphs the same footprint as adaptive app icons.
        image.background = surface(size / 4, 0xfffaffff.toInt(), 0xffdce8fa.toInt(), 0xeaffffff.toInt())
        val pad = dp(size / 10)
        image.setPadding(pad, pad, pad, pad)
    }
    image.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
}

internal fun Context.tile(app: DesktopApp, size: Int, selected: Boolean,
                          tap: () -> Unit, hold: () -> Unit): LinearLayout = stack().apply {
    contentDescription = app.name
    background = control(24, if (selected) glass(24) else null)
    isFocusable = true
    addView(ImageView(context).apply { icon(app, size, this) }, layout(dp(size), dp(size)))
    addView(label(app.name, 14f, medium = true).apply {
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        setPadding(dp(2), dp(3), dp(2), dp(3))
        setShadowLayer(dp(5).toFloat(), 0f, dp(1).toFloat(), 0xff050e31.toInt())
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }, layout(MATCH, WRAP).apply { topMargin = dp(5) })
    setOnClickListener { tap() }
    setOnLongClickListener { hold(); true }
    setOnKeyListener { _, key, event ->
        if (event.action == android.view.KeyEvent.ACTION_DOWN &&
            (key == android.view.KeyEvent.KEYCODE_MENU ||
                (event.isShiftPressed && key == android.view.KeyEvent.KEYCODE_F10))) {
            hold()
            true
        } else false
    }
}
