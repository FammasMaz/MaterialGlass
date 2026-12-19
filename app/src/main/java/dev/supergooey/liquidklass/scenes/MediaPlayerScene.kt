package dev.supergooey.liquidklass.scenes

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import androidx.media3.ui.compose.state.rememberPlayPauseButtonState
import dev.supergooey.liquidklass.components.GlassMediaControls
import dev.supergooey.liquidklass.components.GlassMediaControlsDefaults
import dev.supergooey.liquidklass.glass.GlassScope
import dev.supergooey.liquidklass.ui.theme.LiquidKlassTheme

/** A 1080p clip of yellow flowers from Mixkit's free stock video library. */
private const val VideoUrl = "https://assets.mixkit.co/videos/1173/1173-1080.mp4"

private const val SeekIncrementMs = 10_000L

/** This scene's glass: sharper than the default. */
private val SceneAppearance = GlassMediaControlsDefaults.Appearance.copy(blurRadius = 1.dp)

/**
 * A looping video on black, cropped (aspect ratio kept) into a full-width
 * box half the screen's height at its center, with the glass media controls
 * centered on it, in the wallpaper's colors. The video renders into a
 * TextureView, not a SurfaceView, so it draws into the GlassScope's backdrop
 * and the glass refracts it. A SurfaceView would sit in its own window layer
 * the glass can't see.
 */
@OptIn(UnstableApi::class)
@Composable
fun MediaPlayerScene() {
    val context = LocalContext.current
    val player = remember {
        ExoPlayer.Builder(context)
            .setSeekBackIncrementMs(SeekIncrementMs)
            .setSeekForwardIncrementMs(SeekIncrementMs)
            .build()
            .apply {
                setMediaItem(MediaItem.fromUri(VideoUrl))
                repeatMode = Player.REPEAT_MODE_ONE
                playWhenReady = true
                prepare()
            }
    }
    DisposableEffect(player) { onDispose { player.release() } }
    val playPause = rememberPlayPauseButtonState(player)

    LiquidKlassTheme {
        GlassScope(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // The player: full width, half the screen's height, centered,
                // with the controls centered on it.
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .fillMaxHeight(0.5f),
                ) {
                    ContentFrame(
                        player = player,
                        modifier = Modifier.fillMaxSize(),
                        surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
                        contentScale = ContentScale.Crop,
                    )

                    GlassMediaControls(
                        playing = !playPause.showPlay,
                        onPlayingChange = { playPause.onClick() },
                        // No-ops for now, so pressing doesn't jump the video.
                        onReplay = {},
                        onForward = {},
                        appearance = SceneAppearance,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }
    }
}
