package dev.supergooey.liquidklass.scenes

import androidx.compose.animation.core.Spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import dev.supergooey.liquidklass.components.GlassButtonGroup
import dev.supergooey.liquidklass.components.GlassFabMenu
import dev.supergooey.liquidklass.components.GlassFabMenuItem
import dev.supergooey.liquidklass.components.GlassFabSize
import dev.supergooey.liquidklass.components.GlassFloatingToolbarDefaults
import dev.supergooey.liquidklass.components.GlassHorizontalFloatingToolbar
import dev.supergooey.liquidklass.components.GlassMediaControls
import dev.supergooey.liquidklass.components.GlassMediaControlsDefaults
import dev.supergooey.liquidklass.components.GlassSplitButton
import dev.supergooey.liquidklass.components.GlassSplitButtonDefaults
import dev.supergooey.liquidklass.components.GlassSplitButtonSize
import dev.supergooey.liquidklass.glass.GlassScope
import dev.supergooey.liquidklass.ui.theme.LiquidKlassTheme
import kotlin.math.roundToInt

/** M3's named spring stiffnesses, for the speed chips. */
private enum class Speed(val label: String, val stiffness: Float) {
    VeryLow("Very low", Spring.StiffnessVeryLow),
    Low("Low", Spring.StiffnessLow),
    MediumLow("Medium low", Spring.StiffnessMediumLow),
    Medium("Medium", Spring.StiffnessMedium),
}

/** The blue from the seed swatches. */
private val DefaultSeed = Color(0xFF4285F4)

/** Everything the tweaks sheet sets. Merge radii in dp. */
private data class Tweaks(
    val dark: Boolean = true,
    val seed: Color? = DefaultSeed,
    val travelMerge: Float = GlassFloatingToolbarDefaults.TravelMergeRadius.value,
    val speed: Speed = Speed.VeryLow,
    val recenter: Boolean = true,
    val splitGap: Float = GlassSplitButtonDefaults.Gap.value,
)


private val GroupLabels = listOf("Day", "Week", "Month")

/** The tweaks sheet is hidden for now; flip this to bring it back. */
private const val ShowTweaks = false

private val ControlsSpacing = 32.dp
private val ControlsMargin = 16.dp

/** From the status bar to the split button. */
private val TopGap = 48.dp

/** From the bottom of the group to the nav bar (or the sheet's handle). */
private val BottomGap = 64.dp

