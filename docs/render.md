# The board renderer (`:render`) and the Spike A shell (`:app`)

The board is an SDL_GPU scene drawn into a Goldberry `canvas3d`, with Goldberry widgets over it ([ADR 0038](adr/0038-spike-a-gpu-board-in-goldberry.md)). `:render` has the scene and knows nothing of the rules. `:app` maps cards onto it and hosts it in a window.

## Run the spike

```bash
export JAVA_HOME=~/.jdks/corretto-25.0.4.1
./gradlew -q :app:run                                            # the board until the window is closed
./gradlew -q run                                                 # the same: the root run starts only the game (ADR 0039)
./gradlew -q :app:run --args='--frames=600'                      # 600 frames, then the report
./gradlew -q :app:run --args='--frames=600 --stress=2000'        # 2,000 more cards over the board
./gradlew -q :app:run --args='--frames=200 --capture=board.png'  # the scene of frame 120 as a PNG
```

It needs `data.json` (the starter decks' names and stats, ADR 0017) and a GPU: Vulkan on Linux, Metal on macOS, Direct3D 12 on Windows. Move the pointer over a card to lift it. Click a card to select it, and click it again, the surface, or with the right button to clear the selection. The two buttons bottom right keep their clicks; the text top left shows that the scene did not hear them.

| Argument | Read by | Meaning |
|---|---|---|
| `--frames=N` | Goldberry's launcher | stop after N frames |
| `--size=WxH` | Goldberry's launcher | window size |
| `--stress=N` | the spike | N extra cards floating over the board, for measuring the instanced draw |
| `--capture=<file>` | the spike | write the scene of one frame as a PNG: the 3D scene only, not the widgets over it |
| `--capture-frame=N` | the spike | which frame to capture (default 120) |

At the end it logs (through Logback, to stderr; ADR 0039), for example:

```text
23:17:39.375 INFO  [main] i.g.d.gwent.app.spike.SpikeA - Spike A: Presents through the GPU (vulkan); vulkan, 29 cards at 1600x900.
  board renderer: 600 frames, CPU per frame mean 0.674 ms, p50 0.602 ms, p95 1.132 ms, max 14.103 ms
  window: 600 frame(s) painted, 7 late; paint mean 3.68 ms, worst 699.46 ms; display 99.9 Hz
```

Goldberry's switches apply as well. Pass them through `JAVA_TOOL_OPTIONS`: `-Dgoldberry.gpu.composite=never` reads the canvas back into a CPU frame, and `-Dgoldberry.gpu=off` shows Goldberry's notice instead of the board.

## Shaders

The HLSL sources are in `render/src/main/shaders` (`card.vert`, `card.frag`, `board.vert`, `board.frag`). The compiled SPIR-V, DXIL and MSL are committed under `render/src/main/resources/io/github/digitalsmile/gwent/render/shaders`, with `shaders.properties` holding each source's SHA-256. After editing a shader:

```bash
./gradlew :render:compileShaders -Pgwent.dxc=/path/to/dxc -Pgwent.spirvCross=/path/to/spirv-cross
```

`ShaderManifestTest` fails while a source and its bytecode disagree. Without the properties the task looks at `$DXC` and `$SPIRV_CROSS`, then at the `PATH`. Both tools come with the Vulkan SDK. DXC is also published as release archives at microsoft/DirectXShaderCompiler (`linux_dxc_*.tar.gz`). SPIRV-Cross builds from KhronosGroup/SPIRV-Cross with CMake (`ninja spirv-cross`).

SDL_GPU's binding rules apply:
- A vertex input's location is its `TEXCOORD` index.
- Vertex uniforms are `register(bN, space1)`.
- Fragment uniforms are `register(bN, space3)`.
- Fragment samplers are `space2`.
- Matrices are `row_major`, and the floats pushed from Java are `Mat4`'s rows in order.

## Coordinates

- **World space.** Right-handed, y up. One unit is a card's height. The play surface is the xz plane at y = 0, with the player at +z. `BoardLayout` has the rows, slots and the camera (63° pitch, 38° field of view).
- **Clip space.** SDL_GPU's: y up, depth 0 at the near plane and 1 at the far plane (`Mat4.perspective`).
- **Screen positions.** Fractions of the view from its top left, as Goldberry's `PointerEvent.Local` gives them. `Camera.ray(fx, fy, aspect)` and `Camera.screen(point, aspect)` are inverses of each other.
