package dev.supergooey.liquidklass.scenes

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.blur.BlurStop
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.supergooey.liquidklass.R
import dev.supergooey.liquidklass.components.GlassButtonGroup
import dev.supergooey.liquidklass.components.GlassButtonGroupDefaults
import dev.supergooey.liquidklass.components.GlassIconButton
import dev.supergooey.liquidklass.components.GlassIconButtonWidth
import dev.supergooey.liquidklass.components.GlassMediaControls
import dev.supergooey.liquidklass.components.GlassMediaControlsDefaults
import dev.supergooey.liquidklass.components.GlassSplitButtonDefaults
import dev.supergooey.liquidklass.components.GlassSplitButtonSize
import dev.supergooey.liquidklass.glass.GlassAppearance
import dev.supergooey.liquidklass.glass.GlassScope
import dev.supergooey.liquidklass.ui.theme.LiquidKlassTheme
import dev.supergooey.liquidklass.ui.theme.SeedBlue
import com.materialkolor.PaletteStyle
import com.materialkolor.ktx.themeColor
import kotlinx.coroutines.delay

private data class Episode(
    val show: String,
    val title: String,
    val number: Int,
    val date: String,
    val durationMs: Long,
    @DrawableRes val art: Int,
    /** Which part of the art the full-screen crop keeps, to keep its subject in the sharp top. */
    val artAlignment: Alignment = Alignment.Center,
)

// Art for this prototype only (Pokémon fan art). The show and episode are made up.
private val DragoniteEpisode =
    Episode(
        "Tall Grass", "Dragonite Delivers the Mail", 149, "Dec 14", minutes(47, 9), R.drawable.dragonite,
        artAlignment = Alignment.BottomCenter,
    )

/** The theme's seed should the art's own not work out: the app's blue. */
private val FallbackSeed = SeedBlue

private fun minutes(m: Int, s: Int) = (m * 60L + s) * 1000L

private const val SkipMs = 10_000L
private const val TickMs = 250L

/** Playback speeds, for the speed group under the controls. */
private val Speeds = listOf(1f to "1×", 1.5f to "1.5×", 2f to "2×")

private val ScreenMargin = 24.dp

/**
 * How much the glass blurs what it refracts, on every piece in the Now
 * Playing prototypes. Half the components' 2dp: the photo reads crisper
 * through the controls.
 */
private val GlassBlur = 1.dp

private fun GlassAppearance.nowPlaying() = copy(blurRadius = GlassBlur)

/** M3 Expressive slider's handle: a 4dp bar with a 6dp gap on each side. */
private val ThumbSize = DpSize(4.dp, 44.dp)
private val ThumbTrackGap = 6.dp

/**
 * Where the episode is, simulated: no audio plays. Position is per episode;
 * playing and speed carry over when the episode changes.
 */
@Stable
private class Playback(
    val durationMs: Long,
    playing: MutableState<Boolean>,
    speedIndex: MutableIntState,
) {
    var playing by playing
    var speedIndex by speedIndex
    val speed: Float get() = Speeds[speedIndex].first
    var positionMs by mutableFloatStateOf(durationMs * 0.28f)
    val sliderInteraction = MutableInteractionSource()

    fun seekTo(ms: Float) {
        positionMs = ms.coerceIn(0f, durationMs.toFloat())
    }

    fun replay() = seekTo(positionMs - SkipMs)

    fun forward() = seekTo(positionMs + SkipMs)
}

@Composable
private fun rememberPlayback(episode: Episode, initialPlaying: Boolean): Playback {
    val playing = remember { mutableStateOf(initialPlaying) }
    val speedIndex = remember { mutableIntStateOf(0) }
    val playback = remember(episode) { Playback(episode.durationMs, playing, speedIndex) }
    val scrubbing by playback.sliderInteraction.collectIsDraggedAsState()
    LaunchedEffect(playback, playback.playing, scrubbing, playback.speed) {
        while (playback.playing && !scrubbing) {
            delay(TickMs)
            playback.seekTo(playback.positionMs + TickMs * playback.speed)
        }
    }
    return playback
}

/**
 * A podcast's Now Playing screen: the episode's art fills the screen, sharp
 * at the top and blurring progressively into the episode, wavy progress,
 * glass media controls and speed group. The theme's seeded from the art
 * (Material's quantizer and scorer, what Android runs on wallpapers), in the
 * Vibrant style; the
 * overflow button toggles dark mode.
 */
@Composable
fun NowPlayingScene() {
    var dark by remember { mutableStateOf(true) }
    SystemBarIcons(dark = dark)
    val episode = DragoniteEpisode
    val seed = rememberArtSeed(episode.art)
    // Vibrant: art seeds often come out muted in Tonal spot; this keeps more of their color.
    LiquidKlassTheme(darkTheme = dark, seedColor = seed, paletteStyle = PaletteStyle.Vibrant) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            GlassScope(modifier = Modifier.fillMaxSize()) {
                NowPlayingLayer(episode = episode, dark = dark, onDarkChange = { dark = it })
            }
        }
    }
}

