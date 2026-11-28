package app.grainy.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.grainy.camera.Drive
import app.grainy.ui.theme.Cream
import app.grainy.ui.theme.Hairline
import app.grainy.ui.theme.Label

private val SegmentWidth = 76.dp

/**
 * The drive selector: a smoked-glass track with a lit slider that springs to
 * the chosen mode. Tapping TIMER again switches between 3 and 10 seconds.
 */
@Composable
fun DriveSelector(
    drive: Drive,
    timerSeconds: Int,
    accent: Color,
    onSelect: (Drive) -> Unit,
    onTimerSeconds: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val thumbX by animateDpAsState(
        SegmentWidth * drive.ordinal,
        spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "thumb",
    )
    val thumbColor by animateColorAsState(accent, tween(500), label = "thumbColor")

    Box(
        modifier
            .height(34.dp)
            .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(50))
            .border(1.dp, Hairline, RoundedCornerShape(50))
            .padding(3.dp),
    ) {
        // The lit slider behind the chosen mode.
        Box(
            Modifier
                .offset(x = thumbX)
                .width(SegmentWidth)
                .fillMaxHeight()
                .background(thumbColor.copy(alpha = 0.16f), RoundedCornerShape(50))
                .border(1.dp, thumbColor.copy(alpha = 0.45f), RoundedCornerShape(50)),
        )
        Row {
            Drive.entries.forEach { mode ->
                val on = mode == drive
                val color by animateColorAsState(if (on) Cream else Cream.copy(alpha = 0.42f), tween(240), label = "seg")
                Box(
                    Modifier
                        .width(SegmentWidth)
                        .fillMaxHeight()
                        .clickable(remember { MutableInteractionSource() }, indication = null) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            if (on && mode == Drive.Timer) {
                                onTimerSeconds(if (timerSeconds == 3) 10 else 3)
                            } else if (!on) {
                                onSelect(mode)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    val text = buildAnnotatedString {
                        append(mode.label)
                        if (mode == Drive.Timer) {
                            withStyle(SpanStyle(color = if (on) thumbColor else color)) { append(" ${timerSeconds}s") }
                        }
                    }
                    Text(text, style = Label.copy(fontSize = 9.sp, letterSpacing = 1.2.sp, color = color))
                }
            }
        }
    }
}
