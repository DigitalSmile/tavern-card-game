# ADR 0047 — Goldberry build 7

Status: Accepted (2026-10-06). Updates the pin of [ADR 0026](0026-pinned-goldberry-build.md). Its pin updated by [ADR 0062](0062-goldberry-build-8.md).

## Context

Goldberry published build 7 of `2026.2-SNAPSHOT` (`2026.2-20261006.061841-7`, every module, the BOM included). Its changes are almost all in `goldberry-gpu`, plus the window classes and the launcher:

- texture layers, mip levels and sample counts, with `TextureView`;
- float colour formats;
- resolving render passes;
- depth-only pipelines and passes, sampled depth, compare and mip samplers;
- compute pipelines and passes, storage buffers and textures, additive blending;
- `OffscreenGpu`, `Window.capture()` and a `--capture=` launcher flag.

That is what GB-005 to GB-012 asked for.

The game had one stand-in for a missing Goldberry feature: `render.gpu.FrameCapture`, a read-back of the scene's colour target without the widgets (ADR 0038, GB-011), written by `--capture=<png> --capture-frame=N` in the game and in Spike A. Goldberry's launcher now reads `--capture=` itself. A `--frames=N --capture=x.png` run wrote the scene at frame N, then Goldberry's composited last frame over it.

## Decision

1. **Pin build 7** (`gradle.properties`). The full build passes on it unchanged.
2. **Check every open issue against its repro and on the device** (GTX 1660 Ti, Vulkan, through `OffscreenGpu` in a throwaway test, not kept):
   - GB-005 and GB-010: a 4-layer, 7-level texture took an upload into one layer and a render pass into another, generated its mips, and read back each layer's colour at levels 5 and 6.
   - GB-006: an `R16G16B16A16_FLOAT` target cleared to 2.5 reads 2.5, and `R11G11B10_UFLOAT` targets are supported.
   - GB-007: a 4× pass with 4× depth and a 4× pipeline of the board's shaders resolved into a single-sampled texture.
   - GB-008: a DXC-compiled compute shader wrote a storage texture that read back as written. A storage buffer and an additive pipeline were made.
   - GB-009: the repro's sampled `D32_FLOAT` texture is made, cleared to 0.25 in a pass with no colour target, and read back as 0.25. A depth-only pipeline and a compare sampler were made.
   - GB-011: `Offscreen.render` with `OffscreenGpu`'s surface draws Spike A's board under its widgets. `--frames=N --capture=` writes the composited window.
   - GB-012: the error names `dev.goldberry:goldberry-natives::linux-x64`.

   All eight are marked fixed in [goldberry-issues.md](../goldberry-issues.md). GB-013 and GB-014 stay open: `State` and the offscreen `Session` did not change.
3. **Two new issues, found while checking:**
   - **GB-015:** `Offscreen.session(...)` ignores `gpu(...)`, so an interactive test still sees an empty canvas.
   - **GB-016:** a wrapped `Text` in an absolutely positioned box with `max-width` keeps one line's height. The first composited capture of the match showed the HUD log's lines overlapping, and the cause is in Goldberry's layout, in build 6 as well. Per the house rule, the panels keep `max-width` and wait for the fix.
4. **The game's own capture goes.** `FrameCapture`, `PngFile`, the `capture`/`captureFrame` options of `GameOptions` and `SpikeOptions`, and their tests are removed. `BoardRenderer`, `BoardView` and `MatchScreen` lose their capture parameter. `--frames=N --capture=<png>` is now Goldberry's: the last frame as the screen showed it, card numbers, signs and panels included. That is what the M0 reference captures and ADR 0046's checks wanted. The stale `Shader` import in `BoardRenderer` goes too.

## Rejected

- **Keeping `--capture-frame`** for a frame mid-run. `--frames=N` ends the run at the frame wanted, and a scene without its overlay is no longer the useful picture.
- **Fixed widths for the HUD panels to dodge GB-016.** That is a workaround, and the panels are meant to shrink to their content.
- **Adopting the new GPU features in this change.** MSAA, the face cache, shadows and GPU golden tests are M3 work of their own, each with its ADR. This change only pins, checks and removes what is now Goldberry's.

## Consequences

- What M3 waited on upstream (ADR 0043's "when Goldberry allows") is available: the face cache (texture arrays and mips), shadows (sampled depth, depth-only passes), MSAA, HDR targets, compute and additive blending for M5's particles, and GPU golden tests through `Offscreen.render`. GPU golden tests of an interactive session wait on GB-015.
- `./gradlew -q run --args='--autoplay --frames=1500 --capture=match.png'` photographs a match with everything on it. The game and Spike A both checked.
- Tests: `GameOptionsTest` and `SpikeOptionsTest` no longer parse capture options, and check that `--frames` and `--capture` are left to the launcher. `FrameCaptureTest` and `PngFileTest` went with their classes.
