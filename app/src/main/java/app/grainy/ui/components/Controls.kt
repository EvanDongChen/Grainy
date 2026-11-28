package app.grainy.ui.components

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.grainy.camera.FlashSetting
import app.grainy.ui.theme.Amber
import app.grainy.ui.theme.Carbon
import app.grainy.ui.theme.Cream
import app.grainy.ui.theme.Hairline
import app.grainy.ui.theme.Label
import app.grainy.ui.theme.Mono
import app.grainy.ui.theme.Muted
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.animation.animateColorAsState
import kotlinx.coroutines.launch

/** A photo that's just come out of the camera, or the newest one at launch. */
data class Shot(val uri: Uri, val thumb: ImageBitmap, val fresh: Boolean, val id: Long = System.nanoTime())

private fun Modifier.pressable(interaction: MutableInteractionSource, enabled: Boolean = true, onClick: () -> Unit) =
    clickable(interaction, indication = null, enabled = enabled, onClick = onClick)

@Composable
private fun rememberPressScale(interaction: MutableInteractionSource, pressed: Float = 0.9f): Float {
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (isPressed) pressed else 1f,
        spring(dampingRatio = 0.45f, stiffness = 700f),
        label = "press",
    )
    return scale
}

/**
 * The shutter: a cream release inside a thin ring. It sinks under your thumb,
 * and the ring becomes a turning amber arc while the frame develops.
 */
@Composable
fun ShutterButton(busy: Boolean, disc: Color, ring: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, 0.86f)
    val spin = remember { Animatable(0f) }
    LaunchedEffect(busy) {
        if (busy) {
            spin.snapTo(0f)
            spin.animateTo(360f, infiniteRepeatable(tween(1100, easing = LinearEasing)))
        }
    }
    val spinRing by animateFloatAsState(if (busy) 1f else 0f, tween(250), label = "ring")
    val discColor by animateColorAsState(disc, tween(500), label = "disc")
    val ringColor by animateColorAsState(ring, tween(500), label = "ringColor")

    Box(modifier.size(84.dp).pressable(interaction, !busy, onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 2.5.dp.toPx()
            val r = size.minDimension / 2f - stroke
            drawCircle(ringColor.copy(alpha = 1f - spinRing * 0.75f), r, style = Stroke(stroke))
            if (spinRing > 0f) {
                drawArc(
                    Amber.copy(alpha = spinRing),
                    startAngle = spin.value - 90f, sweepAngle = 110f, useCenter = false,
                    topLeft = Offset(stroke, stroke),
                    size = androidx.compose.ui.geometry.Size(r * 2, r * 2),
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        }
        Box(
            Modifier
                .size(66.dp)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .background(
                    Brush.radialGradient(
                        listOf(lerp(discColor, Color.White, 0.35f), discColor, lerp(discColor, Color.Black, 0.22f)),
                    ),
                    CircleShape,
                ),
        )
    }
}

/** Color matrix that takes a print from blank, dark-brown chemistry to the final image. */
private fun developMatrix(t: Float): ColorMatrix {
    val k = 1f - t
    // Undeveloped: low-contrast sepia, lifted towards a warm brown base.
    val s = 0.25f * k
    return ColorMatrix(
        floatArrayOf(
            t + s * 0.9f, s * 0.9f, s * 0.9f, 0f, 70f * k,
            s * 0.7f, t + s * 0.7f, s * 0.7f, 0f, 48f * k,
            s * 0.5f, s * 0.5f, t + s * 0.5f, 0f, 30f * k,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
}

/** The last frame, which develops in place like an instant print. */
@Composable
fun ShotThumbnail(shot: Shot?, rotation: Float, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    Box(
        modifier
            .size(54.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale; rotationZ = rotation }
            .clip(RoundedCornerShape(16.dp))
            .background(Glass)
            .border(1.dp, Hairline, RoundedCornerShape(16.dp))
            .pressable(interaction, shot != null, onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (shot == null) {
            Icon(Icons.Outlined.PhotoLibrary, null, tint = Muted, modifier = Modifier.size(20.dp))
        } else {
            val develop = remember(shot.id) { Animatable(if (shot.fresh) 0f else 1f) }
            val pop = remember(shot.id) { Animatable(if (shot.fresh) 0.4f else 1f) }
            LaunchedEffect(shot.id) {
                launch { pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 300f)) }
                launch { develop.animateTo(1f, tween(2800, easing = LinearOutSlowInEasing)) }
            }
            Image(
                shot.thumb, null,
                contentScale = ContentScale.Crop,
                colorFilter = if (develop.value < 1f) ColorFilter.colorMatrix(developMatrix(develop.value)) else null,
                modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = pop.value; scaleY = pop.value },
            )
        }
    }
}

/** Switches lenses; the arrows make a half turn each time. */
@Composable
fun FlipButton(rotation: Float, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    var turns by remember { mutableFloatStateOf(0f) }
    val spin by animateFloatAsState(turns * 180f, spring(dampingRatio = 0.6f, stiffness = 200f), label = "flip")
    Box(
        modifier
            .size(54.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .background(Glass, CircleShape)
            .border(1.dp, Hairline, CircleShape)
            .pressable(interaction) { turns += 1f; onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.Cached, "Switch camera", tint = Cream,
            modifier = Modifier.size(24.dp).graphicsLayer { rotationZ = spin + rotation },
        )
    }
}

/** Smoked glass: dark enough to read on any body, clear enough to see the material. */
private val Glass = Color.Black.copy(alpha = 0.3f)

/** A round icon control for the top bar. */
@Composable
fun IconChip(icon: ImageVector, description: String, active: Boolean, rotation: Float, accent: Color, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, 0.9f)
    Box(
        Modifier
            .size(34.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .background(Glass, CircleShape)
            .border(1.dp, if (active) accent.copy(alpha = 0.5f) else Hairline, CircleShape)
            .pressable(interaction, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon, description, tint = if (active) accent else Cream.copy(alpha = 0.8f),
            modifier = Modifier.size(17.dp).graphicsLayer { rotationZ = rotation },
        )
    }
}

/** A small capsule control used along the top edge. */
@Composable
fun Chip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    rotation: Float,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, 0.92f)
    Row(
        modifier
            .height(34.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled) 1f else 0.35f }
            .background(Glass, RoundedCornerShape(50))
            .border(1.dp, if (active) Amber.copy(alpha = 0.45f) else Hairline, RoundedCornerShape(50))
            .pressable(interaction, enabled, onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            Modifier.graphicsLayer { rotationZ = rotation },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            leading?.invoke()
            Text(label, style = Label.copy(color = if (active) Amber else Muted, fontSize = 10.sp))
        }
    }
}

