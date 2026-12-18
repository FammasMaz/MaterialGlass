package dev.supergooey.liquidklass.scenes

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import coil3.compose.AsyncImage
import dev.supergooey.liquidklass.R
import dev.supergooey.liquidklass.components.GlassSplitButton
import dev.supergooey.liquidklass.components.GlassSplitButtonDefaults
import dev.supergooey.liquidklass.components.PressShape
import dev.supergooey.liquidklass.components.PressSpring
import dev.supergooey.liquidklass.glass.GlassCorners
import dev.supergooey.liquidklass.glass.GlassScope
import dev.supergooey.liquidklass.ui.theme.LiquidKlassTheme
import kotlin.math.roundToInt

/** Starts on Google blue; the filter button steps through the shared seed swatches from there. */
private val StartSeed = Seeds.indexOf(Color(0xFF4285F4))

private val BarMargin = 16.dp
private val BarTopGap = 8.dp
private val BarHeight = 56.dp
private val CellSpacing = 2.dp
/** About three columns on a phone: fewer, bigger photos. */
private val MinCellSize = 128.dp

/** A selected photo shrinks into its cell and rounds off, as in Photos. */
private val SelectedInset = 10.dp
private val SelectedCorner = 16.dp
private val CheckBadgeSize = 24.dp

/** Icon-only leading side: a little wider than tall, like Photos' filter button. */
private val FilterPadding = PaddingValues(horizontal = 18.dp)

/** The month label: M3's leading padding, as the label side of a split button. */
private val MonthPadding = PaddingValues(horizontal = 24.dp)

// Photos from Lorem Picsum (Unsplash license), shared with the music library.
private val Photos = listOf(
    R.drawable.album_turntable, R.drawable.album_blossom, R.drawable.album_peaks, R.drawable.album_concert,
    R.drawable.album_petunia, R.drawable.album_contrail, R.drawable.album_dunes, R.drawable.album_guitar,
    R.drawable.album_gull, R.drawable.album_bokeh, R.drawable.album_balloon, R.drawable.album_dandelion,
    R.drawable.album_golden, R.drawable.album_lanterns, R.drawable.album_branches, R.drawable.album_tide,
)

private val Months = listOf("December" to 9, "November" to 12, "October" to 9)

private sealed interface GridEntry {
    val month: Int

    data class Header(override val month: Int) : GridEntry
    data class Photo(override val month: Int, @DrawableRes val res: Int) : GridEntry
}

/**
 * Newest month first. The first month has no header row: the split button's
 * label is its header, and it follows the scroll.
 */
private val Entries: List<GridEntry> = buildList {
    Months.forEachIndexed { m, (_, count) ->
        if (m > 0) add(GridEntry.Header(m))
        repeat(count) { j -> add(GridEntry.Photo(m, Photos[(j * 7 + m * 5) % Photos.size])) }
    }
}

/**
 * A rebuild of the iOS Google Photos top bar: a filter button and a month
 * pill as one glass split button, centered, with "⋯" at the end.
 *
 * The month pill follows the scroll and is the split button's checked side:
 * tap it to select every photo in that month. It deepens from
 * primaryContainer to primary (the same container-plus-accent rule as the
 * other components), the photos shrink into their cells with check badges,
 * and a "× count" pill comes in at the start; tap it (or the month again)
 * to clear.
 *
 * For judging the glass over different palettes, the filter button steps
 * through the theme's seed colors, and "⋯" switches light and dark (it keeps
 * Photos' overflow icon, to look the part).
 */
@Composable
fun PhotosScene() {
    var selectedMonth by remember { mutableStateOf<Int?>(null) }
    var dark by remember { mutableStateOf(false) }
    var seedIndex by remember { mutableIntStateOf(StartSeed) }
    SystemBarIcons(dark = dark)

    LiquidKlassTheme(darkTheme = dark, seedColor = Seeds[seedIndex]) {
        PhotosScreen(
            selectedMonth = selectedMonth,
            onSelectedMonthChange = { selectedMonth = it },
            onFilterClick = { seedIndex = (seedIndex + 1) % Seeds.size },
            onOverflowClick = { dark = !dark },
            dark = dark,
        )
    }
}

