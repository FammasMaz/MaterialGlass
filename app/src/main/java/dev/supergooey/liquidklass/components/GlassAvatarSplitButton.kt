package dev.supergooey.liquidklass.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.supergooey.liquidklass.glass.GlassAppearance
import dev.supergooey.liquidklass.glass.GlassCorners
import dev.supergooey.liquidklass.glass.GlassGroup
import dev.supergooey.liquidklass.glass.GlassScope
import kotlin.math.round
import kotlin.math.roundToInt

/**
 * An account button shaped like a [GlassSplitButton]: one pill split in two,
 * the user's photo on the leading half and a glass overflow button on the
 * trailing half.
 *
 * The photo fills its whole side, edge to edge, in the split button's
 * leading shape (round outside, the size's small inner corner at the seam).
 * There's no glass under it. The trailing side is the split button's
 * trailing shape around M3's more icon, a plain action (no checked state).
 * Pressing either side squishes it into [PressShape]'s rect and grows it,
 * taking the room from the other side on the split button's calm springs.
 * The seam never blobs, since only one side is glass.
 *
 * @param avatarWidth the photo side's width at rest. Wider than the height
 * reads as a face rather than a pill.
 */
@Composable
fun GlassScope.GlassAvatarSplitButton(
    avatar: Painter,
    avatarContentDescription: String?,
    onAvatarClick: () -> Unit,
    onTrailingClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: GlassSplitButtonSize = GlassSplitButtonSize.Medium,
    avatarWidth: Dp = size.height * 1.3f,
    trailingContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    trailingContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    appearance: GlassAppearance = GlassSplitButtonDefaults.appearance(size),
    gap: Dp = GlassSplitButtonDefaults.Gap,
    tintAlpha: Float = GlassSplitButtonDefaults.TintAlpha,
    trailingContentPadding: PaddingValues = GlassSplitButtonDefaults.trailingContentPadding(size),
    trailingContentDescription: String? = "More options",
    trailingIcon: @Composable () -> Unit = { Icon(Icons.Filled.MoreVert, contentDescription = null) },
) {
    val group = remember { GlassGroup(mergeRadius = 0.dp) }
    val state = remember { GlassSplitButtonState() }

    Layout(
        modifier = modifier,
        content = {
            AvatarSide(
                avatar = avatar,
                contentDescription = avatarContentDescription,
                onClick = onAvatarClick,
                press = state.leadingPress,
                shove = state.leadingShove,
                widthDelta = { state.trade().sizes[0] },
                width = avatarWidth,
                size = size,
            )
            SplitSide(
                press = state.trailingPress,
                shove = state.trailingShove,
                widthDelta = { state.trade().sizes[1] },
                size = size,
                restCorners = GlassCorners(
                    topStart = size.innerCorner,
                    topEnd = size.height / 2,
                    bottomEnd = size.height / 2,
                    bottomStart = size.innerCorner,
                ),
                tint = trailingContainerColor.withTint(tintAlpha),
                contentColor = trailingContentColor,
                border = null,
                mergeRadius = 0.dp,
                group = group,
                appearance = appearance,
                onClick = onTrailingClick,
                contentModifier = Modifier
                    .padding(trailingContentPadding)
                    .semantics { trailingContentDescription?.let { contentDescription = it } },
                horizontalArrangement = Arrangement.Center,
            ) {
                Box(Modifier.size(size.trailingIconSize), contentAlignment = Alignment.Center) {
                    trailingIcon()
                }
            }
        },
    ) { measurables, _ ->
        val leading = measurables[0].measure(Constraints())
        val trailing = measurables[1].measure(Constraints())
        val trade = state.trade()
        val leadingRest = leading.width - trade.sizes[0]
        val trailingRest = trailing.width - trade.sizes[1]
        state.restWidths[0] = leadingRest
        state.restWidths[1] = trailingRest
        val gapPx = gap.toPx()
        val height = size.height.toPx()
        val centerY = height / 2f
        layout((leadingRest + gapPx + trailingRest).roundToInt(), height.roundToInt()) {
            // About the row's center line. The outer edges stay put;
            // presses move the seam.
            leading.placeRelative(0, round(centerY - leading.height / 2f).toInt())
            val trailingX = leading.width + gapPx + trade.gaps[0]
            trailing.placeRelative(round(trailingX).toInt(), round(centerY - trailing.height / 2f).toInt())
        }
    }
}

/**
 * The photo side: sized like a split button side ([width] plus the press
 * trade, the size's height scaled by its own press) and clipped to the
 * leading shape, squishing into the pressed corner like the glass does.
 */
@Composable
private fun AvatarSide(
    avatar: Painter,
    contentDescription: String?,
    onClick: () -> Unit,
    press: Animatable<Float, *>,
    shove: Animatable<Float, *>,
    widthDelta: () -> Float,
    width: Dp,
    size: GlassSplitButtonSize,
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
    val full = size.height / 2
    val corners = GlassCorners(topStart = full, topEnd = size.innerCorner, bottomEnd = size.innerCorner, bottomStart = full)
        .lerpTo(GlassCorners(PressShape.corner(size.height)), squish)

    Box(
        modifier = Modifier
            .layout { measurable, _ ->
                val w = (width.toPx() + widthDelta()).coerceAtLeast(0f).roundToInt()
                val h = (size.height.toPx() * PressShape.scale(press.value)).roundToInt()
                val placeable = measurable.measure(Constraints.fixed(w, h))
                layout(w, h) { placeable.place(0, 0) }
            }
            .clip(
                RoundedCornerShape(
                    corners.topStart.coerceAtLeast(0.dp),
                    corners.topEnd.coerceAtLeast(0.dp),
                    corners.bottomEnd.coerceAtLeast(0.dp),
                    corners.bottomStart.coerceAtLeast(0.dp),
                ),
            )
            // No ripple: the squish and growth are the indication.
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription?.let { this.contentDescription = it } },
    ) {
        Image(
            painter = avatar,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
