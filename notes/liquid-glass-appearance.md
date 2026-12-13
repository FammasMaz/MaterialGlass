# Liquid Glass: how the components look

The look of `GlassMediaControls`, `GlassFabMenu` and
`GlassHorizontalFloatingToolbar`, so new components match them. How they
move is in [liquid-expressive-motion.md](liquid-expressive-motion.md).

Most of this was settled side by side in the **Glass Comparison** scene
(`ToolbarVsMediaScene`), which shows all three on one toggle.

---

## Color: one family, container plus accent

Every component draws from **one M3 color family, primary**:

| Role | Use | Examples |
|---|---|---|
| `primaryContainer` / `onPrimaryContainer` | Resting pieces | Media side buttons, paused play button, toolbar pill, FAB menu FAB and items |
| `primary` / `onPrimary` | The accent or active piece | Playing play button, toolbar FAB, FAB menu close button |

- Container colors become the **glass tint** at `TintAlpha = 0.75`. Content
  colors draw on top. There's no `Surface`, so provide `LocalContentColor`
  (and `LocalTextStyle`) yourself.
- **Don't mix families across components that sit together.** The comparison
  tried secondary pieces with a tertiary accent, and a secondary FAB menu
  next to them; both looked out of place and were reverted. The primary set
  with `primary` as the accent is what reads as one system.
- Each component exposes the full set in its `Defaults` (`colors()`,
  `primaryColors()`, …), and a scene can still override it. The FAB menu
  keeps `secondaryColors()` and `tertiaryColors()` as alternatives.

## Theme

- Components follow `LiquidKlassTheme`: a seed color through Material
  Kolor's TonalSpot palette, or the wallpaper's dynamic colors. Changing the
  seed or dark mode animates every role, glass tints included.
- The comparison scene's reference look: **dark mode, blue seed
  (`#4285F4`)**.
- Type is **Google Sans Flex** (variable, OFL, bundled as
  `res/font/google_sans_flex.ttf`) across M3's scale, with `opsz` matched to
  each style's size. `labelSmall` stays IBM Plex Mono for the landing
  screen's captions. Headings use weight for emphasis (Bold / SemiBold).

## Shapes

- **Pills at rest:** corner = half the height (media buttons, toolbar pill,
  FAB menu items, the close button circle).
- **FABs:** M3's corners per size (below). They morph to the 56dp close circle
  in the FAB menu.
- **Pressed:** every piece squishes to the same **16dp** corner. A small FAB
  already rests at 16dp, so it has no visible morph; if small FABs read flat
  next to pills, try a smaller pressed corner (about 12dp) for them.
- **State shapes:** the play button is a pill while paused and a 24dp rounded
  rect while playing.

## Sizes and gaps

| Piece | Size |
|---|---|
| Media controls | 96dp tall; side buttons 64dp wide, play 128dp |
| Toolbar pill | 64dp tall (`FloatingToolbarDefaults.ContainerSize`), hugs its buttons with 8dp padding |
| Toolbar component | 80dp tall, taller if the FAB is bigger |
| FAB sizes (`GlassFabSize`) | Baseline 56dp / 16dp corner, Medium 80dp / 20dp, Large 96dp / 28dp |
| FAB menu items | 56dp tall pills, hugging their content |

- **Defaults:** the FAB menu uses a **Medium** FAB, the toolbar a
  **Baseline** FAB. (Large and Medium toolbar FABs were tried; small reads
  best beside the 64dp pill.)
- **Gaps:** 8dp between neighboring pieces (media buttons, toolbar pill to
  FAB, close button to the first item), 4dp between FAB menu items. Pieces
  are separate shapes at rest, so a gap is always visible.

## Glass

`GlassAppearance()` defaults for all three:

| Knob | Default |
|---|---|
| `bevelWidth` | 20dp |
| `extrusion` | 6dp |
| `strength` | 100 |
| `aberration` | 32 |
| `blurRadius` | 2dp (the Media Player scene uses 1dp over video) |

The 20dp bevel was tuned on the 96dp media buttons. On the 64dp toolbar pill
and 56dp FABs it's a bigger share of the shape, so they look more warped.
Still open: about 14dp for small pieces would keep the media controls'
proportion.

## Backdrops for judging glass

- **Dot grid** (`DotGrid`): the theme's `surface` with `primary` dots, 24dp
  apart, 2dp radius, centered. The regular pattern shows exactly how each
  component bends what's behind it, so use it to compare components.
- **Busy photos** (`ImageGrid`, the music library's `AlbumGrid`): use these
  to check the glass in a realistic app.

## The comparison scene's layout

For reference when setting up a similar scene:

- Stack, top to bottom: FAB menu (FAB centered horizontally), media controls,
  toolbar.
- 32dp between components, bottom-aligned 64dp above the nav bar.
- The tweaks sheet (dark mode, seed, travel merge, speed, toolbar
  recentering) is hidden behind `ShowTweaks`. Hidden, the `Tweaks` defaults
  apply. The FAB menu's middle item, **Theme color**, cycles the seed
  swatches and keeps the menu open.
