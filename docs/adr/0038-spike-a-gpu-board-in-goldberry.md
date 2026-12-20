# ADR 0038 — Spike A: the board as an SDL_GPU scene inside Goldberry

Status: Accepted (M0 Spike A, 2026-10-05). Answers the question of [plan](../design/tavern-card-game-plan.md) section 2, "Goldberry with GPU: yes, as the host", and settles one item of the M0 exit criterion: Goldberry host vs. offscreen fallback.

## Context

The plan makes Goldberry the host: it owns the window and the 2D layer, and the board is an SDL_GPU scene inside its GPU surface. The plan needs four things from Goldberry and asked a spike to confirm them:

1. A GPU surface widget that exposes the device, with a per-frame callback that gets a command buffer and a target texture.
2. A continuous, vsync-driven frame loop while the board is visible.
3. Alpha compositing of the CPU-rasterized widget layer over the scene.
4. Input routing: widgets hit-test first, and unhandled pointer events fall through to the scene.

The fallback was the reverse arrangement: the game owns the window and the device, and Goldberry renders offscreen into a texture. The spike is "an SDL_GPU scene inside Goldberry with instanced cards, widget overlay and input fall-through" (plan section 11, M0).

Goldberry's pinned build (`2026.2-20261004.195802-6`, ADR 0026) ships `goldberry-gpu`. It offers the `canvas3d` widget, a `Canvas3dRenderer` interface (`init(GpuDevice)`, `resize`, `render(GpuFrame, Canvas3dTarget)`, `dispose`), and a checked GPU API over SDL_GPU (`GpuDevice`, `PipelineSpec`, `RenderPass`, `CopyPass`, `Readback`). With the module on the classpath, every window presents through SDL_GPU and composites its UI over the GPU layers.

## Decision

**Goldberry is the host.** All four needs are met by Goldberry as it is, and the offscreen-UI fallback is not needed. What the plan needs later and Goldberry lacks is filed as GB-005 to GB-012. None of it blocks M3's start.

