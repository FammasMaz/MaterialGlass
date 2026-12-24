package dev.supergooey.materialglass.glass

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Whatever scrolls behind the glass, what is on it stays readable, and it stays see-through. */
class GlassTintTest {
    private val schemes = mapOf("light" to lightColorScheme(), "dark" to darkColorScheme())

    @Test
    fun iconsAndTextStayReadable() {
        for ((name, s) in schemes) {
            val behind = GlassWorstColours + s.surface + s.onSurface
            val pairs = listOf(
                Triple(s.primaryContainer, s.onPrimaryContainer, GLASS_ICON_CONTRAST),
                Triple(s.primary, s.onPrimary, GLASS_ICON_CONTRAST),
                Triple(s.tertiaryContainer, s.onTertiaryContainer, GLASS_ICON_CONTRAST),
                Triple(s.surfaceContainerHigh, s.onSurfaceVariant, GLASS_TEXT_CONTRAST),
            )
            for ((container, content, minimum) in pairs) {
                val tint = glassTint(container, content, behind, minimum)
                val worst = behind.minOf { contrastRatio(content, tint.compositeOver(glassPage(it, container))) }
                assertTrue("$name $container: contrast $worst", worst >= minimum)
                assertTrue("$name $container: see-through", tint.alpha < 1f)
            }
        }
    }

    @Test
    fun textStaysReadableOnSheetsAndDialogs() {
        for ((name, s) in schemes) for (solid in listOf(s.surfaceContainerLow, s.surfaceContainerHigh)) {
            val tint = glassWindowTint(solid, s.surface)
            val worst = listOf(Color.White, Color.Black).minOf {
                val page = Color.Black.copy(alpha = GLASS_WINDOW_DIM).compositeOver(it)
                contrastRatio(s.onSurfaceVariant, tint.compositeOver(page))
            }
            assertTrue("$name: contrast $worst", worst >= GLASS_TEXT_CONTRAST)
        }
    }

    @Test
    fun aColorThatCannotBeReadThroughGlassStaysSolid() {
        val grey = Color(0xFF767676)
        assertEquals(grey, glassTint(grey, Color.White, listOf(Color.White), minContrast = 4.5))
    }

    @Test
    fun anEdgeIsDrawnInFourStripsUnlessTheyWouldMeet() {
        val corners = GlassCornerRadii(40f, 40f, 12f, 12f)
        val size = Size(600f, 9000f)
        val parts = edgeParts(size, corners, bevel = 30f)!!
        val drawn = parts.sumOf { (it.width * it.height).toDouble() }
        assertTrue("a tall card is mostly not edge: $drawn", drawn < 0.15 * size.width * size.height)
        for (x in listOf(0f, 15f, 585f, 599f)) for (y in listOf(0f, 15f, 4500f, 8985f, 8999f)) {
            assertEquals("($x, $y) once", 1, parts.count { it.contains(Offset(x, y)) })
        }
        assertNull(edgeParts(Size(200f, 60f), corners, bevel = 30f))
    }
}
