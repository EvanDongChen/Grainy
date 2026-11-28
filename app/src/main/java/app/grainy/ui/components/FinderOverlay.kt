package app.grainy.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import app.grainy.film.CameraBody
import app.grainy.film.Finder
import app.grainy.ui.theme.Cream
import app.grainy.ui.theme.Mono

private val Led = Color(0xFF6BE38A)

/** The markings etched into each camera's finder. Cross-fades when you change camera. */
@Composable
fun FinderOverlay(camera: CameraBody, modifier: Modifier = Modifier) {
    Crossfade(camera.finder, modifier, animationSpec = tween(450), label = "finder") { finder ->
        when (finder) {
            Finder.Cine -> CineFinder(camera.accent)
            Finder.Slr -> SlrFinder()
            else -> Canvas(Modifier.fillMaxSize()) {
                when (finder) {
                    Finder.PointShoot -> pointShoot()
                    Finder.Compact -> compact()
                    Finder.Rangefinder -> rangefinder()
                    Finder.Instant -> instant(camera.accent)
                    Finder.Disposable -> disposable()
                    else -> Unit
                }
            }
        }
    }
}

private fun DrawScope.corners(inset: Float, arm: Float, c: Color, top: Float = inset, bottom: Float = inset) {
    val sw = 1.4f * density
    val w = size.width
    val h = size.height
    fun l(x: Float, y: Float, dx: Float, dy: Float) {
        drawLine(c, Offset(x, y), Offset(x + dx * arm, y), sw, StrokeCap.Round)
        drawLine(c, Offset(x, y), Offset(x, y + dy * arm), sw, StrokeCap.Round)
    }
    l(inset, top, 1f, 1f)
    l(w - inset, top, -1f, 1f)
    l(inset, h - bottom, 1f, -1f)
    l(w - inset, h - bottom, -1f, -1f)
}

private fun DrawScope.cross(k: Float, c: Color) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    drawLine(c, Offset(cx - k, cy), Offset(cx + k, cy), density)
    drawLine(c, Offset(cx, cy - k), Offset(cx, cy + k), density)
}

private fun DrawScope.led(at: Offset, c: Color) {
    drawCircle(c.copy(alpha = 0.25f), 7f * density, at)
    drawCircle(c, 3f * density, at)
}

/** Point & shoot: frame corners, AF brackets, green "ready" light. */
private fun DrawScope.pointShoot() {
    val d = density
    corners(14 * d, 16 * d, Cream.copy(alpha = 0.55f), top = 44 * d, bottom = 44 * d)
    val cx = size.width / 2f
    val cy = size.height / 2f
    val hw = 24 * d
    val hh = 17 * d
    val arm = 7 * d
    val c = Cream.copy(alpha = 0.75f)
    for (sx in listOf(-1f, 1f)) {
        val x = cx + sx * hw
        drawLine(c, Offset(x, cy - hh), Offset(x, cy + hh), 1.5f * d, StrokeCap.Round)
        drawLine(c, Offset(x, cy - hh), Offset(x - sx * arm, cy - hh), 1.5f * d, StrokeCap.Round)
        drawLine(c, Offset(x, cy + hh), Offset(x - sx * arm, cy + hh), 1.5f * d, StrokeCap.Round)
    }
    led(Offset(size.width - 24 * d, 25 * d), Led)
}

/** Pocket camera: a dashed frame line and a focus ring. */
private fun DrawScope.compact() {
    val d = density
    val inset = 18 * d
    drawRoundRect(
        Cream.copy(alpha = 0.45f),
        topLeft = Offset(inset, inset + 26 * d),
        size = Size(size.width - inset * 2, size.height - inset * 2 - 52 * d),
        cornerRadius = CornerRadius(30 * d),
        style = Stroke(1.2f * d, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5 * d, 6 * d))),
    )
    drawCircle(Cream.copy(alpha = 0.6f), 12 * d, center, style = Stroke(1.2f * d))
}

/** Rangefinder: bright-line frame and the warm focusing patch. */
private fun DrawScope.rangefinder() {
    val d = density
    val r = Rect(size.width * 0.09f, size.height * 0.1f, size.width * 0.91f, size.height * 0.9f)
    val c = Color.White.copy(alpha = 0.85f)
    val sw = 1.5f * d
    val armX = r.width * 0.28f
    val armY = r.height * 0.2f
    for ((x, dx) in listOf(r.left to 1f, r.right to -1f)) for ((y, dy) in listOf(r.top to 1f, r.bottom to -1f)) {
        drawLine(c, Offset(x, y), Offset(x + dx * armX, y), sw)
        drawLine(c, Offset(x, y), Offset(x, y + dy * armY), sw)
    }
    // Parallax marks.
    drawLine(c, Offset(r.left + armX * 1.4f, r.top + 8 * d), Offset(r.left + armX * 1.4f, r.top), sw)
    drawLine(c, Offset(r.right - armX * 1.4f, r.top + 8 * d), Offset(r.right - armX * 1.4f, r.top), sw)
    val pw = size.width * 0.22f
    val ph = size.height * 0.11f
    val patch = Offset(center.x - pw / 2f, center.y - ph / 2f)
    drawRoundRect(Color(0xFFFFE3A8).copy(alpha = 0.14f), patch, Size(pw, ph), CornerRadius(3 * d))
    drawRoundRect(Color(0xFFFFE3A8).copy(alpha = 0.4f), patch, Size(pw, ph), CornerRadius(3 * d), style = Stroke(d))
}

