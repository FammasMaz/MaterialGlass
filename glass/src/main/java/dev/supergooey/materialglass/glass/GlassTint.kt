package dev.supergooey.materialglass.glass

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

/** Contrast a glyph needs on its glass, whatever is behind it. */
const val GLASS_ICON_CONTRAST = 3.0

/** Contrast text needs on its glass. */
const val GLASS_TEXT_CONTRAST = 4.5

/** How much of the page's brightness is left behind glass. */
internal const val GLASS_SQUEEZE = 0.4f

/** How much stronger the page's colours get behind glass. */
internal const val GLASS_SATURATION = 1.4f

private fun luma(color: Color): Float = 0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue

/** A colour of the page as glass tinted with [container] shows it, before the tint: settle() in the shader. */
internal fun glassPage(seen: Color, container: Color): Color {
    val y = luma(seen)
    val level = luma(container).let { it + (y - it) * GLASS_SQUEEZE }
    fun channel(value: Float) = (level + (value - y) * GLASS_SATURATION).coerceIn(0f, 1f)
    return Color(channel(seen.red), channel(seen.green), channel(seen.blue))
}

/**
 * The design's tint is half [container]; text and icons keep [minContrast] over anything in [behind],
 * so some colours need a denser tint.
 */
fun glassTint(container: Color, content: Color, behind: List<Color>, minContrast: Double): Color {
    var alpha = GLASS_TINT_ALPHA
    while (alpha < 1f) {
        val tint = container.copy(alpha = alpha)
        if (behind.all { contrastRatio(content, tint.compositeOver(glassPage(it, container))) >= minContrast }) return tint
        alpha += 0.05f
    }
    return container
}

private const val GLASS_TINT_ALPHA = 0.5f

/** A picture in a chat can put any colour behind the glass. */
val GlassWorstColours = listOf(
    Color.White, Color.Black, Color.Red, Color.Green, Color.Blue, Color.Yellow, Color.Cyan, Color.Magenta
)

/** [glassTint] over anything this page can show. */
@Composable
fun rememberGlassTint(container: Color, content: Color, minContrast: Double = GLASS_ICON_CONTRAST): Color {
    val scheme = MaterialTheme.colorScheme
    return remember(container, content, minContrast, scheme.surface, scheme.onSurface) {
        glassTint(container, content, GlassWorstColours + scheme.surface + scheme.onSurface, minContrast)
    }
}
