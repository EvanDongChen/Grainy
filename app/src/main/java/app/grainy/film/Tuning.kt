package app.grainy.film

import androidx.compose.runtime.mutableStateMapOf
import app.grainy.Prefs

/** Your adjustments to a stock. Defaults leave the stock exactly as designed. */
data class Tuning(
    val strength: Float = 1f,   // 0 = no film at all, 1 = as designed, 1.5 = exaggerated
    val grain: Float = 1f,      // multiplier
    val fade: Float = 0f,       // added to the stock's fade
    val warmth: Float = 0f,     // added to the stock's warmth
)

/** A look that changes nothing: what "0% strength" blends towards. */
private val IdentityLook = FilmLook(
    contrast = 0f, saturation = 1f, fade = 0f, split = 0f, mono = 0f, grain = 0f,
    vignette = 0f, halation = 0f, bloom = 0f, leak = 0f, aberration = 0f,
)

fun FilmLook.tuned(t: Tuning): FilmLook {
    val s = lerp(IdentityLook, this, t.strength)
    return s.copy(
        contrast = s.contrast.coerceIn(0f, 1.2f),
        mono = s.mono.coerceIn(0f, 1f),
        split = s.split.coerceAtLeast(0f),
        vignette = s.vignette.coerceIn(0f, 1.2f),
        halation = s.halation.coerceAtLeast(0f),
        bloom = s.bloom.coerceAtLeast(0f),
        leak = s.leak.coerceAtLeast(0f),
        aberration = s.aberration.coerceAtLeast(0f),
        grainSize = grainSize,
        grain = (s.grain * t.grain).coerceAtLeast(0f),
        fade = (s.fade + t.fade).coerceIn(0f, 1f),
        warmth = (s.warmth + t.warmth).coerceIn(-1f, 1f),
    )
}

/** Per-stock tunings, observable by Compose and saved as you change them. */
class Tunings(private val prefs: Prefs) {
    private val map = mutableStateMapOf<String, Tuning>().apply {
        FilmStocks.forEach { put(it.id, prefs.tuning(it.id)) }
    }

    operator fun get(stock: FilmStock): Tuning = map[stock.id] ?: Tuning()

    operator fun set(stock: FilmStock, tuning: Tuning) {
        map[stock.id] = tuning
        prefs.setTuning(stock.id, tuning)
    }

    fun look(stock: FilmStock): FilmLook = stock.look.tuned(get(stock))
}
