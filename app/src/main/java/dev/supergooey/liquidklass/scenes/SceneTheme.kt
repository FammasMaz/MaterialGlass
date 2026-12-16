package dev.supergooey.liquidklass.scenes

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** Theme seeds the scenes' palette buttons cycle through. */
internal val ThemeSeeds = listOf(
    Color(0xFF8E4EC6), // Lavender
    Color(0xFF3F6FD8), // Blue
    Color(0xFF1F9E94), // Teal
    Color(0xFF4CAF50), // Green
    Color(0xFFE0A030), // Amber
    Color(0xFFD8467E), // Pink
)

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
