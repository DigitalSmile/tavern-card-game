# Goldberry issues found by the Gwent clone

Gaps and bugs in [Goldberry](https://github.com/DigitalSmile/goldberry) met while building the game. House rule: the game does **not** work around them. Each one is filed here to be fixed upstream, and the gwent call site stays written against the intended Goldberry API.

Version in use is `dev.goldberry:*:2026.3` from Maven Central ([ADR 0233](adr/0233-goldberry-2026-3.md)).

## Open

All 35 filed issues are fixed upstream. Use GB-036 for the next issue. [Goldberry proposals](goldberry-proposals.md) tracks helpers Gwent has built that could also be useful in the toolkit.

## Fixed (archive)

| Id | Module | Summary | Needed by | Priority | State |
|---|---|---|---|---|---|
| GB-001 | goldberry-media | `MediaProbe` has no frame rate or frame count | `gwent-tools probe-media` (Spike C) | High | Fixed in `2026.2-20261004.195802-6` |
| GB-002 | goldberry-media | No pixel format for H.264 tracks | `gwent-tools probe-media` | Low | Fixed in `2026.2-20261004.195802-6` |
| GB-003 | goldberry-media | `MediaPlayer` cannot loop a source seamlessly | premium cards on the board (M6) | High | Fixed in `2026.2-20261004.195802-6` |
| GB-004 | goldberry-media | A paused seek into the last ~2 s of a source with an audio track shows no picture | `gwent-tools premium` frame grabs, inspect view scrubbing | Medium | Fixed in `2026.2-20261004.195802-6` |
| GB-005 | goldberry-gpu | No texture arrays: a texture has one layer | the card-face cache (M3) | Medium | Fixed in `2026.2-20261006.061841-7` |
| GB-006 | goldberry-gpu | No float colour formats for render targets | the HDR scene, bloom and tonemapping (M3–M5) | Medium | Fixed in `2026.2-20261006.061841-7` |
| GB-007 | goldberry-gpu | No multisampling: pipelines and targets have one sample | card edges on the board (M3) | Low | Fixed in `2026.2-20261006.061841-7` |
| GB-008 | goldberry-gpu | No compute pipelines, storage buffers or additive blending | particles and VFX (M5) | Medium | Fixed in `2026.2-20261006.061841-7` |
| GB-009 | goldberry-gpu | A depth texture cannot be sampled, and a pass needs a colour target | shadow maps (M3) | Medium | Fixed in `2026.2-20261006.061841-7` |
| GB-010 | goldberry-gpu | No mip levels: a texture has one, and uploads fill level 0 | board and card textures (M3) | Medium | Fixed in `2026.2-20261006.061841-7` |
| GB-011 | goldberry-gpu | An application cannot render a `canvas3d` offscreen, or capture a composited window | GPU golden tests of the board (M3), the reference captures (M0) | Medium | Fixed in `2026.2-20261006.061841-7` |
| GB-012 | goldberry-natives | The missing-natives error names an artifact that does not exist | first run of `:app` | Low | Fixed in `2026.2-20261006.061841-7` |
| GB-013 | goldberry | A `State` cannot reach its `Host` before its first `build` | the match's opening animation (M3 slice 4) | Low | Fixed in `2026.2-20261006.124047-8` |
| GB-014 | goldberry (offscreen) | `Session.advance` fires a timer set during the first build only at the end of the advance | `MatchScreenTest` (M3 slice 4) | Low | Fixed in `2026.2-20261006.124047-8` |
| GB-015 | goldberry (offscreen) | `Offscreen.gpu(...)` is ignored by `session(...)`: a session's frames show no GPU layer | GPU tests of the match screen (M3) | Medium | Fixed in `2026.2-20261006.124047-8` |
| GB-016 | goldberry (layout) | In an absolutely positioned box sized by `max-width`, a wrapped `Text` keeps one line's height, so the next child is drawn over its second line | every HUD panel of the match screen (M3 slice 4) | Medium | Fixed in `2026.2-20261006.124047-8` |
| GB-017 | goldberry-gpu | No way to ask which sample counts a format supports | 4× MSAA on the board (M3, ADR 0051), `--msaa` by hand meanwhile | Low | Fixed in `2026.2-20261006.124047-8` |
| GB-018 | goldberry-gpu | A pass binds one sampler for all of a shader's textures | cards receiving shadows: the face array (trilinear) and the shadow map (comparison) in one shader (M3, ADR 0052) | Medium | Fixed in `2026.2-20261006.124047-8` |
| GB-019 | goldberry-gpu | `VideoLayer` draws into a whole texture only, not a layer of an array | premium cards' video slots on the board (M6, ADR 0072) | Low | Fixed in `2026.2-20261008.160943-9` |
| GB-020 | goldberry-media | No public way to turn a decoded `Picture` into the GPU's `VideoImage` | premium cards on the board (M6, ADR 0072) | Low | Fixed in `2026.2-20261008.160943-9` |
| GB-021 | goldberry-widgets | `Text` has one style: no styled runs (spans) inside a paragraph | the inspect view's card text, keywords in gold mid-sentence (ADR 0079) | Medium | Fixed in `2026.2-20261008.160943-9` |
| GB-022 | goldberry-core | Accelerators fire on key auto-repeat, and a binding cannot tell or refuse it | the game's keys: Esc toggles the match menu, G a graveyard (ADR 0087) | Low | Fixed in `2026.2-20261008.160943-9` |
| GB-023 | goldberry-core | An absolute child is placed against its containing block's content box, not its padding box as documented | the close cross in a panel's upper right corner (ADR 0088) | Low | Fixed in `2026.2-20261008.160943-9` |
| GB-024 | goldberry-core (css) | No nine-slice: there is no `border-image`, so a box cannot be skinned from a sprite with fixed corners and stretched edges | the UI sprite kit: panels, buttons, fields, tabs, tooltips, banners (design system 11, "9-slice panels") | Medium | Fixed in `2026.2-20261008.160943-9` |
| GB-025 | goldberry-core (css) | `background-image` takes gradients only: no `url()` layer, `background-size` or `background-repeat` | a tiled leather grain and cloth weave on the panels and banners | Low | Fixed in `2026.2-20261008.160943-9` |
| GB-026 | goldberry-widgets | An `image` shows a whole picture: it has no source rectangle, so sprites cannot be read from one sheet | the UI sprite kit's sheet and the Characters' portraits as atlases | Low | Fixed in `2026.2-20261008.160943-9` |
| GB-027 | goldberry-gpu | No block-compressed texture formats (BC1, BC3, BC5, BC7, ASTC) | the boards' 2K texture sets (design system 2.4) | Medium | Fixed in `2026.2-20261008.160943-9` |
| GB-028 | goldberry-gpu | No sRGB texture formats | the boards' and props' colour textures and their mips | Low | Fixed in `2026.2-20261008.160943-9` |
| GB-029 | goldberry-gpu | No cube map textures | a board's environment cubemap for metal and foil (design system 2.3, 4) | Medium | Fixed in `2026.2-20261008.160943-9` |
| GB-030 | goldberry-gpu | No 3D textures | a board's 32³ colour-grading LUT (design system 4) | Low | Fixed in `2026.2-20261008.160943-9` |
| GB-031 | goldberry-gpu | A sampler has no anisotropic filtering | the boards' ground and the far rows' cards, seen at a slant (design system 4) | Low | Fixed in `2026.2-20261008.160943-9` |
| GB-032 | goldberry-core (paint) | A painter cannot draw a picture cut in nine: the nine-slice is the stylesheet's alone | the plates painted over the board: the hovered card's name and ability, the coin's caption (ADR 0127) | Low | Fixed in `2026.2-20261010.132757-10` |
| GB-033 | goldberry-core | No cursor drawn from a picture; a drag freezes its shape | the owner's cursors (ADR 0135) | Medium | Fixed in `2026.2-20261010.132757-10` |
| GB-034 | goldberry-core (css) | `text-align` knows no `left` or `right` | nothing now: the name plate is centred (ADR 0162) | Low | Fixed in `2026.2-20261011.204446-14` |
| GB-035 | goldberry-gpu, goldberry-natives | `ComputePass` cannot bind the samplers its code declares | a future compute pass reading scene depth | Medium | Fixed in `2026.3` |

### GB-001: `MediaProbe` reports no frame rate or frame count

**Fixed** in `2026.2-20261004.195802-6`: `TrackParams.Video.frameRate()` (`Optional<FrameRate>`) and `Track.frameCount()`. Checked: `60/1` and 120 frames for the repro clip, `60/1` for all 1,268 premium sources (frame counts as `ffprobe` reports them) and all 2,536 baked streams; WebM records no frame count. `probe-media` and the premium stream check use both (ADR 0026).

**What's missing.** `Track` / `TrackParams.Video` carry width, height, pixel format, profile, level and bit rate, but no frame rate and no frame count. `FfmpegStructs` maps `AVStream.avg_frame_rate`, `r_frame_rate` and `nb_frames`, and `AVCodecParameters.framerate`, as padding (`paddingLayout(8) // nb_frames`, `// avg_frame_rate`, `// event_flags, r_frame_rate, …`), so nothing can read them.

**Where gwent needs it.** Spike C has to survey the ~400 premium loops (H.264 568×820, expected 60 fps, 20 s). Loop length in frames and the frame rate are the two values outliers are found by. A 30 fps or 59.94 fps file would loop with a hitch at the seam. `probe-media` writes `"frameRate": "<note pointing here>"` until this is fixed.

**Expected API.** Something like:

```java
record Video(int width, int height, Optional<String> pixelFormat, OptionalInt profile, OptionalInt level,
             OptionalLong bitRate, Optional<Rational> frameRate /* avg_frame_rate, else r_frame_rate */) { … }
// and on Track (or Video): OptionalLong frameCount  // AVStream.nb_frames when the container records it
```

`Rational` exists in `media.codec` but requires `num, den > 0`. A frame rate of `0/0` (unknown) should become `Optional.empty()`.

**Repro.** `MediaProbe.probe(Source.of(Path.of("tools/src/test/resources/probe/tiny-h264-aac.mp4")))` → no way to get 60 fps. `ffprobe -show_entries stream=avg_frame_rate,nb_frames` reports `60/1` and `120`.

### GB-002: no pixel format for H.264 tracks

**Fixed** in `2026.2-20261004.195802-6`: the repro clip and every premium source report `yuv420p`.

**What's missing.** For an H.264 track in MP4, `TrackParams.Video.pixelFormat()` is empty. `ffprobe` reports `yuv420p`. `Demuxer.params` reads `AVCodecParameters.format`, which FFmpeg only fills by parsing or decoding the stream, and the bundled FFmpeg builds neither an H.264 decoder nor (apparently) the H.264 parser. VP9 reports `yuv420p` correctly.

**Where gwent needs it.** Informational in `probe-media`: the premium sources are transcoded anyway. Low priority. If building the `h264` *parser* (not the decoder) is acceptable for the LGPL/patent policy, it would also give `avformat_find_stream_info` better durations and frame counts for these files. Otherwise, document that `pixelFormat` is empty for codecs the build does not decode.

**Repro.** `tools/src/test/resources/probe/tiny-h264-aac.mp4` (64×96, yuv420p): `pixelFormat()` is `Optional.empty()`.

### GB-003: `MediaPlayer` cannot loop a source seamlessly

**Fixed** in `2026.2-20261004.195802-6`: `MediaPlayer.builder().looping(true)` and `setLooping(boolean)`. Checked with the repro clip: 5.5 s of a 2 s loop, timestamps rising across the seam, 330 pictures shown and none late, the state `PLAYING` throughout after the start. No gwent caller yet (M6).

**What's missing.** There is no loop mode. A source plays to `ENDED`. Restarting with `seek(Duration.ZERO)` on `ENDED` goes through `BUFFERING` and shows a hitch at the seam. Premium card art is a loop by design: 1,200 frames at 60 fps (20 s), or 1,131 for the newest set, made to join back onto frame 0.

**Where gwent needs it.** Every premium card on the board and in the inspect view (M6) plays its baked loop forever: VP9 270×388 on the board, up to ~48 at once, and AV1 + Opus 558×800 in the inspect view ([ADR 0016](adr/0016-premium-video-pipeline.md)).

**Expected API.** `MediaPlayer.setLooping(boolean)` (or a builder option). At the end of the stream the demuxer seeks back to the start ahead of time, and frames and audio continue with timestamps offset by the duration, so the master clock never stops. `VideoStatistics` counts on across the seam, and `status()` stays `PLAYING`. The audio of the inspect stream has to loop with the video.

**Repro.** Any looping clip, e.g. `ffmpeg -f lavfi -i testsrc2=s=64x96:r=60:d=2 -c:v libvpx-vp9 loop.webm`: there is no way to play it twice without a visible stall.

### GB-004: a paused seek near the end of a source with audio shows no picture

**Fixed** in `2026.2-20261004.195802-6`: the repro's five seeks and the same seeks on a baked inspect stream (AV1 + Opus) all land. `GoldberryFramesTest` covers it with a 6 s clip with audio.

**What's wrong.** Pause a player, then `seek(position)` (accurate) into the last ~2 s of a source that has an audio track. `currentPicture()` keeps the picture of the previous position, `bufferedAhead` stays `PT0S` and the state stays `PAUSED`, with no error. The same seeks on the same video without its audio track show the right picture. Seeks earlier in the file work, and a short (1 s) clip is not affected. `highWaterMark(100 ms)` changes nothing.

**Where gwent needs it.** `gwent-tools premium` grabs stills from the baked streams through `MediaPlayer` (alignment against the static art, card-face samples), and the inspect view (M6) will let the player scrub. The tool reads the silent board stream for now, which is the cheaper stream anyway, so it is not blocked.

**Repro.** `ffmpeg -f lavfi -i testsrc2=s=64x96:r=60:d=20 -f lavfi -i sine=f=440:d=20:r=48000 -c:v libvpx-vp9 -crf 50 -b:v 0 -g 600 -c:a libopus -b:a 24k -shortest repro.webm` (186 KB). Open it, `pause()`, then seek to 5,000, 17,000, 18,500, 19,500 and 10,000 ms, waiting 1.5 s each: the pictures are at 5,000, 17,000, **17,000, 17,000**, 10,000 ms. With `-an`, all five land.

### GB-005: no texture arrays

**What's missing.** `TextureSpec` is "a 2D texture with one mip level, one layer and one sample". It has no layer count, and `CopyPass.upload` cannot address a layer. HLSL `Texture2DArray` therefore has nothing to bind.

**Where gwent needs it.** The card-face cache (plan section 6, "Cards"): each visible card owns a layer in a card-face texture array, about 64 layers. A 2D compose pass rebuilds a layer when the card's visible state changes. The scene shader samples one texture array indexed per instance, so all cards stay one instanced draw ([ADR 0038](adr/0038-spike-a-gpu-board-in-goldberry.md), decision 6).

**Expected API.** `TextureSpec` with a `layers` count (default 1), or a `TextureSpec.array(format, width, height, layers, usages)`. Uploads and render passes take a layer: `CopyPass.upload(texture, layer, …)` and a `RenderTarget` for one layer, so a layer can be composed into. The sampler binding stays `bindFragmentSamplers`.

**Repro.** `new TextureSpec(format, w, h, usages)` has no layer argument. `SDL_GPUTextureCreateInfo.layer_count_or_depth` is always 1.

**Fixed** in `2026.2-20261006.061841-7`: `TextureSpec` has `layers` (and `TextureSpec.array`), a `TextureView` (level, layer) is a `RenderTarget`, an upload destination and a read-back source. Checked on the GTX 1660 Ti (Vulkan): a 64², 4-layer texture took an upload into layer 2 and a render pass into layer 3, each read back as written.

### GB-006: no float colour formats

**What's missing.** `TextureFormat` has `R8`, `R8G8`, `R8G8B8A8`, `R16`, `R16G16`, `B8G8R8A8` (all UNORM) and the depth formats. There is no `R16G16B16A16_FLOAT` and no `R11G11B10_UFLOAT`.

**Where gwent needs it.** The frame of plan section 6: the scene is drawn in HDR, then bloom, depth of field, grade, tonemap and vignette, then the Goldberry layer. Bloom needs values above 1 to survive until the tonemap.

**Expected API.** `TextureFormat.R16G16B16A16_FLOAT` (and ideally `R11G11B10_UFLOAT`), usable as `COLOR_TARGET` and `SAMPLER` and in `PipelineSpec.targetFormat`. The canvas's own target can stay BGRA. The renderer tonemaps into it in its last pass.

**Repro.** `TextureFormat.values()` lists no float colour format.

**Fixed** in `2026.2-20261006.061841-7`: `R16G16B16A16_FLOAT`, `R32_FLOAT` and `R11G11B10_UFLOAT`, plus `GpuDevice.supports`. Checked: an `R16G16B16A16_FLOAT` target cleared to 2.5 reads back 2.5; `R11G11B10_UFLOAT` is supported as a colour target on this device.

### GB-007: no multisampling

**What's missing.** `PipelineSpec` is "one colour target, one sample", and `TextureSpec` has one sample. Nothing resolves a multisampled target.

**Where gwent needs it.** Card edges on the board. In Spike A's capture the tilted hand cards and the rows' outlines show stair-stepping at 1600×900. A post-process AA pass (FXAA/SMAA) is the alternative, so this is low priority.

**Expected API.** A sample count on `TextureSpec` and `PipelineSpec`, and a resolve target on `GpuFrame.renderPass` (SDL_GPU's `SDL_GPU_STOREOP_RESOLVE`).

**Repro.** `PipelineSpec.builder(...)` has no sample count. `Canvas3dTarget.colour()` is single-sampled.

**Fixed** in `2026.2-20261006.061841-7`: `samples` on `TextureSpec` and `PipelineSpec.Builder.samples`, and `GpuFrame.renderPass(target, load, resolveTo[, depth], body)`. Checked: a 4× target with a 4× depth target and a 4× pipeline of the board's shaders resolved its clear colour into a single-sampled texture.

### GB-008: no compute pipelines, storage buffers or additive blending

**What's missing.** The API has graphics pipelines only: no compute pipeline, no compute pass, no storage buffer or storage texture usage (`BufferUsage` is `VERTEX` and `INDEX`). `BlendMode` is `REPLACE` and `PREMULTIPLIED_OVER`, with no additive mode.

**Where gwent needs it.** VFX (plan section 6): "particles simulate in compute pipelines". Particles, ribbons and glows are drawn additively. Distortion needs the scene colour as a texture, which `renderTarget` already allows.

**Expected API.** `GpuDevice.createComputePipeline(ComputeSpec)`, `GpuFrame.computePass(...)` with `dispatch(x, y, z)`, and `BufferUsage.STORAGE_READ` / `STORAGE_WRITE` (vertex-readable after a compute write). `BlendMode.ADDITIVE` (one, one) and, ideally, a general blend state.

**Repro.** No `ComputePipeline` type in `dev.goldberry.gpu`. `BlendMode.values()` has two entries.

**Fixed** in `2026.2-20261006.061841-7`: `ComputeCode`, `GpuDevice.createComputePipeline`, `GpuFrame.computePass` with `dispatch`, storage buffer and texture usages, `BlendMode.ADDITIVE`. Checked: a DXC-compiled compute shader filled a storage texture that read back as written; a storage buffer and an additive pipeline of the board's shaders were made.

### GB-009: depth textures cannot be sampled, and every pass needs a colour target

**What's missing.** `TextureSpec` refuses a depth format with any usage other than `DEPTH_TARGET` ("can only be a depth target"). `PipelineSpec` requires a colour `targetFormat`. `GpuFrame.renderPass` requires a colour target.

**Where gwent needs it.** The frame starts with a shadow depth pass (plan section 6): a depth-only pass from the light, then the scene samples that depth map. Depth of field also reads the scene depth.

**Expected API.** `TextureSpec.depth(...)` with `SAMPLER` allowed (SDL_GPU supports `D16`/`D32` with `SAMPLER` on all backends). A `PipelineSpec` with no colour target (depth only). `GpuFrame.renderPass(DepthTarget, body)` with no colour target. A comparison sampler (`SamplerSpec` with a `CompareOp`) for PCF.

**Repro.** `new TextureSpec(TextureFormat.D32_FLOAT, 1024, 1024, EnumSet.of(TextureUsage.DEPTH_TARGET, TextureUsage.SAMPLER))` throws `IllegalArgumentException`.

**Fixed** in `2026.2-20261006.061841-7`: `TextureSpec.sampledDepth`, `PipelineSpec.depthOnly`, `GpuFrame.renderPass(DepthTarget, body)`, `SamplerSpec.withCompare`. Checked: the repro's 1024² `D32_FLOAT` with `SAMPLER` is made, a pass with no colour target clears it to 0.25 and it reads back 0.25; a depth-only pipeline and a compare sampler are made.

### GB-010: no mip levels

**What's missing.** One mip level per texture. Uploads fill it whole or by regions. There is no way to create mips or to generate them (`SDL_GenerateMipmapsForGPUTexture`).

**Where gwent needs it.** Plan section 2: textures are baked offline into a mip-chained container and uploaded at runtime. Board textures and card faces seen at a slant shimmer without mips.

**Expected API.** A `mipLevels` count on `TextureSpec`, `CopyPass.upload(texture, level, …)`, `GpuFrame.generateMipmaps(texture)`, and a mip filter on `SamplerSpec`.

**Repro.** `TextureSpec` has no level count. `SamplerSpec` is `(filter, addressMode)`.

**Fixed** in `2026.2-20261006.061841-7`: `mipLevels` on `TextureSpec` (`maxMipLevels`), uploads and render passes per level through `TextureView`, `GpuFrame.generateMipmaps`, `SamplerSpec.withMipFilter` and `trilinear()`. Checked: a full 7-level chain generated from layers 2 and 3 reads back each layer's colour at levels 5 and 6.

### GB-011: an application cannot render a `canvas3d` offscreen, or capture a composited window

**What's missing.** `GpuDevice` "is not made by an application", and `Offscreen.gpu(GpuSurface)` needs a `GpuSurface.ReadBack`. Its implementation, `SdlReadbackSurface`, is in the unexported `dev.goldberry.gpu.composite`, and the `CompositeHarness` test fixture is not published. An application's tests therefore cannot render a `Canvas3dRenderer` and compare its picture. A composited window can't be captured either. GNOME refuses the shell's screenshot call to a script, so Spike A reads back its own scene (`FrameCapture`, through `GpuFrame.readback`), without the widgets over it.

**Where gwent needs it.** GPU golden tests of the board, from M3's first slice (camera, lighting, the face cache). The reference set of M0 compares the clone's frames with captures of the original, overlay included.

**Expected API.** Either a public read-back surface, `Offscreen.of(w, h).gpu(GpuSurfaces.readBack())`, so `session.frame()` contains the canvas's pixels. Or a published `goldberry-gpu` test fixture that does the same. And `Window.capture()` (or a `--capture=` launcher flag like `--frames=`) giving the composited frame as a `PixelBuffer`.

**Repro.** In gwent's `BoardViewTest` the offscreen session shows Goldberry's "no GPU" notice where the board is; there is no public way to hand it a device.

**Fixed** in `2026.2-20261006.061841-7`: `dev.goldberry.gpu.offscreen.OffscreenGpu` gives a device and a read-back surface for `Offscreen.gpu`, and `Window.capture()` with the launcher's `--frames=N --capture=PATH` writes the composited last frame. Checked: `Offscreen.of(1600, 900).gpu(gpu.surface()).render(...)` of Spike A's `BoardView` shows the board under its widgets (the repro's notice is gone), and `./gradlew :app:run --args="--autoplay --frames=400 --capture=…"` wrote the match with the card numbers, the board's signs and the panels. A `Session` still ignores the surface: GB-015.

### GB-012: the missing-natives error names an artifact that does not exist

**What's wrong.** Without libgoldberry on the classpath, `NativeLibrary` says: "Add the goldberry-natives-linux-x64 artifact, or set -Dgoldberry.native.library." No such artifact is published. The natives are classifier jars of `goldberry-natives` (`dev.goldberry:goldberry-natives:<version>:linux-x64`).

**Where gwent needs it.** The first run of `:app` (Spike A) failed with this message. The fix was `runtimeOnly("dev.goldberry:goldberry-natives::linux-x64")`.

**Expected.** The message names the classifier: "Add dev.goldberry:goldberry-natives with classifier linux-x64".

**Repro.** Run any Goldberry application with `goldberry-gpu` and no natives classifier jar on the classpath.

**Fixed** in `2026.2-20261006.061841-7`: the message reads "Add dev.goldberry:goldberry-natives::linux-x64 as a runtime dependency (goldberry-natives with the linux-x64 classifier)". Seen by running a GPU test in `:render`, which has no natives on its test class path.

### GB-013: a `State` cannot reach its `Host` before its first `build`

**Fixed** in `2026.2-20261006.124047-8`: `State.context()` answers from `initState`, its `host()` included. `MatchScreen` takes the host there and plays the opening from `initState`; the first build no longer schedules it (ADR 0062).

**What's missing.** `State` has `initState`, `didUpdateWidget` and `dispose`, and the `Host` comes only through `BuildContext.host()` in `build`. A state that wants to start something timed when it appears (`Host.after`, the host's `clock()`) has nowhere to do it before the first build, and a build should not schedule work.

**Where gwent needs it.** `MatchScreen` plays a match's opening (the coin, the deal) on the host's timers as soon as the screen is up (ADR 0046). `initState` has no host, so the screen marks the opening as due and its first `build` schedules it with `host.after`.

**Expected API.** `State.host()` usable from `initState` (the host is known when the element mounts), or a `didMount()` hook called once after the first build with the host available.

**Repro.** A `Widget.Stateful` whose `initState` needs `Host.after`: there is no host to call it on until `build(BuildContext)` runs.

### GB-014: `Session.advance` fires a timer set during the first build only at the end of the advance

**Fixed** in `2026.2-20261006.124047-8`: `advance` steps to each timer due on the way. `MatchScreenTest` advances 200 ms into the opening instead of 5 ms (ADR 0062).

**What's wrong.** In an offscreen session, a state's first `build` (in `session.frame()`, clock at 0) schedules `host.after(Duration.ofMillis(1), …)`. `session.advance(Duration.ofSeconds(8))` then runs that action at 8,000 ms, not at 1 ms, so whatever it schedules does not run in that advance. Advancing 5 ms first fires it at 5 ms, and every timer after it fires on time. `advance` breaks out of its stepping loop for a timer due at or before the clock ("a chain that reschedules itself"), which looks like what catches it.

**Where gwent needs it.** `MatchScreenTest`: the match screen schedules its opening from the first build (GB-013). The test steps 5 ms before running the clock on.

**Expected.** A timer pending when `advance` starts is stepped to, in order, like any other, unless it really is a chain re-armed by the last settle.

**Repro.** In gwent's `MatchScreenTest.open`, replace the 5 ms step with the 8 s `settle()`: after it, the scene shows only the opening's first keyframe and the screen is still busy; a second `settle()` finishes it.

Re-checked in `2026.2-20261006.061841-7` (GB-013, GB-014): `State` and the offscreen `Session` are unchanged from build 6, so both stay open.

### GB-015: `Offscreen.gpu(...)` is ignored by `session(...)`: a session's frames show no GPU layer

**Fixed** in `2026.2-20261006.124047-8`: a session's frames show GPU layers through the builder's surface. `MatchScreenGpuTest` plays the match screen on the device and sees a played card land on its row (ADR 0062).

**What's wrong.** `Offscreen.of(w, h).gpu(surface)` makes `render(root)` draw a `canvas3d` through the read-back surface (GB-011's fix). `session(root)` builds its `Surface` and `WidgetRenderer` without the surface, so every `session.frame()` shows the canvas empty: no notice, but no picture either.

**Where gwent needs it.** The match screen's tests run in a session, for the pointer router, the virtual clock and the timers (`MatchScreenTest`, `BoardViewTest`). GPU checks of the board after a click or an animation step need the session's frames to hold the canvas, as `render` does.

**Expected.** `session(root)` honours `gpu(...)` as `render(root)` does: each `frame()` renders the placed GPU layers and draws their pixels, and tells the surface what was placed.

**Repro.** With `OffscreenGpu.open()`, `Offscreen.of(1600, 900).gpu(gpu.surface())` on Spike A's `BoardView`: `render(view)` has the board (`#8D6D3B` at the board's centre); `session(view).frame()`, also after `advance`, has the theme's background there (`#3B4252`).

