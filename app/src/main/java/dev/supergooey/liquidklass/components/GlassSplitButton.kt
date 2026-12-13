package dev.supergooey.liquidklass.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import dev.supergooey.liquidklass.glass.GlassAppearance
import dev.supergooey.liquidklass.glass.GlassCorners
import dev.supergooey.liquidklass.glass.GlassGroup
import dev.supergooey.liquidklass.glass.GlassScope
import kotlin.math.round
import kotlin.math.roundToInt

/**
 * M3 Expressive's split button sizes (`SplitButton{XSmall…XLarge}Tokens` in
 * material3 1.5.0-alpha27), except [innerCorner]: about double M3's (Medium
 * 8dp instead of 4dp), softer and more playful at the seam, and kinder to the
 * glass bevel. [pressedCorner] and [pressGrowth] are ours too: every glass
 * press squishes toward a small rounded rect and grows a little.
 *
 * M3 presses only the inner corners (4dp → 12dp at Medium). The glass press
 * squishes the whole piece to [pressedCorner], which is the same direction
 * for the inner corners and keeps one press formula across components.
 */
enum class GlassSplitButtonSize(
    val height: Dp,
    val leadingStartPadding: Dp,
    val leadingEndPadding: Dp,
    val trailingPadding: Dp,
    val leadingIconSize: Dp,
    val trailingIconSize: Dp,
    val iconLabelSpacing: Dp,
    val innerCorner: Dp,
    val pressedCorner: Dp,
    val pressGrowth: Dp,
) {
    ExtraSmall(32.dp, 12.dp, 10.dp, 13.dp, 20.dp, 22.dp, 4.dp, 6.dp, 8.dp, 8.dp),
    Small(40.dp, 16.dp, 12.dp, 13.dp, 20.dp, 22.dp, 8.dp, 6.dp, 12.dp, 8.dp),
    Medium(56.dp, 24.dp, 24.dp, 15.dp, 24.dp, 26.dp, 8.dp, 8.dp, 16.dp, 12.dp),
    Large(96.dp, 48.dp, 48.dp, 29.dp, 32.dp, 38.dp, 12.dp, 12.dp, 20.dp, 24.dp),
    ExtraLarge(136.dp, 64.dp, 64.dp, 43.dp, 40.dp, 50.dp, 16.dp, 16.dp, 24.dp, 24.dp),
}

/**
 * Container colors tint the glass; content colors go on top. The trailing
 * button changes to its checked pair while checked. A transparent container
 * leaves the glass clear.
 */
@Immutable
data class GlassSplitButtonColors(
    val leadingContainerColor: Color,
    val leadingContentColor: Color,
    val trailingContainerColor: Color,
    val trailingContentColor: Color,
    val checkedTrailingContainerColor: Color,
    val checkedTrailingContentColor: Color,
)

object GlassSplitButtonDefaults {
    /**
     * Twice M3's 2dp (`BetweenSpace`): still tight enough to read as one
     * split control, wide enough that the seam reads as a gap in the glass
     * rather than a crease.
     */
    val Gap = 4.dp

    /**
     * How far a pressed side reaches to blob into the other once its growth
     * has eaten the whole gap. Small: the split is permanent here, not a
     * transition, so the seam only softens for a moment instead of fusing.
     */
    val PressMergeRadius = 4.dp

    /**
     * The other side's spring. Calmer than the media controls' and FAB
     * menu's (60 / 0.45): it still lags the press a little, so the seam
     * squeezes before it gives way, but it doesn't bounce back past its size.
     */
    val ShoveStiffness = 150f
    const val ShoveDamping = 0.9f

    /**
     * The split button's springs come from M3's standard motion scheme, not
     * the expressive one the theme uses: same timing, almost no overshoot.
     * It's a settled control that stays split, so it shouldn't wobble.
     */
    val MotionScheme: androidx.compose.material3.MotionScheme = androidx.compose.material3.MotionScheme.standard()

    /** How the trailing side's corners, tint and icon move into and out of checked. */
    const val CheckedDamping = 0.9f

    const val TintAlpha = 0.75f

    /**
     * How strongly the content color lays over the trailing container while
     * checked, like an M3 state layer. That's what the docs' selected
     * variants show: filled gets lighter, elevated and outlined a little
     * darker.
     */
    const val CheckedStateLayerAlpha = 0.12f