/**
 * The glass FAB menu, media controls and floating toolbar stacked near the
 * bottom of a themed dot grid, driven by one state so they animate together:
 * the play button, the toolbar's Home button and the menu's FAB all toggle
 * it. Side buttons out of the play button, FAB out of the pill, items out of
 * the FAB, for comparing all three side by side. The FAB menu takes the
 * travel merge and speed tweaks. A tweaks sheet (hidden for now, see
 * [ShowTweaks]) sets the travel merge and speed, the toolbar's recentering,
 * and the theme; hidden, the defaults in [Tweaks] apply.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolbarVsMediaScene() {
    var out by remember { mutableStateOf(false) }
    var tweaks by remember { mutableStateOf(Tweaks()) }

    val navBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    // Room for the sheet's peeking drag handle, when it's there.
    val sheetPeekHeight = if (ShowTweaks) DragHandleHeight + navBarHeight else navBarHeight
    val scaffoldState = rememberBottomSheetScaffoldState()
    var contentSize by remember { mutableStateOf(IntSize.Zero) }

    LiquidKlassTheme(darkTheme = tweaks.dark, seedColor = tweaks.seed) {
        val content: @Composable () -> Unit = {
            GlassScope(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface)
                        .onSizeChanged { contentSize = it },
                ) {
                    DotGrid()

                    // Up top. Its trailing side toggles the shared state:
                    // a circle while everything else is out.
                    GlassSplitButton(
                        onLeadingClick = {},
                        checked = out,
                        onCheckedChange = { out = it },
                        gap = tweaks.splitGap.dp,
                        // Same family as the others: checked deepens to primary,
                        // like the play button and the FAB menu's close button.
                        colors = GlassSplitButtonDefaults.primaryColors(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = statusBarHeight + TopGap),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                        Text("Send")
                    }

                    // Under it, the button group in the split button's
                    // look, single-select.
                    var selected by remember { mutableIntStateOf(0) }
                    GlassButtonGroup(
                        checked = GroupLabels.indices.map { it == selected },
                        onCheckedChange = { index, _ -> selected = index },
                        role = Role.RadioButton,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = statusBarHeight + TopGap + GlassSplitButtonSize.Medium.height + ControlsSpacing),
                    ) { index ->
                        Text(GroupLabels[index])
                    }

                    // The resting group, FAB over media controls over
                    // toolbar, bottom-aligned with a roomy gap above the nav
                    // bar (or the sheet's handle). The FAB's small, to
                    // compare with the toolbar's.
                    val fabSize = GlassFabSize.Baseline
                    val controlsBottom = sheetPeekHeight + BottomGap

                    // With the sheet showing, moves up only once the sheet
                    // would cover the group, keeping it ControlsMargin above
                    // the sheet's top. Read in placement, so dragging doesn't
                    // recompose.
                    val rideWithSheet = Modifier.offset {
                        val sheetTop = runCatching { scaffoldState.bottomSheetState.requireOffset() }
                            .getOrNull() ?: return@offset IntOffset.Zero
                        val groupBottom = contentSize.height - controlsBottom.toPx()
                        val overlap = groupBottom + ControlsMargin.toPx() - sheetTop
                        IntOffset(0, -overlap.coerceAtLeast(0f).roundToInt())
                    }

                    // Above the media controls, its FAB centered over them:
                    // end-aligned (its items hang off the FAB's trailing
                    // edge), with whatever end margin centers the FAB. The
                    // items open up into empty space instead of over the others.
                    val fabEndMargin = with(LocalDensity.current) {
                        ((contentSize.width.toDp() - fabSize.containerSize) / 2).coerceAtLeast(0.dp)
                    }
                    GlassFabMenu(
                        expanded = out,
                        fabSize = fabSize,
                        onExpandedChange = { out = it },
                        travelMergeRadius = tweaks.travelMerge.dp,
                        expansionStiffness = tweaks.speed.stiffness,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .then(rideWithSheet)
                            .padding(
                                end = fabEndMargin,
                                bottom = controlsBottom + GlassFloatingToolbarDefaults.ContainerHeight +
                                    ControlsSpacing + GlassMediaControlsDefaults.Height + ControlsSpacing,
                            ),
                    ) {
                        // Nearest the FAB first. Theme color cycles the seed
                        // swatches and keeps the menu open, so you can flip
                        // through palettes under the glass.
                        GlassFabMenuItem(
                            onClick = {},
                            icon = { Icon(Icons.Filled.Radio, contentDescription = null) },
                            text = { Text("New station") },
                        )
                        GlassFabMenuItem(
                            onClick = {
                                val next = (Seeds.indexOf(tweaks.seed) + 1) % Seeds.size
                                tweaks = tweaks.copy(seed = Seeds[next])
                            },
                            icon = { Icon(Icons.Filled.Palette, contentDescription = null) },
                            text = { Text("Theme color") },
                        )
                        GlassFabMenuItem(
                            onClick = {},
                            icon = { Icon(Icons.Filled.MusicNote, contentDescription = null) },
                            text = { Text("New playlist") },
                        )
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .then(rideWithSheet)
                            .padding(bottom = controlsBottom),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(ControlsSpacing),
                    ) {
                        GlassMediaControls(
                            playing = out,
                            onPlayingChange = { out = it },
                            onReplay = {},
                            onForward = {},
                            travelMergeRadius = tweaks.travelMerge.dp,
                            expansionStiffness = tweaks.speed.stiffness,
                        )
                        GlassHorizontalFloatingToolbar(
                            showFab = out,
                            onFabClick = {},
                            travelMergeRadius = tweaks.travelMerge.dp,
                            expansionStiffness = tweaks.speed.stiffness,
                            recenter = tweaks.recenter,
                        ) {
                            SampleToolbarButtons(onHomeClick = { out = !out })
                        }
                    }
                }
            }
        }
        if (ShowTweaks) {
            BottomSheetScaffold(
                scaffoldState = scaffoldState,
                sheetPeekHeight = sheetPeekHeight,
                sheetContent = {
                    Spacer(Modifier.height(navBarHeight))
                    TweaksSheet(tweaks = tweaks, onTweaksChange = { tweaks = it })
                },
            ) {
                content()
            }
        } else {
            content()
        }
    }
}

@Composable
private fun TweaksSheet(tweaks: Tweaks, onTweaksChange: (Tweaks) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SwitchRow("Dark theme", tweaks.dark) { onTweaksChange(tweaks.copy(dark = it)) }
        SeedSelector(seed = tweaks.seed, dark = tweaks.dark) { onTweaksChange(tweaks.copy(seed = it)) }
        MergeSlider("Travel merge", tweaks.travelMerge, 0f..80f) { onTweaksChange(tweaks.copy(travelMerge = it)) }
        SpeedRow(tweaks.speed) { onTweaksChange(tweaks.copy(speed = it)) }
        SwitchRow("Toolbar recenters", tweaks.recenter) { onTweaksChange(tweaks.copy(recenter = it)) }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = "Split button gap", style = MaterialTheme.typography.titleMedium)
            ChipRow(listOf(2f, 4f, 8f), tweaks.splitGap, { "${it.roundToInt()}dp" }) {
                onTweaksChange(tweaks.copy(splitGap = it))
            }
        }
    }
}

@Composable
private fun MergeSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    LabeledSlider(
        label = label,
        valueLabel = "${value.roundToInt()}dp",
        value = value,
        onValueChange = onValueChange,
        range = range,
    )
}

@Composable
private fun SpeedRow(speed: Speed, onSpeedChange: (Speed) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "Speed (spring stiffness)",
            style = MaterialTheme.typography.titleMedium,
        )
        ChipRow(Speed.entries, speed, { it.label }, onSpeedChange)
    }
}