/** Instant camera: soft corners, centre ring, flash-ready light in the camera's colour. */
private fun DrawScope.instant(accent: Color) {
    val d = density
    corners(16 * d, 14 * d, Cream.copy(alpha = 0.5f))
    drawCircle(Cream.copy(alpha = 0.55f), 16 * d, center, style = Stroke(1.2f * d))
    cross(4 * d, Cream.copy(alpha = 0.55f))
    led(Offset(size.width - 22 * d, 22 * d), accent)
}

/** Single-use: a crude moulded window line and a big plastic crosshair. */
private fun DrawScope.disposable() {
    val d = density
    val inset = 9 * d
    drawRoundRect(
        Cream.copy(alpha = 0.32f),
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2, size.height - inset * 2),
        cornerRadius = CornerRadius(12 * d),
        style = Stroke(2 * d),
    )
    cross(10 * d, Cream.copy(alpha = 0.45f))
}

/** Cine: 2.39:1 frame guides, 24 FPS readout with a blinking tally light. */
@Composable
private fun CineFinder(accent: Color) {
    val measurer = rememberTextMeasurer()
    val blink by rememberInfiniteTransition(label = "tally").animateFloat(
        1f, 0.15f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "blink",
    )
    val style = TextStyle(fontFamily = Mono, fontSize = 9.sp, letterSpacing = 1.5.sp, color = Cream.copy(alpha = 0.8f))
    Canvas(Modifier.fillMaxSize()) {
        val d = density
        val bandH = size.width / 2.39f
        val top = (size.height - bandH) / 2f
        drawRect(Color.Black.copy(alpha = 0.18f), Offset.Zero, Size(size.width, top))
        drawRect(Color.Black.copy(alpha = 0.18f), Offset(0f, top + bandH), Size(size.width, top))
        val inset = 10 * d
        val arm = 14 * d
        val c = Cream.copy(alpha = 0.8f)
        for ((x, dx) in listOf(inset to 1f, size.width - inset to -1f)) for ((y, dy) in listOf(top to 1f, top + bandH to -1f)) {
            drawLine(c, Offset(x, y), Offset(x + dx * arm, y), 1.4f * d)
            drawLine(c, Offset(x, y), Offset(x, y + dy * arm), 1.4f * d)
        }
        cross(7 * d, c)
        val fps = measurer.measure("24 FPS", style)
        val y = top - fps.size.height - 10 * d
        drawCircle(accent.copy(alpha = blink), 3.5f * d, Offset(22 * d, y + fps.size.height / 2f))
        drawText(fps, topLeft = Offset(31 * d, y))
        val shutter = measurer.measure("180°", style)
        drawText(shutter, topLeft = Offset(size.width - shutter.size.width - 18 * d, y))
    }
}

/** SLR: split-image prism, microprism collar, and the meter's + ● − ladder. */
@Composable
private fun SlrFinder() {
    val measurer = rememberTextMeasurer()
    val style = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Cream.copy(alpha = 0.7f))
    Canvas(Modifier.fillMaxSize()) {
        val d = density
        val r = size.width * 0.075f
        val c = Cream.copy(alpha = 0.55f)
        drawCircle(Cream.copy(alpha = 0.06f), r * 1.9f, center)
        drawCircle(c, r * 1.9f, center, style = Stroke(d))
        drawCircle(c, r, center, style = Stroke(1.2f * d))
        drawLine(c, Offset(center.x - r, center.y), Offset(center.x + r, center.y), 1.2f * d)
        // Meter ladder on the right edge.
        val x = size.width - 20 * d
        val plus = measurer.measure("+", style)
        val minus = measurer.measure("−", style)
        drawText(plus, topLeft = Offset(x - plus.size.width / 2f, center.y - 34 * d - plus.size.height / 2f))
        drawText(minus, topLeft = Offset(x - minus.size.width / 2f, center.y + 34 * d - minus.size.height / 2f))
        led(Offset(x, center.y), Led)
    }
}