    /**
     * Gentler than the other components' glass. The default 20dp bevel was
     * tuned on the 96dp media buttons; on a 56dp button it eats much of the
     * shape and creases hard at the 4dp inner corners. This keeps about the
     * media controls' bevel-to-height ratio, with a lower, softer extrusion
     * and less aberration.
     */
    val Appearance = GlassAppearance(
        bevelWidth = 12.dp,
        extrusion = 4.dp,
        strength = 80f,
        aberration = 16f,
        blurRadius = 2.dp,
    )

    /** Barely any overshoot either way. */
    fun checkedSpec(stiffness: Float = Spring.StiffnessMediumLow) = spring(
        dampingRatio = CheckedDamping,
        stiffness = stiffness,
        visibilityThreshold = 0.0001f,
    )

    /** M3's leading padding for a label (and optional icon). */
    fun leadingContentPadding(size: GlassSplitButtonSize) =
        PaddingValues(start = size.leadingStartPadding, end = size.leadingEndPadding)

    /** M3's trailing padding around its icon. */
    fun trailingContentPadding(size: GlassSplitButtonSize) = PaddingValues(horizontal = size.trailingPadding)

    /** M3's chevron in its icon box, for [GlassSplitButton]'s trailing side. */
    fun chevron(size: GlassSplitButtonSize): @Composable RowScope.(progress: () -> Float) -> Unit = { progress ->
        Box(Modifier.size(size.trailingIconSize), contentAlignment = Alignment.Center) {
            ChevronIcon(progress)
        }
    }

    /** M3's button label styles by size. */
    @Composable
    fun labelStyle(size: GlassSplitButtonSize): TextStyle = with(MaterialTheme.typography) {
        when (size) {
            GlassSplitButtonSize.ExtraSmall, GlassSplitButtonSize.Small -> labelLarge
            GlassSplitButtonSize.Medium -> titleMedium
            GlassSplitButtonSize.Large -> headlineSmall
            GlassSplitButtonSize.ExtraLarge -> headlineLarge
        }
    }

    /** M3's chevron: down, turning 180° to point up while checked. */
    val ChevronIcon: @Composable (progress: () -> Float) -> Unit = { progress ->
        Icon(
            Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            modifier = Modifier.graphicsLayer { rotationZ = 180f * progress() },
        )
    }

    private fun checked(container: Color, content: Color) =
        content.copy(alpha = CheckedStateLayerAlpha).compositeOver(container)

    // M3's four styles. Each checked trailing container is its container with
    // the content color laid over it.

    /**
     * The rest of the components' rule: one primary family, primaryContainer
     * pieces at rest and primary for the active one. Here the checked
     * trailing side deepens to primary, like the play button starting or the
     * FAB becoming the close button.
     */
    @Composable
    fun primaryColors() = with(MaterialTheme.colorScheme) {
        GlassSplitButtonColors(
            leadingContainerColor = primaryContainer,
            leadingContentColor = onPrimaryContainer,
            trailingContainerColor = primaryContainer,
            trailingContentColor = onPrimaryContainer,
            checkedTrailingContainerColor = primary,
            checkedTrailingContentColor = onPrimary,
        )
    }

    /** Elevated: a light surface with primary content. The closest to the frosted Google Photos look. */
    @Composable
    fun elevatedColors(
        containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor: Color = MaterialTheme.colorScheme.primary,
        checkedContainerColor: Color = checked(containerColor, contentColor),
        checkedContentColor: Color = contentColor,
    ) = GlassSplitButtonColors(containerColor, contentColor, containerColor, contentColor, checkedContainerColor, checkedContentColor)

    /** Filled: high emphasis, primary. */
    @Composable
    fun filledColors(
        containerColor: Color = MaterialTheme.colorScheme.primary,
        contentColor: Color = MaterialTheme.colorScheme.onPrimary,
        checkedContainerColor: Color = checked(containerColor, contentColor),
        checkedContentColor: Color = contentColor,
    ) = GlassSplitButtonColors(containerColor, contentColor, containerColor, contentColor, checkedContainerColor, checkedContentColor)

    /** Tonal: medium emphasis, secondary container. */
    @Composable
    fun tonalColors(
        containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
        checkedContainerColor: Color = checked(containerColor, contentColor),
        checkedContentColor: Color = contentColor,
    ) = GlassSplitButtonColors(containerColor, contentColor, containerColor, contentColor, checkedContainerColor, checkedContentColor)

    /** Outlined: clear glass with an outline. Pair with [outlinedBorder]. */
    @Composable
    fun outlinedColors(
        contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor: Color = checked(Color.Transparent, contentColor),
        checkedContentColor: Color = contentColor,
    ) = GlassSplitButtonColors(Color.Transparent, contentColor, Color.Transparent, contentColor, checkedContainerColor, checkedContentColor)

