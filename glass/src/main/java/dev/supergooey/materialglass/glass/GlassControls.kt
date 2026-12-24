package dev.supergooey.materialglass.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** How bright the light under a finger is. */
internal const val GLASS_GLOW = 0.3f

/**
 * A round glass button. It has no ripple: pressed, it squishes into a rounded square, grows a
 * little, like every glass piece ([PressShape]), and lights up under the finger. [cornerRadius] is the resting corner, so a state can
 * be a shape. With a [wave] it rests as that round shape instead ([GlassWaves]).
 */
@Composable
fun GlassScope.GlassButton(
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 48.dp,
    cornerRadius: Dp = size / 2,
    group: GlassGroup? = null,
    appearance: GlassAppearance = GlassAppearance().sizedFor(size),
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    minContrast: Double = GLASS_ICON_CONTRAST,
    wave: GlassWave? = null,
    minTint: Float = 0f,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val press = remember { Animatable(0f) }
    PressSpring(interactionSource, press, spring(dampingRatio = 0.8f, stiffness = 200f))
    val corner by animateDpAsState(
        // A keyboard's focus shows as the pressed shape: there is no other focus mark on glass.
        targetValue = if (pressed || focused) PressShape.corner(size) else cornerRadius,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 800f),
        label = "glassButtonCorner"
    )
    val tint by animateColorAsState(
        targetValue = rememberGlassTint(containerColor, contentColor, minContrast)
            .let { it.copy(alpha = it.alpha.coerceAtLeast(minTint)) },
        animationSpec = GlassColorSpring,
        label = "glassButtonTint"
    )
    val glyph by animateColorAsState(contentColor, GlassColorSpring, label = "glassButtonContent")
    val scale = PressShape.scale(press.value)
    val glow = rememberGlassGlow(interactionSource) { press.value }
    val shown = rememberGlassWave(wave, flat = pressed || focused)

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = size, minHeight = size)
            .glass(
                // The glass scales its corners with its size; this lands on exactly the wanted corner.
                cornerRadius = corner.coerceAtLeast(0.dp) / scale,
                tint = tint,
                group = group,
                scale = scale,
                appearance = appearance,
                wave = shown,
                glow = glow
            )
            .combinedClickable(
                enabled = enabled,
                role = Role.Button,
                onLongClickLabel = onLongClickLabel,
                onLongClick = onLongClick,
                // Left to the app, whose user may have turned haptics off.
                hapticFeedbackEnabled = false,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides glyph) { content() }
    }
}

private val GlassColorSpring = spring<Color>(dampingRatio = 1f, stiffness = 1600f)

/** Light where the finger went down, as strong as the [press]. */
@Composable
fun rememberGlassGlow(interactionSource: InteractionSource, press: () -> Float): GlassGlow? {
    var at by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { if (it is PressInteraction.Press) at = it.pressPosition }
    }
    val strength = press().coerceIn(0f, 1f) * GLASS_GLOW
    return if (strength > 0.01f) GlassGlow(at, strength) else null
}

/** The [wave] as it shows now; it goes flat before it turns into another one, or while [flat]. */
@Composable
private fun rememberGlassWave(wave: GlassWave?, flat: Boolean): GlassWave? {
    var shown by remember { mutableStateOf(wave) }
    val amount = remember { Animatable(if (wave == null || flat) 0f else 1f) }
    LaunchedEffect(wave, flat) {
        val morph = spring<Float>(dampingRatio = 0.7f, stiffness = 800f)
        if (shown != wave) {
            amount.animateTo(0f, morph)
            shown = wave
        }
        amount.animateTo(if (wave == null || flat) 0f else 1f, morph)
    }
    return shown?.copy(amount = amount.value)
}

/** A glass pill that opens a menu. Its corners tighten while the menu is open. */
@Composable
fun GlassScope.GlassMenuChip(
    text: String,
    expanded: Boolean,
    enabled: Boolean,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null
) = GlassButton(
    onClick = onClick,
    onLongClick = onLongClick,
    enabled = enabled,
    containerColor = containerColor,
    contentColor = contentColor,
    size = 40.dp,
    cornerRadius = if (expanded) 12.dp else 20.dp,
    minContrast = GLASS_TEXT_CONTRAST,
    modifier = modifier.minimumInteractiveComponentSize()
) {
    Row(
        modifier = Modifier
            .animateContentSize(spring(dampingRatio = 0.8f, stiffness = 450f))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
            contentDescription = if (expanded) "Collapse" else "Expand",
            modifier = Modifier.size(18.dp)
        )
    }
}
