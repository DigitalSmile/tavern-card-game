# ADR 0061 — M5 slice 2: compute particles, and the deploy impact's dust

Status: Accepted (M5, 2026-10-06). Slice 2 of the plan in ADR 0060.

## Context

Design system 4 has "GPU particles: compute pipeline updating particle buffers" for rain, snow, embers, dust and leaves. Design system 5 names `particle_sim` (compute) and `particle_draw`. Its VFX library (section 6) builds every effect class from emitters, among other layers.

Goldberry build 7 has what this needs (GB-008):
- compute pipelines;
- storage buffers written by compute and read by a vertex shader;
- additive and premultiplied blending.

Its compute bindings do not cycle, so a buffer keeps its contents from frame to frame.

The scene has been HDR since ADR 0060, so particles brighter than 1 bloom.

## Decision

1. **Emitters as data** (`render.particle`):
   - `Emitter` holds:
     - a shape: `POINT`, `RING`, `DISC`, or `FRAME` (a card's edges), with a width and a depth on the table;
     - a count;
     - ranges (`Range`) of life, outward speed, rise and size;
     - a random jitter, gravity and drag;
     - the growth by the end of life;
     - an HDR premultiplied colour;
     - an opacity.
   - `burst(origin, seed, share)` makes the `Particle`s from a `SplittableRandom` of the seed. The same burst is always the same particles. The share is the quality tier's.
   - `Emission` is a burst asked for at a time of the scene's clock.
   - `Bursts` holds the presets. So far there is one: the deploy impact's dust.
2. **The field** (`ParticleField`) is the CPU's side of the GPU buffer:
   - It is a ring of slots, each new particle taking the next slot. The oldest particles are overwritten when it wraps.
   - `spawn` gives the bytes to upload, one run per contiguous stretch.
   - `step` gives the step from the scene's clock, at most 1/20 s, so a late frame does not throw particles across the board.
   - It keeps its own simulated time, so it knows when the last particle has died (`alive`). The compute and the draw are then skipped.
   - A particle is 64 bytes (`particle.hlsli`, `Particle.put`): position and age, velocity and life, colour and size, then growth, drag, gravity and opacity.
3. **The GPU pass** (`render.gpu.ParticlePass`):
   - **One storage buffer** of `Quality.particles` slots, cleared once.
   - **Each frame, before the shadow pass,** the bursts the scene has due are uploaded into their slots. Then `particle_sim.comp` (64 threads a group) moves every live particle:
     - it ages by the step;
     - gravity pulls it down and drag slows it;
     - it bounces off the table, keeping a quarter of its speed up and 60% along;
     - it dies at its life.
   - **In the scene's pass, after the cards and the counts,** `particle.vert` draws one instance of six vertices per slot. Each quad faces the camera (the camera's right and up vectors), grows by its growth and fades as (1 − t)². An empty slot's quad is outside clip space. `particle.frag` draws a soft round spot, premultiplied.
   - **One pipeline blends "over".** An opacity of 0 adds light alone (sparks, motes, embers). More than 0 covers what is behind (dust, smoke). The particles are tested against the scene's depth without writing it, and drawn at the scene's sample count.
   - The compile task learns `<name>.comp.hlsl` (`cs_6_0`). `ComputeShaders` loads the compute shaders as `Shaders` loads the others; `Shaders` now also declares vertex storage buffers. `ShaderManifestTest` covers both enums.
4. **The deploy impact's dust**:
   - `BoardScene` takes bursts at times of its clock (`emit`), and the renderer takes the due ones each frame (`due`).
   - A card moved from a hand to a row (the player's or the opponent's play) asks for `Bursts.deployDust` where and when its slam lands. A gold card throws 80 particles to a bronze card's 48, as its shake is stronger.
   - The dust is warm brown, partly covering (opacity 0.45), kicked out low from under the card's edges, settling within a second.
   - Placing cards at once (`cards(List)`) drops the bursts asked for.
5. **The particle budget by tier** (`Quality.particles`):
   - 8,192 on Medium and High: four effects at the design's 2,000 (design system 6.5).
   - 2,048 on Low, where each burst makes a quarter of its particles (`particleShare`).

## Rejected

- **CPU particles on Low** (design system 10). Compute is in every SDL_GPU backend, including integrated GPUs, and a second simulation would have to look the same. Low gets a smaller budget instead.
- **A dead-list or append buffer to compact live particles.** A ring is simpler, the draw of 8,192 quads is cheap, and the whole pass is skipped once the board is quiet.
- **Separate additive and alpha pipelines.** Premultiplied "over" with alpha 0 is additive, so one pipeline and one draw serve both.
- **Soft particles** (fading where they meet the board) now. The multisampled depth target cannot be sampled. The dust is small and low, so the hard edge against the table hardly shows. Soft particles come with the depth resolve that depth of field needs (slice 5).
- **A fade-in.** A burst is born at full light, as an impact is. It also lets a single offscreen frame test a burst.

## Consequences

- Cards landing on the rows kick up dust on both sides of the board.
- The VFX library (slice 3) will compose effect classes from emitters like `Bursts.deployDust`.
- Tests:
  - `EmitterTest`: the same seed gives the same burst; the share makes fewer but never none; each shape places its particles; outward and rising speeds; refusals; gold dust is heavier.
  - `ParticleFieldTest`: slots wrap into two runs; more particles than slots keep the last; the step is capped and never backwards; the field goes quiet; the 64-byte layout.
  - `BoardSceneMotionTest`: dust is asked for where and when a played card lands, a gold card's heavier, a seed per burst; nothing for a move between rows; a placement at once drops the bursts.
  - `ParticlePassGpuTest`, on the device: an additive burst brightens the board, an opaque one covers it, and Low draws its share.
  - `QualityTest`: the budgets.
  - `ShaderManifestTest`: the compute shader.
- Checked on the GPU: seed 42 autoplay, Leo Bonhart's landing.