### GB-016: in an absolutely positioned box sized by `max-width`, a wrapped `Text` keeps one line's height

**Fixed** in `2026.2-20261006.124047-8`: such a box is laid out at its cap. Checked on the device: the HUD log's wrapped lines no longer overlap (seed 42 autoplay, ADR 0062).

**What's wrong.** A `Column` with `position: absolute` and `max-width` wraps a long `Text` when it paints, but lays it out one line high. The next child starts one line below the first line, over the wrapped second line. These all lay the lines out right: `width` instead of `max-width`, `max-width` without `position: absolute`, and `width` alone. The `gap` makes no difference. Seen in build 6 and build 7.

**Where gwent needs it.** Every panel of the match screen is absolute with a `max-width` (`match.css`, ADR 0046): the log at the left edge, the hovered card at the right, the prompt, the action panel. In the window (`--frames=1500 --capture=…`, seed 9) the log's wrapped lines overlap the next ones. The panels keep `max-width`, which is the layout they want, and wait for the fix.

**Expected.** As in CSS: an absolutely positioned box with `max-width` lays its children out at the width it ends up with, wrapped lines included, so each child's height is its wrapped height.

**Repro.** `Offscreen.of(300, 160).render(new Stack(List.of(new Column(List.of(new Text("The opponent plays Slave Hunter on their melee row."), new Text("Lyrian Scytheman 6 to 3 (damage).")), Attributes.NONE.id("log"))), Attributes.NONE))` with `#log { position: absolute; top: 20px; left: 16px; max-width: 220px; }`: "on their melee row." and "Lyrian Scytheman…" share a line. With `width: 220px` they don't.

