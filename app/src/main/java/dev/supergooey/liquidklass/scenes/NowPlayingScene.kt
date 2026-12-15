package dev.supergooey.liquidklass.scenes

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.materialkolor.ktx.themeColor
import dev.supergooey.liquidklass.R
import dev.supergooey.liquidklass.components.GlassButtonGroup
import dev.supergooey.liquidklass.components.GlassIconButton
import dev.supergooey.liquidklass.components.GlassIconButtonWidth
import dev.supergooey.liquidklass.components.GlassMediaControls
import dev.supergooey.liquidklass.components.GlassSplitButton
import dev.supergooey.liquidklass.components.GlassSplitButtonDefaults
import dev.supergooey.liquidklass.components.GlassSplitButtonSize
import dev.supergooey.liquidklass.glass.GlassScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private data class Episode(
    val show: String,
    val title: String,
    val number: Int,
    val date: String,
    val durationMs: Long,
    @DrawableRes val art: Int,
)

// Photos from Lorem Picsum (Unsplash license). Shows and episodes are made up.
private val Episodes = listOf(
    Episode("Small Hours", "The Lantern Economy", 48, "Dec 12", minutes(52, 14), R.drawable.album_lanterns),
    Episode("Low Water", "What the Tide Leaves Behind", 112, "Dec 10", minutes(38, 2), R.drawable.album_tide),
    Episode("Field Notes", "Above the Treeline", 17, "Dec 9", minutes(64, 40), R.drawable.album_peaks),
    Episode("Side B", "Why Vinyl Came Back", 203, "Dec 6", minutes(47, 31), R.drawable.album_turntable),
    Episode("Updraft", "How Balloons Find the Wind", 31, "Dec 3", minutes(29, 55), R.drawable.album_balloon),
    Episode("Slow Travel", "Seven Days of Hanami", 9, "Nov 28", minutes(71, 8), R.drawable.album_blossom),
)

private fun minutes(m: Int, s: Int) = (m * 60L + s) * 1000L

private const val SkipMs = 10_000L
private const val TickMs = 250L

/** Playback speeds, for the speed group under the controls. */
private val Speeds = listOf(1f to "1×", 1.2f to "1.2×", 1.5f to "1.5×", 2f to "2×")

private val ScreenMargin = 24.dp

/** M3 Expressive slider's handle: a 4dp bar with a 6dp gap on each side. */
private val ThumbSize = DpSize(4.dp, 44.dp)
private val ThumbTrackGap = 6.dp

/**
 * A podcast's Now Playing screen, with glass only on the controls that float
 * over the artwork: a back button and a share / overflow split button at the
 * top, the media controls, and a speed group under them. The art, text and
 * progress stay solid;
 * the progress is M3 Expressive's stock wavy indicator as a slider track.
 *
 * The art sits edge to edge at the top and fades into a blurred copy of
 * itself that fills the screen, so every glass piece has color to refract.
 * The split button's overflow side opens a sheet to switch episode, seed and dark mode;
 * "Artwork" seeds the theme from the episode's art, as a media app would.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScene() {
    var episodeIndex by remember { mutableIntStateOf(0) }
    val episode = Episodes[episodeIndex]
    var dark by remember { mutableStateOf(true) }
    var useArtwork by remember { mutableStateOf(true) }
    var seed by remember { mutableStateOf<Color?>(Seeds[1]) }
    var showThemeSheet by remember { mutableStateOf(false) }

    val artColor = rememberArtworkColor(episode.art)
    SystemBarIcons(dark = dark)

    dev.supergooey.liquidklass.ui.theme.LiquidKlassTheme(
        darkTheme = dark,
        seedColor = if (useArtwork) artColor else seed,
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            NowPlaying(
                episode = episode,
                themeSheetOpen = showThemeSheet,
                onThemeSheetOpenChange = { showThemeSheet = it },
            )

            if (showThemeSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showThemeSheet = false },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                ) {
                    ThemeSheet(
                        episodeIndex = episodeIndex,
                        onEpisodeChange = { episodeIndex = it },
                        useArtwork = useArtwork,
                        seed = seed,
                        onArtworkSelect = { useArtwork = true },
                        onSeedChange = {
                            useArtwork = false
                            seed = it
                        },
                        dark = dark,
                        onDarkChange = { dark = it },
                    )
                }
            }
        }
    }
}

@Composable
private fun NowPlaying(
    episode: Episode,
    themeSheetOpen: Boolean,
    onThemeSheetOpenChange: (Boolean) -> Unit,
) {
    var playing by remember { mutableStateOf(true) }
    // Where the episode is, simulated: no audio plays.
    var positionMs by remember(episode) { mutableFloatStateOf(episode.durationMs * 0.28f) }
    var speedIndex by remember { mutableIntStateOf(0) }
    val speed = Speeds[speedIndex].first
    val sliderInteraction = remember { MutableInteractionSource() }
    val scrubbing by sliderInteraction.collectIsDraggedAsState()
    val pressingSlider by sliderInteraction.collectIsPressedAsState()

    LaunchedEffect(playing, scrubbing, episode, speed) {
        while (playing && !scrubbing) {
            delay(TickMs)
            positionMs = (positionMs + TickMs * speed).coerceAtMost(episode.durationMs.toFloat())
        }
    }

    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    GlassScope(modifier = Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize()) {
            Crossfade(targetState = episode.art, label = "art") { art ->
                Backdrop(art)
            }

            Column(Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    Crossfade(targetState = episode.art, label = "cover") { art ->
                        Cover(art)
                    }
                    // Back on its own at the start; share and overflow in one
                    // split button at the end. The overflow side toggles the
                    // options sheet (episode, color, dark mode) and stays
                    // checked (round) while it's open. Both sides are icons,
                    // so the share side takes the overflow side's padding and
                    // icon box, and the two come out the same width. Both Medium, so they line up; the
                    // back button wide, so it holds its own next to the split.
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlassIconButton(
                            onClick = { backDispatcher?.onBackPressed() },
                            size = GlassSplitButtonSize.Medium,
                            width = GlassIconButtonWidth.Wide,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                        GlassSplitButton(
                            onLeadingClick = {},
                            checked = themeSheetOpen,
                            onCheckedChange = onThemeSheetOpenChange,
                            size = GlassSplitButtonSize.Medium,
                            leadingContentPadding = GlassSplitButtonDefaults.trailingContentPadding(GlassSplitButtonSize.Medium),
                            trailingContentDescription = "More options",
                            trailingStateDescription = { if (it) "Open" else "Closed" },
                            trailingContent = {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = null,
                                    modifier = Modifier.size(GlassSplitButtonSize.Medium.trailingIconSize),
                                )
                            },
                        ) {
                            Box(
                                Modifier.size(GlassSplitButtonSize.Medium.trailingIconSize),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.Share,
                                    contentDescription = "Share",
                                    modifier = Modifier.size(GlassSplitButtonSize.Medium.leadingIconSize),
                                )
                            }
                        }
                    }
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
                    WavySeekBar(
                        fraction = positionMs / episode.durationMs,
                        onFractionChange = { positionMs = it * episode.durationMs },
                        wavy = playing && !scrubbing && !pressingSlider,
                        interactionSource = sliderInteraction,
                    )
                    TimeRow(positionMs = positionMs.toLong(), durationMs = episode.durationMs)
                    Spacer(Modifier.height(20.dp))
                    GlassMediaControls(
                        playing = playing,
                        onPlayingChange = { playing = it },
                        onReplay = { positionMs = (positionMs - SkipMs).coerceAtLeast(0f) },
                        onForward = {
                            positionMs = (positionMs + SkipMs).coerceAtMost(episode.durationMs.toFloat())
                        },
                    )
                    Spacer(Modifier.height(24.dp))
                    GlassButtonGroup(
                        checked = Speeds.indices.map { it == speedIndex },
                        onCheckedChange = { index, _ -> speedIndex = index },
                        size = GlassSplitButtonSize.Small,
                        role = Role.RadioButton,
                    ) { index ->
                        Text(Speeds[index].second, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

/** The art blurred to fill the screen, dimmed toward the surface so text reads on it. */
@Composable
private fun Backdrop(@DrawableRes art: Int) {
    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .blur(64.dp, BlurredEdgeTreatment.Rectangle),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)),
        )
    }
}