    @Composable
    fun outlinedBorder() = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
}

/**
 * How presses trade space between pieces lined up along one axis, in px:
 * a pressed piece grows by its press, and each neighbor gives up its share of
 * that growth with the press's lagging shove. Until the shove catches up, the
 * growth eats into the gap between them. So the total never changes.
 *
 * [sizes] is each piece's change along the axis, [gaps] each gap's (gap k is
 * between pieces k and k + 1), and [leads] how far each piece's growth is
 * ahead of its neighbors giving way, per side: how much gap it's squeezing.
 */
internal class PressTrade(val sizes: FloatArray, val gaps: FloatArray, val leads: FloatArray)

internal fun pressTrade(press: FloatArray, shove: FloatArray, growth: FloatArray): PressTrade {
    val n = press.size
    // Clamped: only presses take space. Shoves aren't: their dip below 0 on
    // release is the neighbors bouncing back past their resting size.
    val p = FloatArray(n) { press[it].coerceAtLeast(0f) }
    val share = FloatArray(n) { i ->
        val neighbors = (if (i > 0) 1 else 0) + (if (i < n - 1) 1 else 0)
        if (neighbors == 0) 0f else growth[i] / neighbors
    }
    val sizes = FloatArray(n) { i ->
        var s = p[i] * growth[i]
        if (i > 0) s -= shove[i - 1] * share[i - 1]
        if (i < n - 1) s -= shove[i + 1] * share[i + 1]
        s
    }
    val gaps = FloatArray((n - 1).coerceAtLeast(0)) { k ->
        -(p[k] - shove[k]) * share[k] - (p[k + 1] - shove[k + 1]) * share[k + 1]
    }
    val leads = FloatArray(n) { i -> (p[i] - shove[i]).coerceAtLeast(0f) * share[i] }
    return PressTrade(sizes, gaps, leads)
}

/** The split button's springs, shared by its layout and its two sides. */
@Stable
internal class GlassSplitButtonState {
    /** 0 = unchecked, 1 = checked. Bouncy, so it overshoots past 1 checking. */
    val checked = Animatable(0f)

    val leadingPress = Animatable(0f)
    val leadingShove = Animatable(0f)
    val trailingPress = Animatable(0f)
    val trailingShove = Animatable(0f)

    /**
     * The wider side's resting width, from the last layout. Both sides scale
     * their height by the factor a [GlassSplitButtonSize.pressGrowth] widens
     * this one, so they grow equally tall. Plain (not snapshot) state: it
     * only matters mid-press, when the press itself re-lays them out.
     */
    var scaleReferenceWidth = 0f

    /** Piece 0 leading, piece 1 trailing. */
    fun trade(growthPx: Float) = pressTrade(
        press = floatArrayOf(leadingPress.value, trailingPress.value),
        shove = floatArrayOf(leadingShove.value, trailingShove.value),
        growth = floatArrayOf(growthPx, growthPx),
    )
}

/**
 * A liquid-glass M3 Expressive split button: a leading action and a trailing
 * toggle, two glass shapes a [gap] apart in one [GlassGroup], fully round on
 * the outside with small inner corners.
 *
 * - **Press** either side and it squishes toward the size's pressed corner
 *   and grows, taking the room from the other side on a softer, lagging
 *   spring. Both sides grow equally tall: the height factor is the wider
 *   side's, not each side's own (the other components' "taller by the factor
 *   it's wider" would make a narrow icon side shoot up past a wide label). The growth runs ahead of the other side giving way, so it eats
 *   the seam and the two fuse for a moment ([pressMergeRadius]), then pinch
 *   apart as the other side catches up. On release the other side bounces
 *   back past its size.
 * - **Checked**, the trailing side's inner corners round off fully (a
 *   circle around M3's chevron, a pill around a label), its tint changes to
 *   the checked pair, and its content gets the progress to turn an icon.
 *
 * It's a permanent split, not a transition, so it moves calmly: M3's
 * standard springs, a reactor spring that doesn't bounce, and only a small
 * merge while a press squeezes the seam.
 *
 * The trailing side is a slot: M3's chevron by default, or a label that
 * carries the selected state (Google Photos' month pill), with an icon-only
 * leading side.
 *
 * Its size is the two sides' at rest; presses trade width between them, so
 * the total stays put.
 */
