package dev.supergooey.liquidklass.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.FloatingToolbarColors
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import dev.supergooey.liquidklass.R
import dev.supergooey.liquidklass.glass.GlassAppearance
import dev.supergooey.liquidklass.glass.GlassCorners
import dev.supergooey.liquidklass.glass.GlassGroup
import dev.supergooey.liquidklass.glass.GlassScope
import kotlin.math.round

object GlassFloatingToolbarDefaults {
    // M3 FloatingToolbar metrics. Internal to material3, hence the copies.

    /**
     * The component's minimum height: a medium FAB's, so the pill sits
     * centered in it. A bigger FAB makes it taller.
     */
    val ContainerHeight = 80.dp
    val PillHeight = FloatingToolbarDefaults.ContainerSize
    val PillContentPadding = 8.dp

    /** Pill to FAB. */
    val FabGap = 8.dp

    /**
     * Every pressed piece squishes into the same small-cornered rect, as in
     * the media controls and the FAB menu. A baseline FAB already rests at
     * 16dp, so its press reads through the growth only.
     */
    val PressedCorner = 16.dp

    /**
     * How much wider a pressed FAB gets, all of it toward the pill (its
     * trailing edge stays put), like the FAB menu's FAB. The pill gives it
     * up on the softer [ShoveStiffness] spring.
     */
    val FabPressGrowth = 12.dp

    /**
     * How much taller a pressed FAB gets, upward (its bottom edge stays put),
     * like the FAB menu's FAB ([GlassFabMenuDefaults.FabPressGrowth]).
     */
    val FabPressStretch = 8.dp

    /**
     * How much wider a pressed pill gets, like the media controls' play
     * button: half on each side, and taller by the same factor (uniform
     * scaling). Toward the FAB it eats into the 8dp gap. The FAB gives the room
     * up on the softer [ShoveStiffness] spring.
     */
    val PillPressGrowth = 24.dp

    /** The pill giving way to a FAB press: softer and bouncier than the press. */
    val ShoveStiffness = 60f
    const val ShoveDamping = 0.45f

    /**
     * How far the FAB reaches to blob with the pill, at the midpoint of its
     * trip. 0 at both ends, so the two are separate shapes at rest. Same as
     * the media controls and the FAB menu.
     */
    val TravelMergeRadius = 60.dp

    /** The fraction of the tuck the FAB slides at full size before it shrinks away. */
    const val ShrinkDelay = 0.35f

    /** The fraction of the tuck over which the FAB's icon fades out, before any blobbing. */
    const val ContentFadeEnd = 0.2f

    const val TintAlpha = 0.75f

    val Appearance = GlassAppearance()

    /** Same as the media controls. */
    const val ExpansionStiffness = Spring.StiffnessVeryLow

    /** Bouncy coming out, calm tucking in. Same spring as the media controls. */
    fun expansionSpec(expanding: Boolean, stiffness: Float = ExpansionStiffness): AnimationSpec<Float> = spring(
        dampingRatio = if (expanding) Spring.DampingRatioLowBouncy else Spring.DampingRatioNoBouncy,
        stiffness = stiffness,
        visibilityThreshold = 0.0001f,
    )

    /**
     * The FAB menu's primary set, as in [GlassMediaControlsDefaults.colors]:
     * the pill in primaryContainer like the side buttons, the FAB in primary,
     * the accent, like the playing play button and the close button.
     */
    @Composable
    fun colors(
        toolbarContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
        toolbarContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
        fabContainerColor: Color = MaterialTheme.colorScheme.primary,
        fabContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    ) = FloatingToolbarColors(
        toolbarContainerColor = toolbarContainerColor,
        toolbarContentColor = toolbarContentColor,
        fabContainerColor = fabContainerColor,
        fabContentColor = fabContentColor,
    )

