package dev.supergooey.liquidklass.scenes

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.materialkolor.ktx.themeColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.width
import androidx.compose.material3.carousel.HorizontalCenteredHeroCarousel
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.ui.draw.clip
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.BackEventCompat
import androidx.activity.OnBackPressedCallback
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.mutableIntStateOf
import dev.supergooey.liquidklass.ui.theme.LiquidKlassTheme
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.util.lerp
import dev.supergooey.liquidklass.R
import dev.supergooey.liquidklass.components.GlassIconButton
import dev.supergooey.liquidklass.components.GlassIconButtonWidth
import dev.supergooey.liquidklass.components.GlassSplitButton
import dev.supergooey.liquidklass.components.GlassSplitButtonDefaults
import dev.supergooey.liquidklass.components.GlassSplitButtonSize
import dev.supergooey.liquidklass.components.iconButtonIconSize
import dev.supergooey.liquidklass.glass.GlassScope
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// The Now Playing art, then album photos from Lorem Picsum (Unsplash
// license) standing in for show art. Each opens its show's latest episode.
// Shows and episodes are made up.
private val Shows = listOf(
    DragoniteEpisode,
    ZoroEpisode,
    SceneryEpisode,
    Episode("Crate Diggers", "The Sound of Old Vinyl", 87, "Dec 12", minutes(41, 5), R.drawable.album_turntable),
    Episode("Slow Spring", "Notes from Under the Blossoms", 23, "Dec 11", minutes(28, 44), R.drawable.album_blossom),
    Episode("Summit Notes", "Above the Tree Line", 56, "Dec 10", minutes(52, 18), R.drawable.album_peaks),
    Episode("Encore", "One More Song", 201, "Dec 10", minutes(64, 12), R.drawable.album_concert),
    Episode("Garden Party", "Petunias, Explained", 34, "Dec 9", minutes(36, 50), R.drawable.album_petunia),
    Episode("Flight Deck", "Chasing Contrails", 77, "Dec 8", minutes(45, 30), R.drawable.album_contrail),
    Episode("Shifting Sands", "Dunes Don't Sit Still", 19, "Dec 7", minutes(39, 2), R.drawable.album_dunes),
    Episode("Six Strings Daily", "Tuning by Ear", 312, "Dec 7", minutes(22, 15), R.drawable.album_guitar),
    Episode("Coastal Radio", "Gulls at Dawn", 45, "Dec 6", minutes(31, 48), R.drawable.album_gull),
    Episode("Out of Focus", "In Praise of Bokeh", 61, "Dec 5", minutes(27, 33), R.drawable.album_bokeh),
    Episode("Hot Air", "Up, Up and Away", 13, "Dec 4", minutes(48, 20), R.drawable.album_balloon),
    Episode("Small Wishes", "Blowing on Dandelions", 8, "Dec 3", minutes(18, 47), R.drawable.album_dandelion),
    Episode("Golden Hour", "The Last Light", 99, "Dec 2", minutes(44, 11), R.drawable.album_golden),
    Episode("Night Market", "Lanterns and Noodles", 72, "Dec 1", minutes(55, 36), R.drawable.album_lanterns),
    Episode("Field Guide", "Reading Bare Branches", 40, "Nov 30", minutes(33, 9), R.drawable.album_branches),
    Episode("Low Tide", "What the Water Leaves", 26, "Nov 29", minutes(38, 27), R.drawable.album_tide),
)

/** New episodes: the carousel. */
private val NewShows = Shows.take(6)

/** The rest: the list. Each show is in one place, so one tile stands for its episode. */
private val LibraryShows = Shows.drop(6)

private val ScreenMargin = 16.dp
private val TopBarButtonSize = GlassSplitButtonSize.Small
private val TopBarPadding = 8.dp

/** The carousel's card corners: M3's extra large. */
private val CarouselCorner = 28.dp
private val CarouselHeight = 320.dp

/** The list's thumbnails. */
private val ListArtSize = 56.dp
private val ListArtCorner = 12.dp

/**
 * The art's flight between its tile and the full screen: a touch of
 * overshoot, settling to well under a pixel so it lands without a jump.
 */
private const val ArtThreshold = 0.0002f
private val ArtSpec = spring(dampingRatio = 0.85f, stiffness = 350f, visibilityThreshold = ArtThreshold)

/** Glass grows in (and the top bar folds) on the Photos pill's spring. */
private val GlassSpec = GlassSplitButtonDefaults.checkedSpec()

