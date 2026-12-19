package dev.supergooey.liquidklass.playground

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.materialkolor.PaletteStyle
import dev.supergooey.liquidklass.ui.theme.LiquidKlassTheme

/**
 * The playground's color settings, shared by every component page and the
 * lineup, so a palette you dial in on one carries over to the rest. Kept for
 * as long as the app's process lives.
 */
internal object PlaygroundColors {
    var dark by mutableStateOf(true)

    /** Null seeds from the wallpaper. */
    var seed by mutableStateOf<Color?>(Color(0xFF4285F4))
    var style by mutableStateOf(PaletteStyle.TonalSpot)
}

/**
 * Material's ways of building a scheme from one seed, calmest first. Tonal
 * spot is what Android runs on the wallpaper.
 */
internal val PaletteStyles = listOf(
    PaletteStyle.Monochrome,
    PaletteStyle.Neutral,
    PaletteStyle.TonalSpot,
    PaletteStyle.Content,
    PaletteStyle.Fidelity,
    PaletteStyle.Vibrant,
    PaletteStyle.Expressive,
    PaletteStyle.Rainbow,
    PaletteStyle.FruitSalad,
)

internal val PaletteStyle.label: String
    get() = when (this) {
        PaletteStyle.TonalSpot -> "Tonal spot"
        PaletteStyle.FruitSalad -> "Fruit salad"
        else -> name
    }

internal val PaletteStyle.description: String
    get() = when (this) {
        PaletteStyle.Monochrome -> "Grayscale. The seed is ignored."
        PaletteStyle.Neutral -> "Near-grayscale, a hint of the seed."
        PaletteStyle.TonalSpot -> "Material You's default: calm, secondary and tertiary close to primary."
        PaletteStyle.Content -> "Primary is the seed itself; the rest follow its hue."
        PaletteStyle.Fidelity -> "Like Content, keeping the seed's chroma in the containers too."
        PaletteStyle.Vibrant -> "Higher chroma, hues pushed a little apart."
        PaletteStyle.Expressive -> "Hues rotated well away from the seed: playful accents."
        PaletteStyle.Rainbow -> "Colorful accents over neutral surfaces."
        PaletteStyle.FruitSalad -> "Primary and secondary rotated off the seed: loud and fruity."
    }

/**
 * [PlaygroundColors] as a theme. Always built from a seed, so changing any
 * setting animates every color role rather than swapping the scheme and
 * resetting the content: with no seed picked, it seeds from the wallpaper's
 * primary, which in Tonal spot comes out nearly identical to the system's own
 * wallpaper scheme.
 */
@Composable
internal fun PlaygroundTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val wallpaperSeed = remember(context) { dynamicLightColorScheme(context).primary }
    LiquidKlassTheme(
        darkTheme = PlaygroundColors.dark,
        seedColor = PlaygroundColors.seed ?: wallpaperSeed,
        paletteStyle = PlaygroundColors.style,
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface, content = content)
    }
}

/** Which family of color roles a component takes its tint from. */
internal enum class ColorRole { Primary, Secondary, Tertiary }

/**
 * The components' color rule, for [role]: [container] tints the resting
 * glass with [onContainer] on it, and [accent] (with [onAccent]) marks the
 * active piece, like a checked button or an open FAB.
 */
internal class RoleColors(val container: Color, val onContainer: Color, val accent: Color, val onAccent: Color)

@Composable
internal fun ColorRole.colors(): RoleColors = with(MaterialTheme.colorScheme) {
    when (this@colors) {
        ColorRole.Primary -> RoleColors(primaryContainer, onPrimaryContainer, primary, onPrimary)
        ColorRole.Secondary -> RoleColors(secondaryContainer, onSecondaryContainer, secondary, onSecondary)
        ColorRole.Tertiary -> RoleColors(tertiaryContainer, onTertiaryContainer, tertiary, onTertiary)
    }
}
