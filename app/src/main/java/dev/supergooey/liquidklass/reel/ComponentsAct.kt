package dev.supergooey.liquidklass.reel

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.supergooey.liquidklass.components.GlassButtonGroup
import dev.supergooey.liquidklass.components.GlassButtonGroupDefaults
import dev.supergooey.liquidklass.components.GlassFabMenu
import dev.supergooey.liquidklass.components.GlassFabMenuDefaults
import dev.supergooey.liquidklass.components.GlassFabMenuItem
import dev.supergooey.liquidklass.components.GlassFabSize
import dev.supergooey.liquidklass.components.GlassFloatingToolbarDefaults
import dev.supergooey.liquidklass.components.GlassHorizontalFloatingToolbar
import dev.supergooey.liquidklass.components.GlassMediaControls
import dev.supergooey.liquidklass.components.GlassMediaControlsDefaults
import dev.supergooey.liquidklass.components.GlassSplitButton
import dev.supergooey.liquidklass.components.GlassSplitButtonDefaults
import dev.supergooey.liquidklass.components.GlassSplitButtonSize
import dev.supergooey.liquidklass.glass.GlassAppearance
import dev.supergooey.liquidklass.glass.GlassScope
import dev.supergooey.liquidklass.glass.glassShrink
import dev.supergooey.liquidklass.scenes.DotGrid
import dev.supergooey.liquidklass.scenes.SampleToolbarButtons
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val GroupLabels = listOf("Day", "Week", "Month")
private val Margin = 28.dp
private val Spacing = 28.dp
private val BottomGap = 40.dp

/** The orb as it glides in. */
private val OrbTravelSize = 96.dp

/** The orb once it's collapsed, wandering the end card. */
private val OrbEndSize = 132.dp

/** How far past the corners the orb grows, so its rim leaves the screen whole. */
private val OrbOvershoot = 120.dp

/** How wide a band of the orb's rim turns a component to glass, or away, as it passes. */
private val GlassBand = 160.dp

/** Things sit still until the glass is in, then speed up over this long. */
private const val MotionRampMs = 1_600f

/** A clear lens: a wide bevel, no blur, so it reads as a glass marble. */
private val OrbAppearance = GlassAppearance(
    bevelWidth = 30.dp,
    extrusion = 10.dp,
    strength = 110f,
    aberration = 36f,
    blurRadius = 0.dp,
)

private const val TwoPi = 2f * PI.toFloat()

/** Where the act's pieces are, for aiming taps and the orb. Not state: read while drawing. */
private class Targets {
    var root: LayoutCoordinates? = null
    var split: LayoutCoordinates? = null
    var group: LayoutCoordinates? = null
    var fab: LayoutCoordinates? = null
    var media: LayoutCoordinates? = null
    var toolbar: LayoutCoordinates? = null

    fun bounds(of: LayoutCoordinates?): Rect? {
        val r = root?.takeIf { it.isAttached } ?: return null
        val t = of?.takeIf { it.isAttached } ?: return null
        return r.localBoundingBoxOf(t, clipBounds = false)
    }
}

/**
 * The orb's path and size, in px, as a function of the clock.
 *
 * It glides in from below the bottom-start corner and eases to a stop in
 * the middle, then grows from rest, slow to fast (ease-in quad), until its
 * rim has passed every corner. For the collapse it plays that backwards:
 * back at full size, it shrinks to the middle fast to slow. Then it sets
 * off wandering the end card.
 */
