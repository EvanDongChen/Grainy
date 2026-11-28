package app.grainy.film

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** An RGB triple in 0..1. 0.5 grey is "neutral" when used as a split-tone colour. */
data class Rgb(val r: Float, val g: Float, val b: Float) {
    companion object {
        val Neutral = Rgb(0.5f, 0.5f, 0.5f)
    }
}

/**
 * Every knob the film shader understands. Looks are plain data so they can be
 * interpolated, which is what makes switching stocks a smooth cross-grade.
 */
data class FilmLook(
    val exposure: Float = 0f,        // stops
    val contrast: Float = 0.3f,      // 0 = flat, 1 = hard S-curve
    val saturation: Float = 1f,
    val fade: Float = 0f,            // lifted blacks, dimmed whites
    val warmth: Float = 0f,          // -1 cool … +1 warm
    val tint: Float = 0f,            // -1 green … +1 magenta
    val shadowTint: Rgb = Rgb.Neutral,
    val highlightTint: Rgb = Rgb.Neutral,
    val split: Float = 0f,           // split-tone strength
    val mono: Float = 0f,            // 1 = black & white
    val grain: Float = 0.15f,
    val grainSize: Float = 1.5f,
    val vignette: Float = 0.3f,
    val halation: Float = 0f,        // red glow around highlights
    val bloom: Float = 0f,           // soft white glow
    val leak: Float = 0f,            // light leak
    val aberration: Float = 0f,      // lens colour fringing
)

private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
private fun mix(a: Rgb, b: Rgb, t: Float) = Rgb(mix(a.r, b.r, t), mix(a.g, b.g, t), mix(a.b, b.b, t))

fun lerp(a: FilmLook, b: FilmLook, t: Float): FilmLook = FilmLook(
    exposure = mix(a.exposure, b.exposure, t),
    contrast = mix(a.contrast, b.contrast, t),
    saturation = mix(a.saturation, b.saturation, t),
    fade = mix(a.fade, b.fade, t),
    warmth = mix(a.warmth, b.warmth, t),
    tint = mix(a.tint, b.tint, t),
    shadowTint = mix(a.shadowTint, b.shadowTint, t),
    highlightTint = mix(a.highlightTint, b.highlightTint, t),
    split = mix(a.split, b.split, t),
    mono = mix(a.mono, b.mono, t),
    grain = mix(a.grain, b.grain, t),
    grainSize = mix(a.grainSize, b.grainSize, t),
    vignette = mix(a.vignette, b.vignette, t),
    halation = mix(a.halation, b.halation, t),
    bloom = mix(a.bloom, b.bloom, t),
    leak = mix(a.leak, b.leak, t),
    aberration = mix(a.aberration, b.aberration, t),
)


/** How the shelf is grouped. The tabs above the canisters jump between these. */
enum class FilmCategory(val label: String) {
    Colour("COLOUR"), Mono("B&W"), Slide("SLIDE"), Cine("CINE"), Instant("INSTANT"), Toy("TOY"),
}

/** What the film comes in, so the shelf can draw it: cartridge, roll on a spool, or instant pack. */
enum class FilmFormat { Cartridge, Roll, Pack }

data class FilmStock(
    val id: String,
    val name: String,
    val iso: Int,
    val notes: String,
    val category: FilmCategory,
    /** Canister body colour and the colour of its printed band. */
    val body: Color,
    val band: Color,
    /** The camera this film is loaded in. */
    val camera: CameraBody,
    val look: FilmLook,
) {
    val format: FilmFormat
        get() = when {
            camera.instant -> FilmFormat.Pack
            camera.square -> FilmFormat.Roll
            else -> FilmFormat.Cartridge
        }
}

/** Index of the stock with [id], or the first stock if it's gone. */
fun stockIndexOf(id: String?): Int = FilmStocks.indexOfFirst { it.id == id }.coerceAtLeast(0)
