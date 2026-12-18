package dev.supergooey.liquidklass.reel

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis

/**
 * The reel's playhead, in ms. Everything in the reel is scripted against it:
 * continuous motion reads [time] while drawing (so it never recomposes), and
 * discrete beats (a tap, a state flip) go through [after] and [between],
 * which recompose only when the beat lands. Components then animate those
 * flips on their own springs, the way they would under a real finger.
 */
@Stable
class ReelClock internal constructor(val durationMs: Long, startMs: Long) {
    private var elapsed by mutableLongStateOf(startMs.coerceIn(0L, durationMs))

    /** The playhead. Stops at [durationMs] and holds there. */
    val time: Long get() = elapsed

    /** How many times the reel has been [restart]ed; key the reel on it to reset every component's state. */
    var run by mutableIntStateOf(0)
        private set

    val finished: Boolean get() = elapsed >= durationMs

    /** Back to the top, for another play. */
    fun restart() {
        elapsed = 0L
        run++
    }

    /**
     * Time since [start], in ms, for things that sit still until then: 0
     * before it, then speeding up over [rampMs] to run at the clock's rate,
     * so they set off from rest instead of jumping into motion.
     */
    fun motion(start: Long, rampMs: Float): Float {
        val d = (time - start).toFloat()
        return when {
            d <= 0f -> 0f
            d < rampMs -> d * d / (2f * rampMs)
            else -> d - rampMs / 2f
        }
    }

    /** 0 before [start], 1 after [end], [easing] in between. */
    fun progress(start: Long, end: Long, easing: Easing = LinearEasing): Float {
        val t = ((time - start).toFloat() / (end - start)).coerceIn(0f, 1f)
        return easing.transform(t)
    }

    /**
     * Advances with the frames, but never more than [MaxStepMs] a frame: a
     * stall (first composition, a shader compile) pauses the reel rather
     * than skipping its motion, the way a video holds a frame.
     */
    internal suspend fun run() {
        var last = -1L
        var steady = 0
        while (true) {
            withFrameMillis { frame ->
                if (last >= 0 && !finished) {
                    val step = frame - last
                    steady = if (step <= SteadyStepMs) steady + 1 else 0
                    // At the top, while everything composes for the first
                    // time, hold on the opening frame until frames come
                    // steadily, so the reel starts crisp.
                    val warming = time < WarmupWindowMs && steady < SteadyFrames
                    if (!warming) elapsed = (elapsed + step.coerceAtMost(MaxStepMs)).coerceAtMost(durationMs)
                }
                last = frame
            }
        }
    }

    private companion object {
        const val MaxStepMs = 50L
        const val SteadyStepMs = 40L
        const val SteadyFrames = 8
        const val WarmupWindowMs = 60L
    }
}

@Composable
fun rememberReelClock(durationMs: Long, startMs: Long = 0L): ReelClock {
    val clock = remember { ReelClock(durationMs, startMs) }
    LaunchedEffect(clock) { clock.run() }
    return clock
}

/** True from [ms] on. Recomposes only when it flips. */
@Composable
fun ReelClock.after(ms: Long): Boolean {
    val state = remember(this, ms) { derivedStateOf { time >= ms } }
    return state.value
}

/** True from [start] until [end]. */
@Composable
fun ReelClock.between(start: Long, end: Long): Boolean {
    val state = remember(this, start, end) { derivedStateOf { time in start until end } }
    return state.value
}

/** The last of [beats] (time to value) that has started, or [initial] before the first. */
@Composable
fun <T> ReelClock.steps(initial: T, vararg beats: Pair<Long, T>): T {
    val state = remember(this, *beats) {
        derivedStateOf { beats.lastOrNull { time >= it.first }?.second ?: initial }
    }
    return state.value
}

// M3's emphasized easing pair, for anything scripted on the clock rather than sprung.
internal val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
internal val EmphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
internal val Emphasized: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
internal val InOut: Easing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
internal val EaseInQuad: Easing = Easing { it * it }
internal val EaseOutQuad: Easing = Easing { 1f - (1f - it) * (1f - it) }

internal fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