private class Orb(
    private val clock: ReelClock,
    private val travel: Float,
    private val end: Float,
    private val overshoot: Float,
) {
    var width = 0f
    var height = 0f

    private val reach: Float get() = hypot(width / 2f, height / 2f)
    val full: Float get() = reach + overshoot

    fun center(): Offset {
        val t = clock.time
        val middle = Offset(width / 2f, height / 2f)
        return when {
            t < Timeline.OrbArrive -> {
                val e = EmphasizedDecelerate.transform(clock.progress(Timeline.OrbEnter, Timeline.OrbArrive))
                Offset(lerp(-0.15f, 0.5f, e) * width, lerp(0.95f, 0.5f, e) * height)
            }
            t < Timeline.Outro -> middle
            else -> {
                // A loose loop through the middle, across the title.
                val m = clock.motion(Timeline.Outro, MotionRampMs)
                middle + Offset(
                    sin(m / 4_800f * TwoPi) * width * 0.3f,
                    sin(m / 3_400f * TwoPi) * height * 0.16f,
                )
            }
        }
    }

    fun radius(): Float = if (clock.time < Timeline.Collapse) {
        lerp(travel / 2f, full, EaseInQuad.transform(clock.progress(Timeline.OrbArrive, Timeline.OrbDone)))
    } else {
        lerp(full, end / 2f, EaseOutQuad.transform(clock.progress(Timeline.Collapse, Timeline.CollapseDone)))
    }

    /** How glassy something centered at [at] is: 0 until the expanding rim nears it, 1 once it's well inside. */
    fun glassiness(at: () -> Offset?, band: Float): Float {
        // The clock first, always: read inside derivedStateOf, an early
        // return before it would leave the state with nothing to watch, and
        // it would never update.
        val t = clock.time
        if (t < Timeline.OrbArrive) return 0f
        if (t >= Timeline.OrbDone) return 1f
        val c = at() ?: return 0f
        val d = (c - center()).getDistance()
        return InOut.transform(((radius() - d) / band + 0.5f).coerceIn(0f, 1f))
    }

    /**
     * How much of something with [bounds] is left as the collapsing rim
     * closes in: 1 until the rim gets within [band] of its farthest
     * corner, then shrinking to 0 just ahead of the rim, so it's gone
     * before the rim cuts it.
     */
    fun presence(bounds: Rect?, band: Float): Float {
        if (clock.time < Timeline.Collapse) return 1f
        if (bounds == null) return 0f
        val c = center()
        val far = maxOf(
            (bounds.topLeft - c).getDistance(),
            (bounds.topRight - c).getDistance(),
            (bounds.bottomLeft - c).getDistance(),
            (bounds.bottomRight - c).getDistance(),
        )
        return InOut.transform(((radius() - far) / band + 1f).coerceIn(0f, 1f))
    }
}

/**
 * The whole reel. The flat M3 Expressive components sit still over still
 * Expressive shapes. A glass orb glides into the middle and grows: inside
 * it the stage deepens, the dot grid comes in and the shapes light up, and
 * each component turns to glass as the rim passes it. Same components,
 * same shader the whole time; only the material changes (see [liquefied]).
 * Then everything moves: the shapes morph and drift and the components play
 * through their states under a ghost finger. Last, the orb collapses back
 * to the middle, everything shrinking away ahead of its rim, and leaves the
 * end card: "Material Glass", one moving shape, and the orb.
 */