/**
 * Glass shrinks away fast and without overshoot, so it's gone before the art
 * has moved much and never refracts it mid-flight.
 */
private val GlassOutSpec = spring(dampingRatio = 1f, stiffness = Spring.StiffnessMedium, visibilityThreshold = ArtThreshold)

/** How close the art gets to its end before the glass there grows in. */
private const val ArtLanded = 0.02f

/** How far the back gesture pulls the art toward its tile, and shrinks Now Playing's glass, before you let go. */
private const val PeekArt = 0.2f
private const val PeekGlass = 0.4f

/**
 * A podcast library: new episodes in M3's centered hero carousel, one big
 * card in the middle with the cards either side squished small, then the
 * rest of the shows as a flat list. Type matches Now Playing's.
 *
 * The only glass is the top bar, floating fixed: the back button and a
 * palette / overflow split button. Everything else is flat.
 *
 * Tapping the middle card or a list row opens its latest episode in Now
 * Playing; tapping a side card brings it to the middle. The art is the
 * shared element: it flies out to fill the screen, its corners squaring off,
 * blurring into Now Playing's backdrop as it lands. The top bar stays, its
 * split button folding into Now Playing's overflow button, and Now
 * Playing's controls grow in once the art has landed. Back reverses it;
 * the back gesture first pulls the art a little toward its tile.
 *
 * Library and Now Playing share one glass scope, so Now Playing's glass
 * refracts the library until the art covers it. Starts on Now Playing's
 * blue, dark; either overflow button toggles dark mode and the palette
 * button cycles the theme's seed color.
 */
@Composable
fun PodcastLibraryScene() {
    var dark by remember { mutableStateOf(true) }
    var seedIndex by remember { mutableIntStateOf(ThemeSeeds.indexOf(PodcastSeedColor).coerceAtLeast(0)) }
    SystemBarIcons(dark = dark)

    val seed = ThemeSeeds[seedIndex]
    LiquidKlassTheme(darkTheme = dark, seedColor = seed) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            Podcasts(
                seed = seed,
                dark = dark,
                onDarkChange = { dark = it },
                onNextPalette = { seedIndex = (seedIndex + 1) % ThemeSeeds.size },
            )
        }
    }
}

/**
 * The library to Now Playing transition. [art] carries the tile's art
 * between its tile (0) and the full screen (1); [libraryGlass] and
 * [playerGlass] shrink each side's glass away (0) and grow it back (1), each
 * on its own spring.
 */
@Stable
private class PlayerTransition(private val scope: CoroutineScope) {
    /** The episode in Now Playing. Stays set while Now Playing closes. */
    var episode by mutableStateOf<Episode?>(null)
        private set

    /** Whether Now Playing is open or opening (not closing). */
    var open by mutableStateOf(false)
        private set

    val art = Animatable(0f, ArtThreshold)

    /** The top bar's split button (0) folding into Now Playing's overflow button (1). */
    val topBar = Animatable(0f, ArtThreshold)
    val libraryGlass = Animatable(1f, ArtThreshold)
    val playerGlass = Animatable(0f, ArtThreshold)

    /** Where [episode]'s tile is, in [sceneCoordinates]: where the art flies from and back to. */
    var tileBounds by mutableStateOf(Rect.Zero)
        private set

    /** The tile's corner radius: the art's corners square off from it as it flies. */
    var tileCorner by mutableStateOf(0.dp)
        private set

    var sceneCoordinates: LayoutCoordinates? = null

    private var generation = 0

    /** Follows [episode]'s tile, should the grid scroll while it closes. */
    fun onTilePlaced(episode: Episode, tile: LayoutCoordinates) {
        if (episode != this.episode) return
        val scene = sceneCoordinates?.takeIf { it.isAttached } ?: return
        tileBounds = scene.localBoundingBoxOf(tile, clipBounds = false)
    }

    fun open(episode: Episode, tile: LayoutCoordinates, corner: Dp) {
        this.episode = episode
        tileCorner = corner
        onTilePlaced(episode, tile)
        animate(opening = true)
    }

    fun close() = animate(opening = false)

    /** The back gesture's [progress]: pulls the art toward its tile and starts shrinking the glass. */
    fun peek(progress: Float) {
        scope.launch {
            art.snapTo(1f - progress * PeekArt)
            playerGlass.snapTo(1f - progress * PeekGlass)
            topBar.snapTo(1f - progress * PeekGlass)
        }
    }