### GB-017: no way to ask which sample counts a format supports

**Fixed** in `2026.2-20261006.124047-8`: `GpuDevice.supportsSamples` and `maxSamples`. `BoardRenderer` draws with the most samples the device has for the scene's colour and depth formats, up to the quality's (ADR 0062).

**What's missing.** `TextureSpec.withSamples(n)` takes 1, 2, 4 or 8, and `GpuDevice.supports(format, usages)` says whether a format can have the given usages, but nothing says whether the device can make a multisampled texture of that format at a given count. SDL has `SDL_GPUTextureSupportsSampleCount`. Asking for a count the device lacks fails only when the texture is made.

**Where gwent needs it.** The board renders at 4× MSAA by default (`BoardRenderer.SAMPLES`, ADR 0051): a multisampled `B8G8R8A8_UNORM` colour target and a `D32_FLOAT` depth target, resolved into the canvas. Every desktop GPU of the three drivers supports 4× for both formats, so the game asks for 4 and offers `--msaa=1|2|4|8` by hand. With a query, it would take the highest supported count up to the setting, without a flag.

**Expected.** `GpuDevice.supportsSamples(TextureFormat format, int samples)` (or a `maxSamples(format)`), true for 1, mirroring `SDL_GPUTextureSupportsSampleCount`.

