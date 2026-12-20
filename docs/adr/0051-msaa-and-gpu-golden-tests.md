# ADR 0051 — 4× MSAA for the board, and GPU golden tests

Status: Accepted (M3, 2026-10-06). Two of the M3 items that Goldberry build 7 unblocked (ADR 0047): multisampling for card edges (GB-007) and GPU golden tests through an offscreen device (GB-011).

## Context

The board was drawn with one sample per pixel. A card is a thin rounded box seen at 63°, and the hand fans out, so its edges and the board's rows stair-step, the more so on a 1080p screen and in captures.

Goldberry build 7 has multisampled textures (`TextureSpec.withSamples`), pipelines of a sample count (`PipelineSpec.Builder.samples`) and render passes that resolve a multisampled target into a single-sampled view (`GpuFrame.renderPass(target, load, resolveTo, depth, body)`). The canvas's own targets stay single-sampled.

`:render` had no tests on a device. The renderer, the shaders and the face array were checked by eye in captures only. Build 7's `OffscreenGpu` renders a `canvas3d` inside `Offscreen.render`.

## Decision

1. **MSAA in `BoardRenderer`.**
   - The renderer takes a sample count, `SAMPLES` = 4 by default. With more than one sample, `resize` makes its own multisampled `B8G8R8A8_UNORM` colour target and `D32_FLOAT` depth target at the canvas's size. The pass draws into them and resolves into the canvas's colour target.
   - `canvasDepth()` tells the canvas to ask for no depth target then. With one sample it asks for `DEPTH` and draws straight into the canvas, as before.
   - Both pipelines are made at the sample count.
2. **`--msaa=1|2|4|8`** sets the count for a run. Goldberry cannot say which counts a device supports (GB-017, filed), so the default is 4, which every desktop GPU of the three drivers has for these formats, and the flag is the way out.
3. **GPU tests in `:render`** (`BoardRendererGpuTest`), on Goldberry's `OffscreenGpu`, skipped where no device can be made:
   - the board with four rows of cards, at 4 and at 1 samples, compared with **golden pictures** in `src/test/resources/golden` (`Golden`: a pixel differs when a channel is off by more than 24; at most 1% may differ, since drivers rasterise and resolve slightly differently). `-Ptavern.golden.update` rewrites them. Each run's pictures go to `build/reports/golden`;
   - MSAA's effect: a row through the cards' edges has more distinct shades at 4 samples than at 1;
   - the face cache end to end: a card whose look names a face, given by a provider, shows that face lit at its centre.

   `:render`'s tests now have Goldberry's natives at runtime and native access.

## Rejected

- **FXAA or another post-process.** It needs a second pass and a sampled scene texture, it blurs the art on the faces and the text of the names, and the hardware resolve costs less at this scene size.
- **Probing sample counts by trying to make textures.** That is a workaround for GB-017. The flag covers the gap until Goldberry can answer.
- **Pixel-exact golden pictures.** They would fail across drivers and GPUs for differences no one can see.

## Consequences

- The goldens were made on the owner's GTX 1660 Ti (Vulkan). Another GPU may need `-Ptavern.golden.update` once, if its rasterisation differs by more than the tolerance. The failure message says where that run's picture is.
- The screen's tests in `:app` still cannot show the GPU layer in a session (GB-015). The board's GPU tests are `:render`'s.
- In the 700-frame autoplay capture the window's paint mean stayed at 4.2 ms (4.3 ms before), with no more late frames than usual at 1600 × 900 on the GTX 1660 Ti. The GPU time of the resolve was not measured on its own.
- Tests: `BoardRendererGpuTest` (4 tests, on the device), `GameOptionsTest` (`--msaa`).