1. **Two new modules, as plan section 4 has them.** `:render` holds the scene and sees view data only, never the rules: `render.math` (`Vec3`, `Mat4`, `Ray`; own maths, no JOML), `render.camera` (`Camera`), `render.card` (`CardMesh`, `CardLook`, `CardInstance`), `render.board` (`Lane`, `BoardLayout`), `render.scene` (`BoardScene`, `SceneCard`, `Placement`), `render.pick` (`Picker`) and `render.gpu` (`BoardRenderer`, `Shaders`, `FrameCapture`, `RenderSample`). `:app` holds the Goldberry shell: `app.board` (`BoardView`, `SceneInput`, `HudPanel`, `BoardHud`, `BoardStatus`), `app.demo` (`DemoBoard`, `CardLabel`, `FactionTints`) and `app.spike` (`SpikeA`, `SpikeOptions`, `SpikeReport`, `PngFile`). `:app` maps the rules' cards onto scene cards. `:render` depends on `goldberry-gpu` only.
2. **Need 1 (device and per-frame callback): `canvas3d` with a `Canvas3dRenderer`.** `BoardRenderer` creates its pipelines and buffers in `init` on the window's device. In `render` it records a copy pass and a render pass into the toolkit's `GpuFrame` and draws into `Canvas3dTarget.colour()`, using the canvas's 32-bit depth target. 16-bit depth is too coarse for a card resting 0.008 units above the surface, 11 units from the eye.
3. **Need 2 (continuous loop): `Canvas3d.continuous(true)`**, which keeps the window drawing frames while the board is shown. `Canvas3dTarget.seconds()` is the animation clock; the hover glow breathes with it.
4. **Need 3 (compositing): Goldberry's composited present.** The canvas is a GPU layer in paint order. The overlay widgets are painted after it in the same `stack`, so they are drawn over it. When a window cannot be composited, Goldberry reads the layer back into the CPU frame, so the same tree gives the same picture (measured below).
5. **Need 4 (fall-through): an ancestor handler, not a sibling.** Goldberry's router hit-tests the topmost box, then bubbles the event from it through its ancestors until one consumes it. Siblings underneath are never asked. So `SceneInput`, a leaf that implements `Handles`, wraps the `stack` that holds both the canvas and the overlay. A click on a button is consumed by the button. A click on the board, or on overlay text that handles nothing, bubbles to `SceneInput` and reaches the scene. Hover is decided per move. `SceneInput`'s capture phase, which runs before any widget, clears it. Its bubble phase, which runs only if no widget consumed the move, sets it from a pick. A `HudPanel` (an opaque overlay region) consumes moves, presses and clicks, so a card behind a panel does not stay hovered. Positions are fractions of `SceneInput`'s own box (`PointerEvent.Local`), which is also the canvas's box.
6. **Instanced cards.** One mesh, `CardMesh`: a rounded thin box at the art's aspect (0.697), one unit tall, 336 vertices. Each vertex has position, normal and `(u, v, face)`: 36 bytes. Every card is one instance of 80 bytes: the model matrix's first three rows, the tint with a gold flag, and `(hover, selected, 0, seed)`. The whole scene is two draws: the play surface (a quad made from the vertex id) and all cards in one instanced draw. The instance buffer is uploaded every frame and grows by doubling. Until the face cache of M3 exists, the face is procedural: frame, faction-tinted art window, name band, power badge disc and card back.
7. **Picking in Java against the drawn matrices.** `Picker` intersects a camera ray with each card's mid-plane in card space, through the inverse of the same model matrix the GPU draws with. It tests the rounded outline and returns the nearest hit in world units, which also holds for scaled cards. `BoardScene.pick` is the only route from a screen position to a card.
8. **Blockout layout and camera.** World units are card heights. The rows sit at z = ±0.64 and ±1.80, with nine slots at a pitch of 0.76. The hand is in front of the board, tilted 15° towards the eye. The opponent's hand lies face down behind it. The camera keeps the plan's 63° pitch and 38° field of view and stands 10.6 units from (0, 0, 0.55). At 16:9, 16:10 and 21:9 it shows a full board, every lane at capacity, and the cards span more than 80% of the view's height (`BoardLayoutTest`). Fitting the camera to the measured layout of the original waits for the reference set (M0, still open).
9. **Shaders as Goldberry's: HLSL compiled offline and committed.** The sources are `render/src/main/shaders/*.hlsl`. `./gradlew :render:compileShaders` runs DXC (SPIR-V and DXIL) and SPIRV-Cross (MSL from the SPIR-V). It writes `render/src/main/resources/.../render/shaders/` and `shaders.properties` with each source's SHA-256. `ShaderManifestTest` fails when a source changes without a recompile, so a machine without the tools still builds and tests. The task is run on purpose, not by `build`. The tools come from `-Ptavern.dxc` / `-Ptavern.spirvCross`, then `$DXC` / `$SPIRV_CROSS`, then the `PATH`. The committed files were made with DXC 1.9.2609 (release archive) and SPIRV-Cross `aa217ae` (built from source).
10. **The demo board uses real cards, but no match.** The two frozen starter decks (ADR 0013): Northern Realms units on the near rows and its last eight cards (the golds) in hand; Nilfgaard units on the far rows and seven cards face down in its hand. That is 29 cards. Names, power, faction and frame colour come from the dump (ADR 0017). The faction tints are placeholders, not calibrated tokens.
11. **The spike measures and photographs itself.** `./gradlew :app:run --args='--frames=600'` uses Goldberry's own `--frames=N` to stop. It then prints the presentation, the renderer's CPU time per frame (mean, p50, p95, max) and Goldberry's `FrameSummary`. `--stress=N` adds N cards floating over the board. `--capture=<file.png>` saves the scene of frame 120 (`--capture-frame=N`), read back from the GPU through `GpuFrame.readback` and collected on the next frame. It shows the scene without the overlay; GB-011 asks for the whole window.
12. **libgoldberry comes from a classifier jar.** `:app` adds `runtimeOnly("dev.goldberry:goldberry-natives::<os>-<arch>")`, chosen like `:tools`' FFmpeg jar.