**Repro.** None to fail today on the GTX 1660 Ti (Vulkan): `device.createTexture(TextureSpec.depth(TextureFormat.D32_FLOAT, 64, 64).withSamples(8))` succeeds there. The gap is only that the answer cannot be known before trying.

### GB-018: a pass binds one sampler for all of a shader's textures

**Fixed** in `2026.2-20261006.124047-8`: `SamplerBinding` and `bindFragmentSamplers(List)`. The card shader reads the face array trilinearly and the shadow map through a comparison sampler: cards receive shadows (ADR 0062).

**What's missing.** `RenderPass.bindFragmentSamplers(GpuSampler sampler, GpuTexture... textures)` binds every texture of the shader with the same sampler, and the count must be the shader's. SDL binds a texture–sampler pair per slot (`SDL_GPUTextureSamplerBinding`), so a shader can read one texture trilinearly and another with a comparison sampler. Through Goldberry it cannot.

**Where gwent needs it.** The card shader (`card.frag`) samples the face array with a trilinear sampler (ADR 0049). For the cards to receive the key light's shadows (ADR 0052), it must also sample the shadow map with a comparison sampler (`SamplerComparisonState`, `SampleCmp`). For now the cards cast shadows and only the play surface and the frame receive them: each of those samples the shadow map alone. The card shader's header says so.

