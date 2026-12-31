package app.marigold.demo.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.marigold.demo.ui.components.petalPath
import app.marigold.demo.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private const val LENGTH = 5_200
private const val NAME = "marigold"
private const val DOT_LETTER = 5 // The "o", which the falling dot turns into.
private val Overshoot = CubicBezierEasing(.34f, 1.56f, .64f, 1f)

/** Progress from 0 to 1 between two moments on the timeline, in milliseconds. */
private fun Float.during(start: Int, end: Int, easing: Easing = FastOutSlowInEasing) =
    easing.transform(((this - start) / (end - start)).coerceIn(0f, 1f))

private fun mix(a: Float, b: Float, f: Float) = a + (b - a) * f

/**
 * One timeline drives the whole opening:
 * tile pops in, a dot appears, flares into rays, the rays become petals, the dot drops and becomes
 * the "o" of the name, the other letters bounce in, then the tagline rises and "demo" lands.
 * Tap anywhere to skip.
 */
@Composable
fun SplashScreen(onDone: () -> Unit) {
    val time = remember { Animatable(0f) }
    val done by rememberUpdatedState(onDone)
    LaunchedEffect(Unit) {
        time.animateTo(LENGTH.toFloat(), tween(LENGTH, easing = LinearEasing))
        done()
    }

    val measurer = rememberTextMeasurer()
    val nameStyle = MaterialTheme.typography.titleLarge.copy(fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Color.White)
    val tagStyle = MaterialTheme.typography.titleLarge
    val name = remember(measurer) { measurer.measure(NAME, nameStyle) }
    val letters = remember(measurer) { NAME.map { measurer.measure(it.toString(), nameStyle) } }
    val tag = remember(measurer) { measurer.measure("Portfolio ", tagStyle.copy(color = Palette.Ember)) }
    val demo = remember(measurer) { measurer.measure("demo", tagStyle.copy(color = Palette.Navy)) }

    Canvas(
        Modifier
            .fillMaxSize()
            .background(Palette.Page)
            .clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Skip", onClick = onDone)
            .semantics { contentDescription = "Marigold Bank, portfolio demo" },
    ) {
        val t = time.value
        val side = 176.dp.toPx()
        val mid = Offset(size.width / 2, size.height * .42f)
        // Pops in, then keeps growing very slightly while the finished logo holds.
        val zoom = mix(.8f, 1f, t.during(80, 380, Overshoot)) * mix(1f, 1.04f, t.during(2_800, LENGTH, LinearEasing))
        scale(zoom, mid) { drawTile(t, mid, side, name, letters) }
        drawTagline(t, Offset(mid.x, mid.y + side / 2 + 32.dp.toPx()), tag, demo)
    }
}

private fun DrawScope.drawTile(t: Float, mid: Offset, side: Float, name: TextLayoutResult, letters: List<TextLayoutResult>) {
    val box = Rect(mid, side / 2)
    val shape = Path().apply { addRoundRect(RoundRect(box, CornerRadius(side * .24f))) }
    val fade = t.during(60, 220)
    drawPath(shape, Brush.verticalGradient(Palette.TileColors, box.top, box.bottom), alpha = fade)
    clipPath(shape) {
        val flower = Offset(mid.x, mid.y - side * .1f)
        val radius = side * .27f

        val flare = sin(PI.toFloat() * t.during(620, 1_050, LinearEasing))
        if (flare > 0f) {
            drawRect(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = .85f * flare), Color.White.copy(alpha = .2f * flare), Color.Transparent),
                    flower, side * .75f,
                ),
                box.topLeft, box.size,
            )
        }

        // Rays shoot out one after another, then widen into petals.
        repeat(8) { i ->
            val grow = t.during(560 + i * 25, 820 + i * 25)
            val open = t.during(850 + i * 30, 1_080 + i * 30, Overshoot)
            rotate(i * 45f, flower) {
                if (grow > 0f && open < 1f) {
                    drawLine(
                        Color.White,
                        Offset(flower.x, flower.y - radius * .3f),
                        Offset(flower.x, flower.y - radius * mix(.3f, 1f, grow)),
                        2.dp.toPx(), StrokeCap.Round,
                    )
                }
                if (open > 0f) {
                    scale(open, 1f, flower) { drawPath(petalPath(flower, radius), Color.White) }
                }
            }
        }

        drawName(t, Offset(mid.x - name.size.width / 2, mid.y + side * .22f), flower, name, letters)
    }
}