/** The seed the Photos scene starts on. */
internal val PhotosStartSeed: Color? = Seeds[StartSeed]

/** The grid index of November's header, the second month's. */
internal val PhotosNovemberHeader: Int = Entries.indexOfFirst { it is GridEntry.Header && it.month == 1 }

/** The month the grid's scrolled to, as [PhotosScreen]'s split button shows it. */
internal fun LazyGridState.photosMonth(): Int = Entries.getOrNull(firstVisibleItemIndex)?.month ?: 0

/**
 * The Photos screen in the current theme, its state hoisted so a host can
 * drive it (the scene, or the sizzle reel's scripted demo).
 * [onSplitButtonPlaced] reports where the split button is.
 */
@Composable
internal fun PhotosScreen(
    selectedMonth: Int?,
    onSelectedMonthChange: (Int?) -> Unit,
    onFilterClick: () -> Unit,
    onOverflowClick: () -> Unit,
    dark: Boolean,
    modifier: Modifier = Modifier,
    gridState: LazyGridState = rememberLazyGridState(),
    onSplitButtonPlaced: (LayoutCoordinates) -> Unit = {},
) {
    val month by remember(gridState) { derivedStateOf { gridState.photosMonth() } }
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    GlassScope(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface),
        ) {
            // Runs under the status bar and the glass, like Photos, so
            // there's something to refract even at rest.
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(MinCellSize),
                contentPadding = PaddingValues(bottom = navBar),
                horizontalArrangement = Arrangement.spacedBy(CellSpacing),
                verticalArrangement = Arrangement.spacedBy(CellSpacing),
                modifier = Modifier.fillMaxSize(),
            ) {
                Entries.forEach { entry ->
                    when (entry) {
                        is GridEntry.Header -> item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = Months[entry.month].first,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(start = BarMargin, top = 24.dp, bottom = 12.dp),
                            )
                        }
                        is GridEntry.Photo -> item {
                            PhotoCell(entry.res, selected = entry.month == selectedMonth)
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = statusBar + BarTopGap, start = BarMargin, end = BarMargin),
            ) {
                ClearSelectionPill(
                    count = selectedMonth?.let { Months[it].second },
                    onClick = { onSelectedMonthChange(null) },
                    modifier = Modifier.align(Alignment.CenterStart),
                )
                GlassSplitButton(
                    onLeadingClick = onFilterClick,
                    checked = selectedMonth == month,
                    onCheckedChange = { onSelectedMonthChange(if (it) month else null) },
                    colors = GlassSplitButtonDefaults.primaryColors(),
                    leadingContentPadding = FilterPadding,
                    trailingContentPadding = MonthPadding,
                    trailingContentDescription = null,
                    trailingStateDescription = { if (it) "Month selected" else "Month not selected" },
                    trailingContent = { MonthLabel(month) },
                    modifier = Modifier
                        .align(Alignment.Center)
                        .onPlaced(onSplitButtonPlaced),
                ) {
                    Icon(Icons.Filled.FilterList, contentDescription = "Change theme color")
                }
                GlassCircleButton(
                    onClick = onOverflowClick,
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    Icon(Icons.Filled.MoreHoriz, contentDescription = if (dark) "Light mode" else "Dark mode")
                }
            }
        }
    }
}

/**
 * The month you've scrolled to, rolling up to an older month and down to a
 * newer one. Its size animates, and the glass follows it.
 */
@Composable
private fun MonthLabel(month: Int) {
    AnimatedContent(
        targetState = month,
        transitionSpec = {
            val older = targetState > initialState
            val enter = slideInVertically { if (older) it else -it } + fadeIn()
            val exit = slideOutVertically { if (older) -it else it } + fadeOut()
            (enter togetherWith exit).using(SizeTransform(clip = false))
        },
        label = "Month",
    ) { m ->
        Text(Months[m].first)
    }
}