@Composable
internal fun ComponentsAct(clock: ReelClock, modifier: Modifier = Modifier) {
    val targets = remember { Targets() }
    val density = LocalDensity.current
    val orb = remember(density) {
        with(density) { Orb(clock, OrbTravelSize.toPx(), OrbEndSize.toPx(), OrbOvershoot.toPx()) }
    }
    val band = with(density) { GlassBand.toPx() }
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // The script: still while flat, then glass beats across the color cycle.
    val group = clock.steps(0, 9_900L to 1, 12_800L to 2)
    val playing = clock.steps(false, 4_800L to true, 10_900L to false)
    val showFab = clock.steps(false, 7_900L to true)
    val checked = clock.steps(false, 8_900L to true)
    val menu = clock.steps(false, 5_800L to true, 7_000L to false, 11_900L to true, 13_000L to false)

    // Each component turns to glass as the orb's rim reaches it.
    fun glassiness(of: () -> LayoutCoordinates?) = derivedStateOf { orb.glassiness({ targets.bounds(of())?.center }, band) }
    val splitGlass by remember { glassiness { targets.split } }
    val groupGlass by remember { glassiness { targets.group } }
    val fabGlass by remember { glassiness { targets.fab } }
    val mediaGlass by remember { glassiness { targets.media } }
    val toolbarGlass by remember { glassiness { targets.toolbar } }

    // And shrinks away ahead of the rim as it collapses. Read while drawing.
    fun Modifier.vanish(of: () -> LayoutCoordinates?, aboutEachCenter: Boolean = false) =
        glassShrink(aboutEachCenter) { orb.presence(targets.bounds(of()), band) }

    val homeInset = with(density) { 32.dp.toPx() }
    val fabInset = with(density) { 28.dp.toPx() }
    val taps = remember(homeInset, fabInset) {
        fun groupItem(i: Int) = { targets.bounds(targets.group)?.let { Offset(it.left + it.width * (2 * i + 1) / 6f, it.center.y) } }
        val play = { targets.bounds(targets.media)?.center }
        // The toolbar's first button, Home, toggles its FAB.
        val home = { targets.bounds(targets.toolbar)?.let { Offset(it.left + homeInset, it.center.y) } }
        val chevron = { targets.bounds(targets.split)?.let { Offset(it.right - fabInset, it.center.y) } }
        // The FAB sits at the menu's bottom end, however far the items are out.
        val fab = { targets.bounds(targets.fab)?.let { Offset(it.right - fabInset, it.bottom - fabInset) } }
        listOf(
            Tap(4_800, play),
            Tap(5_800, fab),
            Tap(7_000, fab),
            Tap(7_900, home),
            Tap(8_900, chevron),
            Tap(9_900, groupItem(1)),
            Tap(10_900, play),
            Tap(11_900, fab),
            Tap(13_000, fab),
            Tap(12_800, groupItem(2)),
        )
    }

    val orbShown = clock.between(Timeline.OrbEnter, Timeline.OrbDone) || clock.after(Timeline.Collapse)
    Box(
        modifier
            .fillMaxSize()
            .onPlaced {
                targets.root = it
                orb.width = it.size.width.toFloat()
                orb.height = it.size.height.toFloat()
            },
    ) {
        // The orb's own scope, over everything: it refracts the components
        // too, flat or glass, as it passes over them.
        GlassScope(Modifier.fillMaxSize(), appearance = OrbAppearance) {
            Box(Modifier.fillMaxSize()) {
                // Under the components, showing around the orb as it collapses.
                if (clock.after(Timeline.Collapse)) EndCard(clock)

                if (!clock.after(Timeline.CollapseDone)) {
                    // As the orb collapses, the whole stage is cut to it.
                    val collapseClip = Modifier.drawWithContent {
                        if (clock.time < Timeline.Collapse) {
                            drawContent()
                        } else {
                            val circle = Path().apply { addOval(Rect(orb.center(), orb.radius())) }
                            clipPath(circle) { this@drawWithContent.drawContent() }
                        }
                    }
                    GlassScope(Modifier.fillMaxSize().then(collapseClip)) {
                        Box(Modifier.fillMaxSize()) {
                            // The flat stage, until the orb has covered it.
                            if (!clock.after(Timeline.OrbDone)) FlatStage(clock)
                            // The glass stage, inside the orb as it grows.
                            if (clock.after(Timeline.OrbEnter)) {
                                GlassStage(
                                    clock = clock,
                                    modifier = Modifier.drawWithContent {
                                        if (clock.time >= Timeline.OrbDone) {
                                            drawContent()
                                            return@drawWithContent
                                        }
                                        val circle = Path().apply { addOval(Rect(orb.center(), orb.radius())) }
                                        clipPath(circle) { this@drawWithContent.drawContent() }
                                    },
                                )
                            }

                            // Up top: the split button over the button group.
                            Column(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = statusBar + 40.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(20.dp),
                            ) {
                                val size = GlassSplitButtonSize.Medium
                                GlassSplitButton(
                                    onLeadingClick = {},
                                    checked = checked,
                                    onCheckedChange = {},
                                    colors = GlassSplitButtonDefaults.primaryColors(),
                                    appearance = GlassSplitButtonDefaults.appearance(size).liquefied(splitGlass),
                                    tintAlpha = liquidTint(splitGlass, GlassSplitButtonDefaults.TintAlpha),
                                    modifier = Modifier
                                        .vanish({ targets.split })
                                        .onPlaced { targets.split = it },
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                                    Text("Send")
                                }
                                GlassButtonGroup(
                                    checked = GroupLabels.indices.map { it == group },
                                    onCheckedChange = { _, _ -> },
                                    role = Role.RadioButton,
                                    appearance = GlassButtonGroupDefaults.appearance(size).liquefied(groupGlass),
                                    tintAlpha = liquidTint(groupGlass, GlassButtonGroupDefaults.TintAlpha),
                                    modifier = Modifier
                                        .vanish({ targets.group })
                                        .onPlaced { targets.group = it },
                                ) { index ->
                                    Text(GroupLabels[index])
                                }
                            }

                            GlassFabMenu(
                                expanded = menu,
                                onExpandedChange = {},
                                fabSize = GlassFabSize.Baseline,
                                expansionStiffness = Spring.StiffnessLow,
                                appearance = GlassFabMenuDefaults.Appearance.liquefied(fabGlass),
                                tintAlpha = liquidTint(fabGlass, GlassFabMenuDefaults.TintAlpha),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(
                                        end = Margin,
                                        bottom = navBar + BottomGap + GlassFloatingToolbarDefaults.ContainerHeight +
                                            Spacing + GlassMediaControlsDefaults.Height + Spacing,
                                    )
                                    .vanish({ targets.fab }, aboutEachCenter = true)
                                    .onPlaced { targets.fab = it },
                            ) {
                                GlassFabMenuItem(
                                    onClick = {},
                                    icon = { Icon(Icons.Filled.Category, contentDescription = null) },
                                    text = { Text("Shape") },
                                )
                                GlassFabMenuItem(
                                    onClick = {},
                                    icon = { Icon(Icons.Filled.Animation, contentDescription = null) },
                                    text = { Text("Motion") },
                                )
                                GlassFabMenuItem(
                                    onClick = {},
                                    icon = { Icon(Icons.Filled.Palette, contentDescription = null) },
                                    text = { Text("Color") },
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = navBar + BottomGap),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(Spacing),
                            ) {
                                GlassMediaControls(
                                    playing = playing,
                                    onPlayingChange = {},
                                    onReplay = {},
                                    onForward = {},
                                    expansionStiffness = Spring.StiffnessLow,
                                    appearance = GlassMediaControlsDefaults.Appearance.liquefied(mediaGlass),
                                    tintAlpha = liquidTint(mediaGlass, GlassMediaControlsDefaults.TintAlpha),
                                    modifier = Modifier
                                        .vanish({ targets.media })
                                        .onPlaced { targets.media = it },
                                )
                                GlassHorizontalFloatingToolbar(
                                    showFab = showFab,
                                    onFabClick = {},
                                    expansionStiffness = Spring.StiffnessLow,
                                    appearance = GlassFloatingToolbarDefaults.Appearance.liquefied(toolbarGlass),
                                    tintAlpha = liquidTint(toolbarGlass, GlassFloatingToolbarDefaults.TintAlpha),
                                    modifier = Modifier
                                        .vanish({ targets.toolbar })
                                        .onPlaced { targets.toolbar = it },
                                ) {
                                    SampleToolbarButtons(onHomeClick = {})
                                }
                            }
                        }
                    }
                }
            }

            if (orbShown) {
                // Laid out at its full size and shrunk to the orb's radius
                // while drawing: nothing recomposes. Bigger than the screen,
                // requiredSize centers it on the screen, so the offset moves
                // it from there onto the orb.
                val fullPx = orb.full * 2f
                val full = with(density) { fullPx.toDp() }
                Box(
                    Modifier
                        .offset {
                            val c = orb.center()
                            IntOffset((c.x - orb.width / 2f).roundToInt(), (c.y - orb.height / 2f).roundToInt())
                        }
                        .requiredSize(full)
                        .glassShrink { orb.radius() * 2f / fullPx },
                ) {
                    Box(Modifier.fillMaxSize().glass(cornerRadius = full / 2, tint = Color.White.copy(alpha = 0.04f)))
                }
            }
        }
        if (!clock.after(Timeline.Collapse)) TouchDots(clock, taps, Modifier.fillMaxSize())
    }
}

