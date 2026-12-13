package dev.supergooey.liquidklass.scenes

import androidx.compose.runtime.Composable

/** Every prototype scene reachable from the landing screen. Add new ones here. */
enum class Scene(
    val title: String,
    val description: String,
    val content: @Composable () -> Unit,
) {
    FloatingToolbar(
        title = "Floating Toolbar",
        description = "The glass floating toolbar on its own. Scroll to tuck the FAB into the pill and bring it back.",
        content = { FloatingToolbarScene() },
    ),
    ToolbarVsMedia(
        title = "Glass Comparison",
        description = "Toolbar, media controls and FAB menu on one toggle over a dot grid, with merge and speed tweaks.",
        content = { ToolbarVsMediaScene() },
    ),
    ToolbarComparison(
        title = "Toolbar Comparison",
        description = "Material3 floating toolbar vs. the glass remake, stacked over the image grid.",
        content = { ToolbarComparisonScene() },
    ),
    Slider(
        title = "Slider",
        description = "Glass slider on a translucent card over the image grid.",
        content = { SliderScene() },
    ),
    MediaPlayer(
        title = "Media Player",
        description = "A looping video with glass media controls that morph and shove each other on press.",
        content = { MediaPlayerScene() },
    ),
    FabMenu(
        title = "FAB Menu",
        description = "A glass FAB that turns into a close button, with menu items gooing out of it.",
        content = { FabMenuScene() },
    ),
    MusicLibrary(
        title = "Music Library",
        description = "An album-art grid with the glass FAB menu for new playlists, collections, and stations.",
        content = { MusicLibraryScene() },
    ),
}
