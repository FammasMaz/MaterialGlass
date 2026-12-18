package dev.supergooey.liquidklass.reel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import kotlin.math.floor

/** M3 Expressive's shape library, in the order the reel morphs through it. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal val ExpressiveShapes: List<RoundedPolygon>
    get() = listOf(
        MaterialShapes.Cookie9Sided,
        MaterialShapes.Sunny,
        MaterialShapes.Clover4Leaf,
        MaterialShapes.SoftBurst,
        MaterialShapes.Flower,
        MaterialShapes.Cookie6Sided,
        MaterialShapes.Puffy,
        MaterialShapes.Gem,
    )

/**
 * Four of M3 Expressive's best-known shapes, distinct enough to read as four
 * steps: the 9-sided cookie, the 4-leaf clover, the sunburst and the
 * rounded pentagon. The end card's shape cycles through just these.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal val SignatureShapes: List<RoundedPolygon> by lazy {
    listOf(
        MaterialShapes.Cookie9Sided,
        MaterialShapes.Clover4Leaf,
        MaterialShapes.Sunny,
        MaterialShapes.Pentagon,
    )
}

/**
 * An M3 Expressive shape that morphs through [shapes] and spins. [step] is a
 * continuous index into [shapes]: each whole step holds a shape, then morphs
 * to the next over its last [morphShare]. Everything's read while drawing.
 */
@Composable
internal fun MorphBlob(
    color: () -> Color,
    step: () -> Float,
    modifier: Modifier = Modifier,
    rotation: () -> Float = { 0f },
    shapes: List<RoundedPolygon> = ExpressiveShapes,
    morphShare: Float = 0.45f,
    offset: Int = 0,
) {
    val morphs = remember(shapes) {
        shapes.indices.map { Morph(shapes[it], shapes[(it + 1) % shapes.size]) }
    }
    Spacer(
        modifier.drawWithCache {
            val path = android.graphics.Path()
            val matrix = android.graphics.Matrix()
            onDrawBehind {
                val s = step()
                val whole = floor(s)
                val i = (whole.toInt() + offset).mod(morphs.size)
                val f = ((s - whole - (1f - morphShare)) / morphShare).coerceIn(0f, 1f)
                path.rewind()
                morphs[i].toPath(FastOutSlowInEasing.transform(f), path)
                // The shapes are normalized to a unit square about (0.5, 0.5).
                matrix.reset()
                matrix.setScale(size.width, size.height)
                matrix.postRotate(rotation(), size.width / 2f, size.height / 2f)
                path.transform(matrix)
                drawPath(path.asComposePath(), color())
            }
        },
    )
}

/**
 * [text] one letter at a time, each rising out of a mask on a staggered
 * emphasized curve, and dropping away the same way when [visible] goes false.
 */
@Composable
internal fun RiseText(
    text: String,
    style: TextStyle,
    color: Color,
    visible: Boolean,
    modifier: Modifier = Modifier,
    staggerMs: Int = 28,
    durationMs: Int = 650,
) {
    AnimatedVisibility(
        visible = visible,
        enter = EnterTransition.None,
        exit = ExitTransition.None,
        modifier = modifier.clipToBounds(),
    ) {
        Letters(text, style, color, staggerMs, durationMs)
    }
}

/**
 * [text], and when it changes the old letters roll up and out while the new
 * ones rise in behind them, staggered across the word.
 */
@Composable
internal fun RollText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    staggerMs: Int = 30,
    durationMs: Int = 600,
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (EnterTransition.None togetherWith ExitTransition.None).using(SizeTransform(clip = false))
        },
        modifier = modifier.clipToBounds(),
        label = "Roll",
    ) { word ->
        Letters(word, style, color, staggerMs, durationMs)
    }
}

@Composable
private fun AnimatedVisibilityScope.Letters(
    text: String,
    style: TextStyle,
    color: Color,
    staggerMs: Int,
    durationMs: Int,
) {
    Row {
        text.forEachIndexed { i, c ->
            Text(
                text = c.toString(),
                style = style,
                color = color,
                modifier = Modifier.animateEnterExit(
                    enter = slideInVertically(tween(durationMs, i * staggerMs, EmphasizedDecelerate)) { it } +
                        fadeIn(tween(durationMs / 2, i * staggerMs)),
                    exit = slideOutVertically(tween(durationMs * 2 / 3, i * staggerMs / 2, EmphasizedAccelerate)) { -it } +
                        fadeOut(tween(durationMs / 2, i * staggerMs / 2 + durationMs / 6)),
                ),
            )
        }
    }
}

/**
 * A band of [text] repeating across its width, sliding at [speed] dp/s
 * (negative goes left) on the reel's clock. Drawn, not composed, so it
 * costs nothing to recompose.
 */
@Composable
internal fun Marquee(
    clock: ReelClock,
    text: String,
    style: TextStyle,
    color: () -> Color,
    speed: Float,
    modifier: Modifier = Modifier,
    outline: Boolean = false,
) {
    val measurer = rememberTextMeasurer()
    Spacer(
        modifier.drawWithCache {
            val layout = measurer.measure(text, style)
            val width = layout.size.width.toFloat()
            val top = (size.height - layout.size.height) / 2f
            val stroke = Stroke(width = 1.5.dp.toPx())
            onDrawBehind {
                val shift = (clock.time / 1000f * speed * density) % width
                var x = shift - width
                while (x < size.width) {
                    drawText(
                        layout,
                        color = color(),
                        topLeft = Offset(x, top),
                        drawStyle = if (outline) stroke else null,
                    )
                    x += width
                }
            }
        },
    )
}

/** A scripted tap: the touch dot lands at [at] on whatever [target] says. */
internal class Tap(val at: Long, val target: () -> Offset?)

/**
 * A ghost fingertip, for showing the taps behind each scripted beat: it
 * fades in over its target, presses, and lets go with a ring right as the
 * beat lands. Draw it above the GlassScope (glass draws over everything in
 * its own scope).
 */
@Composable
internal fun TouchDots(clock: ReelClock, taps: List<Tap>, modifier: Modifier = Modifier, radius: Dp = 22.dp) {
    Spacer(
        modifier.drawWithCache {
            val r = radius.toPx()
            onDrawBehind {
                val now = clock.time
                for (tap in taps) {
                    if (now < tap.at - 420 || now > tap.at + 420) continue
                    val at = tap.target() ?: continue
                    val arrive = clock.progress(tap.at - 420, tap.at - 120, EmphasizedDecelerate)
                    val press = clock.progress(tap.at - 140, tap.at, FastOutSlowInEasing) -
                        clock.progress(tap.at, tap.at + 160, FastOutSlowInEasing)
                    val leave = clock.progress(tap.at + 120, tap.at + 420, FastOutSlowInEasing)
                    val alpha = arrive * (1f - leave)
                    val dotR = r * lerp(1.35f, 1f, arrive) * (1f - 0.18f * press)
                    drawCircle(Color.White.copy(alpha = 0.38f * alpha), dotR, at)
                    drawCircle(Color.White.copy(alpha = 0.85f * alpha), dotR, at, style = Stroke(1.5.dp.toPx()))
                    // The ring that spreads as the finger lifts.
                    val ring = clock.progress(tap.at, tap.at + 420, EmphasizedDecelerate)
                    if (ring > 0f && ring < 1f) {
                        drawCircle(
                            Color.White.copy(alpha = 0.6f * (1f - ring)),
                            r * lerp(1f, 2.6f, ring),
                            at,
                            style = Stroke(2.dp.toPx()),
                        )
                    }
                }
            }
        },
    )
}
