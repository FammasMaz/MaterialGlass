package dev.supergooey.materialglass.glass

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Whether [GlassHost] and everything in it draws glass. Turn it off for people who
 * asked for less transparency: controls then find no [glassScope] and can draw solid.
 */
val LocalGlassControls = staticCompositionLocalOf { true }
