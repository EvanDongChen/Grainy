package app.grainy.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import app.grainy.film.FilmLook
import app.grainy.film.FilmShader

/** Film time, ticking at 24 fps: grain is re-rolled once per "frame" like a projector. */
@Composable
fun rememberFilmClock(): State<Float> {
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var start = -1L
        while (true) {
            withFrameNanos { now ->
                if (start < 0) start = now
                val t = (now - start) / 1_000_000_000f
                val quantised = (t * 24f).toInt() / 24f
                if (quantised != time.floatValue) time.floatValue = quantised
            }
        }
    }
    return time
}

/** Runs any Compose content through the film shader. */
fun Modifier.film(shader: FilmShader, look: FilmLook, clock: State<Float>, seed: Float = 3.3f) =
    graphicsLayer {
        renderEffect = shader
            .effect(look, size.width, size.height, clock.value, seed)
            .asComposeRenderEffect()
    }