**Expected.** A per-slot binding, as SDL has, e.g. `bindFragmentSamplers(List<SamplerBinding>)` with `record SamplerBinding(GpuTexture texture, GpuSampler sampler)`, and the same for vertex samplers. The current one-sampler method can stay as the shorthand.

**Repro.** A fragment shader declaring `Texture2DArray faces : register(t0, space2); SamplerState faceSampler : register(s0, space2); Texture2D<float> shadowMap : register(t1, space2); SamplerComparisonState shadowSampler : register(s1, space2);` (combined for SPIR-V) needs two samplers. `pass.bindFragmentSamplers(trilinear, faces, shadowMap)` reads the shadow map without the comparison, and there is no call that binds the comparison sampler to slot 1.

### GB-019: `VideoLayer` draws into a whole texture only, not a layer of an array

**What's missing.** `VideoLayer.render(GpuFrame, GpuTexture target)` draws over the whole of `target`, level 0 of layer 0. A render pass can target one level of one layer (`TextureView`, a `RenderTarget`), but the video layer cannot be told to.

**Where gwent needs it.** Premium cards on the board (ADR 0072) play up to 12 board streams at once. The card shader samples each card's video by a per-instance slot. With one 2D texture per slot (`VideoSlots`), the shader binds 12 textures beside its other two, which is near SDL's 16 per stage, and it picks the slot with a `switch`. With the slots as layers of one `Texture2DArray`, it would bind one texture and index it, and the cap could follow the quality tier alone.

**Expected.** `render(GpuFrame, RenderTarget target)` (a `GpuTexture` or a `TextureView`), drawing over the view's level and layer; the format check as now (BGRA).

**Repro.** `new VideoLayer().render(frame, texture.view(0, 3))` does not compile: there is no overload for a `TextureView`.

### GB-020: no public way to turn a decoded `Picture` into the GPU's `VideoImage`

**What's missing.** `goldberry-media` hands out `Picture`s (`VideoPicture`, `VideoPlanes`); `goldberry-gpu`'s `VideoLayer` shows `VideoImage`s (`Planes`, `Bgra`). The mapping between them (pixel format → `PlaneLayout`, `VideoFrame.ColorMatrix` → `ColorMatrix`, planes and strides borrowed) is `GpuVideoPresenter.image(Picture)`, package-private in `dev.goldberry.media.view.gpu`.

**Where gwent needs it.** Premium cards (ADR 0072) draw a `MediaPlayer`'s pictures into their own video slots through `VideoLayer`, outside a `video-view`. `app.premium.Pictures` repeats the mapping meanwhile; it is two exhaustive switches over Goldberry's enums, and `PicturesTest` checks every constant has its counterpart. It goes when this is public.

**Expected.** A public `VideoImage image(Picture)` somewhere both modules reach, e.g. `dev.goldberry.media.view.gpu.GpuVideo.image(Picture)`, with the same borrowing rule as `Picture`.

**Repro.** `GpuVideoPresenter.image(picture)` from outside `dev.goldberry.media.view.gpu` does not compile.

### GB-021: `Text` has one style: no styled runs inside a paragraph

