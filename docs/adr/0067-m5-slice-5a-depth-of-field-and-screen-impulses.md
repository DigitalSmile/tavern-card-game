# ADR 0067 — M5 slice 5a: depth of field behind the panels, and the leader ability's screen impulses

Status: Accepted (M5, 2026-10-06). The first part of slice 5 in the plan of ADR 0060. Amended by [ADR 0126](0126-the-leaders-flare-leaves-its-card-readable.md).

## Context

Slice 5 of ADR 0060 has four parts:

- depth of field under the mulligan, the inspect view and the picker;
- the statuses of design system 6.3;
- the row effects of 6.4;
- the leader ability's "flare from the leader slot, vignette pulse, chromatic impulse" (6.2), which slice 3 left out.

That is too much for one reviewable commit, so slice 5 is split into three ADRs. This one covers the two post-chain features. The statuses come in ADR 0068 and the row effects in ADR 0069.

What the design asks for:

- **Depth of field** (design system 4): "half-res blur with layer mask; mulligan, inspect, choice popups; Medium/High; dim only on Low".
  - Design system 7: "Mulligan open: board dims 60% and blurs, 300 ms"; "Inspect: zoom to inspect size, DoF on, 220 ms".
  - Frame order: "… distortion → bloom → DoF → grade, tonemap, vignette".
- **Chromatic aberration** (design system 4): "final pass, impulse-driven; heavy impacts, leader ability; High".
- **Leader ability** (design system 7): "flare, vignette, stinger, then its effect: 1000–1200 ms, blocking 1000 ms".

How things stood before this slice:

- The picker (ADR 0057), the browser (ADR 0058) and the inspect view (ADR 0050) are Goldberry widgets over the canvas, each on a dark scrim (alpha 0.7 to 0.72). The board under them was only darkened.
- A leader's ability reaches the presenter as an `OrderUsed` on the leader's instance. The presenter played it as a unit's Order: a ring and a 250 ms beat.

## Decision

### Depth of field

1. **`render.post.FocusFade`** tracks how far out of focus the board is, from 0 to 1:
   - It eases in (`ease-arrive`) over 0.3 s when a panel opens and out over 0.22 s when it closes.
   - It changes direction from wherever it is, so closing a panel half way open does not jump.
   - Like hover, the speed setting does not scale it.
2. **`BoardScene.focus(boolean)` and `focus()`** set the fade and read its amount at the scene's time.
3. **`MatchScreen`** sets the focus in `build`:
   - The board is covered while the picker is up and not hidden, while a graveyard is browsed, and while a card is inspected. The menu is not a focus panel.
   - While it is covered, the card labels get no views, so the overlay's crisp numbers and names do not float over a blurred board.
   - The scrims are lighter, because the post chain now dims the board:
     - picker and browser: 0.35;
     - inspect view: 0.4.
4. **`PostChain`** uses `dof_blur.frag`, a separable 9-tap Gaussian (sigma about 1.75):
   - With depth of field on and the focus above 0, it runs four passes into two textures of half the scene's size: across then down, twice. The second round spreads twice as far (`PostParameters.focusSpread` = 1.5 half-size texels).
   - It runs after the bloom, as the design's frame order has it.
   - `post_final` blends from the scene towards the blurred copy by the focus amount, adds the bloom, then dims by `focusDim` (0.45) × the focus.
   - Board brightness: the 0.45 dim leaves 0.55, and the 0.35 scrim leaves 0.65 of that, so 0.36 of the original. The design asks for 0.4 ("dims 60%").
   - On Low there are no blur targets. The final pass reads the scene where the blurred copy would be, so the board only dims.
5. **No layer mask.** Every panel covers the whole board and is drawn by Goldberry over the canvas, so everything in the scene blurs. The design's mask is for 3D cards held in focus in front of a blurred board. Our focused cards are widgets, already sharp.

### Screen impulses and the leader ability

