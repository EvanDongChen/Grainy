package app.grainy.ui.components

import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import app.grainy.camera.GrainyCamera
import app.grainy.film.DateStamp
import app.grainy.film.FilmLook
import app.grainy.film.FilmShader
import app.grainy.film.FilmStock
import app.grainy.ui.theme.Amber
import app.grainy.ui.theme.Cream
import app.grainy.ui.theme.Hairline
import app.grainy.ui.theme.Label
import app.grainy.ui.theme.Mono
import app.grainy.ui.theme.Serif
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The preview's grain seed. Captures pick a fresh one each time. */
private const val PREVIEW_SEED = 7.7f

@Composable
fun Viewfinder(
    previewView: PreviewView,
    camera: GrainyCamera,
    look: () -> FilmLook,
    stock: FilmStock,
    dateOn: Boolean,
    blink: () -> Float,
    curtain: () -> Float,
    rotation: Float,
    corner: Dp,
    modifier: Modifier = Modifier,
    ghost: ImageBitmap? = null,
    countdown: Int? = null,
    hint: String? = null,
    onDismissHint: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val shader = remember { FilmShader() }

    // Push the film look into the live preview. The grain re-rolls 24 times a
    // second; otherwise the effect only changes while a stock is cross-grading.
    LaunchedEffect(previewView) {
        var start = -1L
        var lastFrame = -1
        var lastLook: FilmLook? = null
        var lastSize = 0
        while (true) {
            withFrameNanos { now ->
                if (start < 0) start = now
                val t = (now - start) / 1_000_000_000f
                val frame = (t * 24f).toInt()
                val current = look()
                val size = previewView.width * 31 + previewView.height
                if (previewView.width > 0 && (frame != lastFrame || current != lastLook || size != lastSize)) {
                    previewView.setRenderEffect(
                        shader.effect(current, previewView.width.toFloat(), previewView.height.toFloat(), frame / 24f, PREVIEW_SEED),
                    )
                    lastFrame = frame
                    lastLook = current
                    lastSize = size
                }
            }
        }
    }

    // Tap-to-focus reticle.
    var focusAt by remember { mutableStateOf<Offset?>(null) }
    val focusAnim = remember { Animatable(0f) }
    var focusJob by remember { mutableStateOf<Job?>(null) }

    // Zoom readout appears while pinching.
    var showZoom by remember { mutableStateOf(false) }
    var zoomJob by remember { mutableStateOf<Job?>(null) }
    fun pingZoom() {
        showZoom = true
        zoomJob?.cancel()
        zoomJob = scope.launch { delay(1400); showZoom = false }
    }

    // Big italic stock name that blooms in the frame when you change film.
    val splash = remember { Animatable(0f) }
    var firstStock by remember { mutableStateOf(true) }
    LaunchedEffect(stock.id) {
        if (firstStock) {
            firstStock = false
            return@LaunchedEffect
        }
        splash.animateTo(1f, tween(180))
        delay(520)
        splash.animateTo(0f, tween(520, easing = FastOutSlowInEasing))
    }

    val shape = RoundedCornerShape(corner)
    Box(
        modifier
            .clip(shape)
            .background(Color.Black)
            .border(1.dp, Hairline, shape),
    ) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

        // Double exposure: the first frame hangs over the live view, on the same film.
        val ghostShader = remember { FilmShader() }
        AnimatedVisibility(ghost != null, enter = fadeIn(tween(500)), exit = fadeOut(tween(300))) {
            var kept by remember { mutableStateOf(ghost) }
            if (ghost != null) kept = ghost
            kept?.let { frame ->
                Image(
                    frame, null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        alpha = 0.5f
                        renderEffect = ghostShader.effect(look(), size.width, size.height, 0f, 3.3f).asComposeRenderEffect()
                    },
                )
            }
        }
        FinderOverlay(stock.camera, Modifier.fillMaxSize())

        // Gestures + overlay drawing.
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (zoom != 1f) {
                            camera.zoomBy(zoom)
                            pingZoom()
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { p ->
                        camera.focus(previewView, p.x, p.y)
                        focusAt = p
                        focusJob?.cancel()
                        focusJob = scope.launch {
                            focusAnim.snapTo(0f)
                            focusAnim.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
                            delay(1100)
                            focusAt = null
                        }
                    }
                },
        ) {
            focusAt?.let { reticle(it, focusAnim.value) }
            if (dateOn) {
                drawIntoCanvas {
                    DateStamp.draw(
                        it.nativeCanvas, DateStamp.text(),
                        right = size.width * 0.94f, bottom = size.height * 0.955f, height = size.height * 0.032f,
                    )
                }
            }
        }

        // Film window label, top-left, like the slot on the back of a camera.
        Row(
            Modifier.align(Alignment.TopStart).padding(start = 22.dp, top = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(5.dp).background(stock.body, CircleShape))
            Text(
                "  ${stock.name.uppercase()} ${stock.iso}",
                style = Label.copy(fontSize = 9.sp, color = Cream.copy(alpha = 0.72f)),
            )
        }

        // Stock-change splash.
        Text(
            stock.name,
            fontFamily = Serif, fontStyle = FontStyle.Italic, fontSize = 56.sp, color = Cream,
            style = androidx.compose.ui.text.TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.5f), Offset(0f, 4f), 24f)),
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    alpha = splash.value
                    val s = 0.94f + 0.06f * splash.value
                    scaleX = s
                    scaleY = s
                    rotationZ = rotation
                },
        )

        // Self-timer: each second drops in big, then settles.
        AnimatedContent(
            targetState = countdown,
            transitionSpec = {
                (fadeIn(tween(160)) + scaleIn(tween(420, easing = FastOutSlowInEasing), initialScale = 1.6f)) togetherWith
                    (fadeOut(tween(200)) + scaleOut(tween(260), targetScale = 0.7f))
            },
            modifier = Modifier.align(Alignment.Center).graphicsLayer { rotationZ = rotation },
            label = "countdown",
        ) { n ->
            if (n != null) {
                Text(
                    n.toString(),
                    fontFamily = Serif, fontStyle = FontStyle.Italic, fontSize = 120.sp, color = Cream,
                    style = androidx.compose.ui.text.TextStyle(shadow = Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 6f), 30f)),
                )
            }
        }

        // A short caption explaining the drive mode, or what the double exposure is waiting for.
        AnimatedContent(
            targetState = hint,
            transitionSpec = {
                (fadeIn(tween(260)) + slideInVertically(tween(320)) { -it / 2 }) togetherWith
                    (fadeOut(tween(200)) + slideOutVertically(tween(240)) { -it / 2 })
            },
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp),
            label = "hint",
        ) { text ->
            if (text != null) {
                Row(
                    Modifier
                        .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .border(1.dp, Hairline, RoundedCornerShape(50))
                        .then(
                            if (onDismissHint != null) {
                                Modifier.clickable(remember { MutableInteractionSource() }, indication = null) { onDismissHint() }
                            } else {
                                Modifier
                            },
                        )
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(text, style = Label.copy(fontSize = 9.sp, color = Cream.copy(alpha = 0.9f)))
                    if (onDismissHint != null) {
                        Text("   ✕", style = Label.copy(fontSize = 10.sp, color = Amber))
                    }
                }
            }
        }

        ZoomPresets(
            camera = camera,
            showRatio = showZoom,
            rotation = rotation,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp),
        )

        // Shutter blink and lens-switch curtain.
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = maxOf(blink(), curtain()) }.background(Color.Black))
    }
}