@Composable
fun GlassScope.GlassSplitButton(
    onLeadingClick: () -> Unit,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    size: GlassSplitButtonSize = GlassSplitButtonSize.Medium,
    colors: GlassSplitButtonColors = GlassSplitButtonDefaults.primaryColors(),
    border: BorderStroke? = null,
    appearance: GlassAppearance = GlassSplitButtonDefaults.Appearance,
    gap: Dp = GlassSplitButtonDefaults.Gap,
    pressMergeRadius: Dp = GlassSplitButtonDefaults.PressMergeRadius,
    tintAlpha: Float = GlassSplitButtonDefaults.TintAlpha,
    checkedStiffness: Float = Spring.StiffnessMediumLow,
    leadingContentPadding: PaddingValues = GlassSplitButtonDefaults.leadingContentPadding(size),
    trailingContentPadding: PaddingValues = GlassSplitButtonDefaults.trailingContentPadding(size),
    trailingContentDescription: String? = "More options",
    trailingStateDescription: (checked: Boolean) -> String = { if (it) "Expanded" else "Collapsed" },
    trailingContent: @Composable RowScope.(progress: () -> Float) -> Unit = GlassSplitButtonDefaults.chevron(size),
    leadingContent: @Composable RowScope.() -> Unit,
) {
    val group = remember { GlassGroup(mergeRadius = 0.dp) }
    val state = remember { GlassSplitButtonState() }

    LaunchedEffect(checked) {
        state.checked.animateTo(if (checked) 1f else 0f, GlassSplitButtonDefaults.checkedSpec(checkedStiffness))
    }

    val density = LocalDensity.current
    val growthPx = with(density) { size.pressGrowth.toPx() }
    val gapPx = with(density) { gap.toPx() }
    // How far a side's press is squeezing the seam, as merge radius: fused
    // once its growth has eaten the whole gap, crisp again once the other
    // side has given way.
    fun seamMerge(piece: Int): Dp {
        val lead = state.trade(growthPx).leads[piece]
        val reach = if (gapPx > 0f) gapPx else growthPx
        return pressMergeRadius * (lead / reach).coerceIn(0f, 1f)
    }

    val full = size.height / 2
    val c = state.checked.value
    val cc = c.coerceIn(0f, 1f)
    val trailingTint = lerp(colors.trailingContainerColor, colors.checkedTrailingContainerColor, cc)
    val trailingContent = lerp(colors.trailingContentColor, colors.checkedTrailingContentColor, cc)
    // Unclamped: the bounce carries the corners a little past round and
    // back. The shader clamps radii to a stadium.
    val trailingInner = lerp(size.innerCorner, full, c)

    Layout(
        modifier = modifier,
        content = {
            SplitSide(
                press = state.leadingPress,
                shove = state.leadingShove,
                widthDelta = { state.trade(growthPx).sizes[0] },
                scaleReferenceWidth = { state.scaleReferenceWidth },
                size = size,
                restCorners = GlassCorners(topStart = full, topEnd = size.innerCorner, bottomEnd = size.innerCorner, bottomStart = full),
                tint = colors.leadingContainerColor.withTint(tintAlpha),
                contentColor = colors.leadingContentColor,
                border = border,
                mergeRadius = seamMerge(0),
                group = group,
                appearance = appearance,
                onClick = onLeadingClick,
                contentModifier = Modifier.padding(leadingContentPadding),
                horizontalArrangement = Arrangement.spacedBy(size.iconLabelSpacing),
                content = leadingContent,
            )
            SplitSide(
                press = state.trailingPress,
                shove = state.trailingShove,
                widthDelta = { state.trade(growthPx).sizes[1] },
                scaleReferenceWidth = { state.scaleReferenceWidth },
                size = size,
                restCorners = GlassCorners(topStart = trailingInner, topEnd = full, bottomEnd = full, bottomStart = trailingInner),
                tint = trailingTint.withTint(tintAlpha),
                contentColor = trailingContent,
                border = border,
                mergeRadius = seamMerge(1),
                group = group,
                appearance = appearance,
                onClick = { onCheckedChange(!checked) },
                contentModifier = Modifier
                    .padding(trailingContentPadding)
                    .semantics {
                        trailingContentDescription?.let { contentDescription = it }
                        stateDescription = trailingStateDescription(checked)
                    },
                horizontalArrangement = Arrangement.spacedBy(size.iconLabelSpacing, Alignment.CenterHorizontally),
            ) {
                trailingContent { state.checked.value }
            }
        },
    ) { measurables, _ ->
        // The sides size themselves (content plus press delta), so a label
        // that animates its width carries the glass with it.
        val leading = measurables[0].measure(Constraints())
        val trailing = measurables[1].measure(Constraints())
        val trade = state.trade(growthPx)
        val leadingRest = leading.width - trade.sizes[0]
        val trailingRest = trailing.width - trade.sizes[1]
        state.scaleReferenceWidth = maxOf(leadingRest, trailingRest)
        val restWidth = leadingRest + gapPx + trailingRest
        val height = size.height.toPx()
        val centerY = height / 2f
        layout(restWidth.roundToInt(), height.roundToInt()) {
            // About the row's center line. The leading start edge and the
            // trailing end edge stay put; presses move the seam.
            leading.placeRelative(0, round(centerY - leading.height / 2f).toInt())
            val trailingX = leading.width + gapPx + trade.gaps[0]
            trailing.placeRelative(round(trailingX).toInt(), round(centerY - trailing.height / 2f).toInt())
        }
    }
}

