package dev.supergooey.liquidklass.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.materialkolor.DynamicMaterialExpressiveTheme
import com.materialkolor.PaletteStyle

/**
 * The app's blue: the seed every scene starts on unless its colors come from
 * somewhere else (art, wallpaper). Picked on the phone.
 */
val SeedBlue = Color(0xFF3F6FD8)

/**
 * @param seedColor builds the color scheme from this color, in
 * [paletteStyle]. Null uses the wallpaper's dynamic colors. With a seed, changing it or
 * [darkTheme] animates every color role to the new scheme.
 * @param paletteStyle how the scheme is built from [seedColor]. TonalSpot,
 * the default, is what Android runs on the wallpaper: calm, with secondary
 * and tertiary close to primary. Expressive moves their hues further apart.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LiquidKlassTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    seedColor: Color? = null,
    paletteStyle: PaletteStyle = PaletteStyle.TonalSpot,
    content: @Composable () -> Unit
) {
    if (seedColor != null) {
        // Material Kolor's theme builds the same scheme and, with `animate`,
        // tweens every color role when the seed or dark mode changes.
        DynamicMaterialExpressiveTheme(
            seedColor = seedColor,
            isDark = darkTheme,
            style = paletteStyle,
            motionScheme = MotionScheme.expressive(),
            typography = Typography,
            animate = true,
            content = content,
        )
    } else {
        val context = LocalContext.current
        MaterialExpressiveTheme(
            colorScheme = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context),
            motionScheme = MotionScheme.expressive(),
            typography = Typography,
            content = content,
        )
    }
}
