package dev.supergooey.liquidklass.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import dev.supergooey.liquidklass.glass.GlassAppearance
import dev.supergooey.liquidklass.glass.GlassCorners
import dev.supergooey.liquidklass.glass.GlassScope

/**
 * M3 Expressive's icon button widths (`IconButton{XSmall…XLarge}Tokens`):
 * a circle at [Default], a pill either side of it.
 */
enum class GlassIconButtonWidth { Narrow, Default, Wide }

/** M3's icon button container widths, by size and [GlassIconButtonWidth]. */
fun GlassSplitButtonSize.iconButtonWidth(width: GlassIconButtonWidth): Dp = when (width) {
    GlassIconButtonWidth.Default -> height
    GlassIconButtonWidth.Narrow -> when (this) {
        GlassSplitButtonSize.ExtraSmall -> 28.dp
        GlassSplitButtonSize.Small -> 32.dp
        GlassSplitButtonSize.Medium -> 48.dp
        GlassSplitButtonSize.Large -> 64.dp
        GlassSplitButtonSize.ExtraLarge -> 104.dp
    }
    GlassIconButtonWidth.Wide -> when (this) {
        GlassSplitButtonSize.ExtraSmall -> 40.dp
        GlassSplitButtonSize.Small -> 52.dp
        GlassSplitButtonSize.Medium -> 72.dp
        GlassSplitButtonSize.Large -> 128.dp
        GlassSplitButtonSize.ExtraLarge -> 184.dp
    }
}

/**
 * M3's icon button icon sizes. A little bigger than the split button's
 * leading icon at Small and Medium: the icon is the whole button here.
 */
val GlassSplitButtonSize.iconButtonIconSize: Dp
    get() = when (this) {
        GlassSplitButtonSize.ExtraSmall -> 20.dp
        GlassSplitButtonSize.Small -> 24.dp
        GlassSplitButtonSize.Medium -> 24.dp
        GlassSplitButtonSize.Large -> 32.dp
        GlassSplitButtonSize.ExtraLarge -> 40.dp
    }

/**
 * A glass M3 Expressive icon button that sits next to the split button and
 * button group: the same heights ([GlassSplitButtonSize]), glass, tint and
 * calm springs, so a row of them reads as one family. Fully round: a circle
 * at the default width, a pill when [width] is narrow or wide.
 *
 * Pressed, it presses like every glass piece ([PressShape]): squishes to the
 * size's pressed corner and scales up about its center. It has no neighbors
 * to take room from, so the growth is drawn, not laid out, and never moves
 * anything around it.
 */
@Composable
fun GlassScope.GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: GlassSplitButtonSize = GlassSplitButtonSize.Medium,
    width: GlassIconButtonWidth = GlassIconButtonWidth.Default,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    tintAlpha: Float = GlassSplitButtonDefaults.TintAlpha,
    appearance: GlassAppearance = GlassSplitButtonDefaults.appearance(size),
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val press = remember { Animatable(0f) }
    PressSpring(interactionSource, press, GlassSplitButtonDefaults.MotionScheme.slowSpatialSpec())
    val squish by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = GlassSplitButtonDefaults.MotionScheme.fastSpatialSpec(),
    )

    val scale = PressShape.scale(press.value)
    // The glass scales its radii along with its size, so undo that here to
    // land on exactly the pressed corner.
    val corner = lerp(size.height / 2, PressShape.corner(size.height), squish) / scale

    Box(
        modifier = modifier
            .size(DpSize(size.iconButtonWidth(width), size.height))
            .glass(
                corners = GlassCorners(corner),
                tint = containerColor.withTint(tintAlpha),
                scale = scale,
                appearance = appearance,
            )
            // No ripple: the glass's own press response is the indication.
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Box(
                modifier = Modifier
                    .size(size.iconButtonIconSize)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
                contentAlignment = Alignment.Center,
            ) {
                content()
            }
        }
    }
}
