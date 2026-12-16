package dev.supergooey.liquidklass.scenes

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
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.graphicsLayer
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
import dev.supergooey.liquidklass.glass.glassShrink
import kotlinx.coroutines.delay

internal data class Episode(
    val show: String,
    val title: String,
    val number: Int,
    val date: String,
    val durationMs: Long,
    @DrawableRes val art: Int,
    /** Which part of the art the full-screen crop keeps, to keep its subject in the sharp top. */
    val artAlignment: Alignment = Alignment.Center,
)

// Art for this prototype only (scenery, plus Pokémon and One Piece fan art).
// Shows and episodes are made up; swap CurrentEpisode to try the others.
internal val SceneryEpisode = Episode(
    "Countryside", "Rolling Hills", 12, "Dec 14", minutes(32, 40), R.drawable.scenery,
    artAlignment = Alignment.BottomCenter,
)
internal val DragoniteEpisode =
    Episode(
        "Tall Grass", "Dragonite Delivers the Mail", 149, "Dec 14", minutes(47, 9), R.drawable.dragonite,
        artAlignment = Alignment.BottomCenter,
    )
internal val ZoroEpisode =
    Episode("Three Sword Style", "Lost on the Way to Wano", 108, "Dec 13", minutes(58, 21), R.drawable.zoro)

private val CurrentEpisode = DragoniteEpisode

/**
 * The theme's seed: the palette menu's blue, picked on the phone. Fixed
 * rather than taken from the art, which also flashed the default blue for a
 * few seconds while it worked the color out.
 */
internal val PodcastSeedColor = Color(0xFF3F6FD8)

internal fun minutes(m: Int, s: Int) = (m * 60L + s) * 1000L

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
 * A podcast's Now Playing screen, with glass only on the controls that float
 * over the artwork: back and overflow icon buttons at the top, the media
 * controls, and a speed group under them. The art, text and
 * progress stay solid; the progress is M3 Expressive's stock wavy indicator
 * as a slider track.
 *
 * The art fills the screen, sharp at the top and blurring progressively into
 * the text and controls, so every glass piece has color to refract. The theme
 * is a fixed blue ([PodcastSeedColor]), and the overflow button toggles it between
 * light and dark. Starts in light mode.
 */
@Composable
fun NowPlayingScene() {
    val episode = CurrentEpisode
    var dark by remember { mutableStateOf(false) }
    SystemBarIcons(dark = dark)

    dev.supergooey.liquidklass.ui.theme.LiquidKlassTheme(darkTheme = dark, seedColor = PodcastSeedColor) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            NowPlaying(episode = episode, dark = dark, onDarkChange = { dark = it })
        }
    }
}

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
private fun rememberPlayback(episode: Episode): Playback {
    val playing = remember { mutableStateOf(true) }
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

/** The standalone scene: its own glass scope, with the art always full screen. */
@Composable
private fun NowPlaying(
    episode: Episode,
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
) {
    GlassScope(modifier = Modifier.fillMaxSize()) {
        NowPlayingLayer(episode = episode, dark = dark, onDarkChange = onDarkChange) { artHeight ->
            Backdrop(episode.art, episode.artAlignment, artHeight)
        }
    }
}

/**
 * Now Playing's content over [backdrop], sharp at the top and blurring
 * progressively into the episode, progress, media controls and speed group.
 * [backdrop] gets the height of the sharp part, where the text starts.
 *
 * Without [showTopBar], the host draws its own back and overflow buttons in
 * their place, e.g. a top bar that stays put through a transition.
 *
 * For a transition in from elsewhere, [glassScale] shrinks every glass piece
 * away about its own center ([glassShrink]), and [contentAlpha] fades the
 * text and progress. Both are read while drawing.
 */
@Composable
internal fun GlassScope.NowPlayingLayer(
    episode: Episode,
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    showTopBar: Boolean = true,
    glassScale: () -> Float = { 1f },
    contentAlpha: () -> Float = { 1f },
    backdrop: @Composable (artHeight: Dp) -> Unit,
) {
    val playback = rememberPlayback(episode)
    val density = LocalDensity.current
    // Where the text starts: the blur and wash ramp up into it.
    var artHeight by remember { mutableStateOf(0.dp) }

    Box(modifier.fillMaxSize()) {
        backdrop(artHeight)

        Column(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .onSizeChanged { artHeight = with(density) { it.height.toDp() } },
            ) {
                if (showTopBar) NowPlayingTopBar(dark, onDarkChange, glassScale)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(start = ScreenMargin, end = ScreenMargin, bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Glass ignores ancestor alpha, so the fade only reaches the
                // text and progress; the glass shrinks on its own.
                Column(Modifier.graphicsLayer { alpha = contentAlpha() }) {
                    EpisodeHeader(episode)
                    Spacer(Modifier.height(16.dp))
                    PlaybackProgress(playback)
                }
                Spacer(Modifier.height(20.dp))
                NowPlayingControls(playback, Modifier.glassShrink(scale = glassScale))
                Spacer(Modifier.height(24.dp))
                SpeedGroup(playback, Modifier.glassShrink(scale = glassScale))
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
    glassScale: () -> Float,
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
            modifier = Modifier.glassShrink(scale = glassScale),
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
        GlassIconButton(
            onClick = { onDarkChange(!dark) },
            size = size,
            width = GlassIconButtonWidth.Wide,
            appearance = appearance,
            modifier = Modifier.glassShrink(scale = glassScale),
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
 *
 * [settle] scales the blur and wash, from none at 0 to full at 1, for art
 * that's still on its way in. Read while drawing.
 */
@Composable
internal fun Backdrop(
    @DrawableRes art: Int,
    alignment: Alignment,
    artHeight: Dp,
    modifier: Modifier = Modifier.fillMaxSize(),
    settle: () -> Float = { 1f },
) {
    val surface = MaterialTheme.colorScheme.surface
    Image(
        painter = painterResource(art),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = alignment,
        modifier = modifier
            .blur {
                val k = settle().coerceIn(0f, 1f)
                val seam = (artHeight / size.height).coerceIn(0.2f, 0.9f)
                blurRadiusSpec = BlurRadiusSpec.verticalGradient(
                    listOf(
                        BlurStop(0f, 0.dp),
                        BlurStop(seam - 0.15f, 0.dp),
                        BlurStop(seam, MaxBlur * 0.6f * k),
                        BlurStop(seam + 0.1f, MaxBlur * k),
                        BlurStop(1f, MaxBlur * k),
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
                    drawRect(wash, alpha = settle().coerceIn(0f, 1f))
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
