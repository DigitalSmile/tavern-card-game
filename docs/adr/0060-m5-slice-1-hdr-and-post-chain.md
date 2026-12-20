# ADR 0060 — M5 plan, and slice 1: the HDR scene, the post chain and quality tiers

Status: Accepted (M5, 2026-10-06). Next item of STATUS after M4 (ADR 0057–0059).

## Context

The plan's M5, "Boards, VFX, audio and post", lists:

- the Northern Realms and Nilfgaard boards;
- the VFX library (effect classes, flavors, statuses, row effects) and the VFX lab;
- per-card effects for the starter pool;
- compute particles, decals, distortion, bloom, depth of field, quality tiers;
- the full cue map, music, ambience, voice lines.

Its exit: every clip and cue of design system sections 7 and 8 exists, and no card of the starter pool has a `todo` effect entry.

Two parts of it are blocked:

- **The boards** are fitted to the reference set of the original (design system 2.4), which M0 still owes (STATUS item 4).
- **Audio** needs an audio pack (ADR 0041: every cue slot is unmapped).

The GPU features the rest needs are in Goldberry since build 7 (ADR 0047): float colour targets (GB-006), compute pipelines, storage buffers and additive blending (GB-008).

After M4 the board draws straight into the canvas's 8-bit target, and every lit shader clamps its colour to 1. A glow (a mark's rim, the hover, a leading score's trim) is a colour like any other. Nothing can be brighter than white, so nothing can bloom.

## Decision

### The plan for M5

The slices that can start now, in this order. Each gets its own ADR and commit.

1. **Slice 1 (this ADR): the HDR scene and the post chain.**
   - The scene is drawn in HDR, then the bloom, the tone curve, the vignette and the grain bring it into the canvas.
   - The quality tiers come with it.
   - Everything later (particles, flashes, lights) is drawn into the HDR scene and blooms.
2. **Slice 2: compute particles.**
   - `particle_sim` (compute) and `particle_draw`: additive and soft billboards from emitter data.
   - The compile task learns compute shaders.
3. **Slice 3: the VFX library as data, and the class effects on the presenter's beats.**
   - An effect is a list of layers (emitters, card-surface tracks, lights, shake), with flavors.
   - The class effects of design system 6.2 are played by the presenter's timeline: deploy impact, damage, boost, destroy, spawn and the others.
4. **Slice 4: ribbons, decals, dynamic lights and distortion.**
5. **Slice 5: depth of field, statuses and row effects.**
   - Depth of field under the mulligan, the inspect view and the picker.
   - The statuses of 6.3 and the row effects of 6.4.
6. **Slice 6: the VFX lab and the per-card effect entries** with their coverage report.

The boards and audio follow when their inputs exist.

### Slice 1

1. **The HDR scene** (`render.gpu.BoardRenderer`):
   - The board, props, signs and cards are drawn into an `R16G16B16A16_FLOAT` texture of the [`PostChain`](../../render/src/main/java/io/github/digitalsmile/tavern/render/gpu/PostChain.java).
   - With MSAA they go into a multisampled HDR target, which resolves into that texture. Without it they go into the texture directly.
   - Either way the renderer brings its own depth target, so `canvasDepth()` is `NONE` at every tier.
   - The lit shaders no longer clamp to 1. The glows are drawn brighter than 1 by their HDR multipliers (design system 1.1, `glow-*`):
     - the mark's rim ×3;
     - the Shield's ward ×1.4;
     - the signs' glow (a leading score, a lit crown, the coin's ring) ×2;
     - the hover stays a ×1 wash, since a brighter one washed the whole card out.
   - The counts' labels stay clamped, so they read crisp.
2. **The post chain** (`render.gpu.PostChain`, shaders `post.vert`, `bloom_down.frag`, `bloom_up.frag`, `post_final.frag`):
   - **Bloom.** `bloom_down` makes five levels, each half the one before (`render.post.BloomChain`), with a 13-tap filter. The first level keeps of each tap only what is above the threshold (1.0, soft knee 0.2), before the taps are averaged: thresholding after averaging erased the thin rims. It weighs the groups by 1 / (1 + brightness) against fireflies. `bloom_up` then adds each level onto the one above with a tent filter (additive blend).
   - **Final.** `post_final` adds the largest level to the scene (strength 1.0), then applies the tone curve, the vignette (0.18 at the corners) and the grain (1.5 eight-bit steps, which also dithers).
   - **The tone curve** is the identity up to a knee of 0.85, then an exponential shoulder that meets it with the same slope and approaches 1. It acts on a colour's brightest channel and scales the others by the same factor, so a ×3 green rim stays green instead of going white.
   - The settings and the uniforms' layout are `render.post.PostParameters`. Its `tone` is the same curve in Java, for the tests.
3. **The scene stays display-referred.** The colours the lit shaders compute are what the screen shows, as the light rig (ADR 0052) and the colour tokens (ADR 0042) were tuned: below the knee the chain changes nothing but the vignette and the grain. A linear-light scene is left for the M0 calibration against the reference set. It needs the faces decoded from sRGB, and Goldberry's `TextureFormat` has no sRGB formats; that will be filed when it is needed.
4. **Quality tiers** (`render.quality`, design system 10):
   - `Tier` (Low, Medium, High) and `Quality` (samples, shadow map size, bloom). Each feature can also be switched alone (`withSamples`, `withBloom`).

     | Tier | MSAA | Shadow map | Bloom |
     |---|---|---|---|
     | Low | none | 1024² | off |
     | Medium (default) | 4× | 2048² | on |
     | High | 4× | 4096² | on |

   - Low's FXAA and blob shadows, and High's distortion and chromatic impulses, come with the slices that make them.
   - `--quality=low|medium|high` chooses the tier. `--msaa=N` overrides its samples, whatever the order.
   - `GameOptions.quality` goes through `MatchScreen` to the `BoardRenderer`. `BoardRenderer.SHADOW_SIZE`, `SAMPLES` and `DEPTH` are gone.

## Rejected

- **A linear-light scene now.** It would re-tune the light rig and every colour by eye, before the reference set exists to tune them against.
- **Per-channel tone mapping.** It turns every glow brighter than 1 white at its core.
- **An emissive mask in the alpha channel for the bloom.** The labels' "over" blend writes alpha, so they would bloom. A threshold on HDR colour needs nothing extra from the shaders.
- **One mip-mapped texture for the bloom levels.** A pass would render into one level of a texture whose level above it is being sampled. Five textures avoid the hazard.
- **The tier in the menu.** Pipelines are built for a sample count, so changing it means rebuilding the renderer. The settings screen is M10's. Command-line arguments meanwhile.

## Consequences

- Glows bloom: the marked cards, the leading score's trim, the coin's ring. The gold frames keep their hue where they used to clip to yellow.
- Low tier draws with no MSAA and no bloom.
- The GPU goldens were rewritten (`board-msaa1`, `board-msaa4`, `hand-hover`, `signs`).
- Tests:
  - `QualityTest`: the tiers, the single switches, parsing, refusals.
  - `PostParametersTest`: the curve is the identity below the knee, has the same slope at it, rises and stays at most 1; glows keep their hue; the uniforms are in the shaders' order.
  - `BloomChainTest`: the levels' sizes.
  - `GameOptionsTest`: `--quality`, and `--msaa` over it.
  - `BoardRendererGpuTest`: a marked card's rim blooms onto the board beside it; the vignette darkens the corners and leaves the middle; the canvas needs no depth at any tier.
- Checked on the GPU: seed 42, a mulligan at Medium, and autoplay at speed ×2 at Medium and at Low.