    /** Back to fully open, e.g. after a cancelled back gesture. */
    fun reopen() = animate(opening = true)

    private fun animate(opening: Boolean) {
        open = opening
        val generation = ++generation
        val target = if (opening) 1f else 0f
        scope.launch {
            val growing = if (opening) playerGlass else libraryGlass
            val shrinking = if (opening) libraryGlass else playerGlass
            val shrink = launch { shrinking.animateTo(0f, GlassOutSpec) }
            // The bar's always there, so it doesn't wait its turn.
            val bar = launch { topBar.animateTo(target, GlassSpec) }
            // The other side's glass waits for the art to land.
            val grow = launch {
                snapshotFlow { art.value }.first { abs(it - target) < ArtLanded }
                growing.animateTo(1f, GlassSpec)
            }
            art.animateTo(target, ArtSpec)
            shrink.join()
            grow.join()
            bar.join()
            // A newer open or close owns the episode now.
            if (!opening && generation == this@PlayerTransition.generation) episode = null
        }
    }
}

@Composable
private fun Podcasts(
    seed: Color,
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    onNextPalette: () -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val player = remember(coroutineScope) { PlayerTransition(coroutineScope) }
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val headerHeight = statusBar + TopBarButtonSize.height + TopBarPadding * 2
    val artSeeds = rememberArtSeeds()
    // Now Playing's seed: the open episode's art, the library's until it's ready.
    val playerSeed = player.episode?.let { artSeeds[it.art] } ?: seed

    PlayerBackHandler(player)

    GlassScope(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .onPlaced { player.sceneCoordinates = it },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (player.open) Modifier.clearAndSetSemantics {} else Modifier),
            ) {
                CrateStage(
                    player = player,
                    top = headerHeight,
                    bottom = navBar + ScreenMargin,
                    onOpen = player::open,
                )
            }

            player.episode?.let { episode ->
                key(episode) {
                    // Opens straight onto the art's scheme: no recoloring
                    // while it flies, and the library underneath keeps its own.
                    PlayerTheme(dark = dark, seed = playerSeed) {
                        NowPlayingLayer(
                            episode = episode,
                            dark = dark,
                            onDarkChange = onDarkChange,
                            // Open, it covers the library: keep touches off it.
                            // Closing, the library is live again underneath.
                            modifier = if (player.open) Modifier.blockTouches() else Modifier,
                            // The scene's own top bar stays up through the transition.
                            showTopBar = false,
                            glassScale = { player.playerGlass.value },
                            // In over the art's second half; out over its first on the way back.
                            contentAlpha = { (player.art.value * 2f - 1f).coerceIn(0f, 1f) },
                        ) { artHeight ->
                            FlyingArt(episode, player, artHeight)
                        }
                    }
                }
            }

            // Last, so it's on top of Now Playing for touches too. It
            // recolors to the art's scheme as Now Playing opens, and back.
            PlayerTheme(dark = dark, seed = seed) {
                PodcastTopBar(
                    dark = dark,
                    onDarkChange = onDarkChange,
                    onNextPalette = onNextPalette,
                    morph = { player.topBar.value },
                )
            }
        }
    }
}

/** The theme from [seed], with content colored to match. Changing [seed] animates every role. */
@Composable
private fun PlayerTheme(dark: Boolean, seed: Color, content: @Composable () -> Unit) {
    LiquidKlassTheme(darkTheme = dark, seedColor = seed) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface, content = content)
    }
}

/**
 * Every show's theme color, from Material's quantizer and scorer (what
 * Android runs on wallpapers), keyed by art. Worked out once, off the main
 * thread, as the library opens, from copies shrunk to [ArtSeedSize]: the
 * full-size art takes seconds, the small copies a few milliseconds each, so
 * the seed is ready before you can tap. Fills in as each is done.
 */
@Composable
private fun rememberArtSeeds(): Map<Int, Color> {
    val resources = LocalContext.current.resources
    val seeds = remember { mutableStateMapOf<Int, Color>() }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.Default) {
            for (show in Shows) {
                if (show.art in seeds) continue
                val bitmap = decodeSmall(resources, show.art) ?: continue
                val color = bitmap.asImageBitmap().themeColor(fallback = PodcastSeedColor)
                bitmap.recycle()
                withContext(Dispatchers.Main) { seeds[show.art] = color }
            }
        }
    }
    return seeds
}