/** The surface, with the palette's colors as still Expressive shapes. */
@Composable
private fun FlatStage(clock: ReelClock) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().background(colors.surface)) {
        StageShapes(
            clock,
            // By spot (see [StageShapes]). The components wear the primary
            // and secondary containers, so the shapes behind them (top end,
            // bottom end, bottom start) take tertiary and neutral tones
            // instead, or the components would sink into them.
            colors = listOf(
                colors.tertiaryContainer,
                colors.primaryContainer,
                colors.tertiaryContainer,
                colors.surfaceContainerHighest,
                colors.tertiary.copy(alpha = 0.5f),
                colors.surfaceContainerHighest,
            ),
        )
    }
}

/**
 * Inside the orb: a deeper surface with the dot grid, and the same shapes
 * lit up in the palette's accents, for the glass to bend.
 */
@Composable
private fun GlassStage(clock: ReelClock, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(modifier.fillMaxSize()) {
        EndGrid()
        StageShapes(
            clock,
            // Lit up, for the glass to bend; again nothing in the
            // components' own containers.
            colors = listOf(
                colors.tertiary,
                colors.primary,
                colors.tertiary,
                colors.primary,
                colors.tertiaryContainer,
                colors.inversePrimary,
            ),
        )
    }
}

/** The glass stage's backdrop, and the end card's: the same grid, so the collapse leaves it in place. */
@Composable
private fun EndGrid() {
    val colors = MaterialTheme.colorScheme
    DotGrid(background = colors.surfaceContainerLowest, dotColor = colors.primary.copy(alpha = 0.35f))
}