/** The art edge to edge, its bottom third fading into the [Backdrop]. */
@Composable
private fun Cover(@DrawableRes art: Int) {
    Image(
        painter = painterResource(art),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(
                        0.6f to Color.Black,
                        1f to Color.Transparent,
                    ),
                    blendMode = BlendMode.DstIn,
                )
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
    Slider(
        value = fraction.coerceIn(0f, 1f),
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

/**
 * The art's theme color, from Material's quantizer and scorer (what Android
 * runs on wallpapers). Worked out off the main thread and cached per image;
 * until it's ready the previous color stays.
 */
@Composable
private fun rememberArtworkColor(@DrawableRes art: Int): Color {
    val resources = LocalContext.current.resources
    val cache = remember { mutableStateMapOf<Int, Color>() }
    var last by remember { mutableStateOf(Color(0xFF4285F4)) }
    val image: ImageBitmap = ImageBitmap.imageResource(resources, art)
    LaunchedEffect(art) {
        if (art !in cache) {
            cache[art] = withContext(Dispatchers.Default) { image.themeColor(Color(0xFF4285F4)) }
        }
    }
    cache[art]?.let { last = it }
    return last
}

@Composable
private fun ThemeSheet(
    episodeIndex: Int,
    onEpisodeChange: (Int) -> Unit,
    useArtwork: Boolean,
    seed: Color?,
    onArtworkSelect: () -> Unit,
    onSeedChange: (Color?) -> Unit,
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = ScreenMargin, end = ScreenMargin, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Episode", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Episodes.forEachIndexed { index, it ->
                val selected = index == episodeIndex
                val shape = RoundedCornerShape(16.dp)
                Image(
                    painter = painterResource(it.art),
                    contentDescription = it.show,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(shape)
                        .selectable(selected, role = Role.RadioButton) { onEpisodeChange(index) }
                        .then(
                            if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, shape)
                            else Modifier
                        ),
                )
            }
        }

        Text("Color", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val shape = CircleShape
            Image(
                painter = painterResource(Episodes[episodeIndex].art),
                contentDescription = "Artwork colors",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(40.dp)
                    .clip(shape)
                    .selectable(useArtwork, role = Role.RadioButton, onClick = onArtworkSelect)
                    .then(
                        if (useArtwork) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, shape)
                        else Modifier
                    ),
            )
            SeedSelector(
                // Nothing in the list matches while the artwork's selected.
                seed = if (useArtwork) Color.Unspecified else seed,
                dark = dark,
                onSeedChange = onSeedChange,
            )
        }

        SwitchRow(label = "Dark theme", checked = dark, onCheckedChange = onDarkChange)
    }
}
