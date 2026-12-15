# Liquid Expressive: what makes the glass feel good

What makes `GlassMediaControls`, `GlassFabMenu` and
`GlassHorizontalFloatingToolbar` feel good, written down so new components
can reuse it. The media controls are the reference for presses in a row, the
FAB menu for things coming out of a shape and for presses in a stack, and the
toolbar for a main shape that moves. `GlassButtonGroup` uses an earlier
version of the same ideas.

The **Glass Comparison** scene (`ToolbarVsMediaScene`) puts all three on one
toggle so they can be tuned against each other. Its settings became the
defaults below. How things look (colors, sizes, glass) is in
[liquid-glass-appearance.md](liquid-glass-appearance.md).

The material idea in one line: **M3 Expressive's shapes, color roles and
spring motion, rendered as one liquid glass surface that gets gooey while it
moves and goes crisp when it rests.**

---

## The principles

### 1. One surface, many shapes

Every piece of a component lives in one `GlassGroup`. They render as a
single smooth-union SDF, not as separate cards. That's why buttons can melt
into each other at all. Merging isn't a separate effect added on top: it comes
from distance plus merge radius.

- Two shapes `gap` apart only bridge once the merge radius passes `2 * gap`.
  Size merge radii against the resting gap.
- Hidden pieces don't disappear: they're **tucked behind** the main shape (the
  main shape is placed last, so it's on top for touches), and they come out
  from its edge. Things come *out of* the glass, they don't fade in next to it.
- **Pick one anchor point and come out of it.** The FAB menu's close button
  is anchored top-end, and it morphs from any FAB size to the 56dp circle
  around that corner. Every item emerges from the same spot, so the motion
  reads as one source.

### 2. Gooey in motion, crisp at rest

Merge radius is always animated and is **0 at rest**. It only grows while
something is happening:

- **Travel:** `travel = 4 * t * (1 - t)`. A bell curve over the travel
  progress that peaks mid-flight and is 0 at both ends. Shapes bridge as they
  leave and pinch off before they settle. (`TravelMergeRadius = 60dp`)

**Travel is the only merge to tune.** The Glass Comparison scene had sliders
for a press merge and a resting merge too; both went. A resting merge breaks
"crisp at rest", and the press reads well enough from the squish, growth and
shove (§6) without blobbing. The toolbar has no press merge. The media
controls and the FAB menu still carry their older press merge (a press
blobbing while it squeezes a gap); leave it there, but don't add it to new
components. Expose `travelMergeRadius` as a parameter.

A resting component should read as distinct, tidy M3 shapes. The goo is a
transition state, not a style.

**Group or element.** The FAB menu keeps the group at 0 and gives each piece
its own `glass(mergeRadius = …)`, so one item can reach out while the rest
stay crisp. With only travel merging and pieces that move together (the media
controls), setting the group's radius from the bell is equivalent.

### 3. Lead and lag: two springs, one gesture

The finger drives an **actor** on a stiffer spring. Everything it affects
(**reactors**) follows on a **softer, bouncier** spring:

| Role | Spec |
|---|---|
| Actor (pressed piece) | `motionScheme.slowSpatialSpec()` |
| Reactors (neighbors) | `spring(stiffness = 60f, dampingRatio = 0.45f)` |

The gap between the two springs is what you feel. The actor grows into the
gap before the neighbors move, so the gap squeezes first. Then the neighbors
get pushed clear, overshoot, and bounce back on release. **Neighbors always
give way:** the toolbar tried a no-shove mode where the press just ate into
the gap; it was dropped.

**Total size stays the same, along whichever axis the pieces are lined up.**
The media controls trade width in a row. The FAB menu trades height in a
column: a pressed item grows taller and splits that growth between its
neighbors above and below (all of it from one side if it only has one). Each
neighbor gives up its share on the reactor spring, and until it does, the
growth comes out of the gap. `PressSpring` drives both from one press: `press`
on the actor spring, `shove` on the reactor spring, and `press - shove` is how
far the press is ahead.

### 4. Choreograph sub-phases from one driver

Don't run separate timers for each sub-animation. Drive each piece's
transition from **one spring value** (`expansion`) and remap ranges off it:

```kotlin
val collapse  = 1f - expansion
val shrink    = ((collapse - ShrinkDelay) / (1f - ShrinkDelay)).coerceIn(0f, 1f)    // ShrinkDelay = 0.35
val widen     = ((expansion - WidenDelay) / (1f - WidenDelay)).coerceIn(0f, 1f)     // WidenDelay = 0.6
val alpha     = (1f - collapse / ContentFadeEnd).coerceIn(0f, 1f)                   // ContentFadeEnd = 0.2
val travel    = (4f * expansion * collapse).coerceIn(0f, 1f)
```

This gives a fixed order that stays in sync even when interrupted halfway:

1. **Content leaves first.** Icons and labels fade out in the first 20%,
   before any blobbing. Coming back, they fade in only after the containers
   have pinched off, so text never sits on top of goo.
2. **Shapes travel at full size.** For the first 35% of the collapse they
   slide without shrinking, so they're still big enough to blob into the
   target when they arrive. Then they shrink away (`glass(scale = 1 - shrink)`)
   behind the main shape.
3. **Travel compact, then unroll.** Going out, a FAB menu item travels as a
   56dp circle (a bead) and only widens into its pill after 60% of its trip,
   once it has mostly pinched off. Widening while still bridged smears the
   goo sideways. `WidenDelay` is the opening counterpart of `ShrinkDelay`.

**Content that changes size: measure it unbounded and pin it to the anchor
side** (`wrapContentWidth(Alignment.End, unbounded = true)`). While the glass
is still narrow, the content spills past it (faded out) instead of being
squashed and reflowing.

### 5. Playful going out, calm coming in

Use different springs for each direction:

| Direction | Spring |
|---|---|
| Out / expand | `DampingRatioLowBouncy`, `StiffnessVeryLow`: flings past its spot, settles back |
| In / collapse | `DampingRatioNoBouncy`, `StiffnessVeryLow`: slides in and merges smoothly |

Always set `visibilityThreshold = 0.0001f` on progress springs so the tail
doesn't snap.

**`StiffnessVeryLow` is the default everywhere.** `StiffnessLow` read fast and
jarring side by side; the slow spring with the 60dp travel merge looks best
across all three. Expose it as `expansionStiffness`.

**A moving main shape needs the slow spring.** The media controls' play
button never moves: the side buttons come out evenly on both sides. The
toolbar recenters around its FAB (`recenter = true`, the default), so its
pill slides over on every toggle. At `StiffnessLow` that read as a jolt; at
`StiffnessVeryLow` it's smooth. Pinning the pill (`recenter = false`) is the
alternative when the toolbar shouldn't stay centered.

**Several pieces: one spring each, staggered.** The FAB menu gives every item
its own `expansion` and launches them `StaggerDelayMillis = 40ms` apart:
nearest the source first going out, farthest first coming back. A re-tap
mid-flight must reverse smoothly: only pieces still sitting at their start
wait for their stagger slot. One that's already moving turns around at once,
keeping its velocity (`animateTo` from where it is). No timed sequences.

### 6. One press formula for every piece

No ripples (`indication = null`). Pressing is shown by the glass itself, and
**every pressable piece gets the same treatment**. The FAB / close button
is not a special case:

The geometry lives in `PressShape` (components/PressShape.kt), taken from
the split button, which felt like squishing the glass without being loud.
Springs stay each component's own (§3; the split button's are calmer).