## Measurements

GTX 1660 Ti, NVIDIA Vulkan driver, Wayland (GNOME), 1600×900 window, display at 99.9 Hz, 600 frames each:

| Run | Presentation | Cards | Renderer CPU per frame (mean / p95) | Window paint mean | Late frames |
|---|---|---|---|---|---|
| default | GPU (vulkan), composited | 29 | 0.67 / 1.13 ms | 3.68 ms | 7 |
| `--stress=500` | composited | 529 | 0.73 / 1.15 ms | 3.60 ms | 8 |
| `--stress=2000` | composited | 2,029 | 1.00 / 1.56 ms | 3.56 ms | 9 |
| `--stress=5000` | composited | 5,029 | 1.12 / 1.87 ms | 3.26 ms | 8 |
| `-Dgoldberry.gpu.composite=never` | CPU, layer read back | 29 | 0.42 / 0.68 ms | 9.40 ms | 5 |
| `-Dgoldberry.gpu=off` | CPU | 0 (the canvas shows Goldberry's notice) | n/a | n/a | n/a |

The worst frame of every GPU run is the first (660–720 ms): device and pipeline creation on NVIDIA's driver. Goldberry's own docs put the device alone at 190–320 ms there. The board needs about 64 cards. Instancing takes 5,000 for under half a millisecond more CPU, so the per-frame upload of instance data is not worth optimizing now. Read-back presentation costs about 2.5× the window paint of the composited path, so composited is the mode to ship. Read-back stays as Goldberry's own fallback for windows it cannot claim.

## Rejected

- **The offscreen-UI fallback (the game owns the window).** All four needs are met by the host arrangement. The fallback would duplicate Goldberry's window, input, compositing and presentation-mode handling.
- **Input on the canvas itself.** A `canvas3d` is a leaf that handles nothing, and siblings below the hit box are never asked. A handler on the canvas would see only what hits the canvas directly, never what bubbles out of the overlay.
- **Hover cleared by the overlay widgets.** Every widget over the board would have to know about the scene. The capture/bubble pair in `SceneInput` needs nothing from them.
- **Per-card draws, or the model matrix built in the shader from position and angles.** One instanced draw is cheaper. Uploading the Java matrices keeps picking and drawing on one source of truth.
- **16-bit depth.** It z-fights at the card's rest height (decision 2).
- **A third-party shader compiler wrapper or GLSL.** Goldberry's ADR-0476 already settled HLSL with DXC and SPIRV-Cross, committed. The game's shaders follow it, so both use one toolchain.

## Consequences

- M0's "Goldberry host vs. offscreen fallback" is decided: host.
- Goldberry gaps found, filed in [goldberry-issues.md](../goldberry-issues.md):
  - GB-005: texture arrays (the card-face cache).
  - GB-006: float colour formats (HDR scene).
  - GB-007: multisampling.
  - GB-008: compute pipelines and storage buffers (particles).
  - GB-009: sampling a depth texture and depth-only passes (shadows).
  - GB-010: mip chains.
  - GB-011: no way for an application to render a `canvas3d` offscreen in its tests, or to capture a composited window.
  - GB-012: the missing-natives message names an artifact that does not exist.

  Each one says where tavern needs it. None is worked around here.
- Tests: 67 in `:render` (maths, camera rays round-tripping through the screen, mesh winding against normals, instance packing, layout visibility at three aspects, picking every card of a full board at its own centre, scaled cards, shader manifest freshness, capture pictures). 21 in `:app`, including `BoardViewTest`. It drives the real `BoardView` in a Goldberry offscreen session: the scene fills the window; clicks select and clear; buttons keep their clicks; text lets moves and clicks through; a panel keeps them and clears a stale hover.
- No GPU picture is under test (GB-011). The spike's picture was checked by eye from `--capture` and on the window.
- Usage: [docs/render.md](../render.md).
