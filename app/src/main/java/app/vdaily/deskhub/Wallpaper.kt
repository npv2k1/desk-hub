package app.vdaily.deskhub

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View

/** Original vector scenes, drawn at the current window size without files or network access. */
class Wallpaper(context: Context, private val sunset: Boolean) : View(context) {
    constructor(context: Context) : this(context, false)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    private val layers = mutableListOf<Pair<Path, Shader>>()
    private val fill = Path().apply { addRect(0f, 0f, 1000f, 1000f, Path.Direction.CW) }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        if (sunset) dusk() else tide()
    }

    private fun palette(values: LongArray) = IntArray(values.size) { values[it].toInt() }

    private fun band(path: Path, x: Int, y: Int, endX: Int, endY: Int, vararg colors: Long) {
        layers += path to LinearGradient(x.toFloat(), y.toFloat(), endX.toFloat(), endY.toFloat(),
            palette(colors), null, Shader.TileMode.CLAMP)
    }

    private fun glow(x: Int, y: Int, radius: Int, color: Long) {
        layers += fill to RadialGradient(x.toFloat(), y.toFloat(), radius.toFloat(),
            color.toInt(), color.toInt() and 0xffffff, Shader.TileMode.CLAMP)
    }

    private fun wave(y: Int, vararg points: Int) = Path().apply {
        moveTo(-10f, y.toFloat())
        for (i in points.indices step 6) cubicTo(
            points[i].toFloat(), points[i + 1].toFloat(), points[i + 2].toFloat(),
            points[i + 3].toFloat(), points[i + 4].toFloat(), points[i + 5].toFloat())
        lineTo(1010f, 1010f)
        lineTo(-10f, 1010f)
        close()
    }

    private fun tide() {
        band(fill, 0, 60, 970, 920, 0xff101846, 0xff3847a5, 0xff6a45bb, 0xff101a52)
        glow(910, 60, 600, 0xc67852dc)
        glow(460, 390, 490, 0x993aabfa)
        glow(780, 520, 420, 0xd7f594d2)
        band(wave(720, 400, 835, 486, 92, 1010, 288), 700, 228, 814, 745,
            0x00dbb2ff, 0x91d598ff, 0xff9658dc, 0xff3430a3)
        band(wave(466, 248, 814, 533, 646, 770, 352, 886, 208, 943, 186, 1010, 188),
            110, 584, 978, 342, 0xff113ea6, 0xff287ee2, 0xff73d6f2, 0xffb7e7ff)
        band(wave(474, 278, 838, 587, 599, 779, 361, 890, 230, 954, 205, 1010, 190),
            429, 484, 640, 824, 0xff17266b, 0xff254cca, 0xff4562e7, 0xff102963)
        glow(90, 764, 410, 0xa01384d6)
        band(wave(789, 280, 526, 585, 882, 1010, 287), 370, 727, 651, 1040,
            0xff09163f, 0xff113881, 0xff206be2, 0xff81e3f8)
        band(wave(888, 310, 586, 535, 936, 1010, 396), 480, 725, 641, 1000,
            0x681335a2, 0xd7353cb8, 0xff5536a3, 0xff211549)
        glow(880, 920, 400, 0x988843ed)
        // Keep the brightest ribbon away from small white labels in either orientation.
        band(fill, 0, 145, 0, 880, 0x00142154, 0x660a1036, 0x08142154)
    }

    private fun dusk() {
        band(fill, 250, 0, 550, 1000, 0xff422257, 0xffaa456a, 0xffef916b, 0xfff6b377)
        glow(660, 405, 475, 0xd4ffbc7d)
        glow(45, 200, 570, 0x994e335e)
        band(wave(340, 236, 309, 324, 696, 638, 574, 807, 490, 902, 364, 1010, 407),
            235, 327, 382, 740, 0xffed917d, 0xffc85176, 0xff933657)
        band(wave(571, 243, 759, 422, 480, 702, 616, 864, 664, 930, 624, 1010, 544),
            200, 512, 456, 910, 0xfff07676, 0xffb63563, 0xff9b3d75)
        band(wave(759, 432, 907, 570, 626, 1010, 495), 435, 648, 557, 918,
            0xff98366f, 0xff67296b, 0xff412368)
        band(wave(734, 284, 592, 456, 938, 1010, 774), 730, 731, 651, 1024,
            0xff592767, 0xff391f57, 0xff261838)
        glow(880, 977, 404, 0x9965389c)
        band(fill, 0, 92, 0, 780, 0x00251833, 0x79251833, 0x15251833)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.save()
        canvas.scale(width / 1000f, height / 1000f)
        for ((path, gradient) in layers) {
            paint.shader = gradient
            canvas.drawPath(path, paint)
        }
        canvas.restore()
    }
}
