package app.grainy.ui

import android.content.Intent
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaActionSound
import android.media.ToneGenerator
import android.net.Uri
import android.util.Log
import android.util.Size
import android.view.HapticFeedbackConstants
import android.view.OrientationEventListener
import android.view.Surface
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.grainy.Prefs
import app.grainy.camera.GrainyCamera
import app.grainy.film.DateStamp
import app.grainy.film.FilmLook
import app.grainy.film.FilmProcessor
import app.grainy.film.FilmStock
import app.grainy.film.FilmStocks
import app.grainy.film.stockIndexOf
import app.grainy.camera.Drive
import app.grainy.ui.components.DriveSelector
import app.grainy.film.Tunings
import app.grainy.film.lerp
import app.grainy.film.scaledToMax
import app.grainy.ui.components.BodySurface
import app.grainy.ui.components.DateChip
import app.grainy.ui.components.FilmPicker
import app.grainy.ui.components.FlashChip
import app.grainy.ui.components.FlipButton
import app.grainy.ui.components.FrameCounter
import app.grainy.ui.components.IconChip
import app.grainy.ui.components.Shot
import app.grainy.ui.components.ShotThumbnail
import app.grainy.ui.components.ShutterButton
import app.grainy.ui.components.TunePanel
import app.grainy.ui.components.Viewfinder
import app.grainy.ui.theme.Mono
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Holds the look that was on screen last frame, so a stock change can cross-grade from it. */
private class LookHolder(var value: FilmLook)

/** Height of the area under the finder that holds either the film shelf or the tuning dials. */
private val DeckHeight = 180.dp

/** A burst stops itself after this many frames. */
private const val BURST_LIMIT = 20

/** A frame waiting in the darkroom queue. */
private class Exposure(val raw: Bitmap, val stock: FilmStock, val look: FilmLook, val date: String?)

