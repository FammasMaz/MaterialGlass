package dev.supergooey.liquidklass.scenes

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.supergooey.liquidklass.R
import dev.supergooey.liquidklass.components.GlassFabMenu
import dev.supergooey.liquidklass.components.GlassFabMenuItem
import dev.supergooey.liquidklass.components.GlassFabSize
import dev.supergooey.liquidklass.components.GlassIconButton
import dev.supergooey.liquidklass.components.GlassIconButtonWidth
import dev.supergooey.liquidklass.components.GlassSplitButton
import dev.supergooey.liquidklass.components.GlassSplitButtonSize
import dev.supergooey.liquidklass.glass.GlassScope
import dev.supergooey.liquidklass.ui.theme.LiquidKlassTheme

private data class Show(val name: String, @DrawableRes val art: Int)

// The Now Playing art, then album photos from Lorem Picsum (Unsplash
// license) standing in for show art. Shows are made up.
private val Shows = listOf(
    Show("Tall Grass", R.drawable.dragonite),
    Show("Three Sword Style", R.drawable.zoro),
    Show("Countryside", R.drawable.scenery),
    Show("Crate Diggers", R.drawable.album_turntable),
    Show("Slow Spring", R.drawable.album_blossom),
    Show("Summit Notes", R.drawable.album_peaks),
    Show("Encore", R.drawable.album_concert),
    Show("Garden Party", R.drawable.album_petunia),
    Show("Flight Deck", R.drawable.album_contrail),
    Show("Shifting Sands", R.drawable.album_dunes),
    Show("Six Strings Daily", R.drawable.album_guitar),
    Show("Coastal Radio", R.drawable.album_gull),
    Show("Out of Focus", R.drawable.album_bokeh),
    Show("Hot Air", R.drawable.album_balloon),
    Show("Small Wishes", R.drawable.album_dandelion),
    Show("Golden Hour", R.drawable.album_golden),
    Show("Night Market", R.drawable.album_lanterns),
    Show("Field Guide", R.drawable.album_branches),
    Show("Low Tide", R.drawable.album_tide),
)

private const val GridColumns = 3
private val ScreenMargin = 16.dp

/** M3's FAB menu margin from the screen edges on compact windows. */
private val FabMargin = 16.dp

private val TopBarButtonSize = GlassSplitButtonSize.Small
private val TopBarPadding = 8.dp

/**
 * The FAB menu's unroll merge here: tighter than the 60dp default, so items
 * pinch off from each other sooner over the busy tiles. Picked on the phone.
 */
private val FabTravelMerge = 40.dp

/**
 * A podcast library: a gapless grid of show tiles that scrolls under a fixed
 * glass layer, the back button and a search / overflow split button at the
 * top and the FAB menu at the bottom-end. Nothing in the grid is glass.
 *
 * The tiles run full bleed, under the header and status bar. Starts on Now
 * Playing's green, dark; the overflow button toggles dark mode and the FAB
 * menu's "Change palette" item cycles the theme's seed color. Nothing
 * navigates yet.
 */
@Composable
fun PodcastLibraryScene() {
    var dark by remember { mutableStateOf(true) }
    var seedIndex by remember { mutableIntStateOf(ThemeSeeds.indexOf(PodcastSeedColor).coerceAtLeast(0)) }
    SystemBarIcons(dark = dark)

    LiquidKlassTheme(darkTheme = dark, seedColor = ThemeSeeds[seedIndex]) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            PodcastLibrary(
                dark = dark,
                onDarkChange = { dark = it },
                onNextPalette = { seedIndex = (seedIndex + 1) % ThemeSeeds.size },
            )
        }
    }
}

@Composable
private fun PodcastLibrary(
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    onNextPalette: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fabBottom = FabMargin + navBar
    val headerHeight = statusBar + TopBarButtonSize.height + TopBarPadding * 2

    GlassScope(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface),
        ) {
            ShowGrid(
                headerHeight = headerHeight,
                // Let the last row scroll clear of the closed FAB.
                bottom = fabBottom + GlassFabSize.Medium.containerSize + FabMargin,
            )

            LibraryTopBar(dark = dark, onDarkChange = onDarkChange)

            GlassFabMenu(
                expanded = menuExpanded,
                onExpandedChange = { menuExpanded = it },
                travelMergeRadius = FabTravelMerge,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = FabMargin, bottom = fabBottom),
            ) {
                // The first item sits nearest the FAB. Change palette keeps the
                // menu open, so you can flip through looks under the glass; the
                // rest only close it.
                val close = { menuExpanded = false }
                GlassFabMenuItem(
                    onClick = onNextPalette,
                    icon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                    text = { Text("Change palette") },
                )
                GlassFabMenuItem(
                    onClick = close,
                    icon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    text = { Text("Search podcasts") },
                )
                GlassFabMenuItem(
                    onClick = close,
                    icon = { Icon(Icons.Rounded.RssFeed, contentDescription = null) },
                    text = { Text("Follow an RSS feed") },
                )
                GlassFabMenuItem(
                    onClick = close,
                    icon = { Icon(Icons.Rounded.Leaderboard, contentDescription = null) },
                    text = { Text("Top charts") },
                )
            }
        }
    }
}

/** Back at the start; search and overflow at the end. Overflow toggles dark mode. */
@Composable
private fun GlassScope.LibraryTopBar(dark: Boolean, onDarkChange: (Boolean) -> Unit) {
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
        // Search leads; the overflow trails. Nothing to expand yet, so the
        // trailing half never stays checked: a tap just toggles the theme.
        GlassSplitButton(
            onLeadingClick = {},
            checked = false,
            onCheckedChange = { onDarkChange(!dark) },
            size = TopBarButtonSize,
            trailingContentDescription = if (dark) "Switch to light theme" else "Switch to dark theme",
            trailingContent = {
                Icon(
                    Icons.Rounded.MoreVert,
                    contentDescription = null,
                    modifier = Modifier.size(TopBarButtonSize.trailingIconSize),
                )
            },
        ) {
            Icon(
                Icons.Rounded.Search,
                contentDescription = "Search",
                modifier = Modifier.size(TopBarButtonSize.leadingIconSize),
            )
        }
    }
}

/**
 * The scrolling content: the "Your podcasts" title, then the tiles, full
 * bleed with no gaps between them. Starts below the header.
 */
@Composable
private fun ShowGrid(headerHeight: Dp, bottom: Dp) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(GridColumns),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = headerHeight, bottom = bottom),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = "Your podcasts",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = ScreenMargin + 4.dp, top = 4.dp, bottom = 16.dp),
            )
        }
        items(Shows) { show -> ShowTile(show) }
    }
}

/**
 * A square show tile: the art with the show's name set over its bottom, so
 * the photos read as podcast covers.
 */
@Composable
private fun ShowTile(show: Show) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f),
    ) {
        Image(
            painter = painterResource(show.art),
            contentDescription = show.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val scrim = Brush.verticalGradient(
                        0.5f to Color.Black.copy(alpha = 0f),
                        1f to Color.Black.copy(alpha = 0.6f),
                    )
                    onDrawWithContent {
                        drawContent()
                        drawRect(scrim)
                    }
                },
        )
        Text(
            text = show.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp),
        )
    }
}