/**
 * Six Expressive shapes. Still until the glass is in, then each morphs
 * through the shape library, turns, and drifts on its own slow loop.
 * Everything's read while drawing.
 */
@Composable
private fun BoxScope.StageShapes(clock: ReelClock, colors: List<Color>) {
    data class Spot(
        val size: Dp,
        val align: Alignment,
        val x: Dp,
        val y: Dp,
        val spin: Float,
        val phase: Int,
        val drift: Dp,
        val periodMs: Float,
    )
    val spots = listOf(
        Spot(300.dp, Alignment.TopEnd, 100.dp, (-50).dp, 0.014f, 0, 36.dp, 7_000f),
        Spot(240.dp, Alignment.CenterStart, (-90).dp, (-40).dp, -0.018f, 2, 44.dp, 8_500f),
        Spot(280.dp, Alignment.BottomEnd, 90.dp, (-170).dp, 0.012f, 4, 32.dp, 6_200f),
        Spot(200.dp, Alignment.BottomStart, (-50).dp, (-10).dp, -0.022f, 6, 40.dp, 7_800f),
        Spot(150.dp, Alignment.TopStart, (-30).dp, 150.dp, 0.02f, 1, 28.dp, 5_600f),
        Spot(170.dp, Alignment.CenterEnd, 50.dp, 70.dp, -0.016f, 3, 36.dp, 9_000f),
    )
    // Starts as the orb finishes growing.
    val motion = { clock.motion(Timeline.OrbDone - 400, MotionRampMs) }
    spots.forEachIndexed { i, spot ->
        MorphBlob(
            color = { colors[i % colors.size] },
            step = { motion() / 1500f },
            rotation = { motion() * spot.spin },
            offset = spot.phase,
            modifier = Modifier
                .align(spot.align)
                .offset(spot.x, spot.y)
                .graphicsLayer {
                    // A slow figure-eight, out of step with its neighbors.
                    val a = (motion() / spot.periodMs + i * 0.17f) * TwoPi
                    translationX = sin(a) * spot.drift.toPx()
                    translationY = sin(2f * a) * spot.drift.toPx() * 0.6f
                }
                .size(spot.size),
        )
    }
}

/**
 * What the collapse leaves: "Material Glass" on the dot grid, and one
 * Expressive shape wandering around it for the material. The orb, wandering
 * too, is the glass. Both loops cross the title, so the orb bends the type
 * and the shape as it passes.
 */
@Composable
private fun EndCard(clock: ReelClock) {
    val colors = MaterialTheme.colorScheme
    val motion = { clock.motion(Timeline.Outro, MotionRampMs) }
    val shapeIn by animateFloatAsState(
        targetValue = if (clock.after(Timeline.Outro + 350)) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 300f),
        label = "Shape",
    )
    Box(Modifier.fillMaxSize()) {
        EndGrid()
        MorphBlob(
            // Darker than the title, which is all light tones, so the type
            // stays clear where the two cross.
            color = { colors.primaryContainer },
            shapes = SignatureShapes,
            step = { motion() / 1500f },
            rotation = { motion() * 0.02f },
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    scaleX = shapeIn
                    scaleY = shapeIn
                    val a = motion() / 5_600f * TwoPi
                    val b = motion() / 4_100f * TwoPi
                    // Sets off from the left of the title.
                    translationX = -cos(a) * size.width * 1.0f
                    translationY = sin(b) * size.height * 1.3f
                }
                .size(150.dp),
        )
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            RiseText(
                text = "Material",
                style = displayStyle(76.sp),
                color = colors.onSurface,
                visible = clock.after(Timeline.Outro - 150),
            )
            RiseText(
                text = "Glass",
                style = displayStyle(76.sp),
                color = colors.primary,
                visible = clock.after(Timeline.Outro + 100),
            )
        }
    }
}