@Composable
fun CameraScreen(shutterEvents: SharedFlow<Unit>, prefs: Prefs, tunings: Tunings, onImport: (Uri) -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val camera = remember { GrainyCamera(context) }
    val sound = remember { MediaActionSound().apply { load(MediaActionSound.SHUTTER_CLICK) } }
    val previewView = remember {
        PreviewView(context).apply {
            // TextureView-backed, so the film RenderEffect can reach the camera pixels.
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val beeper = remember { runCatching { ToneGenerator(AudioManager.STREAM_NOTIFICATION, 45) }.getOrNull() }
    DisposableEffect(Unit) {
        onDispose {
            camera.release()
            sound.release()
            beeper?.release()
        }
    }

    var stockIndex by remember { mutableIntStateOf(stockIndexOf(prefs.stock)) }
    var flash by remember { mutableStateOf(prefs.flash) }
    var dateOn by remember { mutableStateOf(prefs.dateStamp) }
    var frames by remember { mutableIntStateOf(prefs.frames) }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var capturing by remember { mutableStateOf(false) }
    var developing by remember { mutableIntStateOf(0) }
    var drive by remember { mutableStateOf(prefs.drive) }
    var timerSeconds by remember { mutableIntStateOf(prefs.timer) }
    var countdown by remember { mutableStateOf<Int?>(null) }
    val timerRing = remember { Animatable(0f) }
    var timerJob by remember { mutableStateOf<Job?>(null) }
    var burstHeld by remember { mutableStateOf(false) }
    var burstCount by remember { mutableIntStateOf(0) }
    var firstExposure by remember { mutableStateOf<Bitmap?>(null) }
    var ghost by remember { mutableStateOf<ImageBitmap?>(null) }
    var hint by remember { mutableStateOf<String?>(null) }
    var tuningOpen by remember { mutableStateOf(false) }
    var shot by remember { mutableStateOf<Shot?>(null) }
    val stock = FilmStocks[stockIndex]
    val body = stock.camera

    // The live look: the stock with your tuning, cross-graded when the stock changes.
    val target by rememberUpdatedState(tunings.look(stock))
    val shown = remember { LookHolder(target) }
    val grade = remember { Animatable(1f) }
    var fromLook by remember { mutableStateOf(target) }
    LaunchedEffect(stockIndex) {
        fromLook = shown.value
        prefs.stock = FilmStocks[stockIndex].id
        grade.snapTo(0f)
        grade.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
    }
    val look: () -> FilmLook = { lerp(fromLook, target, grade.value).also { shown.value = it } }

    // The camera body morphs: finder shape, size, rim, colours.
    val bodySpring = spring<Float>(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow)
    val aspectAnim by animateFloatAsState(body.aspect, bodySpring, label = "aspect")
    val aspect = aspectAnim.coerceAtLeast(0.1f)
    val finderScale by animateFloatAsState(body.finderScale, bodySpring, label = "scale")
    // Springs overshoot; sizes and padding must never dip below zero or Compose throws.
    val cornerAnim by animateDpAsState(body.corner, spring(0.82f, Spring.StiffnessLow), label = "corner")
    val corner = cornerAnim.coerceAtLeast(0.dp)
    val bezelAnim by animateDpAsState(body.bezel, spring(0.82f, Spring.StiffnessLow), label = "bezel")
    val bezel = bezelAnim.coerceAtLeast(0.dp)
    val bodyColor by animateColorAsState(body.color, tween(600), label = "bodyColor")
    val accent by animateColorAsState(body.accent, tween(600), label = "accent")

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

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImport(uri)
    }

    // Every frame goes through one darkroom queue, so a burst never develops
    // more than a few frames at once. The queue being full slows the burst down.
    val darkroom = remember { Channel<Exposure>(capacity = 2) }
    LaunchedEffect(darkroom) {
        for (e in darkroom) {
            try {
                val developed = withContext(Dispatchers.Default) {
                    FilmProcessor.develop(e.raw, e.look, seed = Random.nextFloat() * 100f, dateStamp = e.date, camera = e.stock.camera)
                }
                val uri = withContext(Dispatchers.IO) { FilmProcessor.save(context, developed) }
                val thumb = withContext(Dispatchers.Default) {
                    developed.scaledToMax(320).copy(Bitmap.Config.ARGB_8888, false)
                }
                shot = Shot(uri, thumb.asImageBitmap(), fresh = true)
            } catch (x: Exception) {
                Log.e("Grainy", "Developing failed", x)
                Toast.makeText(context, "Couldn't develop that one, sorry", Toast.LENGTH_SHORT).show()
            } finally {
                developing--
            }
        }
    }

    val blink = remember { Animatable(0f) }

    /** Opens the shutter once and returns the raw frame, or null if the camera failed. */
    suspend fun expose(): Bitmap? {
        capturing = true
        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        sound.play(MediaActionSound.SHUTTER_CLICK)
        scope.launch {
            blink.animateTo(1f, tween(70))
            blink.animateTo(0f, tween(260))
        }
        return try {
            camera.takePicture()
        } catch (e: Exception) {
            Log.e("Grainy", "Capture failed", e)
            Toast.makeText(context, "Couldn't take that one. Try again", Toast.LENGTH_SHORT).show()
            null
        } finally {
            capturing = false
        }
    }

    /** Winds on and hands the frame to the darkroom. */
    suspend fun develop(raw: Bitmap, lookShift: Float = 0f) {
        val loaded = FilmStocks[stockIndex]
        val captureLook = tunings.look(loaded).let { it.copy(exposure = it.exposure + lookShift) }
        frames = frames % 36 + 1
        prefs.frames = frames
        developing++
        darkroom.send(Exposure(raw, loaded, captureLook, if (dateOn) DateStamp.text() else null))
    }

    suspend fun shootOne() {
        if (capturing) return
        expose()?.let { develop(it) }
    }

    fun clearDouble() {
        firstExposure = null
        ghost = null
    }

    suspend fun shootDouble() {
        if (capturing) return
        val raw = expose() ?: return
        val first = firstExposure
        if (first == null) {
            firstExposure = raw
            ghost = withContext(Dispatchers.Default) { raw.scaledToMax(1080).asImageBitmap() }
        } else {
            clearDouble()
            val merged = withContext(Dispatchers.Default) { FilmProcessor.doubleExpose(first, raw) }
            // Two exposures on one frame: pull back a little so it doesn't blow out.
            develop(merged, lookShift = -0.3f)
        }
    }

    fun cancelTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    fun startTimer() {
        if (timerJob?.isActive == true) {
            // A second press calls the timer off.
            cancelTimer()
            view.performHapticFeedback(HapticFeedbackConstants.REJECT)
            return
        }
        timerJob = scope.launch {
            try {
                launch {
                    timerRing.snapTo(1f)
                    timerRing.animateTo(0f, tween(timerSeconds * 1000, easing = LinearEasing))
                }
                for (left in timerSeconds downTo 1) {
                    countdown = left
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    // Beep each second, then quickly in the last two, like a real self-timer.
                    if (left <= 2) {
                        beeper?.startTone(ToneGenerator.TONE_PROP_BEEP, 70)
                        delay(500)
                        beeper?.startTone(ToneGenerator.TONE_PROP_BEEP, 70)
                        delay(500)
                    } else {
                        beeper?.startTone(ToneGenerator.TONE_PROP_BEEP, 60)
                        delay(1000)
                    }
                }
                countdown = null
                shootOne()
            } finally {
                countdown = null
                timerJob = null
            }
        }
    }

    fun startBurst() {
        if (burstHeld || capturing) return
        burstHeld = true
        scope.launch {
            burstCount = 0
            while (burstHeld && burstCount < BURST_LIMIT) {
                val raw = expose() ?: break
                burstCount++
                develop(raw)
            }
            burstHeld = false
            delay(900)
            burstCount = 0
        }
    }

    /** What the shutter (or a volume key) does in the current drive mode. */
    fun release() {
        when (drive) {
            Drive.Single, Drive.Burst -> scope.launch { shootOne() }
            Drive.Timer -> startTimer()
            Drive.Double -> scope.launch { shootDouble() }
        }
    }

    fun selectDrive(mode: Drive) {
        cancelTimer()
        if (mode != Drive.Double) clearDouble()
        drive = mode
        prefs.drive = mode
    }

    // A short caption explains each mode as you pick it.
    var driveChanged by remember { mutableIntStateOf(0) }
    LaunchedEffect(driveChanged, timerSeconds) {
        if (driveChanged == 0) return@LaunchedEffect
        hint = if (drive == Drive.Timer) "${timerSeconds}-SECOND SELF-TIMER" else drive.hint
        delay(2200)
        hint = null
    }
    val shownHint = when {
        ghost != null -> "FRAME THE SECOND EXPOSURE"
        else -> hint
    }

    // Volume keys. release() reads live state, so the closure never goes stale.
    LaunchedEffect(shutterEvents) {
        shutterEvents.collect { release() }
    }

    Box(Modifier.fillMaxSize()) {
        BodySurface(body, Modifier.fillMaxSize())

        Column(
            Modifier.fillMaxSize().systemBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar.
            Box(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp)) {
                Row(
                    Modifier.align(Alignment.CenterStart),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FlashChip(flash, enabled = camera.hasFlash, rotation = uiRotation) {
                        flash = flash.next()
                        prefs.flash = flash
                        camera.setFlash(flash)
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                    DateChip(dateOn, rotation = uiRotation) {
                        dateOn = !dateOn
                        prefs.dateStamp = dateOn
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                }
                FrameCounter(frames, Modifier.align(Alignment.Center))
                Row(
                    Modifier.align(Alignment.CenterEnd),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconChip(Icons.Outlined.Tune, "Tune film", tuningOpen, uiRotation, accent) {
                        tuningOpen = !tuningOpen
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                    IconChip(Icons.Outlined.AddPhotoAlternate, "Develop a photo from your gallery", false, uiRotation, accent) {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                }
            }

            // Viewfinder: as large as the camera's finder allows, in its own shape.
            BoxWithConstraints(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                val innerW = minOf(maxWidth * finderScale - bezel * 2, (maxHeight - bezel * 2) * aspect)
                val innerH = innerW / aspect
                Box(
                    Modifier
                        .size(innerW + bezel * 2, innerH + bezel * 2)
                        .background(
                            Brush.verticalGradient(listOf(lerp(bodyColor, Color.White, 0.2f), lerp(bodyColor, Color.Black, 0.45f))),
                            RoundedCornerShape(corner + bezel),
                        )
                        .padding(bezel),
                ) {
                    Viewfinder(
                        previewView = previewView,
                        camera = camera,
                        look = look,
                        stock = stock,
                        dateOn = dateOn,
                        blink = { blink.value },
                        curtain = { curtain.value },
                        rotation = uiRotation,
                        corner = corner,
                        modifier = Modifier.fillMaxSize(),
                        ghost = ghost,
                        countdown = countdown,
                        hint = shownHint,
                        onDismissHint = if (ghost != null) ({ clearDouble() }) else null,
                    )
                }
            }

            Nameplate(body.model, body.kind, accent)

            // The deck: film shelf, or the tuning dials for the loaded film.
            AnimatedContent(
                targetState = tuningOpen,
                transitionSpec = {
                    (fadeIn(tween(240, 80)) + slideInVertically(tween(320)) { it / 6 }) togetherWith
                        (fadeOut(tween(160)) + slideOutVertically(tween(240)) { it / 6 })
                },
                modifier = Modifier.fillMaxWidth().height(DeckHeight),
                contentAlignment = Alignment.Center,
                label = "deck",
            ) { open ->
                if (open) {
                    TunePanel(
                        stock = stock,
                        tuning = tunings[stock],
                        accent = body.accent,
                        onChange = { tunings[stock] = it },
                        onDone = { tuningOpen = false },
                    )
                } else {
                    FilmPicker(selected = stockIndex, onSelect = { stockIndex = it })
                }
            }

            DriveSelector(
                drive = drive,
                timerSeconds = timerSeconds,
                accent = accent,
                onSelect = {
                    selectDrive(it)
                    driveChanged++
                },
                onTimerSeconds = {
                    timerSeconds = it
                    prefs.timer = it
                },
                modifier = Modifier.padding(top = 2.dp),
            )

            // Bottom controls.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 36.dp).padding(top = 8.dp, bottom = 12.dp),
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
                ShutterButton(
                    busy = developing > 0,
                    disc = body.shutter,
                    ring = body.shutterRing,
                    drive = drive,
                    label = when {
                        countdown != null -> countdown.toString()
                        burstCount > 1 -> burstCount.toString()
                        else -> null
                    },
                    timer = if (countdown != null) timerRing.value else null,
                    exposed = ghost != null,
                    onClick = { if (drive != Drive.Burst) release() },
                    onPress = { if (drive == Drive.Burst) startBurst() },
                    onRelease = { burstHeld = false },
                )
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

/** The model name, stamped into the body under the finder like an engraving. */
@Composable
private fun Nameplate(model: String, kind: String, accent: Color) {
    AnimatedContent(
        targetState = model to kind,
        transitionSpec = { fadeIn(tween(400, 150)) togetherWith fadeOut(tween(200)) },
        modifier = Modifier.height(30.dp),
        contentAlignment = Alignment.Center,
        label = "nameplate",
    ) { (m, k) ->
        val engraved = TextStyle(
            fontFamily = Mono,
            fontSize = 9.sp,
            letterSpacing = 3.sp,
            shadow = Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 1.5f), 1f),
        )
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(m, style = engraved.copy(color = accent.copy(alpha = 0.9f)))
            Box(Modifier.padding(horizontal = 10.dp).width(14.dp).height(1.dp).background(accent.copy(alpha = 0.35f)))
            Text(k, style = engraved.copy(color = Color.White.copy(alpha = 0.45f)))
        }
    }
}