1. **`Layer.Impulse`** (`render.vfx`) has a kind (`ImpulseKind.VIGNETTE` or `CHROMATIC`), a strength, a start and a duration.
   - `Impulses` plays them: each rises over its first 15% and then dies away as (1 − t)².
   - Impulses of a kind add up, and the vignette stops at 1.
   - `ScreenImpulse` is what they add up to at a time. `BoardScene.impulse()` reads it.
2. **`post_final`** gets one more `float4`: the focus, the focus dim, the vignette impulse and the chromatic impulse.
   - **The vignette impulse** adds to the vignette's strength and starts it nearer the centre.
   - **The chromatic impulse** pulls red outward and blue inward. The pull grows from nothing at the centre to the impulse's strength at the edge, in screen heights.
3. **Quality.** `Quality.chromatic` is on for High only. Elsewhere `BoardRenderer` drops the chromatic part (`ScreenImpulse.withoutChromatic`). `Quality.depthOfField` is on for Medium and High.

   | Tier | Depth of field | Chromatic impulses |
   |---|---|---|
   | Low | dim only | no |
   | Medium | yes | no |
   | High | yes | yes |

4. **`EffectClass.LEADER`** (`EffectLibrary`):
   - a gold flash, and a glow of the flavor over 1 s on the leader's card;
   - a gold light of radius 3 over the leader slot (the flare);
   - a ring of 72 sparks and 40 rising motes;
   - a vignette impulse of 0.35 over 1 s;
   - a chromatic impulse of 0.006 screen heights over 0.45 s, starting at 0.05 s.
5. **Heavy impacts.** A gold card's landing (`DEPLOY`, gold) adds a chromatic impulse of 0.0025 over 0.25 s.
6. **The presenter** asks a new `CardFacts` record (flavor, on the board, is a leader) instead of growing its parameter lists.
   - An `OrderUsed` on either side's leader instance plays `LEADER` in the leader's flavor.
   - Its beat holds for `LEADER_HOLD` = 1 s (design system 7: blocking 1000 ms), scaled by the speed. The ability's own events follow it.
   - The audio stinger waits on the audio pack.

## Deferred

- **Soft particles and a depth resolve.** The DoF needs no depth: it blurs the whole board. Soft particles need the scene's depth sampled, and with MSAA that means a depth resolve first. They come when the row effects need them (fog, ADR 0069) or are left out there.
- **The menu as a focus panel.** It is a settings panel, not one of the design's "choice popups".

## Rejected

- **Blurring with the bloom levels.** The bloom's levels hold only what is above the threshold. Blurring the whole picture needs its own chain.
- **A blur radius that grows with the focus.** A fixed blur faded in by the focus looks the same over 0.3 s, and it takes four passes, not a rebuild per frame.
- **Removing the card labels layer while covered.** That would change the widget tree. Empty views keep the tree and its ids.
- **Scaling the fade by the speed setting.** Panels are UI response, like hover (design system 1.3).

## Consequences

- Behind the mulligan, a choice of cards, a graveyard and the inspect view, the board goes soft and dark over 0.3 s, and comes back when they close. On Low it only darkens.
- A leader's ability flares from its slot, the screen's corners close in, and on High its colours split for a moment. Gold cards split them a little as they land on High.
- Tests:
  - `FocusFadeTest`: easing in and out, turning back half way.
  - `ImpulsesTest`: the envelope, the speed, the sums, `withoutChromatic`, refusals.
  - `PostParametersTest`: the new uniforms, the blur's steps, `plain`, refusals.
  - `QualityTest`: the new flags by tier.
  - `EffectLibraryTest`: the leader's layers within `dur-epic`; only a gold landing splits the colours.
  - `PresenterTest`: a leader's Order is `LEADER` with a 1 s hold, halved at ×2, its effects after it.
  - `MatchScreenTest`: the focus behind the picker and back when it is hidden.
  - `BoardRendererGpuTest`:
    - a covered board is darker and loses its edge contrast on Medium, but keeps it on Low;
    - a leader's ability splits the colours on High and darkens the corners.
- Checked on the GPU: seed 42, the mulligan at Medium (the board soft and dimmed behind the picker).
