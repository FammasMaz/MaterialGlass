package dev.supergooey.materialglass.glass

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance

/** WCAG contrast (1 to 21) of [foreground] on a solid [background]. */
internal fun contrastRatio(foreground: Color, background: Color): Double {
    val behind = background.luminance() + 0.05
    val seen = foreground.compositeOver(background).luminance() + 0.05
    return maxOf(behind, seen) / minOf(behind, seen)
}
