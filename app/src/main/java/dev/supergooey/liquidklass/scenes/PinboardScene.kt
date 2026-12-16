package dev.supergooey.liquidklass.scenes

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import dev.supergooey.liquidklass.R
import dev.supergooey.liquidklass.components.GlassAvatarSplitButton
import dev.supergooey.liquidklass.components.GlassButtonGroup
import dev.supergooey.liquidklass.components.GlassButtonGroupColors
import dev.supergooey.liquidklass.components.GlassFloatingToolbarDefaults
import dev.supergooey.liquidklass.components.GlassHorizontalFloatingToolbar
import dev.supergooey.liquidklass.components.GlassSplitButtonSize
import dev.supergooey.liquidklass.glass.GlassScope
import dev.supergooey.liquidklass.ui.theme.Typography
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * The scene's own palettes, by role, on purpose not Material You tonal
 * ones. Board titles and labels always sit on a darkened photo, so they stay
 * light in both.
 */
private class PinPalette(
    val isDark: Boolean,
    val background: Color,
    /** Text and icons on the background and on the glass. */
    val content: Color,
    /** The glass tint of the toolbar pill and the overflow button. */
    val glass: Color,
    /** The FAB. */
    val accent: Color,
    val onAccent: Color,
    /** The current destination's icon. */
    val selected: Color,
    /** The board label, over the photo's dark gradient. */
    val boardLabel: Color,
    val sticker: Color,
    val onSticker: Color,
    /** Loading placeholders, muted over the background. */
    val accents: List<Color>,
) {
    companion object {
        /** Warm ink with tomato, butter, cobalt and mint. */
        val Dark = PinPalette(
            isDark = true,
            background = Color(0xFF0E0C0B),
            content = Color(0xFFFFF6EC),
            glass = Color(0xFF26211F),
            accent = Color(0xFFFF5A36),
            onAccent = Color(0xFFFFF6EC),
            selected = Color(0xFFFFD84D),
            boardLabel = Color(0xFFFFD84D),
            sticker = Color(0xFF4FF0B4),
            onSticker = Color(0xFF0E0C0B),
            accents = listOf(
                Color(0xFFFF5A36), Color(0xFF4D6BFF), Color(0xFFFFD84D), Color(0xFF4FF0B4), Color(0xFFFF8AD8),
            ),
        )

        /** Icy white and navy with cobalt, sky and aqua. */
        val Light = PinPalette(
            isDark = false,
            background = Color(0xFFEFF4FF),
            content = Color(0xFF0B1B3F),
            glass = Color(0xFFF7F9FF),
            accent = Color(0xFF2F5BFF),
            onAccent = Color.White,
            selected = Color(0xFF2F5BFF),
            boardLabel = Color(0xFFA8D4FF),
            sticker = Color(0xFF7FE3FF),
            onSticker = Color(0xFF0B1B3F),
            accents = listOf(
                Color(0xFF2F5BFF), Color(0xFF38BDF8), Color(0xFF8C9EFF), Color(0xFF5EE0E6), Color(0xFFBFD3FF),
            ),
        )
    }
}

/** Every role [t] of the way from [a] to [b], for animating between palettes. */
private fun lerp(a: PinPalette, b: PinPalette, t: Float) = PinPalette(
    isDark = if (t < 0.5f) a.isDark else b.isDark,
    background = lerp(a.background, b.background, t),
    content = lerp(a.content, b.content, t),
    glass = lerp(a.glass, b.glass, t),
    accent = lerp(a.accent, b.accent, t),
    onAccent = lerp(a.onAccent, b.onAccent, t),
    selected = lerp(a.selected, b.selected, t),
    boardLabel = lerp(a.boardLabel, b.boardLabel, t),
    sticker = lerp(a.sticker, b.sticker, t),
    onSticker = lerp(a.onSticker, b.onSticker, t),
    accents = a.accents.zip(b.accents) { x, y -> lerp(x, y, t) },
)

private val LocalPinPalette = staticCompositionLocalOf { PinPalette.Light }

/** The scene's current palette. */
private val Pin: PinPalette
    @Composable @ReadOnlyComposable get() = LocalPinPalette.current

/** Text on a darkened photo: board titles. */
private val OnPhoto = Color(0xFFFFF6EC)

private fun colorSchemeFor(Pin: PinPalette) = if (Pin.isDark) {
    darkColorScheme(
        primary = Pin.accent,
        onPrimary = Pin.onAccent,
        primaryContainer = Pin.glass,
        onPrimaryContainer = Pin.content,
        background = Pin.background,
        onBackground = Pin.content,
        surface = Pin.background,
        onSurface = Pin.content,
    )
} else {
    lightColorScheme(
        primary = Pin.accent,
        onPrimary = Pin.onAccent,
        primaryContainer = Pin.glass,
        onPrimaryContainer = Pin.content,
        background = Pin.background,
        onBackground = Pin.content,
        surface = Pin.background,
        onSurface = Pin.content,
    )
}

/**
 * Google Sans Flex with its roundness axis all the way up, for the bubbly,
 * bold voice. [width] below 100 condenses it.
 */