/** A square photo that, selected, shrinks into its cell, rounds off and gets a check badge. */
@Composable
private fun PhotoCell(@DrawableRes res: Int, selected: Boolean) {
    val t by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = GlassSplitButtonDefaults.MotionScheme.defaultSpatialSpec(),
        label = "Selected",
    )
    val tc = t.coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        // Coil decodes at the cell's size (and caches it), instead of the
        // full-size JPEG for every cell.
        AsyncImage(
            model = res,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .padding(SelectedInset * tc)
                .clip(RoundedCornerShape(SelectedCorner * tc)),
        )
        if (tc > 0f) {
            Box(
                modifier = Modifier
                    .padding(4.dp)
                    .size(CheckBadgeSize)
                    .graphicsLayer {
                        alpha = tc
                        scaleX = t
                        scaleY = t
                    }
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/**
 * Photos' "× count" pill, in while there's a selection. It grows out of
 * nothing and shrinks back away (glass scale), keeping its last count while
 * it leaves.
 */
@Composable
private fun GlassScope.ClearSelectionPill(count: Int?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    var lastCount by remember { mutableIntStateOf(0) }
    if (count != null) lastCount = count
    val visible = count != null
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = GlassSplitButtonDefaults.checkedSpec(),
        label = "Clear pill",
    )
    GlassPressable(
        onClick = onClick,
        enabled = visible,
        scale = scale,
        restCorner = BarHeight / 2,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Close, contentDescription = "Clear selection")
            Text("$lastCount")
        }
    }
}

/** A 56dp glass circle in the bar's look. */
@Composable
private fun GlassScope.GlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    GlassPressable(onClick = onClick, restCorner = BarHeight / 2, minWidth = BarHeight, modifier = modifier) {
        Box(Modifier.size(BarHeight), contentAlignment = Alignment.Center) { content() }
    }
}

/**
 * A lone glass piece in the bar, pressing like the split button's sides:
 * squishes and scales up from its center as [PressShape] says, on the same
 * calm springs. [scale] shrinks the glass (and fades its content) away.
 */
@Composable
private fun GlassScope.GlassPressable(
    onClick: () -> Unit,
    restCorner: Dp,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    scale: Float = 1f,
    minWidth: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val press = remember { Animatable(0f) }
    PressSpring(interactionSource, press, GlassSplitButtonDefaults.MotionScheme.slowSpatialSpec())
    val squish by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = GlassSplitButtonDefaults.MotionScheme.fastSpatialSpec(),
        label = "Squish",
    )

    Box(
        modifier = modifier
            .layout { measurable, _ ->
                // Measure the content at rest, then grow it about its center.
                val height = BarHeight.toPx()
                val natural = measurable.maxIntrinsicWidth(height.roundToInt()).coerceAtLeast(minWidth.roundToPx())
                val p = press.value.coerceAtLeast(0f)
                val w = natural * PressShape.scale(p)
                val h = height * PressShape.scale(p)
                val placeable = measurable.measure(Constraints.fixed(w.roundToInt(), h.roundToInt()))
                layout(natural, height.roundToInt()) {
                    placeable.place(((natural - placeable.width) / 2f).roundToInt(), ((height - placeable.height) / 2f).roundToInt())
                }
            }
            .glass(
                corners = GlassCorners(lerp(restCorner, PressShape.corner(BarHeight), squish)),
                tint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = GlassSplitButtonDefaults.TintAlpha),
                scale = scale.coerceAtLeast(0f),
                appearance = GlassSplitButtonDefaults.Appearance,
            )
            .graphicsLayer { alpha = scale.coerceIn(0f, 1f) }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onPrimaryContainer,
            LocalTextStyle provides MaterialTheme.typography.titleMedium,
        ) {
            content()
        }
    }
}
