package dev.supergooey.liquidklass.scenes

import android.app.Activity
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import dev.supergooey.liquidklass.R
import dev.supergooey.liquidklass.components.GlassFabMenu
import dev.supergooey.liquidklass.components.GlassFabMenuDefaults
import dev.supergooey.liquidklass.components.GlassFabMenuItem
import dev.supergooey.liquidklass.components.GlassFabSize
import dev.supergooey.liquidklass.glass.GlassScope
import dev.supergooey.liquidklass.ui.theme.LiquidKlassTheme

private data class Album(val title: String, val artist: String, @DrawableRes val art: Int)

// Photos from Lorem Picsum (Unsplash license). Albums and artists are made up.
private val Albums = listOf(
    Album("Side B", "Velvet Hours", R.drawable.album_turntable),
    Album("Hanami", "Paper Lanterns", R.drawable.album_blossom),
    Album("Traveler", "metro nome", R.drawable.album_peaks),
    Album("Afterglow", "The Wattage", R.drawable.album_concert),
    Album("Violet Hour", "Juniper Kite", R.drawable.album_petunia),
    Album("Contrail", "Low Orbit", R.drawable.album_contrail),
    Album("Dune Sessions", "Saffron Sea", R.drawable.album_dunes),
    Album("Six Strings", "Holloway", R.drawable.album_guitar),
    Album("Lone Gull", "Marine Layer", R.drawable.album_gull),
    Album("Soft Focus", "Bokeh Club", R.drawable.album_bokeh),
    Album("Updraft", "Balloonist", R.drawable.album_balloon),
    Album("Make a Wish", "Seedhead", R.drawable.album_dandelion),
    Album("Golden Hour", "The Long Evenings", R.drawable.album_golden),
    Album("Night Market", "Lantern District", R.drawable.album_lanterns),
    Album("Bloom", "Ivy & Ash", R.drawable.album_branches),
    Album("Low Tide", "Harbor Lights", R.drawable.album_tide),
)

private val LibraryFilters = listOf("Albums", "Playlists", "Artists", "Stations")

/**
 * Theme seeds the menu cycles through. Starts on a lavender purple, for the
 * pink-lilac menu in the reference shot.
 */
internal val ThemeSeeds = listOf(
    Color(0xFF8E4EC6), // Lavender
    Color(0xFF3F6FD8), // Blue
    Color(0xFF1F9E94), // Teal
    Color(0xFF4CAF50), // Green
    Color(0xFFE0A030), // Amber
    Color(0xFFD8467E), // Pink
)

/** M3's FAB menu margin from the screen edges on compact windows. */
private val FabMargin = 16.dp
private val GridMargin = 12.dp
private val GridGutter = 8.dp
private val GridRowSpacing = 16.dp

/**
 * A music library: a two-column grid of album art with the glass FAB menu
 * at the bottom-end. Two of its items flip dark mode and cycle the theme's
 * seed color, so you can see the glass over different palettes.
 */
@Composable
fun MusicLibraryScene() {
    var expanded by remember { mutableStateOf(false) }
    var dark by remember { mutableStateOf(false) }
    var seedIndex by remember { mutableIntStateOf(0) }
    SystemBarIcons(dark = dark)
    val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val fabBottom = FabMargin + navBar

    LiquidKlassTheme(darkTheme = dark, seedColor = ThemeSeeds[seedIndex]) {
        GlassScope(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                // Let the last row scroll clear of the closed FAB.
                AlbumGrid(bottomPadding = fabBottom + GlassFabSize.Large.containerSize + GridMargin)

                GlassFabMenu(
                    expanded = expanded,
                    onExpandedChange = { expanded = it },
                    colors = GlassFabMenuDefaults.primaryColors(),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = FabMargin, bottom = fabBottom),
                ) {
                    // The first item sits nearest the FAB. The theme items keep
                    // the menu open so you can flip through looks under the glass.
                    GlassFabMenuItem(
                        onClick = { dark = !dark },
                        icon = {
                            Icon(
                                if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = null,
                            )
                        },
                        text = { Text(if (dark) "Light mode" else "Dark mode") },
                    )
                    GlassFabMenuItem(
                        onClick = { seedIndex = (seedIndex + 1) % ThemeSeeds.size },
                        icon = { Icon(Icons.Filled.Palette, contentDescription = null) },
                        text = { Text("Theme color") },
                    )
                    GlassFabMenuItem(
                        // Not wired up; only the FAB closes the menu.
                        onClick = {},
                        icon = { Icon(Icons.Filled.MusicNote, contentDescription = null) },
                        text = { Text("New playlist") },
                    )
                }
            }
        }
    }
}

/**
 * Dark status and nav bar icons on the light theme, light ones on the dark,
 * whatever the system theme. Restores the previous look on leaving the scene.
 */
@Composable
internal fun SystemBarIcons(dark: Boolean) {
    val view = LocalView.current
    val window = (view.context as? Activity)?.window ?: return
    val controller = remember(window, view) { WindowCompat.getInsetsController(window, view) }
    DisposableEffect(controller) {
        val status = controller.isAppearanceLightStatusBars
        val nav = controller.isAppearanceLightNavigationBars
        onDispose {
            controller.isAppearanceLightStatusBars = status
            controller.isAppearanceLightNavigationBars = nav
        }
    }
    SideEffect {
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }
}

/**
 * The music library's scrolling content: the "Library" header with its filter
 * chips, then the two-column grid of album art. Draws no background, so put
 * it on the color scheme's surface. Also the backdrop of the toolbar vs.
 * media controls scene.
 *
 * @param bottomPadding room under the last row, so it can scroll clear of
 * whatever floats at the bottom.
 */
@Composable
internal fun AlbumGrid(bottomPadding: Dp, modifier: Modifier = Modifier) {
    var filter by remember { mutableStateOf(LibraryFilters.first()) }
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = GridMargin,
            end = GridMargin,
            top = statusBar,
            bottom = bottomPadding,
        ),
        horizontalArrangement = Arrangement.spacedBy(GridGutter),
        verticalArrangement = Arrangement.spacedBy(GridRowSpacing),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            LibraryHeader(selected = filter, onSelect = { filter = it })
        }
        items(Albums) { album -> AlbumCard(album) }
    }
}

@Composable
private fun LibraryHeader(selected: String, onSelect: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Library",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 8.dp),
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LibraryFilters.forEach { label ->
                FilterChip(
                    selected = label == selected,
                    onClick = { onSelect(label) },
                    label = { Text(label) },
                )
            }
        }
    }
}

@Composable
private fun AlbumCard(album: Album) {
    Column {
        Image(
            painter = painterResource(album.art),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(20.dp)),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = album.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Text(
            text = album.artist,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}
