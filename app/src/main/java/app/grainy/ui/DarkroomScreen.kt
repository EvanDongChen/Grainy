package app.grainy.ui

import android.net.Uri
import android.util.Log
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.grainy.Prefs
import app.grainy.film.DateStamp
import app.grainy.film.FilmProcessor
import app.grainy.film.FilmShader
import app.grainy.film.FilmStocks
import app.grainy.film.stockIndexOf
import app.grainy.film.InstantFrame
import app.grainy.film.Tunings
import app.grainy.ui.components.DateChip
import app.grainy.ui.components.FilmPicker
import app.grainy.ui.components.IconChip
import app.grainy.ui.components.TunePanel
import app.grainy.ui.components.film
import app.grainy.ui.components.rememberFilmClock
import app.grainy.ui.theme.Cream
import app.grainy.ui.theme.Ink
import app.grainy.ui.theme.Label
import app.grainy.ui.theme.Mono
import app.grainy.ui.theme.Muted
import app.grainy.ui.theme.Serif
import java.time.LocalDate
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Develop { Idle, Working, Done }

private val Safelight = Color(0xFFB3261E)

/**
 * Develop any photo from the gallery on any film. The picture is shown
 * through the live film shader; hold it to see the original.
 */
@Composable
fun DarkroomScreen(uri: Uri, prefs: Prefs, tunings: Tunings, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val shader = remember { FilmShader() }
    val clock = rememberFilmClock()

    var stockIndex by remember { mutableIntStateOf(stockIndexOf(prefs.stock)) }
    var tuningOpen by remember { mutableStateOf(false) }
    var dateOn by remember { mutableStateOf(prefs.dateStamp) }
    var state by remember { mutableStateOf(Develop.Idle) }
    var original by remember { mutableStateOf(false) }
    var photo by remember { mutableStateOf<ImageBitmap?>(null) }
    var taken by remember { mutableStateOf<LocalDate?>(null) }
    val stock = FilmStocks[stockIndex]
    val body = stock.camera
    val accent by animateColorAsState(body.accent, tween(500), label = "accent")

    LaunchedEffect(uri) {
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                FilmProcessor.decode(context, uri, 1600).asImageBitmap() to FilmProcessor.takenOn(context, uri)
            }.onFailure { Log.e("Grainy", "Couldn't open photo", it) }.getOrNull()
        }
        if (loaded == null) {
            Toast.makeText(context, "Couldn't open that photo", Toast.LENGTH_SHORT).show()
            onClose()
        } else {
            photo = loaded.first
            taken = loaded.second
        }
    }
    val dateText = DateStamp.text(taken ?: LocalDate.now())

    fun develop() {
        if (state != Develop.Idle) return
        state = Develop.Working
        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        scope.launch {
            runCatching {
                val full = withContext(Dispatchers.IO) { FilmProcessor.decode(context, uri, 4000) }
                val out = withContext(Dispatchers.Default) {
                    FilmProcessor.develop(
                        full, tunings.look(stock), seed = Random.nextFloat() * 100f,
                        dateStamp = if (dateOn) dateText else null, camera = body,
                    )
                }
                withContext(Dispatchers.IO) { FilmProcessor.save(context, out) }
            }.onSuccess {
                state = Develop.Done
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                delay(1800)
                state = Develop.Idle
            }.onFailure {
                Log.e("Grainy", "Develop failed", it)
                Toast.makeText(context, "Couldn't develop that one — try again", Toast.LENGTH_SHORT).show()
                state = Develop.Idle
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Ink)) {
        // Safelight: the only light in a darkroom.
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.radialGradient(
                    listOf(Safelight.copy(alpha = 0.28f), Safelight.copy(alpha = 0.05f), Color.Transparent),
                    center = Offset(size.width / 2f, 0f),
                    radius = size.height * 0.75f,
                ),
            )
        }

        Column(Modifier.fillMaxSize().systemBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp)) {
                Box(Modifier.align(Alignment.CenterStart)) {
                    IconChip(Icons.AutoMirrored.Outlined.ArrowBack, "Back to camera", false, 0f, accent, onClose)
                }
                Text(
                    "Darkroom",
                    fontFamily = Serif, fontStyle = FontStyle.Italic, fontSize = 26.sp, color = Cream,
                    modifier = Modifier.align(Alignment.Center),
                )
                Box(Modifier.align(Alignment.CenterEnd)) {
                    DateChip(dateOn, rotation = 0f) {
                        dateOn = !dateOn
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                }
            }

            // The print.
            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                val image = photo
                if (image != null) {
                    val natural = image.width.toFloat() / image.height
                    val imgAspectAnim by animateFloatAsState(
                        if (body.square) 1f else natural, spring(0.82f, Spring.StiffnessLow), label = "imgAspect",
                    )
                    val imgAspect = imgAspectAnim.coerceAtLeast(0.1f)
                    val frameAnim by animateFloatAsState(
                        if (body.instant) 1f else 0f, spring(0.82f, Spring.StiffnessLow), label = "frame",
                    )
                    // The spring overshoots; padding and alpha must stay in range.
                    val frame = frameAnim.coerceIn(0f, 1f)
                    // Total print = image plus (animated) instant border.
                    val wRatio = 1f + 2 * InstantFrame.SIDE * frame
                    val hRatio = 1f / imgAspect + (InstantFrame.TOP + InstantFrame.BOTTOM) * frame
                    val printAspect = wRatio / hRatio
                    val printW = minOf(maxWidth, maxHeight * printAspect)
                    val imgW = printW / wRatio
                    val imgH = imgW / imgAspect

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier
                                .size(printW, printW / printAspect)
                                .graphicsLayer { shadowElevation = 24.dp.toPx(); shape = RoundedCornerShape(4.dp); clip = false }
                                .background(InstantFrame.Paper.copy(alpha = frame), RoundedCornerShape(4.dp))
                                .padding(start = imgW * InstantFrame.SIDE * frame, top = imgW * InstantFrame.TOP * frame),
                        ) {
                            Box(
                                Modifier
                                    .size(imgW, imgH)
                                    .clip(RoundedCornerShape((14f - 13f * frame).dp))
                                    .pointerInput(Unit) {
                                        detectTapGestures(onPress = {
                                            original = true
                                            tryAwaitRelease()
                                            original = false
                                        })
                                    },
                            ) {
                                Image(
                                    image, "Photo being developed",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .then(if (original) Modifier else Modifier.film(shader, tunings.look(stock), clock)),
                                )
                                if (dateOn && !original) {
                                    Canvas(Modifier.fillMaxSize()) {
                                        drawIntoCanvas {
                                            DateStamp.draw(
                                                it.nativeCanvas, dateText,
                                                right = size.width * 0.94f, bottom = size.height * 0.955f,
                                                height = size.height * 0.032f,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            if (original) "ORIGINAL" else "HOLD TO COMPARE",
                            style = Label.copy(fontSize = 9.sp, color = if (original) Cream else Muted),
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = tuningOpen,
                transitionSpec = {
                    (fadeIn(tween(240, 80)) + slideInVertically(tween(320)) { it / 6 }) togetherWith
                        (fadeOut(tween(160)) + slideOutVertically(tween(240)) { it / 6 })
                },
                modifier = Modifier.fillMaxWidth().height(180.dp),
                contentAlignment = Alignment.Center,
                label = "deck",
            ) { open ->
                if (open) {
                    TunePanel(stock, tunings[stock], body.accent, { tunings[stock] = it }, { tuningOpen = false })
                } else {
                    FilmPicker(selected = stockIndex, onSelect = { stockIndex = it })
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 6.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconChip(Icons.Outlined.Tune, "Tune film", tuningOpen, 0f, accent) { tuningOpen = !tuningOpen }
                DevelopButton(state, accent, Modifier.weight(1f), ::develop)
            }
        }
    }
}

@Composable
private fun DevelopButton(state: Develop, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, spring(0.5f, 700f), label = "press")
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        0.45f, 1f, infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p",
    )
    Box(
        modifier
            .height(54.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .background(if (state == Develop.Idle) Cream else Color.Black.copy(alpha = 0.35f), RoundedCornerShape(50))
            .clickable(interaction, indication = null, enabled = state == Develop.Idle, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(state, transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) }, label = "dev") { s ->
            val (text, color, alpha) = when (s) {
                Develop.Idle -> Triple("DEVELOP", Ink, 1f)
                Develop.Working -> Triple("DEVELOPING…", accent, pulse)
                Develop.Done -> Triple("SAVED TO GALLERY", accent, 1f)
            }
            Text(
                text,
                fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 3.sp,
                color = color, modifier = Modifier.graphicsLayer { this.alpha = alpha },
            )
        }
    }
}
