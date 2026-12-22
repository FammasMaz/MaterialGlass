package dev.supergooey.liquidklass.scenes

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * The seed and light or dark mode every prototype shares, so a change made
 * in one scene carries into the next one opened: recorded in order, the
 * clips cut together on matching colors. Starts green and light; lives as
 * long as the app's process does. Each scene's own controls (Pinboard's +,
 * Photos' filter and "⋯", the media player's swatches and overflow) write
 * it. A null seed is the wallpaper's.
 */
internal object SharedSceneTheme {
    var seed: Color? by mutableStateOf(SeedGreen)
    var dark: Boolean by mutableStateOf(false)
}

/**
 * The wallpaper's primary, to seed a theme with in place of the wallpaper's
 * own dynamic scheme. In Tonal spot it comes out nearly identical, and
 * always building from a seed means changing to or from it animates every
 * color role instead of swapping the scheme (which also resets the content's
 * state, scroll included).
 */
@Composable
internal fun rememberWallpaperSeed(): Color {
    val context = LocalContext.current
    return remember(context) { dynamicLightColorScheme(context).primary }
}

/**
 * Dark status and nav bar icons on the light theme, light ones on the dark,
 * whatever the system theme. Restores the previous look on leaving the scene.
 */
@Composable
internal fun SystemBarIcons(dark: Boolean) {
    val view = LocalView.current
    val window = (view.context as? Activity)?.window ?: return
    val controller = remember(window, view) { WindowCompat.getInsetsController(window, view) }
    DisposableEffect(controller) {
        val status = controller.isAppearanceLightStatusBars
        val nav = controller.isAppearanceLightNavigationBars
        onDispose {
            controller.isAppearanceLightStatusBars = status
            controller.isAppearanceLightNavigationBars = nav
        }
    }
    SideEffect {
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }
}