    /** Fills the icon size the [GlassFabSize] gives it. */
    val FabIcon: @Composable () -> Unit = {
        Icon(
            painter = painterResource(R.drawable.ic_add),
            contentDescription = "Add",
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * Glass remake of M3 Expressive's HorizontalFloatingToolbar with a trailing
 * FAB, moving like [GlassMediaControls]. The pill and the FAB share one
 * [GlassGroup] but are separate shapes at rest. When [showFab] changes, the
 * FAB shoots out of (or slides back into) the pill's trailing end, bridged to
 * it mid-trip and pinched off at both ends, like the media controls' side
 * buttons out of the play button.
 *
 * With [recenter] (the default) the component's width follows the FAB's
 * slide, so a centered parent keeps the whole toolbar centered and the pill
 * shifts over as the FAB comes and goes. Without it the pill never moves,
 * the way the play button stays put while the side buttons fly.
 *
 * Pressing either piece squishes it and scales it up uniformly, and the other
 * piece gets narrower and pushed on a softer spring, as in the media
 * controls and the FAB menu. The only merging is the FAB's travel bell. The
 * pill's own buttons keep their ripples for now.
 *
 * @param colors container colors become the glass tints (at [tintAlpha]),
 * content colors go on top. Pass M3's vibrant or standard toolbar colors to
 * match a material3 toolbar.
 * @param content the pill's buttons, usually [androidx.compose.material3.IconButton]s.
 */
@Composable
fun GlassScope.GlassHorizontalFloatingToolbar(
    showFab: Boolean,
    onFabClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: FloatingToolbarColors = GlassFloatingToolbarDefaults.colors(),
    fabSize: GlassFabSize = GlassFabSize.Baseline,
    appearance: GlassAppearance = GlassFloatingToolbarDefaults.Appearance,
    tintAlpha: Float = GlassFloatingToolbarDefaults.TintAlpha,
    travelMergeRadius: Dp = GlassFloatingToolbarDefaults.TravelMergeRadius,
    expansionStiffness: Float = GlassFloatingToolbarDefaults.ExpansionStiffness,
    recenter: Boolean = true,
    fabIcon: @Composable () -> Unit = GlassFloatingToolbarDefaults.FabIcon,
    content: @Composable RowScope.() -> Unit,
) {
    // Crisp at rest: the only merging is the FAB's own travel radius.
    val group = remember { GlassGroup(mergeRadius = 0.dp) }
    // 0 = tucked into the pill, 1 = out beside it. Bouncy, so it overshoots past 1.
    val expansion = remember { Animatable(if (showFab) 1f else 0f) }
    val press = remember { Animatable(0f) }
    val shove = remember { Animatable(0f) }
    val pillPress = remember { Animatable(0f) }
    val pillShove = remember { Animatable(0f) }

    LaunchedEffect(showFab) {
        expansion.animateTo(
            if (showFab) 1f else 0f,
            GlassFloatingToolbarDefaults.expansionSpec(showFab, expansionStiffness),
        )
    }

    Layout(
        modifier = modifier,
        content = {
            GlassToolbarFab(
                enabled = showFab,
                onClick = onFabClick,
                expansion = expansion,
                press = press,
                shove = shove,
                fabSize = fabSize,
                colors = colors,
                tintAlpha = tintAlpha,
                travelMergeRadius = travelMergeRadius,
                group = group,
                appearance = appearance,
                icon = fabIcon,
            )
            GlassToolbarPill(
                press = pillPress,
                shove = pillShove,
                colors = colors,
                tintAlpha = tintAlpha,
                group = group,
                appearance = appearance,
                content = content,
            )
        },
    ) { measurables, _ ->
        val (fab, pill) = measurables
        val d = GlassFloatingToolbarDefaults
        val e = expansion.value
        val p = press.value.coerceAtLeast(0f)
        val pp = pillPress.value.coerceAtLeast(0f)
        // Shoves aren't clamped: their dip below 0 on release is the
        // neighbor bouncing back past its size.
        val s = shove.value
        val ps = pillShove.value
        val height = maxOf(d.ContainerHeight, fabSize.containerSize).roundToPx()
        val pillHeight = d.PillHeight.roundToPx()
        val fabSize = fabSize.containerSize.toPx()
        val gap = d.FabGap.toPx()
        val fabGrowth = d.FabPressGrowth.toPx()
        val pillHalfGrowth = d.PillPressGrowth.toPx() / 2f

        val pillWidth = pill.maxIntrinsicWidth(pillHeight)
        // A pill press grows it half outward (nothing to push there) and half
        // toward the FAB. It also gives up a FAB press's growth as that
        // shove catches up. Until a shove catches up, the growth eats the gap.
        val pillLeft = -pp * pillHalfGrowth
        val pillRight = pillWidth + pp * pillHalfGrowth - s * fabGrowth
        // Uniform scaling for its own press only: taller by the same factor
        // its press widens it, about the row's center line. Shoved by a FAB
        // press, it just gets narrower, never shorter.
        val pillScale = 1f + pp * 2f * pillHalfGrowth / pillWidth
        val pillTop = (height - pillHeight * pillScale) / 2f
        val pl = round(pillLeft).toInt()
        val pt = round(pillTop).toInt()
        val pillPlaceable = pill.measure(
            Constraints.fixed(
                (round(pillRight).toInt() - pl).coerceAtLeast(0),
                (round(height - pillTop).toInt() - pt).coerceAtLeast(0),
            ),
        )

        // The FAB's trailing edge slides from the pill's trailing edge
        // (tucked, e = 0) out to its resting spot (e = 1; past 1 flings it a
        // little further). Pressed, it reacts like the FAB menu's FAB: its
        // trailing and bottom edges stay put while it grows toward the pill
        // and upward. A pill press narrows it from the pill's side.
        val restRight = pillWidth + e * (gap + fabSize)
        val fabRight = restRight
        val fabLeft = restRight - fabSize - p * fabGrowth + ps * pillHalfGrowth
        val fabBottom = (height + fabSize) / 2f
        val fabHeight = fabSize + p * d.FabPressStretch.toPx()
        val fabTop = fabBottom - fabHeight
        // Rounds edges, not sizes, so the edges a press doesn't move never
        // wobble a pixel.
        val l = round(fabLeft).toInt()
        val t = round(fabTop).toInt()
        val fabPlaceable = fab.measure(
            Constraints.fixed(
                (round(fabRight).toInt() - l).coerceAtLeast(0),
                (round(fabTop + fabHeight).toInt() - t).coerceAtLeast(0),
            ),
        )

        // Recentering: follows the FAB's slide, so a centered parent keeps
        // the whole toolbar centered and the pill shifts over as the FAB
        // comes and goes. Otherwise always the FAB-out width, so the pill
        // never moves. Either way, presses and the bounce's overshoot just
        // place a little outside it.
        val width = if (recenter) {
            round(restRight).toInt().coerceAtLeast(pillWidth)
        } else {
            round(pillWidth + gap + fabSize).toInt()
        }
        layout(width, height) {
            fabPlaceable.placeRelative(l, t)
            // Last, so it's on top for touches while the FAB is tucked behind it.
            pillPlaceable.placeRelative(pl, pt)
        }
    }
}

/**
 * The toolbar's pill. A press anywhere on it, its buttons included, squishes
 * it from a pill into the same [GlassFloatingToolbarDefaults.PressedCorner]
 * rect as every other glass press and scales it up uniformly,
 * [GlassFloatingToolbarDefaults.PillPressGrowth] wider, like the media
 * controls' play button. It only watches the touch (it doesn't
 * consume it), so the buttons still get their clicks.
 */
@Composable
private fun GlassScope.GlassToolbarPill(
    press: Animatable<Float, *>,
    shove: Animatable<Float, *>,
    colors: FloatingToolbarColors,
    tintAlpha: Float,
    group: GlassGroup,
    appearance: GlassAppearance,
    content: @Composable RowScope.() -> Unit,
) {
    val d = GlassFloatingToolbarDefaults
    val interactionSource = remember { MutableInteractionSource() }
    // Through PressSpring, so even a quick tap squishes almost all the way.
    val squish = remember { Animatable(0f) }
    PressSpring(
        interactionSource = interactionSource,
        press = squish,
        spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    )
    // The growth, on the same springs as a FAB press: the pill on the slow
    // spatial spring, the FAB giving way on the softer shove.
    PressSpring(
        interactionSource = interactionSource,
        press = press,
        spatialSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        shove = shove,
        shoveSpec = spring(d.ShoveDamping, d.ShoveStiffness),
    )
    // The spring can overshoot past the pressed corner; the shader clamps radii.
    val corner = lerp(d.PillHeight / 2, d.PressedCorner, squish.value)

    Box(
        modifier = Modifier
            .glass(
                cornerRadius = corner,
                tint = colors.toolbarContainerColor.copy(alpha = tintAlpha),
                group = group,
                appearance = appearance,
            )
            // After .glass so it's recorded with the content the glass
            // overlay draws (clipping the ripples to the morphing shape),
            // not applied in place.
            .graphicsLayer {
                shape = RoundedCornerShape(lerp(d.PillHeight / 2, d.PressedCorner, squish.value.coerceIn(0f, 1f)))
                clip = true
            }
            .pointerInput(interactionSource) { watchPress(interactionSource) },
        contentAlignment = Alignment.Center,
    ) {
        // There's no Surface, so nothing else provides a content color.
        CompositionLocalProvider(LocalContentColor provides colors.toolbarContentColor) {
            // Measured unbounded and centered: when a FAB press narrows the
            // pill, the buttons shift over a little instead of getting
            // squashed.
            Row(
                modifier = Modifier
                    .wrapContentWidth(Alignment.CenterHorizontally, unbounded = true)
                    .padding(horizontal = d.PillContentPadding),
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

/**
 * Emits a press into [interactionSource] for as long as any finger is down,
 * seen on the way in (Initial pass) and never consumed, so the children
 * underneath handle the touch as usual.
 */
private suspend fun PointerInputScope.watchPress(interactionSource: MutableInteractionSource) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val press = PressInteraction.Press(down.position)
        interactionSource.tryEmit(press)
        try {
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
            } while (event.changes.any { it.pressed })
            interactionSource.tryEmit(PressInteraction.Release(press))
        } catch (e: Throwable) {
            interactionSource.tryEmit(PressInteraction.Cancel(press))
            throw e
        }
    }
}

/**
 * The toolbar's FAB: plain glass, no ripple. It slides at full size for the
 * first [GlassFloatingToolbarDefaults.ShrinkDelay] of the tuck, then shrinks
 * away behind the pill, with its icon gone before any blobbing.
 */
@Composable
private fun GlassScope.GlassToolbarFab(
    enabled: Boolean,
    onClick: () -> Unit,
    expansion: Animatable<Float, *>,
    press: Animatable<Float, *>,
    shove: Animatable<Float, *>,
    fabSize: GlassFabSize,
    colors: FloatingToolbarColors,
    tintAlpha: Float,
    travelMergeRadius: Dp,
    group: GlassGroup,
    appearance: GlassAppearance,
    icon: @Composable () -> Unit,
) {
    val d = GlassFloatingToolbarDefaults
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    PressSpring(
        interactionSource = interactionSource,
        press = press,
        spatialSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        shove = shove,
        shoveSpec = spring(d.ShoveDamping, d.ShoveStiffness),
    )
    val squish by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    )

    val e = expansion.value
    val collapse = 1f - e
    val shrink = ((collapse - d.ShrinkDelay) / (1f - d.ShrinkDelay)).coerceIn(0f, 1f)
    // Swells mid-trip only: bridged to the pill while it slides, separate at
    // both ends.
    val travel = (4f * e * collapse).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .glass(
                corners = GlassCorners(lerp(fabSize.corner, d.PressedCorner, squish)),
                tint = colors.fabContainerColor.copy(alpha = tintAlpha),
                group = group,
                scale = 1f - shrink,
                appearance = appearance,
                mergeRadius = travelMergeRadius * travel,
            )
            // After .glass, so it fades the icon drawn on the glass. Read in
            // the draw phase: gone in the first 20% of the tuck, back only in
            // the last 20% coming out.
            .graphicsLayer {
                alpha = (1f - (1f - expansion.value) / d.ContentFadeEnd).coerceIn(0f, 1f)
            }
            .then(if (enabled) Modifier else Modifier.clearAndSetSemantics {})
            .clickable(
                interactionSource = interactionSource,
                // No ripple: the squish, growth and blob are the indication.
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.fabContentColor) {
            Box(Modifier.size(fabSize.iconSize), contentAlignment = Alignment.Center) {
                icon()
            }
        }
    }
}
