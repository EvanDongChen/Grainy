package app.grainy.ui

import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaActionSound
import android.util.Log
import android.util.Size
import android.view.HapticFeedbackConstants
import android.view.OrientationEventListener
import android.view.Surface
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.grainy.Prefs
import app.grainy.camera.GrainyCamera
import app.grainy.film.DateStamp
import app.grainy.film.FilmProcessor
import app.grainy.film.FilmStocks
import app.grainy.film.lerp
import app.grainy.film.scaledToMax
import app.grainy.ui.components.DateChip
import app.grainy.ui.components.FilmPicker
import app.grainy.ui.components.FlashChip
import app.grainy.ui.components.FlipButton
import app.grainy.ui.components.FrameCounter
import app.grainy.ui.components.ShotThumbnail
import app.grainy.ui.components.ShutterButton
import app.grainy.ui.components.Shot
import app.grainy.ui.components.Viewfinder
import app.grainy.ui.theme.Ink
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CameraScreen(shutterEvents: SharedFlow<Unit>) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val prefs = remember { Prefs(context) }
    val camera = remember { GrainyCamera(context) }
    val sound = remember { MediaActionSound().apply { load(MediaActionSound.SHUTTER_CLICK) } }
    val previewView = remember {
        PreviewView(context).apply {
            // TextureView-backed, so the film RenderEffect can reach the camera pixels.
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            camera.release()
            sound.release()
        }
    }

    var stockIndex by remember { mutableIntStateOf(prefs.stock.coerceIn(0, FilmStocks.lastIndex)) }
    var flash by remember { mutableStateOf(prefs.flash) }
    var dateOn by remember { mutableStateOf(prefs.dateStamp) }
    var frames by remember { mutableIntStateOf(prefs.frames) }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var busy by remember { mutableStateOf(false) }
    var shot by remember { mutableStateOf<Shot?>(null) }
    val stock = FilmStocks[stockIndex]

    // Cross-grade between stocks instead of cutting.
    val grade = remember { Animatable(1f) }
    var fromLook by remember { mutableStateOf(stock.look) }
    var toLook by remember { mutableStateOf(stock.look) }
    LaunchedEffect(stockIndex) {
        fromLook = lerp(fromLook, toLook, grade.value)
        toLook = FilmStocks[stockIndex].look
        prefs.stock = stockIndex
        grade.snapTo(0f)
        grade.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
    }

    // Keep icons upright and photos the right way round when the phone turns.
    var uiTarget by remember { mutableFloatStateOf(0f) }
    val uiRotation by animateFloatAsState(uiTarget, spring(dampingRatio = 0.75f, stiffness = 180f), label = "rot")
    DisposableEffect(Unit) {
        var snapped = 0
        val listener = object : OrientationEventListener(context) {
            override fun onOrientationChanged(orientation: Int) {
                if (orientation == ORIENTATION_UNKNOWN) return
                val s = ((orientation + 45) / 90 % 4) * 90
                if (s == snapped) return
                snapped = s
                camera.targetRotation = when (s) {
                    90 -> Surface.ROTATION_270
                    180 -> Surface.ROTATION_180
                    270 -> Surface.ROTATION_90
                    else -> Surface.ROTATION_0
                }
                // Turn the shortest way round.
                val desired = -s.toFloat()
                val delta = ((desired - uiTarget) % 360f + 540f) % 360f - 180f
                uiTarget += delta
            }
        }
        listener.enable()
        onDispose { listener.disable() }
    }

    // Lens switches drop a black curtain over the swap.
    val curtain = remember { Animatable(1f) }
    LaunchedEffect(lensFacing) {
        curtain.animateTo(1f, tween(140))
        runCatching { camera.bind(lifecycleOwner, previewView, lensFacing, flash) }
            .onFailure { Log.e("Grainy", "Camera bind failed", it) }
        delay(260)
        curtain.animateTo(0f, tween(420, easing = FastOutSlowInEasing))
    }

    // Show the newest photo from earlier sessions in the thumbnail.
    LaunchedEffect(Unit) {
        val latest = withContext(Dispatchers.IO) {
            FilmProcessor.latest(context)?.let { uri ->
                runCatching { context.contentResolver.loadThumbnail(uri, Size(256, 256), null) }
                    .getOrNull()?.let { uri to it }
            }
        }
        if (latest != null && shot == null) shot = Shot(latest.first, latest.second.asImageBitmap(), fresh = false)
    }

    val blink = remember { Animatable(0f) }
    suspend fun capture() {
        if (busy) return
        busy = true
        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        sound.play(MediaActionSound.SHUTTER_CLICK)
        scope.launch {
            blink.animateTo(1f, tween(70))
            blink.animateTo(0f, tween(260))
        }
        try {
            val raw = camera.takePicture()
            val look = FilmStocks[stockIndex].look
            val date = if (dateOn) DateStamp.text() else null
            val developed = withContext(Dispatchers.Default) {
                FilmProcessor.develop(raw, look, seed = Random.nextFloat() * 100f, dateStamp = date)
            }
            val uri = withContext(Dispatchers.IO) { FilmProcessor.save(context, developed) }
            val thumb = developed.scaledToMax(320).copy(Bitmap.Config.ARGB_8888, false)
            shot = Shot(uri, thumb.asImageBitmap(), fresh = true)
            frames = frames % 36 + 1
            prefs.frames = frames
        } catch (e: Exception) {
            Log.e("Grainy", "Capture failed", e)
            Toast.makeText(context, "Couldn't take that one — try again", Toast.LENGTH_SHORT).show()
        } finally {
            busy = false
        }
    }
    // Volume keys. capture() reads live state, so the closure never goes stale.
    LaunchedEffect(shutterEvents) {
        shutterEvents.collect { capture() }
    }

    Box(Modifier.fillMaxSize().background(Ink)) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar.
            Row(
                Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                FlashChip(flash, enabled = camera.hasFlash, rotation = uiRotation) {
                    flash = flash.next()
                    prefs.flash = flash
                    camera.setFlash(flash)
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
                FrameCounter(frames)
                DateChip(dateOn, rotation = uiRotation) {
                    dateOn = !dateOn
                    prefs.dateStamp = dateOn
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
            }

            // Viewfinder: as large as fits, always 3:4 like the photo.
            Box(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Viewfinder(
                    previewView = previewView,
                    camera = camera,
                    look = { lerp(fromLook, toLook, grade.value) },
                    stock = stock,
                    dateOn = dateOn,
                    blink = { blink.value },
                    curtain = { curtain.value },
                    rotation = uiRotation,
                    modifier = Modifier.aspectRatio(3f / 4f, matchHeightConstraintsFirst = true),
                )
            }

            Spacer(Modifier.height(14.dp))
            FilmPicker(selected = stockIndex, onSelect = { stockIndex = it })
            Spacer(Modifier.height(14.dp))

            // Bottom controls.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 36.dp).padding(bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ShotThumbnail(shot, uiRotation, onClick = {
                    shot?.let {
                        val intent = Intent(Intent.ACTION_VIEW)
                            .setDataAndType(it.uri, "image/jpeg")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        runCatching { context.startActivity(intent) }
                    }
                })
                ShutterButton(busy, onClick = { scope.launch { capture() } })
                FlipButton(uiRotation, onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                        CameraSelector.LENS_FACING_FRONT
                    } else {
                        CameraSelector.LENS_FACING_BACK
                    }
                })
            }
        }
    }
}
