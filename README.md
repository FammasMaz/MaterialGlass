# Material Glass

m3eｘLG: a blending of these two design aesthetics to create a beautiful and playful set of components.

https://github.com/user-attachments/assets/30398506-4ce3-492f-aa33-2f96a65cb558

This is a fork of [Rahkeen/MaterialGlass](https://github.com/Rahkeen/MaterialGlass) by Rikin Marfatia. The glass, the
components, the motion and the scenes are his. He calls the original an exploration, not a library, and it is the place
to look for where the ideas come from.

## What this fork changes

[MaterialChat](https://github.com/FammasMaz/MaterialChat), a chat app, uses this glass over pages full of text. These are
the changes that took. In the pictures, the Chat scene on Android 15:

| A page of text | A menu | Dark | A sheet |
|---|---|---|---|
| ![Chat scene in the light theme](docs/images/chat.png) | ![A glass menu over messages](docs/images/chat-menu.png) | ![The same menu in the dark theme](docs/images/chat-dark-menu.png) | ![A sheet over the blurred chat](docs/images/chat-sheet.png) |

- **It is a library module.** `:glass` has the engine and the components. The sample app is one user of it.
- **It draws much less.** Android runs a shader effect over the whole screen unless you clip it, so each small button
  painted everything. Each piece now paints only itself, all glass shares one compiled shader, and still glass over a
  moving page reuses its effect.
- **Text stays readable.** The glass evens out the brightness of the page behind it, so a tint of about half is enough.
  `rememberGlassTint` finds the thinnest tint that keeps the contrast you ask for over any color.
- **It has an edge on plain light pages.** A thin dark line and a soft lower shade; the white rim alone does not show there.
- **It lights up under the finger.**
- **Lobed shapes.** `GlassWaves` has Material's cookies, clover, flower, puffy and soft burst.
- **Menus are glass too.** `GlassDropdownMenu` bends the page it opened over, although a menu is a window of its own.
  Sheets and dialogs sit on a blurred page (`blurredBehindWindows`, `glassWindowColor`).
- **Lists can have a glass edge.** `Modifier.glassSheen` gives a row or a card the edge and the light, from a much
  smaller shader made for content that scrolls. `InlineGlass` is for a few real glass buttons inside a list.
- **It builds for Android 8 and later.** Glass needs Android 13. Before that, the same pieces are solid. The tests run on
  Android 12 and 15.
- **Refraction and color fringing are in dp**, so glass looks the same on every screen.

It comes with a sample app that has a few different scenes, as well as component sandboxes to tweak the appearance of glass or material 3.

<!-- Prototypes: Pinboard, Photos, Media Player and Camera, side by side. -->

## Components

| Component | What it does |
|---|---|
| `GlassSplitButton` | Icon and label with a trailing toggle, in five sizes |
| `GlassButtonGroup` | Connected toggles, single or multi select |
| `GlassIconButton` | A single glass icon button, in narrow, default and wide |
| `GlassFabMenu` | Menu items bead out of the FAB |
| `GlassHorizontalFloatingToolbar` | A pill that tucks its FAB in and out |
| `GlassMediaControls` | Play shoots out replay and forward |
| `GlassRadialMenu` | A long-press menu that fans out under the finger |
| `GlassDropdownMenu` | Material's dropdown menu, bending the page under it |
| `GlassButton` | One round or lobed button, for any place |

Every component takes `colors`, `appearance` and its motion settings, with
defaults in its `…Defaults` object.

## Usage

There is no published artifact. Copy the `glass` folder into your project, or include it from a checkout next to yours:

```kotlin
// settings.gradle.kts
include(":glass")
project(":glass").projectDir = file("../MaterialGlass/glass")
```

It takes its versions from this project's `gradle/libs.versions.toml`, so your catalog needs the same entries.

Glass lives inside a `GlassScope`. Everything else in the scope is the
backdrop it refracts.

```kotlin
GlassScope(Modifier.fillMaxSize()) {
    Box(Modifier.fillMaxSize()) {
        PhotoGrid() // what the glass refracts

        var playing by remember { mutableStateOf(false) }
        GlassMediaControls(
            playing = playing,
            onPlayingChange = { playing = it },
            onReplay = {},
            onForward = {},
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
```

Or put glass on anything with the `glass` modifier. Shapes that share a
`GlassGroup` render as one surface and blob together within its merge radius:

```kotlin
GlassScope {
    val group = remember { GlassGroup(mergeRadius = 24.dp) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(56.dp).glass(cornerRadius = 28.dp, group = group))
        Box(Modifier.size(56.dp).glass(cornerRadius = 28.dp, group = group))
    }
}
```

## How it works

`GlassScope` draws its content, then hands it to one AGSL `RuntimeShader`
along with every glass shape in the scope. The shader merges the shapes
into a single signed distance field, extrudes it into a beveled surface, and
bends the backdrop through that surface's normals. Glass draws in an overlay
above the scope's other content, so it can sit anywhere in the tree.

The design rules the components follow are in [docs/appearance.md](docs/appearance.md)
and [docs/motion.md](docs/motion.md).

## Running it

The sample app needs Android 12 (API 31), and Android 13 to show glass.

```sh
./gradlew :app:installDebug
```

To open one screen directly, pass its name:

```sh
adb shell am start -n dev.supergooey.materialglass/.MainActivity --es scene Photos
```

Names: `Pinboard`, `Photos`, `MediaPlayer`, `Camera`, `Chat`, `Lineup`,
`SplitButton`, `ButtonGroup`, `IconButton`, `FabMenu`, `FloatingToolbar`,
`MediaControls`, `RadialMenu`.

Every push builds the app, runs the tests and takes a picture of each scene on an emulator
([workflow](.github/workflows/android.yml)). The pictures are in the run's artifacts. On a connected device,
`scripts/screenshots.sh <directory>` takes the same ones.

## Credits

- [Rikin Marfatia](https://github.com/Rahkeen) made [Material Glass](https://github.com/Rahkeen/MaterialGlass), which this is a fork of.
- [Material Kolor](https://github.com/jordond/MaterialKolor) builds the color schemes from a seed.
- Google Sans Flex and IBM Plex Mono, both under the SIL Open Font License.
- Stock video from [Mixkit](https://mixkit.co).
- [Haze](https://github.com/chrisbanes/haze) was the reference for backdrop capture.
- [Claude](https://claude.com/claude-code) helped carry out some of these ideas along the way.

## License

MIT. See [LICENSE](LICENSE).