/** Longest side of the art copies the theme colors are worked out from. */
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
 * Back closes Now Playing while it's open; the gesture first pulls the art
 * toward its tile, and cancelling it springs everything back. Added after the
 * activity's handler, so it gets back first. The top bar's back button lands
 * here too, with no gesture to follow.
 *
 * A plain callback rather than activity-compose 1.8's PredictiveBackHandler,
 * which stops taking back presses after a cancelled gesture.
 */
@Composable
private fun PlayerBackHandler(player: PlayerTransition) {
    val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher ?: return
    val callback = remember(player) {
        object : OnBackPressedCallback(false) {
            override fun handleOnBackProgressed(backEvent: BackEventCompat) = player.peek(backEvent.progress)
            override fun handleOnBackPressed() = player.close()
            override fun handleOnBackCancelled() = player.reopen()
        }
    }
    // Read here, not in the SideEffect, so opening and closing recompose this.
    val enabled = player.open
    SideEffect { callback.isEnabled = enabled }
    // Tied to the lifecycle like BackHandler's: callbacks join the dispatcher
    // at ON_START, so added any earlier, the activity's would land on top.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(dispatcher, lifecycleOwner, callback) {
        dispatcher.addCallback(lifecycleOwner, callback)
        onDispose { callback.remove() }
    }
}

/** Takes every touch that reaches it, so nothing underneath gets them. */
private fun Modifier.blockTouches() = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) awaitPointerEvent()
    }
}

/**
 * The shared element: the tile's art, flying between [PlayerTransition.tileBounds]
 * and the full screen. Its crop slides from the tile's centered one to Now
 * Playing's, and Now Playing's blur and wash come in as it lands, so at
 * either end it's exactly the tile or the backdrop.
 */
@Composable
private fun FlyingArt(episode: Episode, player: PlayerTransition, artHeight: Dp) {
    // Read here, not just in layout: the crop's alignment is a parameter.
    val t = player.art.value.coerceIn(0f, 1f)
    val target = episode.artAlignment as? BiasAlignment ?: BiasAlignment(0f, 0f)
    val alignment = BiasAlignment(lerp(0f, target.horizontalBias, t), lerp(0f, target.verticalBias, t))
    Box(
        modifier = Modifier
            .fillMaxSize()
            .layout { measurable, constraints ->
                val screen = Rect(0f, 0f, constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
                val bounds = lerp(player.tileBounds, screen, player.art.value)
                val placeable = measurable.measure(
                    Constraints.fixed(
                        bounds.width.roundToInt().coerceAtLeast(1),
                        bounds.height.roundToInt().coerceAtLeast(1),
                    ),
                )
                layout(constraints.maxWidth, constraints.maxHeight) {
                    placeable.place(bounds.left.roundToInt(), bounds.top.roundToInt())
                }
            },
    ) {
        Backdrop(
            art = episode.art,
            alignment = alignment,
            artHeight = artHeight,
            // The tile's corners, squaring off as it fills the screen.
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(lerpDp(player.tileCorner, 0.dp, t))),
            // Blur late: the art should read as the tile for most of the way.
            settle = { player.art.value.coerceIn(0f, 1f).let { it * it } },
        )
    }
}

/**
 * Back at the start; palette and overflow at the end. Shared by the library
 * and Now Playing, so it stays up through the transition: back is the same
 * button in both (it closes Now Playing while open), and the split button
 * folds into Now Playing's lone overflow button as [morph] goes 0 to 1.
 * Overflow toggles dark mode in both.
 */
@Composable
private fun GlassScope.PodcastTopBar(
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    onNextPalette: () -> Unit,
    morph: () -> Float,
) {
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = ScreenMargin, vertical = TopBarPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassIconButton(
            onClick = { backDispatcher?.onBackPressed() },
            size = TopBarButtonSize,
            width = GlassIconButtonWidth.Wide,
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
        Spacer(Modifier.weight(1f))
        // Palette leads; the overflow trails. Nothing to expand yet, so the
        // trailing half never stays checked: a tap just toggles the theme.
        GlassSplitButton(
            onLeadingClick = onNextPalette,
            checked = false,
            onCheckedChange = { onDarkChange(!dark) },
            size = TopBarButtonSize,
            trailingContentDescription = if (dark) "Switch to light theme" else "Switch to dark theme",
            trailingContent = {
                // Grows to the icon button's icon as the bar folds.
                Icon(
                    Icons.Rounded.MoreVert,
                    contentDescription = null,
                    modifier = Modifier.size(
                        lerpDp(
                            TopBarButtonSize.trailingIconSize,
                            TopBarButtonSize.iconButtonIconSize,
                            morph().coerceIn(0f, 1f),
                        ),
                    ),
                )
            },
            collapse = morph,
        ) {
            Icon(
                Icons.Rounded.Palette,
                contentDescription = "Change palette",
                modifier = Modifier.size(TopBarButtonSize.leadingIconSize),
            )
        }
    }
}