**What's missing.** A `Text` paints its whole content in one computed style. There is no way to give part of a paragraph another colour or weight (a keyword in gold and bold in the middle of a sentence) and keep it one wrapped paragraph. A `Row` of `Text`s does not do it: each `Text` wraps inside its own box, so a sentence broken across two widgets wraps as two columns. `dev.goldberry.text.itemize.TextRun` exists inside the text engine, but no widget takes runs.

**Where gwent needs it.** The inspect view's ability text (ADR 0079). The dump's `ability_html` marks every keyword (`<span class="keyword order">Order</span>`, `<span class="keyword bleeding">Bleeding</span>`), and the original shows them in gold, bold, wherever they stand. The game styles what one style per widget allows: a paragraph's opening keyword as a gold label beside the rest (`AbilityText`). A keyword in the middle of a sentence ("give it Bleeding equal to…") keeps the sentence's style. With runs it would take its own, and the power and armor numbers could be tinted too.

**Expected.** A paragraph of styled runs, wrapping as one text, e.g. `RichText(List<Run> runs, Attributes)` with `Run(String text, Set<String> classes)`. Each run is styled by the cascade like a child node (`rich-text > run.keyword { color: … }`), the line breaking runs over the whole paragraph, and the accessible name is the plain concatenation. Markup that inflates from KDL (`rich-text { run "Order" class="keyword"; run ": Reset the power of a unit." }`) would let the game map the dump's spans one to one.

**Repro.** Put `new Row(List.of(new Text("Give it "), new Text("Bleeding", classes("keyword")), new Text(" equal to the amount of boost it lost, then …")))` in a 300 px column: the three parts wrap in three columns instead of one paragraph.

### GB-022: accelerators fire on key auto-repeat, and a binding cannot tell

**What's missing.** `PointerRouter.keyPressed(key, modifiers, repeat)` runs the bound accelerator for every press the platform reports, auto-repeats included. The `Runnable` it runs is not told whether the press is a repeat, and there is no way to bind an accelerator that ignores repeats. A widget's `onKey` sees `KeyEvent.isRepeat()`, but only on the focused chain.

**Where gwent needs it.** The game's keys (ADR 0087) are window accelerators, bound once in `app.keys.KeyBindings`, because no widget of the match screen holds the focus. Esc opens and closes the match menu and G opens and closes the graveyard browser. Holding either key down flips the panel at the platform's repeat rate. The game does not filter repeats itself (house rule).

**Expected.** Either an option on the binding, e.g. `host.shortcut(shortcut, action, owner, Repeat.IGNORE)`, or a consumer that receives the press, e.g. `host.shortcut(shortcut, (KeyEvent event) -> …)`, so that a toggle can ignore `event.isRepeat()`. A default of ignoring repeats for accelerators, as most desktop toolkits do for menu accelerators other than editing ones, would also do.

**Repro.** `host.shortcut(Shortcut.of(Key.ESCAPE), () -> count++)`; hold Esc for a second in a window: `count` rises with every auto-repeat (about 30 a second on GNOME). In an offscreen session, `router.keyPressed(Key.ESCAPE, Modifiers.NONE, true)` runs the action too.

### GB-023: an absolute child is placed against the content box, not the padding box

**What's wrong.** `Position.ABSOLUTE` says the box is "placed against its containing block's **padding** box — which is CSS's rule" (and `paint.tree` says it applies that rule where Yoga lacks it, commit `bcc36b5a`). In build 8 an absolutely positioned child is placed against the content box instead: its insets are measured from inside the padding.

**Where gwent needs it.** The cross that closes a panel (ADR 0088): `button.panel-close { position: absolute; top: 10px; right: 10px }` in a panel with `padding: 24px 32px` lands 34 px from the panel's top and 43 px from its right edge, inside the padding, instead of 10 px from the corner. The game keeps the CSS written for the documented rule (house rule), so the crosses move into the corner when this is fixed.

**Expected.** The insets measured from the padding box, as CSS and the Javadoc say: with `top: 0; right: 0` the child's corner on the containing block's padding edge (inside the border).

**Repro.** In an offscreen session:

```css
#box { position: relative; padding: 20px 40px; border: 2px solid red; width: 300px; height: 200px; }
#pin { position: absolute; top: 0; right: 0; width: 30px; height: 30px; }
```

`Column(#box) { Text("hello"), Button(#pin) }`: the session's regions give `#box` at (0, 0) 300 × 200 with content 220 × 160 at (40, 20), and `#pin` at (230, 20): the content box's corner. Expected: (268, 2), or (270, 0) if the border is not counted.

### GB-024: no nine-slice (`border-image`)

**What's missing.** The stylesheet has no `border-image` (source, slice, width, repeat), and no widget draws a picture in nine parts. A box's edge is a `border` of one colour a side, and its fill is a colour and gradients (`css.Border`, `css.background.Background`). An `image`'s `fit` is `contain`, `cover`, `fill` or `none` over the whole picture, so a framed sprite stretched to a panel's size has its corners stretched with it.

**Where gwent needs it.** The design system's asset manifest lists the UI as "9-slice panels, ornaments, strokes" (section 11). The sprite kit for the menus and the match's panels is painted that way: leather plates with a gold edge and an ornament in each corner, buttons in four states, fields, tabs, list entries, tooltips and the result banners, each with its slice insets in a manifest. Its edges are plain along their length, so they stretch. `gwent.css` (ADR 0079) keeps its gradients and one-colour borders until a box can take the sprites. Nine `image` widgets in a grid for every panel would draw them from the game's code, and every button state would be swapped by hand instead of by `:hover` and `:disabled`; the game does not do that (house rule).

**Expected.** CSS's `border-image`: at least `border-image-source: url(…)`, `border-image-slice: <top> <right> <bottom> <left> [fill]` in the source's pixels, `border-image-width`, and `border-image-repeat: stretch` (`round` and `repeat` can follow). The source resolves as an `image`'s `src` does (`classpath:` or a file, with its 1x and 2x variants). The property takes part in the cascade, so a state picks its sprite: `button:hover { border-image-source: url("classpath:/ui/button-hover.png"); }`.

**Repro.** `#menu-panel { border-image: url("classpath:/ui/panel.png") 48 fill / 48px stretch; }`: build 8's stylesheet classes (`ComputedStyle`, `StyleResolver`, `BackgroundParser`) name no `border-image` property and no `url(`. Read from build 8's classes, not run.

### GB-025: `background-image` takes gradients only

**What's missing.** `background` and `background-image` parse `linear-gradient`, `radial-gradient` and their `repeating-` forms (`BackgroundParser`). A `Background` is a colour, gradient layers and a position. There is no `url()` layer, and no `background-size` or `background-repeat`.

**Where gwent needs it.** The leather of the panels and the cloth of the result banners are flat gradients in `gwent.css` (ADR 0079). The painted kit has a leather grain and a cloth weave that should tile under a panel of any size. A nine-slice (GB-024) can only stretch its centre, which smears a texture, so the kit's centres are painted nearly flat. Low: the look holds without the grain.

**Expected.** `background-image: url(…)` as a layer among the gradients, with `background-repeat` (`repeat`, `no-repeat`) and `background-size` (`auto`, lengths, `cover`, `contain`), clipped by `border-radius` as the gradients are.

**Repro.** `#home-panel { background-image: url("classpath:/ui/leather.png"); background-repeat: repeat; }`: `BackgroundParser` knows `none` and the four gradient functions, and `ComputedStyle` has no `background-repeat` or `background-size`. Read from build 8's classes, not run.

