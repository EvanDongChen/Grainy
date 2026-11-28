package app.grainy.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.grainy.film.FilmLook
import app.grainy.film.FilmShader
import app.grainy.ui.components.film
import app.grainy.ui.components.rememberFilmClock
import app.grainy.ui.theme.Amber
import app.grainy.ui.theme.Cream
import app.grainy.ui.theme.Ink
import app.grainy.ui.theme.Label
import app.grainy.ui.theme.Mono
import app.grainy.ui.theme.Muted
import app.grainy.ui.theme.Serif
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val WelcomeLook = FilmLook(contrast = 0.2f, grain = 0.22f, grainSize = 1.7f, vignette = 0.7f, bloom = 0.3f)

@Composable
fun PermissionScreen(deniedBefore: Boolean, onRequest: () -> Unit) {
    val context = LocalContext.current
    val shader = remember { FilmShader() }
    val clock = rememberFilmClock()

    // Staggered entrance: lens, title, tagline, button.
    val enter = remember { List(4) { Animatable(0f) } }
    LaunchedEffect(Unit) {
        enter.forEachIndexed { i, a ->
            launch {
                delay(120L + i * 110L)
                a.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Ink)) {
        // Safelight glow, run through the film shader so even the welcome screen has grain.
        Canvas(Modifier.fillMaxSize().film(shader, WelcomeLook, clock)) {
            drawRect(Ink)
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Amber.copy(alpha = 0.38f), Amber.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.36f),
                    radius = size.width * 0.95f,
                ),
            )
        }

        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 32.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("NO. 001  —  36 EXP", style = Label, modifier = Modifier.fadeUp(enter[0].value))
            Spacer(Modifier.weight(1f))
            Lens(Modifier.size(132.dp).fadeUp(enter[0].value))
            Spacer(Modifier.height(40.dp))
            Text(
                "Grainy",
                fontFamily = Serif, fontSize = 76.sp, color = Cream, letterSpacing = (-1.5).sp,
                modifier = Modifier.fadeUp(enter[1].value),
            )
            Text(
                "Photographs, slightly imperfect.",
                fontFamily = Serif, fontStyle = FontStyle.Italic, fontSize = 22.sp, color = Muted,
                modifier = Modifier.fadeUp(enter[2].value),
            )
            Spacer(Modifier.weight(1.2f))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fadeUp(enter[3].value),
            ) {
                PillButton(if (deniedBefore) "OPEN SETTINGS" else "LOAD FILM") {
                    if (deniedBefore) {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null),
                            ),
                        )
                    } else {
                        onRequest()
                    }
                }
                Text(
                    if (deniedBefore) "GRAINY NEEDS THE CAMERA TO SHOOT.\nALLOW IT UNDER PERMISSIONS."
                    else "THE CAMERA IS ONLY USED TO TAKE PHOTOS.\nNOTHING LEAVES YOUR PHONE.",
                    style = Label.copy(fontSize = 9.sp, lineHeight = 16.sp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private fun Modifier.fadeUp(progress: Float) = graphicsLayer {
    alpha = progress
    translationY = (1f - progress) * 24.dp.toPx()
}

@Composable
private fun PillButton(text: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, spring(0.5f, 700f), label = "pill")
    Box(
        Modifier
            .fillMaxWidth()
            .height(58.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .background(Cream, RoundedCornerShape(50))
            .clickable(interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 14.sp, letterSpacing = 3.sp, color = Ink)
    }
}

/** A lens with a slowly turning focus ring. */
@Composable
private fun Lens(modifier: Modifier) {
    val spin by rememberInfiniteTransition(label = "lens").animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(40_000, easing = LinearEasing), RepeatMode.Restart),
        label = "spin",
    )
    Canvas(modifier) {
        val r = size.minDimension / 2f
        drawCircle(Cream, r - 2.dp.toPx(), style = Stroke(2.dp.toPx()))
        rotate(spin) {
            // Focus-ring tick marks.
            for (i in 0 until 60) {
                val a = Math.toRadians(i * 6.0)
                val long = i % 5 == 0
                val outer = r - 7.dp.toPx()
                val inner = outer - (if (long) 9.dp else 4.dp).toPx()
                drawLine(
                    Cream.copy(alpha = if (long) 0.8f else 0.35f),
                    Offset(center.x + (outer * cos(a)).toFloat(), center.y + (outer * sin(a)).toFloat()),
                    Offset(center.x + (inner * cos(a)).toFloat(), center.y + (inner * sin(a)).toFloat()),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
        drawCircle(
            Brush.radialGradient(
                listOf(Amber, Color(0xFFB8561C)),
                center = Offset(center.x - r * 0.15f, center.y - r * 0.15f),
                radius = r * 0.6f,
            ),
            radius = r * 0.5f,
        )
        drawCircle(Cream.copy(alpha = 0.9f), r * 0.09f, Offset(center.x - r * 0.2f, center.y - r * 0.2f))
    }
}
