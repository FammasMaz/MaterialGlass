package dev.supergooey.liquidklass.scenes

import androidx.compose.runtime.Composable

/** The landing screen's groups, in the order they're listed. */
enum class SceneSection(val title: String) {
    Prototypes("Prototypes"),
    GlassComparison("Glass Comparison"),
}

/** Every scene reachable from the landing screen. Add new ones here. */
enum class Scene(
    val title: String,
    val description: String,
    val section: SceneSection,
    val content: @Composable () -> Unit,
) {
    Pinboard(
        title = "Pinboard",
        description = "Full-bleed photo feed under wavy tabs and a glass toolbar.",
        section = SceneSection.Prototypes,
        content = { PinboardScene() },
    ),
    PodcastLibrary(
        title = "Podcast Library",
        description = "Podcast grid that opens into Now Playing.",
        section = SceneSection.Prototypes,
        content = { PodcastLibraryScene() },
    ),
    Photos(
        title = "Photos",
        description = "Photo grid under a glass split button.",
        section = SceneSection.Prototypes,
        content = { PhotosScene() },
    ),
    MediaPlayer(
        title = "Media Player",
        description = "Glass media controls over a looping video.",
        section = SceneSection.Prototypes,
        content = { MediaPlayerScene() },
    ),
    FloatingToolbar(
        title = "Floating Toolbar",
        description = "Glass toolbar that tucks in its FAB on scroll.",
        section = SceneSection.Prototypes,
        content = { FloatingToolbarScene() },
    ),
    ToolbarVsMedia(
        title = "Components",
        description = "Every glass component on one toggle, with tweaks.",
        section = SceneSection.GlassComparison,
        content = { ToolbarVsMediaScene() },
    ),
}
