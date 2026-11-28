package app.grainy.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.grainy.R

// A darkroom palette: warm black, paper cream, safelight amber.
val Ink = Color(0xFF0C0B0A)
val Carbon = Color(0xFF171513)
val Graphite = Color(0xFF24211E)
val Cream = Color(0xFFF2EADB)
val Amber = Color(0xFFFF9F43)
val Muted = Cream.copy(alpha = 0.52f)
val Hairline = Cream.copy(alpha = 0.10f)

val Serif = FontFamily(
    Font(R.font.instrument_serif, FontWeight.Normal),
    Font(R.font.instrument_serif_italic, FontWeight.Normal, FontStyle.Italic),
)
val Mono = FontFamily(
    Font(R.font.space_mono, FontWeight.Normal),
    Font(R.font.space_mono_bold, FontWeight.Bold),
)

/** Small spaced-out caps, the voice of every label on a film camera body. */
val Label = TextStyle(fontFamily = Mono, fontSize = 10.sp, letterSpacing = 2.sp, color = Muted)

@Composable
fun GrainyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Amber,
            background = Ink,
            surface = Ink,
            onBackground = Cream,
            onSurface = Cream,
        ),
        content = content,
    )
}