@Composable
fun FlashChip(flash: FlashSetting, enabled: Boolean, rotation: Float, onClick: () -> Unit) {
    val active = enabled && flash != FlashSetting.Off
    Chip(flash.label, active, onClick, rotation, enabled = enabled, leading = {
        Icon(
            when (flash) {
                FlashSetting.Off -> Icons.Outlined.FlashOff
                FlashSetting.Auto -> Icons.Outlined.FlashAuto
                FlashSetting.On -> Icons.Outlined.FlashOn
            },
            "Flash", tint = if (active) Amber else Muted, modifier = Modifier.size(15.dp),
        )
    })
}

@Composable
fun DateChip(on: Boolean, rotation: Float, onClick: () -> Unit) {
    Chip("DATE", on, onClick, rotation, leading = {
        Box(Modifier.size(6.dp).background(if (on) Amber else Muted.copy(alpha = 0.4f), CircleShape))
    })
}

/** The exposure counter window, rolling like the mechanical one on a film body. */
@Composable
fun FrameCounter(frames: Int, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        AnimatedContent(
            targetState = frames,
            transitionSpec = {
                (slideInVertically(spring(dampingRatio = 0.7f, stiffness = 400f)) { it } + fadeIn()) togetherWith
                    (slideOutVertically(tween(200)) { -it } + fadeOut(tween(150)))
            },
            label = "frames",
        ) { n ->
            Text("%02d".format(n), fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Amber)
        }
        Text("EXP · 36", style = Label.copy(fontSize = 8.sp))
    }
}