/**
 * New episodes in the hero carousel, each card carrying its show and
 * episode, then the rest of the shows as a flat list. Starts below the
 * header, ends [bottom] above the screen's bottom.
 */
@Composable
private fun CrateStage(
    player: PlayerTransition,
    top: Dp,
    bottom: Dp,
    onOpen: (Episode, LayoutCoordinates, Dp) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = top + 8.dp, bottom = bottom),
    ) {
        item(key = "carousel") {
            NewEpisodesCarousel(player = player, onOpen = onOpen)
        }
        item(key = "shows") {
            Text(
                text = "Your shows",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = ScreenMargin + 4.dp, top = 28.dp, bottom = 8.dp),
            )
        }
        items(LibraryShows, key = { it.show }) { episode ->
            ShowRow(episode = episode, player = player, onOpen = onOpen)
        }
    }
}

/**
 * M3's centered hero carousel: one big card in the middle, the cards either
 * side squished small; dragging squishes the masks while the art stays put
 * underneath. The big card shows its show and episode, in Now Playing's
 * type; they fade as a card shrinks away from the middle. Tapping the
 * middle card opens Now Playing, a side card brings it to the middle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewEpisodesCarousel(
    player: PlayerTransition,
    onOpen: (Episode, LayoutCoordinates, Dp) -> Unit,
) {
    val state = rememberCarouselState { NewShows.size }
    val scope = rememberCoroutineScope()
    val tiles = remember { arrayOfNulls<LayoutCoordinates>(NewShows.size) }
    HorizontalCenteredHeroCarousel(
        state = state,
        modifier = Modifier
            .fillMaxWidth()
            .height(CarouselHeight),
        itemSpacing = 8.dp,
        contentPadding = PaddingValues(horizontal = ScreenMargin),
    ) { index ->
        val episode = NewShows[index]
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned {
                    tiles[index] = it
                    player.onTilePlaced(episode, it)
                }
                // Its art is out flying (or filling the screen).
                .graphicsLayer { alpha = if (player.episode == episode) 0f else 1f }
                .maskClip(RoundedCornerShape(CarouselCorner))
                .clickable(
                    onClickLabel = if (index == state.currentItem) "Play latest episode" else "Show ${episode.show}",
                ) {
                    if (index == state.currentItem) {
                        tiles[index]?.let { onOpen(episode, it, CarouselCorner) }
                    } else {
                        scope.launch { state.animateScrollToItem(index) }
                    }
                },
        ) {
            Image(
                painter = painterResource(episode.art),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            Brush.verticalGradient(
                                0.4f to Color.Transparent,
                                1f to Color.Black.copy(alpha = 0.7f),
                            ),
                        )
                    },
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .graphicsLayer {
                        val info = carouselItemDrawInfo
                        // Follow the mask's left edge; only show on a big card.
                        translationX = info.maskRect.left
                        val range = info.maxSize - info.minSize
                        val grown = if (range <= 0f) 1f else (info.size - info.minSize) / range
                        alpha = ((grown - 0.6f) / 0.4f).coerceIn(0f, 1f)
                    }
                    .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            ) {
                Text(
                    text = episode.show,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * A show in the list: its art, its name and latest episode, and the
 * episode's length. Tapping it opens Now Playing, the art flying out from
 * the thumbnail.
 */
@Composable
private fun ShowRow(
    episode: Episode,
    player: PlayerTransition,
    onOpen: (Episode, LayoutCoordinates, Dp) -> Unit,
) {
    val art = remember { arrayOfNulls<LayoutCoordinates>(1) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Play latest episode") {
                art[0]?.let { onOpen(episode, it, ListArtCorner) }
            }
            .padding(horizontal = ScreenMargin + 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(episode.art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(ListArtSize)
                .onGloballyPositioned {
                    art[0] = it
                    player.onTilePlaced(episode, it)
                }
                .graphicsLayer { alpha = if (player.episode == episode) 0f else 1f }
                .clip(RoundedCornerShape(ListArtCorner)),
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = episode.show,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Episode ${episode.number} · ${episode.title}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = "${episode.durationMs / 60_000} min",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
