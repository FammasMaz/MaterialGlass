package dev.supergooey.liquidklass.scenes

import androidx.compose.runtime.Composable
import dev.supergooey.liquidklass.reel.SizzleReelScene

/** The landing screen's groups, in the order they're listed. */
enum class SceneSection(val title: String) {
    Showcase("Showcase"),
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
    SizzleReel(
        title = "Sizzle Reel",
        description = "From flat M3 Expressive to glass, scripted on the real components.",
        section = SceneSection.Showcase,
        content = { SizzleReelScene() },
    ),
    Pinboard(
        title = "Pinboard",
        description = "Photo grid with a glass toolbar; long-press a pin for the radial menu.",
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