### GB-026: an `image` has no source rectangle

**What's missing.** An `image` draws its whole source. `ImageView` has `src`, `srcset`, `alt`, `decorative`, `fit` and `loader`, and no rectangle of the source to show. `Image` has `scaled` and no crop. A sheet of sprites with a manifest of rectangles cannot be shown piece by piece without cutting it into files first.

**Where gwent needs it.** The UI kit is one 2048² sheet of about seventy pieces with a manifest, and the 57 Characters' portraits would fit one or two sheets. Cut into separate files they work today, at a decode and a cache entry each. Low.

**Expected.** A region of a source, e.g. `ImageSource.region(ImageSource sheet, PhysicalRect rect)` in code and a fragment in markup (`src="classpath:/ui/kit.png#xywh=29,36,718,306"`), every region sharing the sheet's one decode in the `ImageCache`. `Image.cropped(PhysicalRect)` for code that composes pictures.

**Repro.** `ImageView`'s components are `variants`, `alt`, `decorative`, `fit`, `loader` and `attributes`; `ImageSource` has `file`, `resource`, `bytes`, `of` and `supplied`. Read from build 8's classes, not run.

### GB-027: no block-compressed texture formats

**What's missing.** `TextureFormat` has `R8`, `R8G8`, `R8G8B8A8`, `R16`, `R16G16` and `B8G8R8A8` (UNORM), `R16G16B16A16_FLOAT`, `R32_FLOAT`, `R11G11B10_UFLOAT` and the two depth formats. It has no block-compressed format: no BC1, BC3, BC5 or BC7, and no ASTC for Metal on Apple silicon. Every texture is uploaded uncompressed.

**Where gwent needs it.** The boards (design system 2.4): a half-board has up to 12 materials with 2K texture sets (4K ground on High), and a match shows two halves. An `R8G8B8A8` texture of 2048² with its mip chain is about 22 MB. Twelve materials of three maps each (colour, normal, roughness and metal) are about 800 MB for a half-board, and twice that when the two sides play different boards. In BC7, with BC5 for the normals, the same set is about 200 MB. The game is to have ten boards (five factions and five venues), and their size on disk follows the same factor.

**Expected API.** `TextureFormat.BC1_RGBA_UNORM`, `BC3_RGBA_UNORM`, `BC5_RG_UNORM`, `BC7_RGBA_UNORM` and `ASTC_4x4_UNORM` at least (SDL_GPU has them all), with their sRGB forms when GB-028 is there. `GpuDevice.supports(format, usages)` already says which a device has. `CopyPass.upload` takes a level's blocks, its size checked against the block size instead of width × height × bytes a pixel.

**Repro.** `TextureFormat.values()` lists the eleven formats above. Read from build 8's classes, not run.

### GB-028: no sRGB texture formats

**What's missing.** There is no `R8G8B8A8_UNORM_SRGB` or `B8G8R8A8_UNORM_SRGB`. A colour texture is sampled as it is stored, so linear filtering and `generateMipmaps` average sRGB-encoded values, and a shader converts to linear after the fetch.

**Where gwent needs it.** The boards' and props' colour textures. The scene is lit in linear HDR (ADR 0060). Averaging encoded values darkens fine contrast in the far mips (the gaps between planks, mail, snow against rock), and the conversion is a `pow` a fetch in every lit shader. Low: it shows only side by side.

**Expected API.** `TextureFormat.R8G8B8A8_UNORM_SRGB` and `B8G8R8A8_UNORM_SRGB` (SDL_GPU has both), as `SAMPLER` and `COLOR_TARGET`, with `generateMipmaps` averaging in linear.

**Repro.** `TextureFormat.values()` lists no `_SRGB` format. Read from build 8's classes, not run.

### GB-029: no cube map textures

**What's missing.** A `TextureSpec` is a 2D texture or a 2D array (`layers`). It has no cube type: six layers cannot be bound to a `TextureCube`, and nothing uploads to or renders into a cube's face.

**Where gwent needs it.** Design system 2.3 and 4: "one prefiltered 128² cubemap per board for metal and foil reflections", on Medium and High. The gold borders' foil, the coin, the crowns and the boards' metal props read their surroundings from it. Without it a metal surface is lit by the rig's three lights alone and reads flat.

**Expected API.** `TextureSpec.cube(format, size)` with a mip chain, a `TextureView` of one face and level as an upload destination and a `RenderTarget`, and a cube bound through `bindFragmentSamplers` like any texture.

**Repro.** `TextureSpec`'s components are `format`, `width`, `height`, `layers`, `mipLevels`, `samples` and `usages`; no class of `goldberry-gpu` names a cube. Read from build 8's classes, not run.

### GB-030: no 3D textures

**What's missing.** There is no 3D (volume) texture. A `TextureSpec` has a width, a height and layers, and an array is not filtered between its layers.

**Where gwent needs it.** Design system 4: "Color grading: 32³ LUT per board, blended across the center line". A LUT is read with one trilinear fetch across its three axes. As a 2D array of 32 layers it takes two fetches and a blend written by hand in `post_final`, for each of the two boards' LUTs. Low.

**Expected API.** `TextureSpec.volume(format, width, height, depth)`, an upload per depth slice, bound to a `Texture3D`.

**Repro.** `TextureSpec` has no depth. Read from build 8's classes, not run.

### GB-031: a sampler has no anisotropic filtering

**What's missing.** A `SamplerSpec` is a filter, an address mode, a mip filter and a compare op. It has no maximum anisotropy.

**Where gwent needs it.** Design system 4: "Anisotropic filtering 8× + mips", for "faces at grazing angle". The camera looks down at about 63°, so the far rows' cards and the boards' ground are sampled at a slant. Trilinear filtering alone picks the mip of the longer axis and blurs them along the view. It will show most on the boards' textures: planks and stone seams on the far half. Low until the boards are textured.