private fun roundFlex(weight: Int, opticalSize: Float, width: Float = 100f) = FontFamily(
    Font(
        resId = R.font.google_sans_flex,
        weight = FontWeight(weight),
        variationSettings = FontVariation.Settings(
            FontVariation.weight(weight),
            FontVariation.width(width),
            FontVariation.Setting("ROND", 100f),
            FontVariation.Setting("opsz", opticalSize),
        ),
    ),
)

private val TabLabelStyle = TextStyle(
    fontFamily = roundFlex(weight = 700, opticalSize = 14f),
    fontWeight = FontWeight.Bold,
    fontSize = 14.sp,
)

private val HandleStyle = TextStyle(
    fontFamily = roundFlex(weight = 700, opticalSize = 14f),
    fontWeight = FontWeight.Bold,
    fontSize = 14.sp,
)

private val BoardTitleStyle = TextStyle(
    fontFamily = roundFlex(weight = 1000, opticalSize = 144f, width = 62f),
    fontWeight = FontWeight.Black,
    fontSize = 104.sp,
    lineHeight = 0.9.em,
    letterSpacing = (-0.01).em,
)

private val StickerStyle = TextStyle(
    fontFamily = roundFlex(weight = 900, opticalSize = 14f),
    fontWeight = FontWeight.Black,
    fontSize = 13.sp,
)

private val Tabs = listOf("For you", "Following")

/** Gap between tiles: the "little gap" of a full-bleed photo grid. */
private val TileGap = 3.dp
private val TileCorner = 4.dp
private val TopBarHeight = 64.dp



/**
 * A Pinterest-style feed: a full-bleed photo grid (uniform tiles between big boards) under small glass
 * feed tabs, with the user's photo-and-glass split button in
 * the top bar and the glass floating toolbar at the bottom.
 * Swiping or tapping a tab pages between feeds.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PinboardScene() {
    var dark by remember { mutableStateOf(false) }
    val t by animateFloatAsState(
        targetValue = if (dark) 1f else 0f,
        animationSpec = tween(durationMillis = 450),
        label = "mode",
    )
    val palette = lerp(PinPalette.Light, PinPalette.Dark, t)
    SystemBarIcons(dark = palette.isDark)
    MaterialExpressiveTheme(
        colorScheme = colorSchemeFor(palette),
        motionScheme = MotionScheme.expressive(),
        typography = Typography,
    ) {
        CompositionLocalProvider(
            LocalPinPalette provides palette,
            LocalContentColor provides palette.content,
        ) {
            Pinboard(onToggleMode = { dark = !dark })
        }
    }
}

@Composable
private fun Pinboard(onToggleMode: () -> Unit) {
    val pagerState = rememberPagerState { Tabs.size }
    val scope = rememberCoroutineScope()

    val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // No top padding: the hero runs up under the tabs and status bar.
    val gridPadding = PaddingValues(
        bottom = navBar + GlassFloatingToolbarDefaults.ContainerHeight + 32.dp,
    )

    GlassScope(
        modifier = Modifier
            .fillMaxSize()
            .background(Pin.background),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1,
            ) { page ->
                FeedPage(page = page, contentPadding = gridPadding)
            }

            Row(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .fillMaxWidth()
                    .height(TopBarHeight)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FeedTabs(
                    pagerState = pagerState,
                    onTabClick = { index ->
                        scope.launch {
                            pagerState.animateScrollToPage(
                                page = index,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            )
                        }
                    },
                )
                Spacer(Modifier.weight(1f))
                ProfileButton(onOverflowClick = onToggleMode)
            }

            PinboardToolbar(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = 16.dp),
            )
        }
    }
}

/**
 * The signed-in user: their photo on one side, a round glass overflow button
 * on the other. For now the overflow just flips light and dark.
 */
@Composable
private fun GlassScope.ProfileButton(onOverflowClick: () -> Unit) {
    GlassAvatarSplitButton(
        avatar = painterResource(R.drawable.avatar_me),
        avatarContentDescription = "Your profile",
        onAvatarClick = {},
        onTrailingClick = onOverflowClick,
        trailingContentDescription = "Switch light and dark",
        size = GlassSplitButtonSize.Small,
        avatarWidth = 56.dp,
        trailingContainerColor = Pin.glass,
        trailingContentColor = Pin.content,
    )
}

/** The glass floating toolbar, its + always out. Home is the current destination. */
@Composable
private fun GlassScope.PinboardToolbar(modifier: Modifier = Modifier) {
    GlassHorizontalFloatingToolbar(
        showFab = true,
        onFabClick = {},
        modifier = modifier,
        colors = GlassFloatingToolbarDefaults.colors(
            toolbarContainerColor = Pin.glass,
            toolbarContentColor = Pin.content,
            fabContainerColor = Pin.accent,
            fabContentColor = Pin.onAccent,
        ),
    ) {
        IconButton(onClick = {}) {
            Icon(painterResource(R.drawable.ic_home), contentDescription = "Home", tint = Pin.selected)
        }
        IconButton(onClick = {}) {
            Icon(painterResource(R.drawable.ic_search), contentDescription = "Search")
        }
        IconButton(onClick = {}) {
            Icon(painterResource(R.drawable.ic_chat), contentDescription = "Messages")
        }
        IconButton(onClick = {}) {
            Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
        }
    }
}

