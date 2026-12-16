package dev.supergooey.liquidklass.scenes

import androidx.compose.runtime.Composable

/** Every prototype scene reachable from the landing screen. Add new ones here. */
enum class Scene(
    val title: String,
    val description: String,
    val content: @Composable () -> Unit,
) {
    NowPlaying(
        title = "Now Playing",
        description = "A podcast player over its progressively blurred artwork: glass back and overflow buttons, media controls and speed group, with M3's wavy progress. The overflow button toggles dark mode.",
        content = { NowPlayingScene() },
    ),
    PodcastLibrary(
        title = "Podcast Library",
        description = "A full-bleed grid of podcast tiles scrolling under a fixed glass layer: a back button and search / overflow split button in the header, and the FAB menu, whose Change palette item cycles the theme. The overflow button toggles dark mode.",
        content = { PodcastLibraryScene() },
    ),
    FloatingToolbar(
        title = "Floating Toolbar",
        description = "The glass floating toolbar on its own. Scroll to tuck the FAB into the pill and bring it back.",
        content = { FloatingToolbarScene() },
    ),
    ToolbarVsMedia(
        title = "Glass Comparison",
        description = "Split button, toolbar, media controls and FAB menu on one toggle over a dot grid, with merge and speed tweaks.",
        content = { ToolbarVsMediaScene() },
    ),
    MediaPlayer(
        title = "Media Player",
        description = "A looping video with glass media controls that morph and shove each other on press.",
        content = { MediaPlayerScene() },
    ),
    SplitButtonVariants(
        title = "Split Button Variants",
        description = "M3's four split button styles in glass, unchecked and checked, over a dot grid.",
        content = { SplitButtonVariantsScene() },
    ),
    Photos(
        title = "Photos",
        description = "A Google Photos-style grid under a glass split button: the month you've scrolled to, and a chevron that toggles a checked circle.",
        content = { PhotosScene() },
    ),
    MusicLibrary(
        title = "Music Library",
        description = "An album-art grid with the glass FAB menu for new playlists, collections, and stations.",
        content = { MusicLibraryScene() },
    ),
}
