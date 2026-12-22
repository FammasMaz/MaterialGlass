# Material Glass

Liquid glass for Material 3 Expressive, in Jetpack Compose. Material's
shapes, color roles and spring motion, rendered as one refractive glass
surface that gets gooey while it moves and goes crisp when it rests.

<!-- Hero: a GIF of the "All components" lineup. -->

An unofficial exploration, not a Google library. The app is a sample: four
prototype screens built from the components, and a playground page per
component to tune it live.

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

Every component takes `colors`, `appearance` and its motion settings, with
defaults in its `…Defaults` object.

## Usage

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

```mermaid
flowchart LR
    A[GlassScope content] -->|recorded as the backdrop| B[AGSL shader]
    C["Modifier.glass shapes"] -->|positions, corners, tints| B
    B --> D[Smooth-union SDF<br/>of every shape]
    D --> E[Beveled height field]
    E --> F[Refraction, chromatic aberration,<br/>tint and rim light]
```

`GlassScope` draws its content, then hands it to one AGSL `RuntimeShader`
along with every glass shape in the scope. The shader merges the shapes
into a single signed distance field, extrudes it into a beveled surface, and
bends the backdrop through that surface's normals. Glass draws in an overlay
above the scope's other content, so it can sit anywhere in the tree.

The design rules the components follow are in [docs/appearance.md](docs/appearance.md)
and [docs/motion.md](docs/motion.md).

## Running it

Requires Android 14 (API 34) or later. Glass is GPU-heavy, so try it on a
real device rather than an emulator.

```sh
./gradlew :app:installDebug
```

To open one screen directly, pass its name:

```sh
adb shell am start -n dev.supergooey.materialglass/.MainActivity --es scene Photos
```

Names: `Pinboard`, `Photos`, `MediaPlayer`, `Camera`, `Lineup`,
`SplitButton`, `ButtonGroup`, `IconButton`, `FabMenu`, `FloatingToolbar`,
`MediaControls`, `RadialMenu`.

## Credits

- [Material Kolor](https://github.com/jordond/MaterialKolor) builds the color schemes from a seed.
- Google Sans Flex and IBM Plex Mono, both under the SIL Open Font License.
- Stock video from [Mixkit](https://mixkit.co).
- [Haze](https://github.com/chrisbanes/haze) was the reference for backdrop capture.
