package app.vdaily.deskhub

import android.content.Context
import android.graphics.Typeface
import android.text.format.DateFormat
import android.view.Gravity
import android.widget.ImageView
import android.widget.TextClock
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

internal fun Context.clockWidget(size: Int, tap: () -> Unit) = stack().apply {
    gravity = Gravity.CENTER_VERTICAL or Gravity.START
    isFocusable = true
    background = control(26)
    setOnClickListener { tap() }
    val time = stack(true).apply { gravity = Gravity.BOTTOM or Gravity.START }
    time.addView(TextClock(context).apply {
        format12Hour = "h:mm"
        format24Hour = "HH:mm"
        textSize = size.toFloat()
        typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        letterSpacing = -0.045f
        setTextColor(INK)
        includeFontPadding = false
        setSingleLine()
        setShadowLayer(10f, 0f, 2f, 0x44000000)
    })
    if (!DateFormat.is24HourFormat(context)) {
        time.addView(TextClock(context).apply {
            format12Hour = "a"
            textSize = (size / 4).toFloat()
            setTextColor(INK)
        }, layout(WRAP, WRAP).apply { marginStart = dp(8); bottomMargin = dp(size / 7) })
    }
    addView(time)
    addView(TextClock(context).apply {
        val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEMMMMd")
        format12Hour = pattern
        format24Hour = pattern
        textSize = (size / 4).coerceIn(15, 22).toFloat()
        setTextColor(INK)
        setPadding(dp(4), 0, 0, 0)
        setShadowLayer(6f, 0f, 1f, 0x77000000)
    })
}

/** Calendar-only shortcut. No calendar, location or account access. */
internal fun Context.weekWidget(today: LocalDate, compact: Boolean, tap: () -> Unit) = stack().apply {
    val locale = Locale.getDefault()
    val start = WeekFields.of(locale).firstDayOfWeek
    val week = today.minusDays(Math.floorMod(today.dayOfWeek.value - start.value, 7).toLong())
    val inset = dp(if (compact) 10 else 19)
    setPadding(inset, dp(13), inset, dp(14))
    background = control(27, surface(27, 0x80202555.toInt(), 0x70412e65, 0x54ffffff))
    isFocusable = true
    contentDescription = "Calendar, " + today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", locale))
    setOnClickListener { tap() }
    val header = stack(true)
    header.addView(label(today.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale)), 17f,
        medium = true).apply { gravity = Gravity.START }, layout(0, WRAP, 1f))
    header.addView(ImageView(context).apply { setImageResource(R.drawable.ic_open) }, layout(dp(18), dp(18)))
    addView(header, layout(MATCH, WRAP).apply {
        marginStart = dp(6)
        marginEnd = dp(6)
        bottomMargin = dp(11)
    })
    val days = stack(true)
    repeat(7) { index ->
        val date = week.plusDays(index.toLong())
        val active = date == today
        val day = stack()
        day.addView(label(date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale).take(2), 12f, 0xffedf1ff.toInt()))
        val size = dp(if (compact) 29 else 34)
        day.addView(label(date.dayOfMonth.toString(), 15f, if (active) 0xff142a50.toInt() else INK,
            medium = true).apply {
            if (active) background = surface(20, ACCENT)
        }, layout(size, size).apply { topMargin = dp(5) })
        days.addView(day, layout(0, WRAP, 1f))
    }
    addView(days, layout(MATCH, WRAP))
}
