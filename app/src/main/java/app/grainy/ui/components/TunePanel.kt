package app.grainy.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.grainy.film.FilmStock
import app.grainy.film.Tuning
import app.grainy.ui.theme.Cream
import app.grainy.ui.theme.Label
import app.grainy.ui.theme.Mono
import app.grainy.ui.theme.Muted
import app.grainy.ui.theme.Serif
import kotlin.math.abs
import kotlin.math.roundToInt

/** Four dials for the loaded film. Every change shows live in the frame. */
@Composable
fun TunePanel(
    stock: FilmStock,
    tuning: Tuning,
    accent: Color,
    onChange: (Tuning) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val percent = { v: Float -> "${(v * 100).roundToInt()}%" }
    val signed = { v: Float ->
        val n = (v * 100).roundToInt()
        if (n > 0) "+$n" else n.toString()
    }
    Column(modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stock.name, fontFamily = Serif, fontStyle = FontStyle.Italic, fontSize = 24.sp, color = Cream)
            Text("  TUNING", style = Label.copy(fontSize = 9.sp))
            Spacer(Modifier.weight(1f))
            TextAction("RESET", if (tuning != Tuning()) Cream else Muted.copy(alpha = 0.35f)) { onChange(Tuning()) }
            Spacer(Modifier.width(18.dp))
            TextAction("DONE", accent, onClick = onDone)
        }
        SliderRow("STRENGTH", tuning.strength, 0f..1.5f, 1f, accent, percent) { onChange(tuning.copy(strength = it)) }
        SliderRow("GRAIN", tuning.grain, 0f..2f, 1f, accent, percent) { onChange(tuning.copy(grain = it)) }
        SliderRow("FADE", tuning.fade, -0.3f..0.4f, 0f, accent, signed) { onChange(tuning.copy(fade = it)) }
        SliderRow("WARMTH", tuning.warmth, -0.6f..0.6f, 0f, accent, signed) { onChange(tuning.copy(warmth = it)) }
    }
}

@Composable
private fun TextAction(text: String, color: Color, onClick: () -> Unit) {
    Text(
        text,
        fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 10.sp, letterSpacing = 2.sp, color = color,
        modifier = Modifier
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick)
            .padding(vertical = 8.dp),
    )
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    default: Float,
    accent: Color,
    format: (Float) -> String,
    onChange: (Float) -> Unit,
) {
    Row(Modifier.fillMaxWidth().height(26.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Label.copy(fontSize = 9.sp), modifier = Modifier.width(78.dp))
        FilmSlider(value, range, default, accent, onChange, Modifier.weight(1f))
        Text(
            format(value),
            fontFamily = Mono, fontSize = 10.sp,
            color = if (value == default) Muted else accent,
            textAlign = TextAlign.End,
            modifier = Modifier.width(46.dp),
        )
    }
}

/**
 * A hairline slider. The fill grows from the stock's default, the knob swells
 * under your finger, and it clicks into place at the default.
 */
@Composable
fun FilmSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    default: Float,
    accent: Color,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val current by rememberUpdatedState(value)
    val emit by rememberUpdatedState(onChange)
    var dragging by remember { mutableStateOf(false) }
    val knob by animateFloatAsState(if (dragging) 1.35f else 1f, spring(0.5f, 600f), label = "knob")
    val span = range.endInclusive - range.start

    Canvas(
        modifier
            .height(26.dp)
            .pointerInput(range, default) {
                val pad = 9.dp.toPx()
                fun at(x: Float): Float {
                    val f = ((x - pad) / (size.width - pad * 2)).coerceIn(0f, 1f)
                    val v = range.start + f * span
                    return if (abs(v - default) < span * 0.03f) default else v
                }
                fun set(v: Float) {
                    if (v == default && current != default) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    if (v != current) emit(v)
                }
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true; set(at(it.x)) },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                ) { change, _ ->
                    change.consume()
                    set(at(change.position.x))
                }
            }
            .pointerInput(range, default) {
                val pad = 9.dp.toPx()
                detectTapGestures { p ->
                    val f = ((p.x - pad) / (size.width - pad * 2)).coerceIn(0f, 1f)
                    val v = range.start + f * span
                    emit(if (abs(v - default) < span * 0.03f) default else v)
                }
            },
    ) {
        val pad = 9.dp.toPx()
        val y = size.height / 2f
        val w = size.width - pad * 2
        fun x(v: Float) = pad + (v - range.start) / span * w
        drawLine(Cream.copy(alpha = 0.16f), Offset(pad, y), Offset(pad + w, y), 2.dp.toPx(), StrokeCap.Round)
        drawLine(accent, Offset(x(default), y), Offset(x(value), y), 2.dp.toPx(), StrokeCap.Round)
        drawLine(Cream.copy(alpha = 0.4f), Offset(x(default), y - 5.dp.toPx()), Offset(x(default), y + 5.dp.toPx()), 1.dp.toPx())
        val r = 6.5.dp.toPx() * knob
        drawCircle(Color.Black.copy(alpha = 0.35f), r + 1.5.dp.toPx(), Offset(x(value), y + 1.dp.toPx()))
        drawCircle(Cream, r, Offset(x(value), y))
        if (dragging) drawCircle(accent, r + 3.dp.toPx(), Offset(x(value), y), style = Stroke(1.5.dp.toPx()))
    }
}
