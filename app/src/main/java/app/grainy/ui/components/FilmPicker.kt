package app.grainy.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.grainy.film.FilmStock
import app.grainy.film.FilmStocks
import app.grainy.ui.theme.Cream
import app.grainy.ui.theme.Label
import app.grainy.ui.theme.Mono
import app.grainy.ui.theme.Serif
import kotlin.math.abs
import kotlinx.coroutines.launch

private val ItemWidth = 58.dp
private val ItemSpacing = 18.dp

/**
 * A shelf of film canisters. Swipe or tap to load a stock; the one in the
 * middle is loaded. Canisters grow and brighten as they near the centre.
 */
@Composable
fun FilmPicker(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val state = rememberLazyListState(initialFirstVisibleItemIndex = selected)
    val fling = rememberSnapFlingBehavior(state, SnapPosition.Center)

    val centred by remember {
        derivedStateOf {
            val info = state.layoutInfo
            val mid = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - mid) }?.index ?: selected
        }
    }
    LaunchedEffect(centred) {
        if (centred != selected) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            onSelect(centred)
        }
    }

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val side = (maxWidth - ItemWidth) / 2
            LazyRow(
                state = state,
                flingBehavior = fling,
                contentPadding = PaddingValues(horizontal = side),
                horizontalArrangement = Arrangement.spacedBy(ItemSpacing),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().height(86.dp),
            ) {
                itemsIndexed(FilmStocks, key = { _, s -> s.id }) { index, stock ->
                    Canister(
                        stock,
                        Modifier
                            .size(ItemWidth, 80.dp)
                            .graphicsLayer {
                                // Continuous falloff from the centre: scale, fade, a slight tilt.
                                val info = state.layoutInfo
                                val item = info.visibleItemsInfo.firstOrNull { it.index == index }
                                val mid = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                                val d = if (item == null) 1f
                                else ((item.offset + item.size / 2f - mid) / (item.size + ItemSpacing.toPx()))
                                    .coerceIn(-2.5f, 2.5f)
                                val f = (abs(d) / 1.6f).coerceIn(0f, 1f)
                                val s = 1f - 0.3f * f
                                scaleX = s
                                scaleY = s
                                alpha = 1f - 0.62f * f
                                rotationZ = d * 4f
                                translationY = f * 6.dp.toPx()
                            }
                            .clickable(remember { MutableInteractionSource() }, indication = null) {
                                scope.launch { state.animateScrollToItem(index) }
                            },
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        AnimatedContent(
            targetState = FilmStocks[selected],
            transitionSpec = {
                // Text drifts the same way the shelf moved.
                val dir = if (FilmStocks.indexOf(targetState) > FilmStocks.indexOf(initialState)) 1 else -1
                (fadeIn(tween(260, 60)) + slideInHorizontally(tween(320)) { it / 5 * dir }) togetherWith
                    (fadeOut(tween(160)) + slideOutHorizontally(tween(220)) { -it / 5 * dir })
            },
            label = "stock",
        ) { stock ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(stock.name, fontFamily = Serif, fontStyle = FontStyle.Italic, fontSize = 30.sp, color = Cream)
                    Spacer(Modifier.size(8.dp))
                    Text(
                        stock.iso.toString(),
                        fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = stock.body,
                        modifier = Modifier.graphicsLayer { translationY = -6.dp.toPx() },
                    )
                }
                Text(stock.notes, style = Label.copy(fontSize = 9.sp))
            }
        }
    }
}

/** A 35 mm cartridge: spool, ribbed caps, shaded cylinder body, printed band, film leader. */
@Composable
fun Canister(stock: FilmStock, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val isoStyle = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 8.sp, color = stock.body)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val bodyW = w * 0.74f
        val capH = h * 0.08f
        val top = h * 0.07f
        val bodyTop = top + capH
        val bodyBottom = h - capH
        val metal = Brush.horizontalGradient(
            listOf(Color(0xFF5E5A55), Color(0xFFE6E1D8), Color(0xFFA19B92), Color(0xFF4A4642)),
            startX = 0f, endX = bodyW,
        )
        val shade = Brush.horizontalGradient(
            0f to Color.Black.copy(alpha = 0.38f),
            0.28f to Color.Transparent,
            0.36f to Color.White.copy(alpha = 0.28f),
            0.5f to Color.Transparent,
            1f to Color.Black.copy(alpha = 0.5f),
            startX = 0f, endX = bodyW,
        )

        // Film leader poking out of the light trap.
        val leaderTop = bodyTop + (bodyBottom - bodyTop) * 0.18f
        val leaderH = (bodyBottom - bodyTop) * 0.5f
        drawRoundRect(
            Color(0xFF3B2A1C),
            topLeft = Offset(bodyW - 4f, leaderTop),
            size = Size(w - bodyW + 2f, leaderH),
            cornerRadius = CornerRadius(3.dp.toPx()),
        )
        val hole = 2.6.dp.toPx()
        var hx = bodyW + 2.dp.toPx()
        while (hx + hole < w - 2.dp.toPx()) {
            drawRect(Color(0xFF14100C), Offset(hx, leaderTop + 2.dp.toPx()), Size(hole, hole * 0.8f))
            drawRect(Color(0xFF14100C), Offset(hx, leaderTop + leaderH - 2.dp.toPx() - hole * 0.8f), Size(hole, hole * 0.8f))
            hx += hole * 1.9f
        }

        // Spool nub.
        drawRoundRect(metal, Offset(bodyW * 0.33f, 0f), Size(bodyW * 0.34f, top + 2f), CornerRadius(2.dp.toPx()))
        // Caps.
        drawRoundRect(metal, Offset(0f, top), Size(bodyW, capH), CornerRadius(2.dp.toPx()))
        drawRoundRect(metal, Offset(0f, bodyBottom), Size(bodyW, capH), CornerRadius(2.dp.toPx()))
        // Body.
        val inset = bodyW * 0.035f
        val body = Size(bodyW - inset * 2, bodyBottom - bodyTop)
        drawRect(stock.body, Offset(inset, bodyTop), body)
        // Printed band with the ISO.
        val bandTop = bodyTop + body.height * 0.56f
        val bandH = body.height * 0.22f
        drawRect(stock.band, Offset(inset, bandTop), Size(body.width, bandH))
        val iso = measurer.measure(stock.iso.toString(), isoStyle)
        drawText(
            iso,
            topLeft = Offset(inset + (body.width - iso.size.width) / 2f, bandTop + (bandH - iso.size.height) / 2f),
        )
        // A thin pinstripe above the band.
        drawRect(lerp(stock.body, Color.White, 0.45f), Offset(inset, bandTop - body.height * 0.09f), Size(body.width, 1.dp.toPx()))
        // Cylinder shading over everything metal and paper.
        drawRect(shade, Offset(0f, top), Size(bodyW, bodyBottom + capH - top))
    }
}
