# ADR 0063 — M5 slice 3: the VFX library as data, and the class effects on the presenter's beats

Status: Accepted (M5, 2026-10-06). Slice 3 of the plan in ADR 0060.

## Context

Design system 6: "an effect is data: a composition of emitters, ribbons, decals, lights, distortion, card-surface parameter tracks, camera shake and a sound cue". Section 6.1 has the flavors and section 6.2 the effect classes, which are every card's fallback until it has an entry of its own (6.5). Section 5 lists `card_surface`'s per-instance parameters: dissolve with an edge colour, flash, foil, and the like.

What exists so far:
- **Particles** (ADR 0061), with one hard-wired burst: a played card's dust.
- **The presenter** (ADR 0044) turns an action's events into beats. Each beat has its start and the cards whose place or numbers change in it.
- **The scene in HDR with bloom** (ADR 0060).

## Decision

1. **The library** (`render.vfx`). An `Effect` has a class, a `Flavor` and its `Layer`s, each timed from the effect's start at speed ×1:
   - `Burst`: an emitter over the effect's card, a lift above its centre.
   - `Track`: a card-surface curve (`SurfaceKind`) in a colour, with a strength:
     - FLASH (1 − t)², a rim and a wash;
     - GLOW sin(πt);
     - DISSOLVE 0 → 1, which holds the card burned away after it ends;
     - MATERIALIZE 1 → 0;
     - SWEEP, a band rising up the card;
     - JOLT, the card shaken sideways, three swings dying away.
   - `Shake`: the camera, an amplitude dying away quadratically.
   - `Flavor` covers the eight of 6.1, each a spark and a glow colour, HDR so they bloom. Sprites, trails, decals, lights and sound sets join later.
   - `EffectLibrary.of(class, flavor, gold)` builds the effects from `Bursts` (now the emitter catalogue: dust, light dust, sparks, motes, embers, ash, ring, shards) and tracks:

     | Class | Layers |
     |---|---|
     | Deploy | dust; a shake of 0.01 wu bronze, 0.025 wu gold; a gold card's foil swept |
     | Damage | sparks in the flavor; a red hit flash of 120 ms; a jolt of 0.03 wu over 160 ms (design system 5) |
     | Boost / Heal | rising motes and a green sweep; Heal whiter and slower |
     | Armor gain / break | a steel sweep; or steel shards, a flash and a jolt |
     | Destroy | a 0.1 s pause at zero (design system 7), an ember dissolve from the edges, embers and ash rising |
     | Banish | a white flash and dissolve |
     | Spawn | a materialize from light, a flash as it ends, motes |
     | Summon | light dust and a small shake where it lands (`dur-move` in) |
     | Resurrect | a ghost-green materialize on its way back, motes on arrival |
     | Move | light dust where it arrives |
     | Order | a ring of the flavor's sparks from the card, a glow |
     | Transform | a white flash and glow |

2. **The presenter's beats carry effects** (`VfxCue(class, flavor, key)`):
   - `Presenter.effects(event, roundOver, flavors)` maps:
     - power changes: damage, boost, heal;
     - armor gained, broken (to 0) or dented (a hit);
     - destroyed (not when swept at a round's end), banished;
     - spawned and created; summoned;
     - moved from the graveyard to a row (resurrect), or between rows;
     - an Order used; a transform.
   - A damage takes its source's flavor. `Flavors.of(Faction)` gives the faction defaults of 6.1: Northern Realms physical, Nilfgaard arcane, Monsters blood, Skellige frost, Scoia'tael nature, Neutral physical.
   - The keyframe at a beat's start carries the beat's cues (`Keyframe.effects`), and `MatchScreen.show` plays them (`BoardScene.play(VfxCue)`).
   - A deploy is still the scene's own: it plays at the slam's landing, which only the scene's tween knows.
3. **The scene plays effects** (`BoardScene.play(effect, key, at, scale)`, its times scaled by 1 / the speed setting):
   - A burst is scheduled over the card. When due, it starts where the card or its ghost is drawn then; a burst over a card not on the table is dropped.
   - Tracks go into `SurfaceTracks`, by key. Each frame they add up to a `CardSurface` per card and ghost: colour, flash, glow, dissolve, sweep and jolt. They are let go when they end, or a dissolve when its card leaves the scene.
   - Shakes go into `CameraShake`. `BoardScene.view()` is the camera shaken; the renderer draws through it, while picking, the overlay and the signs' layout keep the still `camera()`.
   - `BoardScene.dissolve(key)` lets the overlay leave out the labels of a card burning away.
4. **The card shader** (`card.vert`/`card.frag`):
   - `CardInstance` grows to 128 bytes, inputs 9 and 10: (light rgb, flash) and (dissolve, sweep, glow).
   - The dissolve discards by a burn order, in `dissolve.hlsli`: the edges first, broken up by two octaves of value noise seeded per card. Its edge glows twice the track's light.
   - The flash lights a rim and a wash, the glow the whole card, and the sweep a Gaussian band rising from the bottom.
   - The shadow pass draws the cards with `card_shadow.frag`, which discards the same burned part (design system 5: "shadow_depth honors dissolve cutout"). A burned card no longer leaves its shadow.

## Deferred

- **To slice 4:**
  - dynamic lights (the light pulses of damage, boost and spawn);
  - the damage's windup and projectile, after which the number will change at the impact rather than at the beat's start;
  - the effects that need ribbons: seize, consume, the summon's trail;
  - the destroy's scorch decal.
- **To slice 5:**
  - the leader ability's flare, vignette pulse and chromatic impulse;
  - statuses and row effects.
- **Draw and mulligan glints:** with the VFX lab (slice 6), where their subtlety can be judged against the reference.
- **Floating deltas** (the numbers rising off a hit): an overlay job, with the design's signed-delta setting.

## Rejected

- **Effects as JSON now.** The per-card entries (`vfx/cards/<cardId>`, 6.5) and the lab's hot reload (slice 6) are where a file format earns its keep. The records are the data, and the format will serialize them.
- **The presenter scheduling every layer itself.** It would need the scene's poses (where a summoned card lands, where a ghost is). The presenter says what plays on which card when; the scene places it.
- **Per-channel colours per track in the instance.** One mixed light per card, weighted by each track's strength, keeps the instance at 128 bytes; tracks of different colours rarely overlap.

## Consequences

- Hits spark and flash, boosts sweep, destroyed cards burn away into embers and ash, spawned cards form out of light, Orders ring out, landings shake the table.
- Tests:
  - `EffectLibraryTest`: every class and flavor is within 2 s and the 2,000-particle budget; each has its signature layers; shake by colour.
  - `SurfaceTracksTest`: each curve, the dissolve held, speed scaling, mixed light.
  - `CameraShakeTest`: bounded, dying, deterministic.
  - `BoardSceneMotionTest`: a burst follows its card, one over an absent card is dropped, the view shakes while picking stays still, a ghost stays burned.
  - `CardInstanceTest`: the surface bytes.
  - `PresenterTest`: cues per event, in the source's flavor, none for a sweep; the keyframe carries them.
  - `FlavorsTest`; `CardLabelsTest`: a burning card loses its labels.
  - `BoardRendererGpuTest`: a banished card is gone, shadow included; a hit flashes red.
- Checked on the GPU: seed 42 autoplay, the Bloody Baron's destroy burning away, a boost's sweep.
