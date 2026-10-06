# ADR 0064 — M5 slice 4: ribbons, decals, dynamic lights and distortion

Status: Accepted (M5, 2026-10-06). Slice 4 of the plan in ADR 0060, with what ADR 0063 deferred to it.

## Context

Design system 4 lists the render features still missing after slice 3 (ADR 0063):

| Feature | Mechanism | Use | Tier |
|---|---|---|---|
| Ribbons and trails | dynamic vertex buffers | projectiles, summon trails | All |
| Decals | projected quads on the board | scorch, frost, blood, wetness | All |
| Distortion | scene colour copy + offset map | heat, frost shimmer, shield, shockwave | High |
| Dynamic lights | forward, up to 8 | impacts, fire, lightning | Medium/High |

Design system 7 times a damage as "windup, travel, impact, number punch: 120 + 220–300 + 80 ms". Design system 6.2 names:
- the damage's projectile, the destroy's scorch and the deploy's ground decal;
- the summon's trail and the resurrect's ghost-green one;
- the seize's ribbon pull with the board's light flickering;
- the banish's distortion.

Slice 3 deferred these, with the dynamic lights. Design system 6.5's budget: at most one distortion layer and two dynamic lights per effect.

## Decision

1. **Layers** (`render.vfx.Layer`):
   - `Light`: a point light over a card, full at its start, dying away as (1 − t)², reaching a radius.
   - `Ribbon`: `PROJECTILE` from the source to the target along an arc, or `TRAIL` behind the target.
   - `Decal`: `SCORCH` or `DUST_RING`, with a size and a life.
   - `Ripple`: a shockwave with a strength and a radius.
   - **Anchors:** `Burst`, `Track` and `Light` take an `Anchor`, the cue's TARGET or its SOURCE. `VfxCue` carries a source key, or `NO_SOURCE`. A layer on a source the cue lacks, or that is not on the table, is not played.
2. **Runtime** (`render.vfx`). Each collection is keyed by card and resolves positions through `Positions`, which the scene implements from its poses, its clips and its ghosts:
   - **`PointLights`:** at most `MAX` = 8, the brightest, following their card; a light whose card is gone goes out.
   - **`Ribbons`:**
     - A projectile's head eases out from its source's position at its start to its target. Its tail runs 40% of the flight behind, and catches up in 0.12 s as it dims.
     - A trail samples its card's own clip over the last 0.16 s, so it bends with the flight, and fades in 0.12 s when the clip ends.
     - `RibbonStrip` builds triangles facing the eye, tapering from the head to nothing at the tail, light growing with u^1.5.
   - **`Decals`:**
     - Each mark is laid where its card is at its start and stays as the card goes. It fades in over 0.06 s and out over the last 40% of its life.
     - At most 32 marks, the newest, each turned by the golden angle.
   - **`Ripples`:** centred where the card is at the start; the ring eases out to its radius as its strength fades. At most 4.
3. **The library** (`EffectLibrary`):

   | Class | New layers |
   |---|---|
   | Damage, with a source on the board | the source glows over the 120 ms windup, a projectile flies for 250 ms, and the sparks, flash, jolt and a light land at `impactAt` = 0.37 s; without a source, all at once |
   | Deploy | a dust-ring decal (3 s); a gold card's shockwave |
   | Destroy | an ember light and a scorch (8 s) |
   | Banish | a shockwave ("white dissolve with distortion") |
   | Summon / Resurrect | a trail behind the card; a summon also leaves a dust ring |
   | Seize (new class) | a trail, a light flickering over the board, dust |
   | Boost, heal, spawn, armor break, Order, transform | a light |

   Every effect keeps to the budget, which `EffectLibraryTest` checks.
4. **The presenter:**
   - A damage names its source when the source is on a row before or after the action (`Presenter.effects(..., onBoard)`).
   - A card moved between rows across the centre line is a SEIZE.
   - A beat's numbers change at its effect's impact (`Beat.reveal`, `EffectLibrary.impactAt` scaled by the speed): a sourced hit changes the number as the projectile lands, not as it leaves.
5. **The GPU:**
   - **Point lights:** `lighting.hlsli`'s `Rig` gains up to 8 of them, each a position, a reach and a colour. `shade` now takes the surface's world position and adds each light, falling off as (1 − d/reach)², with a little specular. The board, props, signs and cards all receive them. `BoardRenderer.lightUniforms` packs the scene's lights, none on Low (`Quality.lights`).
   - **`DecalPass`:** instanced quads 2 mm over the play surface, drawn after the board and before the signs and cards. "Over" blending, depth-tested without writing. `decal.frag` draws a scorch as a ragged dark blotch with embers glowing for its first 1.5 s, and a dust ring as a faint broken ring. `noise.hlsli` is now shared with the dissolve.
   - **`RibbonPass`:** each frame's strips in one growing vertex buffer, drawn last in the scene, additive, depth-tested. `ribbon.frag` is soft across with a white-hot core.
   - **Distortion:**
     - Before the bloom, `distort.frag` reads the HDR scene bent outward around up to 4 analytic rings into a second HDR texture, which the bloom and the final pass then read.
     - `render.post.Distortion` projects the waves through the view camera: the centre in uv, the radius in screen heights.
     - High only (`Quality.distortion`), as design system 4 has it. Rings instead of an offset map: shockwaves are all the effects send so far.

## Deferred

- **Consume** (design system 6.2): the engine has no event naming a consumer and the card it consumes. It comes with the factions that consume (Monsters), when their events do.
- **Frost, blood and wetness decals:** they come with row effects and statuses in slice 5.
- **Soft particles and the dissolve's shadow on particles:** no change.

## Rejected

- **An offset-map distortion pass** with sprites drawn into a texture. Analytic rings are one full-screen pass with no extra target, and the only distortion the effects use is a shockwave. Heat and shimmer sprites can bring the offset map later.
- **Decals projected into a depth-reconstructed box.** The play surface is a plane, so a quad lying on it is the projection.
- **Ribbons built in a geometry or compute shader.** A few ribbons of 16 points are cheaper to build on the CPU than to dispatch, and `RibbonStrip` is testable as is.
- **Lights on Low.** Design system 4 has dynamic lights on Medium and High.

## Consequences

- Hits from cards on the board fly as projectiles and land with a flash of light, and the numbers change as they land.
- Landings leave dust rings; destroyed cards leave scorches with dying embers.
- Summons and resurrections trail light; seizes pull a trail across the centre line.
- On High, a banish and a gold card's landing send shockwaves through the picture.
- Tests:
  - `PointLightsTest`, `RibbonsTest` (projectile, trail, dropped, strip), `DecalsTest` (decals and ripples), `DistortionTest`;
  - `EffectLibraryTest`: the budgets; `QualityTest`: the flags;
  - `PresenterTest`: a sourced damage's cue and impact at 0.37 s (0.185 s at ×2), the number changing at the impact in the timeline, seize vs move;
  - `BoardSceneMotionTest`: the windup on the source, the projectile in flight, the light at the impact, an unsourced hit at once, scorch and dust ring, the summon's trail from its deck, the banish's wave;
  - `BoardRendererGpuTest`: an impact's light brightens the board on Medium and not without lights, a scorch darkens the table, a shockwave moves pixels on High.
- Checked on the GPU at High: seed 42 autoplay, Leo Bonhart's dust ring, the Bloody Baron burning into a scorch with embers.