/**
 * [art]'s theme color, worked out from a copy shrunk to about [ArtSeedSize]
 * on its longest side: the full-size art takes seconds, the small copy a
 * few milliseconds, so it's done before the first frame.
 */
@Composable
private fun rememberArtSeed(@DrawableRes art: Int): Color {
    val resources = LocalContext.current.resources
    return remember(art) {
        val bitmap = decodeSmall(resources, art) ?: return@remember FallbackSeed
        bitmap.asImageBitmap().themeColor(fallback = FallbackSeed).also { bitmap.recycle() }
    }
}

/** Longest side of the art copy the theme color is worked out from. */
private const val ArtSeedSize = 128

/** [art] decoded at a power-of-two fraction of its size, about [ArtSeedSize] on its longest side. */
private fun decodeSmall(resources: Resources, @DrawableRes art: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeResource(resources, art, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= ArtSeedSize) sample *= 2
    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inScaled = false
    }
    return BitmapFactory.decodeResource(resources, art, options)
}

/**
 * Now Playing's content over the episode's [Backdrop], which gets the height
 * of the sharp part, where the text starts.
 */
@Composable
private fun GlassScope.NowPlayingLayer(
    episode: Episode,
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
) {
    val playback = rememberPlayback(episode, initialPlaying = true)
    val density = LocalDensity.current
    // Where the text starts: the blur and wash ramp up into it.
    var artHeight by remember { mutableStateOf(0.dp) }

    Box(Modifier.fillMaxSize()) {
        Backdrop(art = episode.art, alignment = episode.artAlignment, artHeight = artHeight)

        Column(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .onSizeChanged { artHeight = with(density) { it.height.toDp() } },
            ) {
                NowPlayingTopBar(dark, onDarkChange)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(start = ScreenMargin, end = ScreenMargin, bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                EpisodeHeader(episode)
                Spacer(Modifier.height(16.dp))
                PlaybackProgress(playback)
                Spacer(Modifier.height(20.dp))
                NowPlayingControls(playback)
                Spacer(Modifier.height(24.dp))
                SpeedGroup(playback)
            }
        }
    }
}

/**
 * Two glass icon buttons, Small and wide: back at the start, overflow at the
 * end. For now the overflow just toggles dark mode.
 */
@Composable
private fun GlassScope.NowPlayingTopBar(
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val size = GlassSplitButtonSize.Small
    val appearance = GlassSplitButtonDefaults.appearance(size).nowPlaying()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassIconButton(
            onClick = { backDispatcher?.onBackPressed() },
            size = size,
            width = GlassIconButtonWidth.Wide,
            appearance = appearance,
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
        GlassIconButton(
            onClick = { onDarkChange(!dark) },
            size = size,
            width = GlassIconButtonWidth.Wide,
            appearance = appearance,
        ) {
            Icon(
                Icons.Rounded.MoreVert,
                contentDescription = if (dark) "Switch to light theme" else "Switch to dark theme",
            )
        }
    }
}

/** The wavy seek bar and the times under it. */
@Composable
private fun PlaybackProgress(playback: Playback, modifier: Modifier = Modifier) {
    val scrubbing by playback.sliderInteraction.collectIsDraggedAsState()
    val pressing by playback.sliderInteraction.collectIsPressedAsState()
    Column(modifier) {
        WavySeekBar(
            fraction = playback.positionMs / playback.durationMs,
            onFractionChange = { playback.seekTo(it * playback.durationMs) },
            wavy = playback.playing && !scrubbing && !pressing,
            interactionSource = playback.sliderInteraction,
        )
        TimeRow(positionMs = playback.positionMs.toLong(), durationMs = playback.durationMs)
    }
}

@Composable
private fun GlassScope.NowPlayingControls(playback: Playback, modifier: Modifier = Modifier) {
    GlassMediaControls(
        playing = playback.playing,
        onPlayingChange = { playback.playing = it },
        onReplay = playback::replay,
        onForward = playback::forward,
        // M3's Low, a step up from the default Very low: as a real player's
        // main control, play / pause should answer quickly.
        expansionStiffness = Spring.StiffnessLow,
        appearance = GlassMediaControlsDefaults.Appearance.nowPlaying(),
        modifier = modifier,
    )
}