private fun DrawScope.reticle(at: Offset, t: Float) {
    val half = (36.dp.toPx()) * (1.35f - 0.35f * t)
    val arm = 10.dp.toPx()
    val c = Amber.copy(alpha = 0.4f + 0.6f * t)
    val sw = 1.6.dp.toPx()
    for (sx in listOf(-1f, 1f)) for (sy in listOf(-1f, 1f)) {
        val x = at.x + sx * half
        val y = at.y + sy * half
        drawLine(c, Offset(x, y), Offset(x - sx * arm, y), sw, StrokeCap.Round)
        drawLine(c, Offset(x, y), Offset(x, y - sy * arm), sw, StrokeCap.Round)
    }
    drawCircle(c, 2.dp.toPx(), at)
    drawCircle(c.copy(alpha = c.alpha * 0.5f), half * 0.5f, at, style = Stroke(1.dp.toPx()))
}

private fun zoomLabel(z: Float): String = when {
    z < 0.95f -> "." + (z * 10).roundToInt()
    abs(z - z.roundToInt()) < 0.05f -> z.roundToInt().toString()
    else -> "%.1f".format(z)
}

/** .5 · 1 · 2 · 5 stops, whichever this phone's lenses can do. */
@Composable
private fun ZoomPresets(camera: GrainyCamera, showRatio: Boolean, rotation: Float, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    val presets = buildList {
        if (camera.minZoom < 0.95f) add(camera.minZoom)
        add(1f)
        if (camera.maxZoom >= 2f) add(2f)
        if (camera.maxZoom >= 5f) add(5f)
    }
    if (presets.size < 2) return
    val zoom = camera.zoom
    // The preset currently "in use" is the largest one not above the live zoom.
    val activeIndex = presets.indexOfLast { it <= zoom + 0.01f }.coerceAtLeast(0)
    val anim = remember { Animatable(1f) }
    // The pill swells a touch while you pinch.
    val swell by androidx.compose.animation.core.animateFloatAsState(if (showRatio) 1.1f else 1f, label = "swell")

    Row(
        modifier
            .graphicsLayer { scaleX = swell; scaleY = swell }
            .background(Color.Black.copy(alpha = 0.38f), RoundedCornerShape(50))
            .padding(4.dp),
    ) {
        presets.forEachIndexed { i, preset ->
            val active = i == activeIndex
            Box(
                Modifier
                    .size(36.dp)
                    .background(if (active) Cream.copy(alpha = 0.14f) else Color.Transparent, CircleShape)
                    .clickable(remember { MutableInteractionSource() }, indication = null) {
                        scope.launch {
                            anim.snapTo(camera.zoom)
                            anim.animateTo(preset, tween(320, easing = FastOutSlowInEasing)) { camera.zoomTo(value) }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                // The active stop shows the live ratio, so pinching reads out "1.4×".
                val text = if (active) zoomLabel(zoom) + "×" else zoomLabel(preset)
                Text(
                    text,
                    fontFamily = Mono, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    fontSize = if (active) 11.sp else 10.sp,
                    color = if (active) Amber else Cream.copy(alpha = 0.8f),
                    modifier = Modifier.graphicsLayer { rotationZ = rotation },
                )
            }
        }
    }
}