**Expected API.** `SamplerSpec.withAnisotropy(float max)` (SDL_GPU's `enable_anisotropy` and `max_anisotropy`), clamped to what the device has.

**Repro.** `SamplerSpec`'s components are `filter`, `addressMode`, `mipFilter` and `compare`. Read from build 8's classes, not run.

### GB-032: a painter cannot draw a picture cut in nine

**What's missing.** Since build 9 a box's `border-image` draws a sprite in nine pieces (GB-024 fixed): `NineSlice` places them and `NineSlicePainter` draws them. Both serve the stylesheet only: `NineSlicePainter` is package-private in `dev.goldberry.paint`, and `NineSlice.pieces` takes a `BorderImage` and a `Border`, not insets. A `StyledPainter` on a `canvas` has `Frame.drawImage(image, x, y, width, height)` and the source-rectangle form, and nothing that keeps a picture's corners while it stretches its edges.

**Where gwent needs it.** The owner's UI kit dresses every widget since ADR 0127. Three plates are painted on canvases because they follow the 3D scene, and they keep their flat rounded rectangles: the hovered card's name plate and its ability box (`CardLabels`, ADR 0053, ADR 0124) and the coin's caption (`CoinCaption`, ADR 0125). The kit has their sprites: `name-plate`, `tooltip` and `plaque-small`, each with its insets in the manifest. Cutting them by hand with nine `drawImage` calls would be the nine-slice again in the game (house rule).

**Expected API.** Something like `frame.drawNineSlice(Image image, Insets slice, double x, double y, double width, double height, Insets drawn)` in `Frame` (or a public `NineSlice.paint(frame, image, slice, box, widths, repeat)`), with the stylesheet's rules: corners at the size `drawn` gives, edges and middle stretched (or `round`), whole device pixels at the seams.

**Fixed** in build 10: `Frame.drawNineSlice(image, NinePatch, x, y, width, height[, alpha])` with `dev.goldberry.paint.slice.NinePatch` (slice lines, side widths, fill, repeat, density), drawn by the stylesheet's own `NineSlicePainter`. The game's plates use it through `app.theme.kit.KitPlate` (ADR 0164).

**Repro.** In a `StyledPainter`, try to draw `name_plate.png` (995 × 113, insets 64 22 64 22) as a 300 × 40 plate with its gilt ends whole: `dev.goldberry.paint.NineSlicePainter` is not visible from another package, and `Frame` has no method that takes insets. Read from build 9's classes, not run.

### GB-033: no cursor drawn from a picture

**What's missing.** `dev.goldberry.render.Cursor` is a closed enum of CSS shapes, and `Sdl3Window.setCursor` maps each to an `SdlSystemCursor`: the platform's own arrows and hands. `grab` and `grabbing` fall back to `move`, as `Cursor`'s own comment says, "until custom image cursors ship". Neither the stylesheet (`cursor: url(…) x y, pointer`) nor the API (`Window.cursor`, `Application`, `Host`) can name a picture, and nothing calls `SDL_CreateColorCursor`. Also: while the pointer is captured (a drag), `PointerRouter.updateCursor` freezes the shape the drag began with, so a drag cannot turn `grab` into `grabbing`.

**Where gwent needs it.** The owner drew the game's cursors (`assets-local/cursors`: nine shapes, each at 32, 48, 64 and 96 px with its hotspot per size, `cursors.json`). The game reads and checks them (`app.cursor.CursorSet`, ADR 0135) and picks the shape over the board by what a press would do (`BoardCursor`: grab on a playable hand card, grabbing while one is held, crosshair on a target, pointer on the coin and the rows, progress while the board plays out). The shapes are the platform's until the pictures can be shown. Drawing a picture under the pointer on a canvas and hiding the system cursor would be a second cursor in the game (house rule).

**Expected API.** A way to give a shape its picture for the whole application, so the stylesheet's `cursor: grab` and the toolkit's own `pointer`/`text` keep working and draw the application's pictures. For example, `Application.cursors()` returning `List<CursorImage>` with `CursorImage(Cursor shape, int size, Supplier<Image> picture, int hotX, int hotY)`, or `Host.cursorImage(Cursor shape, Image picture, int hotX, int hotY)`. The toolkit would choose the size nearest the display's scale and make the SDL colour cursor once. Optionally also `cursor: url("…") x y, <keyword>` in the stylesheet. And a drag's shape should change when the capturing box's `cursor` does.

**Fixed** in build 10: `Application.cursors()` returns `dev.goldberry.input.cursor.CursorImage(shape, picture, hotX, hotY)`, one per size; the toolkit shows the size the display's scale wants (every size as SDL alternates on Wayland, macOS and Windows, the nearest on X11). While the pointer is captured, a change to the capturing box's own `cursor` changes the shape, so `grab` becomes `grabbing` mid-drag. `cursor: url(…)` in a stylesheet stays unread (Goldberry lists it as deferred). The game hands over `assets-local/cursors` from `GwentApp.cursors()` (ADR 0164).

**Repro.** Search build 9's classes for any way to pass an `Image` to a cursor: `Cursor` is an enum without fields, `BackendWindow.setCursor(Cursor)` is the only call, and `Sdl3Window.toSdl` maps every shape to a system cursor. Read from build 9's sources, not run.


### GB-034: `text-align` knows no `left` or `right`

**What's missing.** `dev.goldberry.text.flow.TextAlign` has `START`, `CENTER` and `END`. The stylesheet's `text-align: right` (and `left`) is dropped with a warning: `dev.goldberry.css.ComputedStyle - dropping "text-align": right is not a valid value`. CSS has `left`, `right` and `justify` beside `start`, `center` and `end`. Stylesheets written for the web, and the keywords most authors reach for, use `left` and `right`.

**Where gwent needs it.** The match's name plate under the Character's avatar was set `text-align: right` (ADR 0136). It was dropped silently apart from the log line, and the owner saw the warning (ADR 0162). The plate is centred now, so gwent needs nothing more. In a left-to-right language `end` does what `right` means, which is what gwent would write.

**Expected API.** Accept `left` and `right` (as `START`/`END` in a left-to-right flow, or physical sides when bidirectional text arrives), and `justify` if the flow can do it. Or document the three accepted keywords where `text-align` is listed.

**Repro.** A `text` element with `text-align: right` in an application stylesheet: the warning above in the log, the text set at the start. Seen in build 9 (2026.2-20261008.160943-9), 2026-10-10, and still so in build 10 (`TextAlign` has `START`, `CENTER`, `END`).

**Fixed** in build 14: `TextAlign` has `LEFT`, `RIGHT` and `JUSTIFY` beside `START`, `CENTER` and `END`; `left` and `right` are the sides of the box, `start` and `end` the edges a line begins and ends at (Goldberry ADR-0598), and `justify` respaces a line at paint (ADR-0615). Checked against the repro on 2026-10-12: a 400 px `text` with `text-align: right` or `end` sets its ink at x 373–398, `left` or `start` at x 2–27, and nothing is dropped. Gwent adopts nothing: the name plate stays centred ([ADR 0205](adr/0205-goldberry-build-14.md)).

### GB-035: `ComputePass` cannot bind the samplers its code declares

**Fixed** in 2026.3. `ComputePass` has both `bindSamplers(GpuSampler, GpuTexture...)` and `bindSamplers(List<SamplerBinding>)` over `SDL_BindGPUComputeSamplers`. [Release source](https://github.com/DigitalSmile/goldberry/blob/v2026.3/gpu/src/main/java/dev/goldberry/gpu/ComputePass.java#L78-L101)

**What was missing.** `ComputeCode` supported a sampler count through `ComputeCode.Builder.samplers(int)`, but `ComputePass` only exposed `bindPipeline`, `bindStorageBuffers`, `bindStorageTextures`, `pushUniforms` and `dispatch`. The native layer’s `SdlGpuComputeCalls` bound pipeline and storage calls. With no `SDL_BindGPUComputeSamplers`, compute could neither read depth, which SDL_GPU excludes from storage textures, nor filter mips, arrays, cubemaps or 3D LUTs.

**Where it could be used.** A future compute pass for ray-traced soft card shadows or contact ambient occlusion could rebuild world positions from the scene depth. A full-screen fragment pass can already read depth through `bindFragmentSamplers`. [Proposals](goldberry-proposals.md#ray-tracing)

**Original repro.** In build 14 (`2026.2-20261011.204446-14`), load a `.comp.hlsl` with `Texture2D<float> depth : register(t0, space0); SamplerState s : register(s0, space0);` and `samplers(1)`. Inside `GpuFrame.computePass(...)` there was no call to bind `t0` or `s0` before `dispatch`.