@Composable
private fun GlassScope.SpeedGroup(playback: Playback, modifier: Modifier = Modifier) {
    GlassButtonGroup(
        checked = Speeds.indices.map { it == playback.speedIndex },
        onCheckedChange = { index, _ -> playback.speedIndex = index },
        size = GlassSplitButtonSize.Small,
        role = Role.RadioButton,
        appearance = GlassButtonGroupDefaults.appearance(GlassSplitButtonSize.Small).nowPlaying(),
        modifier = modifier,
    ) { index ->
        Text(Speeds[index].second, textAlign = TextAlign.Center)
    }
}

/** How soft the art gets behind the text and controls. */
private val MaxBlur = 32.dp

/** The surface wash over the blurred part, so text reads on it. */
private const val WashAlpha = 0.4f

/**
 * The art filling [modifier]'s bounds with Compose's progressive blur (Android 13+):
 * sharp down to a little above [artHeight], where the text starts, then
 * blurring to [MaxBlur] by a little below it, and washed toward the surface
 * as it blurs. One image, so the sharp art runs into its own blur with no
 * crossfade between two copies.
 *
 * [MaxBlur] is half the old 64dp blur: soft enough for text, with enough
 * shape left for the glass controls to bend.
 */
@Composable
private fun Backdrop(
    @DrawableRes art: Int,
    alignment: Alignment,
    artHeight: Dp,
    modifier: Modifier = Modifier.fillMaxSize(),
) {
    val surface = MaterialTheme.colorScheme.surface
    Image(
        painter = painterResource(art),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = alignment,
        modifier = modifier
            .blur {
                val seam = (artHeight / size.height).coerceIn(0.2f, 0.9f)
                blurRadiusSpec = BlurRadiusSpec.verticalGradient(
                    listOf(
                        BlurStop(0f, 0.dp),
                        BlurStop(seam - 0.15f, 0.dp),
                        BlurStop(seam, MaxBlur * 0.6f),
                        BlurStop(seam + 0.1f, MaxBlur),
                        BlurStop(1f, MaxBlur),
                    ),
                )
            }
            .drawWithCache {
                val seam = (artHeight.toPx() / size.height).coerceIn(0.2f, 0.9f)
                val wash = Brush.verticalGradient(
                    0f to surface.copy(alpha = 0f),
                    (seam - 0.15f) to surface.copy(alpha = 0f),
                    seam to surface.copy(alpha = WashAlpha),
                    1f to surface.copy(alpha = WashAlpha),
                )
                onDrawWithContent {
                    drawContent()
                    drawRect(wash)
                }
            },
    )
}

@Composable
private fun EpisodeHeader(episode: Episode) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text = episode.show,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = episode.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Episode ${episode.number} · ${episode.date}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * M3's slider with Expressive's bar handle, and the stock wavy progress
 * indicator as its track. The wave flattens while paused or scrubbing, and
 * the indicator animates that itself.
 *
 * The slider lays its track out between the thumb's centers at either end,
 * so the thumb's center is at `fraction * width`. The indicator's active
 * part ends a gap short of the thumb, and its track starts a gap past it.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WavySeekBar(
    fraction: Float,
    onFractionChange: (Float) -> Unit,
    wavy: Boolean,
    interactionSource: MutableInteractionSource,
) {
    val colors = SliderDefaults.colors(
        thumbColor = MaterialTheme.colorScheme.primary,
    )
    val halfGap = with(LocalDensity.current) { (ThumbSize.width / 2 + ThumbTrackGap).toPx() }
    // Material 3 1.5's custom thumb and track need a SliderState. It follows
    // playback; a drag reports through onValueChange and comes back as
    // [fraction].
    val state = remember { SliderState(value = fraction.coerceIn(0f, 1f)) }
    SideEffect { state.value = fraction.coerceIn(0f, 1f) }
    Slider(
        state = state,
        onValueChange = onFractionChange,
        interactionSource = interactionSource,
        colors = colors,
        thumb = {
            SliderDefaults.Thumb(
                interactionSource = interactionSource,
                colors = colors,
                thumbSize = ThumbSize,
            )
        },
        track = { state ->
            var widthPx by remember { mutableFloatStateOf(0f) }
            LinearWavyProgressIndicator(
                progress = {
                    if (widthPx == 0f) 0f
                    else ((state.value * widthPx - halfGap) / widthPx).coerceIn(0f, 1f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { widthPx = it.width.toFloat() },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.secondaryContainer,
                gapSize = ThumbSize.width + ThumbTrackGap * 2,
                amplitude = { if (wavy) 1f else 0f },
            )
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun TimeRow(positionMs: Long, durationMs: Long) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        val style = MaterialTheme.typography.labelMedium
        val color = MaterialTheme.colorScheme.onSurfaceVariant
        Text(formatTime(positionMs), style = style, color = color)
        Text("-" + formatTime(durationMs - positionMs), style = style, color = color)
    }
}

private fun formatTime(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