1. **Morph** into one even rounded rect, every corner at
   `PressShape.corner(height)`: the split button's per-size steps (32dp → 8,
   40 → 12, 56–64 → 16, 96 → 20, 136 → 24), on
   `motionScheme.fastSpatialSpec()`. The shape changes faster than the size,
   so it reads as a squish. Round corners tighten; tight ones (the split
   button's and a connected button group's inner corners) round up to it. A
   baseline FAB already rests at 16dp, so its press reads through growth
   alone.
2. **Scale up a little, uniformly**: `PressShape.Scale` (1.12×) in width
   and height, about its center, taking the space from its neighbors (§3).
   Pieces of the same height grow equally tall, so a narrow piece next to a
   wide one (the split button's chevron side) doesn't shoot up past it. The
   button group uses it too, in place of M3's width-only stretch.
3. **Neighbors squish and get pushed, never shrink across.** Only the
   pressed piece scales. A neighbor gets narrower along the layout axis and
   moves over, as in the FAB menu's stack; its height doesn't change.
4. **Grow from the anchor, if there is one.** The FAB menu's FAB is anchored
   top-end (the items come out of that corner), so it keeps its trailing and
   bottom edges put and grows toward the leading edge and up. The toolbar's
   FAB has no such anchor: it scales from its center, like every other piece
   in a row.
5. **The whole shape presses, even with buttons inside.** The toolbar pill
   squishes and scales on a press anywhere on it, its buttons included. It
   watches the touch on the Initial pass without consuming it, so the
   buttons still get their clicks. (Their ripples remain for now.)

State changes are morphs too: the play button is a pill while paused and a
24dp rounded rect while playing.

### 7. Every tap gets the full bump

`PressSpring`: on release, wait until `press > 0.75` before animating back.
A quick tap still plays almost the whole press. Launch the press animations
in the effect's scope so a release doesn't cancel them; the release waits,
then takes over.

### 8. Presses can sweep across siblings

In the FAB menu a press isn't stuck to the piece it started on. Slide your
finger from one item to the next and the press moves with it. Releasing
clicks whatever is under your finger then, or nothing if you're off the items.

- Drive it through each piece's own `MutableInteractionSource`
  (`tryEmit(Press / Cancel / Release)`), so a swept press looks exactly like
  a tap: same grow, squish, shove and merge.
- A haptic tick (`HapticFeedbackType.VirtualKey`) each time the press moves to
  a new piece.
- **Hit-test sticky:** check the current piece first, with the gaps around it
  included, before the others. Pieces grow into the gaps when pressed, so
  plain hit-testing hands the press back and forth and reshapes the stack.
- Keep `semantics { onClick }` on every piece, since touch no longer goes
  through `clickable`.

### 9. Overshoot is part of the effect: clamp only what has to be

- Clamp press values at 0 (`coerceAtLeast(0f)`). Only pressing can take space.
- **Don't** clamp the reactor springs. Their dip below 0 on release is the
  neighbors bouncing back past their resting size.
- Let `expansion` go past 1 along the travel axis (it flings items further
  out), but clamp what would look wrong: a FAB menu item never gets wider
  than its content.
- Corner radius springs can undershoot below 0. The shader clamps them, so
  don't worry about it.

### 10. Animate in layout, not composition

Read the `Animatable`s only in `measure` / `layout` / draw lambdas. A press
then re-lays out the component without recomposing it. Pass springs in as
`Animatable`s or `() -> Float` lambdas, not `Float`s read in composition.

- **Round edges, not sizes.** Compute positions in fractional px and round
  each edge at the very end. Rounding each height and stacking them adds the
  errors up, so pieces nothing touches jitter a pixel as springs cross .5.
- **Pick what the layout's size means.** The media controls size themselves to
  the animated row, so a centered parent keeps them centered as buttons fly
  out. The FAB menu is sized to the fully expanded, unpressed stack and placed
  bottom-end, so it never resizes; overshoot and presses just place outside it.

### 11. Color in motion

Which roles to use is in [liquid-glass-appearance.md](liquid-glass-appearance.md).
How they change:

- State changes deepen a piece from its container role to its accent role
  (`primaryContainer → primary` as the play button starts playing or the
  FAB becomes the close button), with `motionScheme.defaultEffectsSpec()` or
  by lerping off the same driver as the shape.
- Icon swaps use `Crossfade` with `fastEffectsSpec()`, or a transform off the
  driver (Add rotates 45° into the X, wiggling with the bounce).
- `LiquidKlassTheme` animates every color role when the seed or dark mode
  changes, so glass tints fade between palettes instead of snapping.

---

## Motion spec cheat sheet

| What | Spec |
|---|---|
| Press growth (actor) | `slowSpatialSpec` |
| Neighbor shove (reactor) | `spring(stiffness = 60f, damping = 0.45f)` |
| Corner morph | `fastSpatialSpec` |
| Expand (out) | `spring(LowBouncy, StiffnessVeryLow)` |
| Collapse (in) | `spring(NoBouncy, StiffnessVeryLow)` |
| Stagger | 40ms, nearest first out, farthest first in |
| Tint / content color | `defaultEffectsSpec` |
| Icon swap | `Crossfade(fastEffectsSpec)` |
| Shrink delay | 35% of collapse |
| Widen delay | 60% of expand |
| Content fade window | first 20% of collapse / last 20% of expand |
| Travel merge | `TravelMergeRadius (60dp) * 4t(1-t)`, the only merge to tune |
| Press / resting merge | None in new components (legacy press merge in media controls and FAB menu) |
| Press growth | `PressShape.Scale` (1.12×), uniform. FAB menu FAB from its top-end anchor; everything else from its center |
| Neighbors | Squish along the layout axis and get pushed; height unchanged |
| Pressed corner | `PressShape.corner(height)`: 8 / 12 / 16 / 20 / 24dp at 32 / 40 / 56 / 96 / 136dp, every corner |
| Press-and-release threshold | 0.75 |

## Checklist for a new component

- [ ] All shapes in one `GlassGroup` (≤ `MAX_GLASS_SHAPES`, currently 8)
- [ ] Hidden pieces tucked *behind* the main shape and coming out of one anchor point
- [ ] Merging only from the travel bell: 0 at rest, no press or resting merge
- [ ] `travelMergeRadius` (60dp) and `expansionStiffness` (`StiffnessVeryLow`) as parameters
- [ ] Every pressable piece: morph to `PressedCorner` + uniform growth from its center (or from its anchor, like the FAB menu's FAB). No ripple, no special cases
- [ ] Actor/reactor spring pair; neighbors squish and get pushed, never shrink across; total size constant along the layout axis
- [ ] One `expansion` driver per piece with remapped sub-phases (content fade → travel → widen / shrink)
- [ ] Bouncy out, no-bounce in; staggered pieces reverse mid-flight without waiting
- [ ] `PressSpring` 0.75 threshold
- [ ] Sibling pieces: sweep press with haptic ticks and sticky hit-testing
- [ ] Animatables read in layout/draw only; round edges, not sizes
- [ ] Colors, sizes and glass per [liquid-glass-appearance.md](liquid-glass-appearance.md); all knobs in `…Defaults`