/** The glass tint for a container color: its own alpha (clear stays clear) scaled by [tintAlpha]. */
private fun Color.withTint(tintAlpha: Float) = copy(alpha = alpha * tintAlpha)

/**
 * One side of the split button. Its glass hugs its content, which reports its
 * own width plus [widthDelta] (the press trade) and the size's height,
 * scaled up by its own press at the factor [scaleReferenceWidth] sets. So content that animates its width
 * (a label changing) carries the glass along.
 */
@Composable
private fun GlassScope.SplitSide(
    press: Animatable<Float, *>,
    shove: Animatable<Float, *>,
    widthDelta: () -> Float,
    scaleReferenceWidth: () -> Float,
    size: GlassSplitButtonSize,
    restCorners: GlassCorners,
    tint: Color,
    contentColor: Color,
    border: BorderStroke?,
    mergeRadius: Dp,
    group: GlassGroup,
    appearance: GlassAppearance,
    onClick: () -> Unit,
    contentModifier: Modifier,
    horizontalArrangement: Arrangement.Horizontal,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    PressSpring(
        interactionSource = interactionSource,
        press = press,
        spatialSpec = GlassSplitButtonDefaults.MotionScheme.slowSpatialSpec(),
        shove = shove,
        shoveSpec = spring(GlassSplitButtonDefaults.ShoveDamping, GlassSplitButtonDefaults.ShoveStiffness),
    )
    val squish by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = GlassSplitButtonDefaults.MotionScheme.fastSpatialSpec(),
    )
    val corners = restCorners.lerpTo(GlassCorners(size.pressedCorner), squish)

    Box(
        modifier = Modifier
            .glass(
                corners = corners,
                tint = tint,
                group = group,
                appearance = appearance,
                mergeRadius = mergeRadius,
            )
            // After .glass, so the outline draws on the glass and follows its shape.
            .then(
                if (border != null) {
                    Modifier.border(
                        border,
                        RoundedCornerShape(
                            corners.topStart.coerceAtLeast(0.dp),
                            corners.topEnd.coerceAtLeast(0.dp),
                            corners.bottomEnd.coerceAtLeast(0.dp),
                            corners.bottomStart.coerceAtLeast(0.dp),
                        ),
                    )
                } else {
                    Modifier
                },
            )
            // No ripple: the squish, growth and seam fusing are the indication.
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        CompositionLocalProvider(
            LocalContentColor provides contentColor,
            LocalTextStyle provides GlassSplitButtonDefaults.labelStyle(size),
        ) {
            Row(
                modifier = Modifier
                    .layout { measurable, _ ->
                        val placeable = measurable.measure(Constraints())
                        val natural = placeable.width.toFloat().coerceAtLeast(1f)
                        val w = (natural + widthDelta()).coerceAtLeast(0f)
                        // The shared factor, so both sides press equally tall.
                        // Falls back to its own width before the first layout.
                        val reference = scaleReferenceWidth().takeIf { it > 0f } ?: natural
                        val scale = 1f + press.value.coerceAtLeast(0f) * size.pressGrowth.toPx() / reference
                        val h = size.height.toPx() * scale
                        layout(w.roundToInt(), h.roundToInt()) {
                            // Centered, spilling past the glass when the
                            // other side's press squeezes it.
                            placeable.place(((w - placeable.width) / 2f).roundToInt(), ((h - placeable.height) / 2f).roundToInt())
                        }
                    }
                    .then(contentModifier),
                horizontalArrangement = horizontalArrangement,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
        }
    }
}

private fun GlassCorners.lerpTo(other: GlassCorners, t: Float) = GlassCorners(
    topStart = lerp(topStart, other.topStart, t),
    topEnd = lerp(topEnd, other.topEnd, t),
    bottomEnd = lerp(bottomEnd, other.bottomEnd, t),
    bottomStart = lerp(bottomStart, other.bottomStart, t),
)
