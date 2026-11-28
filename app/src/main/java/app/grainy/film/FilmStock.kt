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

data class FilmStock(
    val id: String,
    val name: String,
    val iso: Int,
    val notes: String,
    /** Canister body colour and the colour of its printed band. */
    val body: Color,
    val band: Color,
    /** The camera this film is loaded in. */
    val camera: CameraBody,
    val look: FilmLook,
)

val FilmStocks = listOf(
    FilmStock(
        id = "golden", name = "Golden", iso = 200, notes = "WARM · SOFT · FINE GRAIN",
        body = Color(0xFFE8A33D), band = Color(0xFF2B1D12),
        camera = CameraBody(
            model = "SUNNY 35", kind = "AUTOFOCUS COMPACT", material = Material.Plastic,
            color = Color(0xFF231B15), accent = Color(0xFFE8A33D), finder = Finder.PointShoot,
            shutter = Color(0xFFF2EADB), shutterRing = Color(0xFFF2EADB),
        ),
        look = FilmLook(
            exposure = 0.05f, contrast = 0.35f, saturation = 1.05f, fade = 0.22f,
            warmth = 0.45f, tint = 0.05f,
            shadowTint = Rgb(0.46f, 0.47f, 0.55f), highlightTint = Rgb(0.64f, 0.53f, 0.38f), split = 0.6f,
            grain = 0.18f, grainSize = 1.6f, vignette = 0.35f, halation = 0.15f, bloom = 0.15f,
            aberration = 0.2f,
        ),
    ),
    FilmStock(
        id = "pacific", name = "Pacific", iso = 160, notes = "PASTEL · COOL · AIRY",
        body = Color(0xFF7FB3AE), band = Color(0xFF12302E),
        camera = CameraBody(
            model = "TIDE MINI", kind = "POCKET CAMERA", material = Material.Plastic,
            color = Color(0xFF16221F), accent = Color(0xFF8CC3BD), finder = Finder.Compact,
            corner = 44.dp, shutter = Color(0xFFDCEDEA), shutterRing = Color(0xFF8CC3BD),
        ),
        look = FilmLook(
            exposure = 0.12f, contrast = 0.2f, saturation = 0.85f, fade = 0.35f,
            warmth = -0.1f, tint = -0.05f,
            shadowTint = Rgb(0.38f, 0.55f, 0.58f), highlightTint = Rgb(0.6f, 0.5f, 0.45f), split = 0.7f,
            grain = 0.14f, grainSize = 1.4f, vignette = 0.25f, halation = 0.05f, bloom = 0.25f,
            aberration = 0.1f,
        ),
    ),
    FilmStock(
        id = "noir", name = "Noir", iso = 400, notes = "BLACK & WHITE · PUNCHY",
        body = Color(0xFFE9E4DA), band = Color(0xFF111111),
        camera = CameraBody(
            model = "RANGE M", kind = "RANGEFINDER", material = Material.Leather,
            color = Color(0xFF151515), accent = Color(0xFFE9E4DA), finder = Finder.Rangefinder,
            corner = 8.dp, bezel = 3.dp, shutter = Color(0xFFD4D4D2), shutterRing = Color(0xFFE9E4DA),
        ),
        look = FilmLook(
            mono = 1f, contrast = 0.75f, fade = 0.08f,
            shadowTint = Rgb(0.48f, 0.5f, 0.53f), highlightTint = Rgb(0.53f, 0.51f, 0.48f), split = 0.3f,
            grain = 0.38f, grainSize = 1.9f, vignette = 0.5f, bloom = 0.1f,
        ),
    ),
    FilmStock(
        id = "cine", name = "Cine", iso = 800, notes = "TUNGSTEN · HALATION",
        body = Color(0xFFC8463C), band = Color(0xFF1A0E0C),
        camera = CameraBody(
            model = "SUPER 8", kind = "CINE · 24 FPS", material = Material.Metal,
            color = Color(0xFF1E1D20), accent = Color(0xFFE0574B), finder = Finder.Cine,
            corner = 14.dp, bezel = 2.dp, shutter = Color(0xFFD8453A), shutterRing = Color(0xFFE0574B),
        ),
        look = FilmLook(
            contrast = 0.45f, saturation = 0.95f, fade = 0.15f,
            warmth = -0.55f, tint = 0.05f,
            shadowTint = Rgb(0.35f, 0.5f, 0.6f), highlightTint = Rgb(0.6f, 0.5f, 0.42f), split = 0.55f,
            grain = 0.3f, grainSize = 2.0f, vignette = 0.4f, halation = 0.85f, bloom = 0.3f,
            aberration = 0.35f,
        ),
    ),
    FilmStock(
        id = "chroma", name = "Chroma", iso = 50, notes = "SLIDE · VIVID · CRISP",
        body = Color(0xFF3A5BD9), band = Color(0xFFF5D547),
        camera = CameraBody(
            model = "CHROMA SLR", kind = "SINGLE LENS REFLEX", material = Material.Leather,
            color = Color(0xFF111319), accent = Color(0xFF8EA4FF), finder = Finder.Slr,
            corner = 12.dp, bezel = 3.dp, shutter = Color(0xFF1C1C21), shutterRing = Color(0xFFD9D9DE),
        ),
        look = FilmLook(
            exposure = -0.1f, contrast = 0.6f, saturation = 1.4f,
            warmth = 0.1f, tint = 0.08f,
            shadowTint = Rgb(0.45f, 0.45f, 0.6f), highlightTint = Rgb(0.55f, 0.5f, 0.45f), split = 0.35f,
            grain = 0.07f, grainSize = 1.2f, vignette = 0.3f, halation = 0.05f, bloom = 0.1f,
        ),
    ),
    FilmStock(
        id = "instant", name = "Instant", iso = 600, notes = "FADED · DREAMY",
        body = Color(0xFFF2E6CC), band = Color(0xFFE2574C),
        camera = CameraBody(
            model = "INSTANT 600", kind = "SQUARE PRINTS", material = Material.Plastic,
            color = Color(0xFF1D1C1B), accent = Color(0xFFE2574C), finder = Finder.Instant,
            aspect = 1f, corner = 18.dp, shutter = Color(0xFFE2574C), shutterRing = Color(0xFFF2E6CC),
            instant = true,
        ),
        look = FilmLook(
            exposure = 0.15f, contrast = 0.15f, saturation = 0.75f, fade = 0.45f,
            warmth = 0.2f, tint = -0.15f,
            shadowTint = Rgb(0.4f, 0.55f, 0.5f), highlightTint = Rgb(0.6f, 0.55f, 0.45f), split = 0.65f,
            grain = 0.12f, grainSize = 1.5f, vignette = 0.6f, halation = 0.1f, bloom = 0.35f,
            aberration = 0.15f,
        ),
    ),
    FilmStock(
        id = "throwaway", name = "Throwaway", iso = 400, notes = "FLASH · LEAKS · GRIT",
        body = Color(0xFF3E9B5F), band = Color(0xFFF4D23C),
        camera = CameraBody(
            model = "SNAP & GO", kind = "SINGLE USE", material = Material.Plastic,
            color = Color(0xFF173420), accent = Color(0xFFF4D23C), finder = Finder.Disposable,
            finderScale = 0.74f, corner = 18.dp, bezel = 10.dp,
            shutter = Color(0xFFF4D23C), shutterRing = Color(0xFFF4D23C),
        ),
        look = FilmLook(
            exposure = 0.1f, contrast = 0.5f, saturation = 1.15f, fade = 0.12f,
            warmth = 0.15f, tint = -0.35f,
            shadowTint = Rgb(0.42f, 0.55f, 0.45f), highlightTint = Rgb(0.58f, 0.55f, 0.42f), split = 0.5f,
            grain = 0.32f, grainSize = 1.8f, vignette = 0.55f, halation = 0.2f, bloom = 0.2f,
            leak = 0.65f, aberration = 0.6f,
        ),
    ),
)
