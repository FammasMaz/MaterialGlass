package dev.supergooey.materialglass.glass

import android.graphics.Bitmap
import android.graphics.Color.blue
import android.graphics.Color.green
import android.graphics.Color.red
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.supergooey.materialglass.components.GlassDropdownMenu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GlassTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** Glass draws above its page, so a menu and a scrolling list must not find the page's glass. */
    @Test
    fun menusAndListsDoNotFindTheGlassOfThePage() {
        var onPage: GlassScope? = null
        var inMenu: GlassScope? = null
        var inList: GlassScope? = null
        var inItsOwn: GlassScope? = null
        var menuShown = false
        compose.setContent {
            GlassScope(Modifier.fillMaxSize()) {
                onPage = glassScope()
                NoGlass {
                    inList = glassScope()
                    InlineGlass { inItsOwn = glassScope() }
                }
                Popup {
                    inMenu = glassScope()
                    menuShown = true
                }
            }
        }
        compose.runOnIdle {
            assertNotNull(onPage)
            assertTrue(menuShown)
            assertNull(inList)
            assertNotNull("buttons that scroll with the list bring their own", inItsOwn)
            assertNull(inMenu)
        }
    }

    /** A clover has four leaves, with the page showing between them. */
    @Test
    fun aCloverIsMadeOfGlassAndTakesTaps() {
        assumeTrue(GlassSupported)
        var taps = 0
        compose.setContent {
            GlassScope(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
                    GlassButton(
                        onClick = { taps++ },
                        containerColor = Color(0xFF3050A0),
                        contentColor = Color.White,
                        size = 96.dp,
                        wave = GlassWaves.Clover.copy(angle = 45f),
                        modifier = Modifier.testTag("clover"),
                    ) {}
                }
            }
        }
        val clover = picture(compose.onNodeWithTag("clover"))
        val middle = clover.width / 2
        val out = (middle * 0.96f).toInt()
        val slanted = (out * 0.7071f).toInt()
        fun tinted(x: Int, y: Int) = clover.getPixel(middle + x, middle + y).let { blue(it) - red(it) }
        assertTrue("the page shows between two leaves: ${tinted(out, 0)}", tinted(out, 0) < 15)
        assertTrue("a leaf is tinted: ${tinted(slanted, slanted)}", tinted(slanted, slanted) > 30)
        compose.onNodeWithTag("clover").performClick()
        compose.runOnIdle { assertEquals(1, taps) }
    }

    /** A menu is a window of its own: its glass shows the page it opened over, blurred. */
    @Test
    fun aMenuShowsThePageUnderIt() {
        assumeTrue(GlassSupported)
        var menu = Offset.Zero
        compose.setContent {
            GlassScope(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stripe = 32.dp.toPx()
                        repeat((size.width / stripe).toInt() + 1) { i ->
                            val color = if (i % 2 == 0) Color.Black else Color.White
                            drawRect(color, Offset(i * stripe, 0f), Size(stripe, size.height))
                        }
                    }
                    Box {
                        GlassDropdownMenu(expanded = true, onDismissRequest = {}) {
                            Box(Modifier.size(200.dp, 160.dp).onGloballyPositioned { menu = it.positionOnScreen() })
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val dp = compose.density.density
        fun row(): List<Int> {
            val screen = checkNotNull(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot())
                .copy(Bitmap.Config.ARGB_8888, false)
            return (30..170).map { green(screen.getPixel((menu.x + it * dp).toInt(), (menu.y + 80 * dp).toInt())) }
        }
        fun List<Int>.pageShowsFaintly() = max() - min() in 5..90
        // Idle is not on screen yet: an emulator can take more than a second for a frame. Nothing here
        // draws again, so a menu that stays solid still fails.
        val end = SystemClock.uptimeMillis() + 10_000
        var row = row()
        while (!row.pageShowsFaintly() && SystemClock.uptimeMillis() < end) {
            Thread.sleep(250)
            row = row()
        }
        assertTrue("the page shows through, faintly: $row", row.pageShowsFaintly())
    }

    /** What scrolls keeps its own color and gets a glass edge, brightest at the top left and the bottom right. */
    @Test
    fun aCardGetsAGlassEdgeOnlyWithGlassOn() {
        assumeTrue(GlassSupported)
        var glass by mutableStateOf(true)
        compose.setContent {
            CompositionLocalProvider(LocalGlassControls provides glass) {
                Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
                    val shape = RoundedCornerShape(24.dp)
                    Box(
                        Modifier.testTag("card").size(200.dp, 120.dp).glassSheen(shape).background(Color(0xFF808080), shape)
                    )
                }
            }
        }
        fun edgeAndMiddle(): Pair<Int, Int> {
            val card = picture(compose.onNodeWithTag("card"))
            return (0 until card.height / 2).maxOf { green(card.getPixel(it, it)) } to
                green(card.getPixel(card.width / 2, card.height / 2))
        }
        val (edge, middle) = edgeAndMiddle()
        assertTrue("an edge brighter than the card: $edge, $middle", edge > middle + 15)
        assertEquals("the card keeps its color", 128, middle)
        glass = false
        compose.waitForIdle()
        assertEquals("no edge with glass off", 128 to 128, edgeAndMiddle())
    }

    /** Before Android 13 a piece is its tint made solid, with round corners, and still takes taps. */
    @Test
    fun withoutShadersAPieceIsSolid() {
        assumeFalse(GlassSupported)
        var taps = 0
        compose.setContent {
            GlassScope(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
                    GlassButton(
                        onClick = { taps++ },
                        containerColor = Color(0xFF3050A0),
                        contentColor = Color.White,
                        size = 96.dp,
                        modifier = Modifier.testTag("button"),
                    ) { Text("Go") }
                }
            }
        }
        val button = picture(compose.onNodeWithTag("button"))
        assertEquals("solid", Color(0xFF3050A0), Color(button.getPixel(button.width / 2, button.height / 8)))
        assertEquals("round", Color.White, Color(button.getPixel(1, 1)))
        compose.onNodeWithText("Go").performClick()
        compose.runOnIdle { assertEquals(1, taps) }
    }

    /**
     * The first glass in a process builds its shader, which takes an emulator's software graphics
     * longer than the two seconds a picture waits for its frame.
     */
    private fun picture(node: SemanticsNodeInteraction): Bitmap {
        repeat(3) {
            try {
                return node.captureToImage().asAndroidBitmap()
            } catch (_: ComposeTimeoutException) {
                // Drawn by now, or the next try waits again.
            }
        }
        return node.captureToImage().asAndroidBitmap()
    }
}
