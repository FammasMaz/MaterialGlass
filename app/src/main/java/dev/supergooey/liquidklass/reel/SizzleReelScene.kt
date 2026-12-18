package dev.supergooey.liquidklass.reel

import android.app.Activity
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import dev.supergooey.liquidklass.scenes.SystemBarIcons
import dev.supergooey.liquidklass.ui.theme.LiquidKlassTheme

/** The reel's timeline, in ms. */
internal object Timeline {
    /** A glass orb glides in from offscreen and eases to a stop in the middle. */
    const val OrbEnter = 2_000L
    const val OrbArrive = 3_200L

    /** Then grows, slow to fast, past the screen's corners, turning everything it passes to glass. */
    const val OrbDone = 4_100L

    /** The orb comes back at full size and shrinks to the middle, fast to slow, taking everything with it. */
    const val Collapse = 14_200L
    const val CollapseDone = 15_300L

    /** Once it's all glass, the theme slowly cycles through these seeds, and back for the end card. */
    val Seeds = listOf(
        5_800L to Color(0xFF009688), // teal
        8_600L to Color(0xFF7E57C2), // purple
        11_400L to Color(0xFFFF7043), // coral
        Collapse to ReelSeed,
    )

    /** "Material Glass", a shape and the orb. Runs on until a tap plays the reel again. */
    const val Outro = CollapseDone

    /** From here a tap plays it again. */
    const val Replayable = Outro + 1_200L
}

/**
 * A ~15 second reel on the real components, played once.
 *
 * 1. The M3 Expressive components, flat and still, over still Expressive
 *    shapes in the reel's blue palette.
 * 2. A glass orb glides into the middle and grows; everything its rim
 *    passes turns to glass.
 * 3. Now things move: the shapes morph and drift, the components play
 *    through their states, and the theme slowly cycles through a few seeds.
 * 4. The orb shrinks back in from the edges and everything goes with it,
 *    leaving "Material Glass", one moving shape and the orb.
 *
 * The end card runs until a tap plays it all again. `--el reel_start <ms>`
 * on the launch intent starts it partway through.
 */
@Composable
fun SizzleReelScene() {
    val context = LocalContext.current
    val start = remember { (context as? Activity)?.intent?.getLongExtra("reel_start", 0L) ?: 0L }
    // No end: the end card keeps moving.
    val clock = rememberReelClock(Long.MAX_VALUE, start)
    SystemBarIcons(dark = true)

    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // The theme tweens every color role to each new seed.
    val seed = clock.steps(ReelSeed, *Timeline.Seeds.toTypedArray())
    LiquidKlassTheme(darkTheme = true, seedColor = seed) {
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(clock) {
                    detectTapGestures { if (clock.time >= Timeline.Replayable) clock.restart() }
                },
        ) {
            // A fresh composition each play, so every component starts over.
            key(clock.run) { ComponentsAct(clock) }
        }
    }
}
