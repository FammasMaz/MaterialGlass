# Liquid Expressive: what makes the glass feel good

What makes `GlassMediaControls` and `GlassFabMenu` feel good, written down so
new components can reuse it. Those two are the references: the media
controls for presses in a row, the FAB menu for things coming out of a shape
and for presses in a stack. `GlassHorizontalFloatingToolbar` and
`GlassButtonGroup` use earlier versions of the same ideas.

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
- **Squeeze:** a press merges only while it is eating into a gap (§6).

A resting component should read as distinct, tidy M3 shapes. The goo is a
transition state, not a style. If two shapes are still fused at rest, the
resting merge radius is too big for the gap.

**Put the merge radius on the element, not the group.** The FAB menu keeps
the group at 0 and gives each piece its own `glass(mergeRadius = …)`: the
larger of its travel bell and its press squeeze. One item can reach out
while the rest stay crisp. A group-wide radius makes everything goo at once.

### 3. Lead and lag: two springs, one gesture

The finger drives an **actor** on a stiffer spring. Everything it affects
(**reactors**) follows on a **softer, bouncier** spring:

| Role | Spec |
|---|---|
| Actor (pressed piece) | `motionScheme.slowSpatialSpec()` |
| Reactors (neighbors) | `spring(stiffness = 60f, dampingRatio = 0.45f)` |

The gap between the two springs is what you feel. The actor grows into the
gap before the neighbors move, so the shapes overlap and blob. Then the
neighbors get pushed clear, overshoot, and bounce back on release.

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

**Keep the main shape still.** Small pieces fly; the big one stays put. The
media controls' play button never moves: the side buttons come out evenly on
both sides. When the toolbar recentered around its FAB, the whole pill slid
sideways on every toggle, and at `StiffnessLow` that read as a jolt. If a
main shape must move (the toolbar recentering), a slow spring
(`StiffnessVeryLow`, now the default everywhere) with a generous 60dp travel
merge keeps it smooth.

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

1. **Morph** to the same small-cornered rect (`PressedCorner = 16dp`) from its
   resting shape, on `motionScheme.fastSpatialSpec()`. The shape changes
   faster than the size, so it reads as a squish.
2. **Scale up a little, uniformly**: taller by the same factor it's wider,
   about its center, taking the space from its neighbors (§3). Only the
   pressed piece scales: neighbors just squish along the layout axis and get
   pushed, as in the FAB menu's stack. They never shrink across it. Media controls: side
   buttons 12dp wider, play 24dp. Toolbar: FAB 12dp, pill 24dp. (The FAB
   menu predates this: items widen 12dp and stretch 8dp taller.)
3. **Merge only when the growth really squeezes a gap.**
   `merge = min(lead, gap) * PressMergeFactor`, where
   `lead = growthShare * (press - shove)` and `PressMergeFactor = 2.25`. It
   blobs once a press has eaten about half the gap, then lets go as the
   neighbors catch up. A press that moves nothing toward a neighbor (e.g. only
   widening sideways in a column) must **not** merge. That looked wrong.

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

### 11. Color: M3 roles tinting glass

- Container colors become the **glass tint** (`TintAlpha = 0.75`). Content
  colors draw on top. There's no `Surface`, so provide `LocalContentColor`
  (and `LocalTextStyle`) yourself.
- Changing state switches roles (e.g. `secondaryContainer → tertiaryContainer`
  on play, `primaryContainer → primary` as the FAB becomes the close
  button) using `motionScheme.defaultEffectsSpec()` or by lerping off the same
  driver as the shape.
- Icon swaps use `Crossfade` with `fastEffectsSpec()`, or a transform off the
  driver (Add rotates 45° into the X, wiggling with the bounce).
- Re-themes by seed color and light/dark like any other M3 component.
  `LiquidKlassTheme` animates every color role when the seed or dark mode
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
| Travel merge | `TravelMergeRadius (60dp) * 4t(1-t)` |
| Press merge | `min(growthShare * (press - shove), gap) * 2.25`, per element |
| Press growth | Uniform scale: 12dp wider for small pieces, 24dp for large, height by the same factor |
| Pressed corner | 16dp |
| Press-and-release threshold | 0.75 |

## Checklist for a new component

- [ ] All shapes in one `GlassGroup` (≤ `MAX_GLASS_SHAPES`, currently 8)
- [ ] Hidden pieces tucked *behind* the main shape and coming out of one anchor point
- [ ] Group merge radius 0; per-element merge from travel (bell) and squeeze
- [ ] Nothing fused at rest: resting merge radius < 2 × resting gap
- [ ] Every pressable piece: morph to `PressedCorner` + small growth. No ripple, no special cases
- [ ] Press merge only from real gap squeeze
- [ ] Actor/reactor spring pair; total size constant along the layout axis
- [ ] One `expansion` driver per piece with remapped sub-phases (content fade → travel → widen / shrink)
- [ ] Bouncy out, no-bounce in; staggered pieces reverse mid-flight without waiting
- [ ] `PressSpring` 0.75 threshold
- [ ] Sibling pieces: sweep press with haptic ticks and sticky hit-testing
- [ ] Animatables read in layout/draw only; round edges, not sizes
- [ ] M3 color roles as tints, content colors on top, all knobs in `…Defaults`
