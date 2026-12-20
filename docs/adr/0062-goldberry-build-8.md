# ADR 0062 — Goldberry build 8: cards receive shadows, sample counts from the device, the match screen on the GPU in tests

Status: Accepted (2026-10-06). Updates the pin of [ADR 0047](0047-goldberry-build-7.md). Its pin updated by [ADR 0108](0108-goldberry-build-9.md).

## Context

Goldberry published build 8 of `2026.2-SNAPSHOT` (`2026.2-20261006.124047-8`). Its changes answer every open issue of [goldberry-issues.md](../goldberry-issues.md):

| Issue | Fix |
|---|---|
| GB-013 | `State.context()` answers from `initState`, its `host()` included |
| GB-014 | `Session.advance` steps to each timer due on the way |
| GB-015 | a session's frames show GPU layers through the builder's surface |
| GB-016 | an absolutely positioned box capped by `max-width` is laid out at its cap |
| GB-017 | `GpuDevice.supportsSamples` and `maxSamples` |
| GB-018 | `SamplerBinding` and `RenderPass.bindFragmentSamplers(List)`: a sampler per slot |

Three of M3's leftovers waited on these:
- cards receiving shadows (GB-018);
- interactive GPU tests of the screen (GB-015);
- the HUD's wrapped text (GB-016).

## Decision

1. **Pin build 8** (`gradle.properties`). The full build passed on it before any change.
2. **GB-013.**
   - `MatchScreen` takes the host in `initState` and plays the opening from there. The deferral through the first build (`openingDue`) is gone.
   - **A tavern bug this uncovered.** The opening now starts at 0.000 s instead of 0.001 s. That exposed a floating-point bug in `busy()`. The timer that ends a timeline runs on whole milliseconds, but `start + blocking` in doubles can land a hair after it: 120.2 + 3.51 > 123.71. The screen then stayed "busy" when its last timer fired, so the match's result never showed. `busy()` now allows half a millisecond (`TIMER_RESOLUTION`), the timers' resolution.
3. **GB-014.** `MatchScreenTest` advances 200 ms into the opening, not the 5 ms step the bug forced.
4. **GB-015.** `MatchScreenGpuTest` plays the match screen in a session on the device (4× MSAA, bloom):
   - the frames show the board's wood under the overlay;
   - after the mulligan, a card clicked and dropped on the melee row is seen where the surface was.
5. **GB-016.**
   - Checked on the device (seed 42 autoplay at ×2, frame 2400): the log's wrapped lines no longer overlap.
   - Nothing changed in the HUD, which kept `max-width` as the house rule says. The inspect hint stays at the bottom left; its comment no longer blames the bug.
6. **GB-017.**
   - `BoardRenderer` asks the device in `init`: it draws with the most samples the device has, up to the quality's, for both the HDR colour format and the depth format. A count the device lacks now falls back instead of failing when the target is made.
   - `BoardRenderer.samples()` says the count drawn with.
7. **GB-018.**
   - The card shader declares the shadow map and a comparison sampler beside the face array (`card.frag`, two samplers). It lights its surface with `keyLight` like the board, the frame and the signs.
   - `BoardRenderer` binds `SamplerBinding(faces, trilinear)` and `SamplerBinding(shadowMap, compare)`.
   - Cards now receive the key light's shadows: a card's shadow falls on the cards beside and under it. No acne on cards lying on the rows: the shadow pass's bias (ADR 0052) suffices.

## Consequences

- M3's open items are now only the core card sounds, which wait on an audio pack.
- Every Goldberry issue filed so far is fixed. None is open.
- The goldens did not need rewriting: the cards' self-shadowing stays within their tolerance.
- Tests:
  - `BoardRendererGpuTest`: a card receives the shadow of a card floating over it; the samples drawn with are a power of two, at most the quality's.
  - `MatchScreenGpuTest`: new.
  - `MatchScreenTest`: the opening from `initState`; the result screen after the match, which the `busy()` bug broke.
- Checked on the GPU: seed 42 autoplay; the cards' shadows and the HUD log.
