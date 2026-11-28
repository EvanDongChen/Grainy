package app.grainy.film

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** What the camera's shell is made of. The code is passed straight to the material shader. */
enum class Material(val code: Float) { Plastic(0f), Leather(1f), Metal(2f) }

/** What you see through the finder: each camera type has its own markings. */
enum class Finder { PointShoot, Compact, Rangefinder, Cine, Slr, Instant, Disposable }

/**
 * Every film is loaded in its own camera. The body decides the screen's
 * material, the viewfinder's shape and markings, the shutter, and for
 * instant film the format of the print.
 */
data class CameraBody(
    val model: String,
    val kind: String,
    val material: Material,
    val color: Color,
    val accent: Color,
    val finder: Finder,
    /** Viewfinder and photo shape, width / height in portrait. */
    val aspect: Float = 3f / 4f,
    /** Fraction of the screen width the finder may use. Disposables squint. */
    val finderScale: Float = 1f,
    val corner: Dp = 26.dp,
    /** Moulded rim around the finder window. */
    val bezel: Dp = 0.dp,
    val shutter: Color,
    val shutterRing: Color,
    /** Prints come out square with a white instant-film border. */
    val instant: Boolean = false,
) {
    val square: Boolean get() = aspect == 1f
}

/** Proportions of an integral instant print, relative to the image width. */
object InstantFrame {
    const val SIDE = 0.057f
    const val TOP = 0.076f
    const val BOTTOM = 0.28f
    val Paper = Color(0xFFF3EFE6)
}
