package app.grainy.film

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import java.time.LocalDate

/**
 * The orange seven-segment date that point-and-shoots burned into the corner
 * of the frame. Drawn with real segment geometry rather than a font.
 */
object DateStamp {

    fun text(date: LocalDate = LocalDate.now()): String =
        "'%02d %02d %02d".format(date.year % 100, date.monthValue, date.dayOfMonth)

    // Segment bits: a b c d e f g
    private val DIGITS = mapOf(
        '0' to 0b1111110, '1' to 0b0110000, '2' to 0b1101101, '3' to 0b1111001,
        '4' to 0b0110011, '5' to 0b1011011, '6' to 0b1011111, '7' to 0b1110000,
        '8' to 0b1111111, '9' to 0b1111011,
    )

    private fun digitWidth(h: Float) = h * 0.54f
    private fun thickness(h: Float) = h * 0.13f
    private fun advance(c: Char, h: Float) = when (c) {
        ' ' -> h * 0.32f
        '\'' -> thickness(h) * 2.4f
        else -> digitWidth(h) + thickness(h) * 0.9f
    }

    fun width(text: String, height: Float): Float = text.sumOf { advance(it, height).toDouble() }.toFloat()

    /** Draws [text] so that its bottom-right corner sits at ([right], [bottom]). */
    fun draw(canvas: Canvas, text: String, right: Float, bottom: Float, height: Float) {
        val t = thickness(height)
        val path = Path()
        var x = right - width(text, height)
        val top = bottom - height
        for (c in text) {
            when (c) {
                '\'' -> vertical(path, x + t / 2f, top, top + height * 0.32f, t)
                in DIGITS -> addDigit(path, DIGITS.getValue(c), x, top, height)
            }
            x += advance(c, height)
        }

        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFF5A1F.toInt()
            alpha = 150
            maskFilter = BlurMaskFilter(t * 1.6f, BlurMaskFilter.Blur.NORMAL)
        }
        val core = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFB25A.toInt() }

        canvas.save()
        // A slight forward lean, like the LCD stamp on the film back.
        canvas.skew(-0.08f, 0f)
        canvas.translate(bottom * 0.08f, 0f)
        canvas.drawPath(path, glow)
        canvas.drawPath(path, core)
        canvas.restore()
    }

    private fun addDigit(path: Path, bits: Int, x: Float, y: Float, h: Float) {
        val w = digitWidth(h)
        val t = thickness(h)
        val g = t * 0.18f
        val left = x + t / 2f
        val right = x + w - t / 2f
        val top = y + t / 2f
        val mid = y + h / 2f
        val bottom = y + h - t / 2f
        if (bits and 0b1000000 != 0) horizontal(path, top, left + g, right - g, t)        // a
        if (bits and 0b0100000 != 0) vertical(path, right, top + g, mid - g, t)            // b
        if (bits and 0b0010000 != 0) vertical(path, right, mid + g, bottom - g, t)         // c
        if (bits and 0b0001000 != 0) horizontal(path, bottom, left + g, right - g, t)     // d
        if (bits and 0b0000100 != 0) vertical(path, left, mid + g, bottom - g, t)          // e
        if (bits and 0b0000010 != 0) vertical(path, left, top + g, mid - g, t)             // f
        if (bits and 0b0000001 != 0) horizontal(path, mid, left + g, right - g, t)        // g
    }

    private fun horizontal(path: Path, y: Float, x0: Float, x1: Float, t: Float) {
        val h = t / 2f
        path.moveTo(x0, y)
        path.lineTo(x0 + h, y - h)
        path.lineTo(x1 - h, y - h)
        path.lineTo(x1, y)
        path.lineTo(x1 - h, y + h)
        path.lineTo(x0 + h, y + h)
        path.close()
    }

    private fun vertical(path: Path, x: Float, y0: Float, y1: Float, t: Float) {
        val h = t / 2f
        path.moveTo(x, y0)
        path.lineTo(x + h, y0 + h)
        path.lineTo(x + h, y1 - h)
        path.lineTo(x, y1)
        path.lineTo(x - h, y1 - h)
        path.lineTo(x - h, y0 + h)
        path.close()
    }
}
