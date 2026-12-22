package dev.supergooey.liquidklass.scenes

import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import dev.supergooey.liquidklass.components.GlassButtonGroup
import dev.supergooey.liquidklass.components.GlassButtonGroupDefaults
import dev.supergooey.liquidklass.components.GlassSplitButtonDefaults
import dev.supergooey.liquidklass.components.GlassSplitButtonSize
import dev.supergooey.liquidklass.glass.GlassScope
import dev.supergooey.liquidklass.ui.theme.LiquidKlassTheme
import dev.supergooey.liquidklass.ui.theme.SeedBlue

/**
 * The zoom stops, and how far each one scales the viewfinder. The "lens"
 * is a 1080p stock clip already cropped to fill a portrait screen, so the
 * scales stay modest: much past 3× and it goes soft.
 */
private val ZoomStops = listOf("0.5×" to 1f, "1×" to 1.35f, "2×" to 1.9f, "5×" to 2.8f)
private const val StartZoom = 1

private val ZoomSize = GlassSplitButtonSize.Small

/** This scene's glass: sharp, so the viewfinder reads through it. */
private val ZoomAppearance = GlassButtonGroupDefaults.appearance(ZoomSize).copy(blurRadius = 1.dp)

private val Modes = listOf("Video", "Photo", "Portrait")
private const val SelectedMode = 1

private val LabelShadow = Shadow(color = Color.Black.copy(alpha = 0.6f), blurRadius = 8f)

private val ShutterSize = 76.dp
private val ShutterRing = 4.dp
private val ShutterGap = 6.dp

/**
 * A camera's viewfinder: a looping video fills the screen as the live view,
 * with a glass zoom button group over it, above the mode labels and the
 * shutter. Picking a zoom stop scales the viewfinder on the same spatial
 * spring the group's selection rides, so the image under the glass moves
 * as the selection does. Dark, in Tonal spot off the app's blue.
 *
 * The video renders into a TextureView so it draws into the GlassScope's
 * backdrop and the glass refracts it.
 */
@OptIn(UnstableApi::class)
@Composable
fun CameraScene() {
    val player = rememberLoopingVideoPlayer()
    var zoom by remember { mutableIntStateOf(StartZoom) }
    val scale by animateFloatAsState(
        targetValue = ZoomStops[zoom].second,
        animationSpec = GlassSplitButtonDefaults.MotionScheme.slowSpatialSpec(),
        label = "Zoom",
    )
    SystemBarIcons(dark = true)

    LiquidKlassTheme(darkTheme = true, seedColor = SeedBlue) {
        GlassScope(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds(),
                ) {
                    ContentFrame(
                        player = player,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            },
                        surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
                        contentScale = ContentScale.Crop,
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(bottom = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    GlassButtonGroup(
                        checked = ZoomStops.indices.map { it == zoom },
                        onCheckedChange = { index, _ -> zoom = index },
                        size = ZoomSize,
                        role = Role.RadioButton,
                        appearance = ZoomAppearance,
                    ) { index ->
                        Text(ZoomStops[index].first, textAlign = TextAlign.Center)
                    }
                    ModeLabels()
                    Shutter()
                }
            }
        }
    }
}

/** The camera modes, Photo picked. Just labels for now. */
@Composable
private fun ModeLabels() {
    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Modes.forEachIndexed { index, mode ->
            val selected = index == SelectedMode
            Text(
                text = mode,
                // A soft shadow keeps them legible over a bright frame.
                style = MaterialTheme.typography.labelLarge.copy(shadow = LabelShadow),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.7f),
            )
        }
    }
}

/** A white ring around a white disc that dips while pressed. Takes no pictures. */
@Composable
private fun Shutter() {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val press by animateFloatAsState(
        targetValue = if (pressed) 0.85f else 1f,
        animationSpec = GlassSplitButtonDefaults.MotionScheme.fastSpatialSpec(),
        label = "Shutter",
    )
    Box(
        modifier = Modifier
            .size(ShutterSize)
            .border(ShutterRing, Color.White, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {},
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(ShutterSize - (ShutterRing + ShutterGap) * 2)
                .graphicsLayer {
                    scaleX = press
                    scaleY = press
                }
                .background(Color.White, CircleShape),
        )
    }
}