private fun DrawScope.drawName(t: Float, origin: Offset, flower: Offset, name: TextLayoutResult, letters: List<TextLayoutResult>) {
    val o = name.getBoundingBox(DOT_LETTER)
    // Lowercase letters sit between the x-height and the baseline, not in the middle of the line.
    val target = Offset(origin.x + o.center.x, origin.y + name.firstBaseline - o.width * .47f)

    val appear = t.during(400, 560, Overshoot)
    val fall = t.during(1_050, 1_250, Easing { it * it })
    val bounce = if (t < 1_250) 0f else abs(sin(PI.toFloat() * 2 * t.during(1_250, 1_650, LinearEasing))) * (1f - t.during(1_250, 1_650))
    val settled = t >= 1_650
    if (appear > 0f && !settled) {
        val at = lerpOffset(flower, target, fall) - Offset(0f, bounce * 14.dp.toPx())
        val dot = mix(5.dp.toPx(), o.width * .4f, fall)
        val hollow = t.during(1_200, 1_500)
        // A filled dot that opens up into a ring.
        val stroke = mix(dot, dot * .5f, hollow)
        drawCircle(Color.White, (dot - stroke / 2) * appear, at, style = Stroke(stroke * appear))
    }
    letters.forEachIndexed { i, letter ->
        // Letters spread outwards from the "o".
        val start = 1_350 + abs(i - DOT_LETTER) * 90
        val rise = if (i == DOT_LETTER) (if (settled) 1f else 0f) else t.during(start, start + 320, Overshoot)
        if (rise > 0f) {
            val box = name.getBoundingBox(i)
            val topLeft = Offset(origin.x + box.left, origin.y + (1f - rise) * 18.dp.toPx())
            scale(rise, Offset(origin.x + box.center.x, origin.y + name.firstBaseline)) {
                drawText(letter, topLeft = topLeft, alpha = rise.coerceIn(0f, 1f))
            }
        }
    }
}

private fun lerpOffset(a: Offset, b: Offset, f: Float) = Offset(mix(a.x, b.x, f), mix(a.y, b.y, f))

private fun DrawScope.drawTagline(t: Float, top: Offset, tag: TextLayoutResult, demo: TextLayoutResult) {
    val left = top.x - (tag.size.width + demo.size.width) / 2f
    val height = tag.size.height.toFloat()
    // "Portfolio" rises from behind an invisible edge.
    val rise = t.during(2_100, 2_400)
    if (rise > 0f) {
        clipRect(left, top.y, left + tag.size.width, top.y + height) {
            drawText(tag, topLeft = Offset(left, top.y + height * (1f - rise)))
        }
    }
    // "demo" lands from large to small.
    val land = t.during(2_500, 2_800)
    val demoLeft = left + tag.size.width
    if (land > 0f) {
        val centre = Offset(demoLeft + demo.size.width / 2f, top.y + height / 2)
        scale(mix(2.4f, 1f, land), centre) { drawText(demo, topLeft = Offset(demoLeft, top.y), alpha = land) }
    }
    // A small spark over the last letter, which then twinkles.
    val spark = t.during(2_950, 3_250, Overshoot)
    if (spark > 0f) {
        val at = Offset(demoLeft + demo.size.width + 5.dp.toPx(), top.y + 3.dp.toPx())
        val twinkle = .5f + .5f * sin((t - 2_950f) / 260f)
        listOf(-20f, 35f, 90f).forEach { angle ->
            rotate(angle, at) {
                drawLine(
                    lerp(Palette.Ember, Palette.Amber, twinkle),
                    Offset(at.x, at.y - 3.dp.toPx()),
                    Offset(at.x, at.y - mix(3f, 8f, spark).dp.toPx()),
                    2.dp.toPx(), StrokeCap.Round,
                )
            }
        }
    }
}
