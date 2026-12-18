package dev.supergooey.liquidklass.reel

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.supergooey.liquidklass.R
import dev.supergooey.liquidklass.glass.GlassAppearance
import dev.supergooey.liquidklass.ui.theme.plex

/**
 * The reel's opening seed: the blue the Components comparison scene uses.
 * Muted in TonalSpot's dark scheme, it's the reel's home palette; the
 * spotlight then takes its seeds from photos.
 */
internal val ReelSeed = Color(0xFF4285F4)

/**
 * Google Sans Flex, fully rounded, for the reel's display type: the bubbly
 * M3 Expressive voice. [width] below 100 condenses it.
 */
private fun roundFlex(weight: Int, opticalSize: Float, width: Float = 100f) = FontFamily(
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight(weight),
        variationSettings = FontVariation.Settings(
            FontVariation.weight(weight),
            FontVariation.width(width),
            FontVariation.Setting("ROND", 100f),
            FontVariation.Setting("opsz", opticalSize),
        ),
    ),
)

private val DisplayFamily = roundFlex(weight = 900, opticalSize = 144f, width = 100f)
private val CondensedFamily = roundFlex(weight = 1000, opticalSize = 144f, width = 62f)

internal fun displayStyle(size: TextUnit) = TextStyle(
    fontFamily = DisplayFamily,
    fontWeight = FontWeight.Black,
    fontSize = size,
    lineHeight = 1.0.em,
    letterSpacing = (-0.02).em,
)

internal fun condensedStyle(size: TextUnit) = TextStyle(
    fontFamily = CondensedFamily,
    fontWeight = FontWeight.Black,
    fontSize = size,
    lineHeight = 0.9.em,
    letterSpacing = 0.em,
)

/** IBM Plex Mono caps: the reel's captions. */
internal val CaptionStyle = TextStyle(
    fontFamily = plex,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    letterSpacing = 0.12.em,
)

/**
 * [this] appearance [t] of the way from flat to glass. At 0 the glass has no
 * height, so it neither refracts nor catches the rim light, and with an
 * opaque tint ([liquidTint]) it draws exactly like a flat M3 container. The
 * same component, the same shader: only the material changes.
 */
internal fun GlassAppearance.liquefied(t: Float) = copy(
    extrusion = extrusion * t,
    strength = strength * t,
    aberration = aberration * t,
    blurRadius = blurRadius * t,
)

/** Tint alpha [t] of the way from opaque (flat) to [glassAlpha]. */
internal fun liquidTint(t: Float, glassAlpha: Float) = lerp(1f, glassAlpha, t)