// ---------------------------------------------------------------------------
// Tabs
// ---------------------------------------------------------------------------

/**
 * The feeds as a small glass connected button group, single-select. It
 * follows the pager, switching over halfway through a swipe.
 */
@Composable
private fun GlassScope.FeedTabs(pagerState: PagerState, onTabClick: (Int) -> Unit) {
    GlassButtonGroup(
        checked = Tabs.indices.map { it == pagerState.currentPage },
        onCheckedChange = { index, _ -> onTabClick(index) },
        size = GlassSplitButtonSize.Small,
        role = Role.Tab,
        colors = GlassButtonGroupColors(
            containerColor = Pin.glass,
            contentColor = Pin.content,
            checkedContainerColor = Pin.accent,
            checkedContentColor = Pin.onAccent,
        ),
    ) { index ->
        Text(text = Tabs[index], style = TabLabelStyle, maxLines = 1)
    }
}

// ---------------------------------------------------------------------------
// Feed
// ---------------------------------------------------------------------------

private sealed interface FeedItem {
    val url: String

    data class Photo(override val url: String, val tint: Int) : FeedItem
    data class Board(override val url: String, val title: String, val count: Int, val hero: Boolean = false) : FeedItem
}

/** The small tiles' shape, width over height: all the same, a little portrait. */
private const val TileRatio = 0.8f

/** Small tiles between each pair of large ones: whole rows at 2 or 3 columns. */
private const val RunLength = 6

private val BoardTitles = listOf(
    listOf("DUSK", "BLOOM", "DRIFT", "SALT", "GLOW"),
    listOf("FERAL", "NOISE", "FRESH", "TIDE", "HAZE"),
)

/**
 * Each tab's feed, in its own order: a full-bleed hero board first, then
 * runs of [RunLength] uniform photos with a full-width board between runs.
 */
private fun feedFor(tab: Int): List<FeedItem> {
    val random = Random(tab * 31 + 7)
    val urls = SampleImageUrls.shuffled(random) + SampleImageUrls.shuffled(random)
    val titles = BoardTitles[tab % BoardTitles.size]
    val items = mutableListOf<FeedItem>(FeedItem.Board(urls[0], titles[0], count = 58 - tab * 13, hero = true))
    urls.drop(1).chunked(RunLength).filter { it.size == RunLength }.forEachIndexed { run, chunk ->
        chunk.forEachIndexed { i, url ->
            items += FeedItem.Photo(url, tint = run * RunLength + i + tab)
        }
        items += FeedItem.Board(
            url = urls[(run * 7 + 5) % urls.size],
            title = titles[(run + 1) % titles.size],
            count = 24 + run * 9 + tab * 5,
        )
    }
    return items
}

@Composable
private fun FeedPage(page: Int, contentPadding: PaddingValues) {
    val items = remember(page) { feedFor(page) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Whole rows either way, since a run is 6.
        val columns = if (maxWidth < 600.dp) 2 else 3
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(TileGap),
            horizontalArrangement = Arrangement.spacedBy(TileGap),
        ) {
            items.forEachIndexed { index, item ->
                when (item) {
                    is FeedItem.Photo -> item(key = "p$index") { PhotoTile(item) }
                    is FeedItem.Board -> item(key = "b$index", span = { GridItemSpan(maxLineSpan) }) { BoardTile(item) }
                }
            }
        }
    }
}

/** Just the photo, cropped to its tile. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PhotoTile(item: FeedItem.Photo) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(TileRatio)
            .graphicsLayer {
                shape = RoundedCornerShape(TileCorner)
                clip = true
            }
            // Placeholder while the photo loads: a muted accent, not grey.
            .background(Pin.accents[item.tint % Pin.accents.size].copy(alpha = 0.28f).compositeOver(Pin.background)),
    ) {
        AsyncImage(
            model = item.url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * A full-width board: one photo under a giant condensed title, with a
 * sticker. The hero is taller and goes edge to edge up under the top bar, so
 * it has square corners and no sticker (the avatar would cover it).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BoardTile(item: FeedItem.Board) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(if (item.hero) 0.72f else 1.1f)
            .graphicsLayer {
                shape = RoundedCornerShape(if (item.hero) 0.dp else TileCorner)
                clip = true
            }
            .background(Pin.accents.last().copy(alpha = 0.28f).compositeOver(Pin.background)),
    ) {
        AsyncImage(
            model = item.url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.35f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.6f),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        ) {
            Text(
                text = "BOARD · ${item.count} PINS",
                style = HandleStyle,
                color = Pin.boardLabel,
            )
            Text(
                text = item.title,
                style = BoardTitleStyle,
                color = OnPhoto,
                maxLines = 1,
            )
        }
        if (item.hero) return@Box
        val sticker = MaterialShapes.SoftBurst.toShape()
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(14.dp)
                .size(68.dp)
                .rotate(-14f)
                .background(Pin.sticker, sticker),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = "NEW", style = StickerStyle, color = Pin.onSticker)
        }
    }
}
