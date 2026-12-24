package dev.supergooey.materialglass.glass

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize

internal data class GlassElement(
    val scope: GlassScopeImpl,
    val corners: GlassCorners,
    val tint: Color,
    val group: GlassGroup?,
    val scale: Float,
    val appearance: GlassAppearance?,
    val mergeRadius: Dp,
    val wave: GlassWave?,
    val glow: GlassGlow?,
) : ModifierNodeElement<GlassElementNode>() {
    override fun create() = GlassElementNode(scope, corners, tint, group, scale, appearance, mergeRadius, wave, glow)

    override fun update(node: GlassElementNode) =
        node.update(scope, corners, tint, group, scale, appearance, mergeRadius, wave, glow)
}

/**
 * One glass element. Draws nothing in place: it records its content into
 * [contentLayer] and tracks its [coordinates], and the scope's
 * [GlassScopeNode] draws the glass and then that layer in its overlay. Because
 * nothing is drawn in place, the scope's backdrop capture never contains this
 * element, so its glass can't end up refracting itself.
 */
internal class GlassElementNode(
    scope: GlassScopeImpl,
    corners: GlassCorners,
    tint: Color,
    group: GlassGroup?,
    scale: Float,
    appearance: GlassAppearance?,
    mergeRadius: Dp,
    wave: GlassWave?,
    glow: GlassGlow?,
) : Modifier.Node(),
    DrawModifierNode,
    GlobalPositionAwareModifierNode,
    CompositionLocalConsumerModifierNode {

    var scope: GlassScopeImpl = scope
        private set
    var corners: GlassCorners = corners
        private set
    var tint: Color = tint
        private set
    var group: GlassGroup? = group
        private set
    var scale: Float = scale
        private set
    var appearance: GlassAppearance? = appearance
        private set
    var mergeRadius: Dp = mergeRadius
        private set
    var wave: GlassWave? = wave
        private set
    var glow: GlassGlow? = glow
        private set

    var coordinates: LayoutCoordinates? = null
        private set
    var contentLayer: GraphicsLayer? = null
        private set
    private var placed: Offset? = null
    private var placedSize = IntSize.Zero

    override fun onAttach() {
        scope.register(this)
    }

    override fun onDetach() {
        scope.unregister(this)
        coordinates = null
        contentLayer?.let { currentValueOf(LocalGraphicsContext).releaseGraphicsLayer(it) }
        contentLayer = null
    }

    fun update(
        scope: GlassScopeImpl,
        corners: GlassCorners,
        tint: Color,
        group: GlassGroup?,
        scale: Float,
        appearance: GlassAppearance?,
        mergeRadius: Dp,
        wave: GlassWave?,
        glow: GlassGlow?,
    ) {
        if (scope !== this.scope) {
            this.scope.unregister(this)
            this.scope = scope
            scope.register(this)
        }
        this.corners = corners
        this.tint = tint
        this.group = group
        this.scale = scale
        this.appearance = appearance
        this.mergeRadius = mergeRadius
        this.wave = wave
        this.glow = glow
        // Appearance-only changes (e.g. an animated scale) don't move the
        // node, so onGloballyPositioned won't redraw the overlay for them.
        scope.invalidate()
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        this.coordinates = coordinates
        if (scope.flat) {
            // Scrolling the list moves the scope along: nothing to draw again.
            val place = scope.coordinates?.takeIf { it.isAttached }?.localPositionOf(coordinates, Offset.Zero)
            if (place != null && place == placed && coordinates.size == placedSize) return
            placed = place
            placedSize = coordinates.size
        }
        scope.invalidate()
    }

    /**
     * Before Android 13 there are no runtime shaders to make glass with: a solid piece of the same
     * shape and size, drawn in place, that presses and shrinks alike but does not merge.
     */
    private fun ContentDrawScope.drawSolid() {
        val coordinates = coordinates?.takeIf { it.isAttached }
        val shrink = if (coordinates == null) 1f else {
            val root = coordinates.findRootCoordinates()
            glassShrink(root, root.localPositionOf(coordinates, center)).scale
        }
        if (shrink <= 0f) return
        val radii = corners.resolve(layoutDirection) { it.toPx() }
        fun corner(radius: Float) = CornerRadius(radius.coerceIn(0f, size.minDimension / 2f))
        val shape = Path().apply {
            addRoundRect(
                RoundRect(
                    size.toRect(), corner(radii.topLeft), corner(radii.topRight), corner(radii.bottomRight), corner(radii.bottomLeft)
                )
            )
        }
        val color = if (tint.alpha > 0f) tint.copy(alpha = 1f) else Color.White.copy(alpha = 0.3f)
        val pressed = scale
        scale(shrink) {
            scale(pressed) { drawPath(shape, color) }
            this@drawSolid.drawContent()
        }
    }

    override fun ContentDrawScope.draw() {
        if (!GlassSupported) {
            drawSolid()
            return
        }
        if (scope.flat) {
            drawContent()
            return
        }
        val layer = contentLayer
            ?: currentValueOf(LocalGraphicsContext).createGraphicsLayer().also { contentLayer = it }
        // Recorded, not drawn: the scope draws it above the glass. Later
        // re-records (ripples, etc.) reach the overlay without redrawing it,
        // since the overlay only references this layer.
        layer.record { this@draw.drawContent() }
    }
}
