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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.Path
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
import app.grainy.film.FilmCategory
import app.grainy.film.FilmFormat
import app.grainy.film.FilmStock
import app.grainy.film.FilmStocks
import app.grainy.ui.theme.Amber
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
        CategoryTabs(
            active = FilmStocks[selected].category,
            onPick = { category ->
                val first = FilmStocks.indexOfFirst { it.category == category }
                if (first >= 0) scope.launch { state.animateScrollToItem(first) }
            },
        )
        Spacer(Modifier.height(2.dp))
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

/**
 * The film groups. The active tab follows the shelf as you swipe, and tapping
 * one slides the shelf to the first film in it.
 */
@Composable
private fun CategoryTabs(active: FilmCategory, onPick: (FilmCategory) -> Unit) {
    val view = LocalView.current
    Row(
        Modifier.fillMaxWidth().height(24.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilmCategory.entries.forEach { category ->
            val on = category == active
            val alpha by animateFloatAsState(if (on) 1f else 0.4f, tween(260), label = "tab")
            val bar by animateDpAsState(if (on) 14.dp else 0.dp, tween(320), label = "bar")
            Column(
                Modifier
                    .clickable(remember { MutableInteractionSource() }, indication = null) {
                        if (!on) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onPick(category)
                    }
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(category.label, style = Label.copy(fontSize = 9.sp, letterSpacing = 1.5.sp, color = Cream.copy(alpha = alpha)))
                Spacer(Modifier.height(3.dp))
                Box(Modifier.width(bar).height(2.dp).background(Amber, RoundedCornerShape(1.dp)))
            }
        }
    }
}

/** What the film comes in: a 35 mm cartridge, a 120 roll or an instant pack. */
@Composable
fun Canister(stock: FilmStock, modifier: Modifier = Modifier) {
    when (stock.format) {
        FilmFormat.Cartridge -> Cartridge(stock, modifier)
        FilmFormat.Roll -> Roll(stock, modifier)
        FilmFormat.Pack -> Pack(stock, modifier)
    }
}

/** A 120 roll: backing paper wound on a spool between two dark flanges, the tail curling off. */
@Composable
private fun Roll(stock: FilmStock, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    val isoStyle = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 8.sp, color = stock.body)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val rollW = w * 0.62f
        val x0 = (w - rollW) / 2f
        val flangeH = h * 0.06f
        val top = h * 0.1f
        val bottom = h * 0.9f
        val flange = Brush.horizontalGradient(
            listOf(Color(0xFF2A2724), Color(0xFF6B655D), Color(0xFF1C1A18)),
            startX = x0 - 4f, endX = x0 + rollW + 4f,
        )
        // Paper tail peeling off to the right.
        val tail = Path().apply {
            moveTo(x0 + rollW - 2f, top + flangeH + 4f)
            cubicTo(w * 0.98f, top + h * 0.12f, w, bottom - h * 0.3f, w * 0.9f, bottom - flangeH - 6f)
            lineTo(x0 + rollW - 2f, bottom - flangeH - 6f)
            close()
        }
        drawPath(tail, lerp(stock.body, Color.Black, 0.25f))
        // Paper on the spool.
        drawRect(stock.body, Offset(x0, top + flangeH), Size(rollW, bottom - top - flangeH * 2))
        val bandTop = top + (bottom - top) * 0.42f
        val bandH = (bottom - top) * 0.2f
        drawRect(stock.band, Offset(x0, bandTop), Size(rollW, bandH))
        val iso = measurer.measure(stock.iso.toString(), isoStyle)
        drawText(iso, topLeft = Offset(x0 + (rollW - iso.size.width) / 2f, bandTop + (bandH - iso.size.height) / 2f))
        // Flanges and the spool key.
        drawRoundRect(flange, Offset(x0 - 4f, top), Size(rollW + 8f, flangeH), CornerRadius(2.dp.toPx()))
        drawRoundRect(flange, Offset(x0 - 4f, bottom - flangeH), Size(rollW + 8f, flangeH), CornerRadius(2.dp.toPx()))
        drawRect(Color(0xFF3A3632), Offset(w / 2f - rollW * 0.12f, top - h * 0.06f), Size(rollW * 0.24f, h * 0.06f))
        // Cylinder shading.
        drawRect(
            Brush.horizontalGradient(
                0f to Color.Black.copy(alpha = 0.4f), 0.3f to Color.Transparent,
                0.4f to Color.White.copy(alpha = 0.22f), 0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.45f),
                startX = x0, endX = x0 + rollW,
            ),
            Offset(x0, top + flangeH), Size(rollW, bottom - top - flangeH * 2),
        )
    }
}

/** An instant film pack: flat plastic cartridge, a print edge peeking out, the label stripe. */
@Composable
private fun Pack(stock: FilmStock, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    val isoStyle = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 8.sp, color = stock.band)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val packW = w * 0.9f
        val packH = packW * 1.05f
        val x0 = (w - packW) / 2f
        val y0 = (h - packH) / 2f + h * 0.04f
        // A print half out of the slot.
        drawRoundRect(
            Color(0xFFF3EFE6), Offset(x0 + packW * 0.08f, y0 - h * 0.09f), Size(packW * 0.84f, h * 0.2f),
            CornerRadius(2.dp.toPx()),
        )
        // Cartridge.
        drawRoundRect(Color(0xFF1C1B1A), Offset(x0, y0), Size(packW, packH), CornerRadius(4.dp.toPx()))
        // Dark slide window.
        val win = packW * 0.72f
        drawRoundRect(
            Color(0xFF2C2A28), Offset(x0 + (packW - win) / 2f, y0 + packH * 0.1f), Size(win, win * 0.86f),
            CornerRadius(2.dp.toPx()),
        )
        // Label stripe with the ISO.
        val stripeTop = y0 + packH * 0.78f
        val stripeH = packH * 0.14f
        drawRect(stock.body, Offset(x0, stripeTop), Size(packW, stripeH))
        val iso = measurer.measure(stock.iso.toString(), isoStyle)
        drawText(iso, topLeft = Offset(x0 + (packW - iso.size.width) / 2f, stripeTop + (stripeH - iso.size.height) / 2f))
        // Soft sheen.
        drawRoundRect(
            Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.16f), Color.Transparent, Color.Black.copy(alpha = 0.3f)),
                start = Offset(x0, y0), end = Offset(x0 + packW, y0 + packH),
            ),
            Offset(x0, y0), Size(packW, packH), CornerRadius(4.dp.toPx()),
        )
    }
}

/** A 35 mm cartridge: spool, ribbed caps, shaded cylinder body, printed band, film leader. */
@Composable
private fun Cartridge(stock: FilmStock, modifier: Modifier) {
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
