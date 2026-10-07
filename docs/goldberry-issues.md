# Goldberry issues found by the Gwent clone

Gaps and bugs in [Goldberry](https://github.com/DigitalSmile/goldberry) met while building the game. House rule: the game does **not** work around them. Each one is filed here to be fixed upstream, and the gwent call site stays written against the intended Goldberry API.

Version in use: `dev.goldberry:*:2026.2-20261006.124047-8` (build 8 of `2026.2-SNAPSHOT`, pinned in `gradle.properties`, [ADR 0062](adr/0062-goldberry-build-8.md)) from Central snapshots ([ADR 0005](adr/0005-goldberry-dependency-and-media-probe.md), [ADR 0026](adr/0026-pinned-goldberry-build.md)).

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
| GB-019 | goldberry-gpu | `VideoLayer` draws into a whole texture only, not a layer of an array | premium cards' video slots on the board (M6, ADR 0072) | Low | Open |
| GB-020 | goldberry-media | No public way to turn a decoded `Picture` into the GPU's `VideoImage` | premium cards on the board (M6, ADR 0072) | Low | Open |
| GB-021 | goldberry-widgets | `Text` has one style: no styled runs (spans) inside a paragraph | the inspect view's card text, keywords in gold mid-sentence (ADR 0079) | Medium | Open |
| GB-022 | goldberry-core | Accelerators fire on key auto-repeat, and a binding cannot tell or refuse it | the game's keys: Esc toggles the match menu, G a graveyard (ADR 0087) | Low | Open |
| GB-023 | goldberry-core | An absolute child is placed against its containing block's content box, not its padding box as documented | the close cross in a panel's upper right corner (ADR 0088) | Low | Open |

## GB-001: `MediaProbe` reports no frame rate or frame count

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

## GB-002: no pixel format for H.264 tracks

**Fixed** in `2026.2-20261004.195802-6`: the repro clip and every premium source report `yuv420p`.

**What's missing.** For an H.264 track in MP4, `TrackParams.Video.pixelFormat()` is empty. `ffprobe` reports `yuv420p`. `Demuxer.params` reads `AVCodecParameters.format`, which FFmpeg only fills by parsing or decoding the stream, and the bundled FFmpeg builds neither an H.264 decoder nor (apparently) the H.264 parser. VP9 reports `yuv420p` correctly.

**Where gwent needs it.** Informational in `probe-media`: the premium sources are transcoded anyway. Low priority. If building the `h264` *parser* (not the decoder) is acceptable for the LGPL/patent policy, it would also give `avformat_find_stream_info` better durations and frame counts for these files. Otherwise, document that `pixelFormat` is empty for codecs the build does not decode.

**Repro.** `tools/src/test/resources/probe/tiny-h264-aac.mp4` (64×96, yuv420p): `pixelFormat()` is `Optional.empty()`.

## GB-003: `MediaPlayer` cannot loop a source seamlessly

**Fixed** in `2026.2-20261004.195802-6`: `MediaPlayer.builder().looping(true)` and `setLooping(boolean)`. Checked with the repro clip: 5.5 s of a 2 s loop, timestamps rising across the seam, 330 pictures shown and none late, the state `PLAYING` throughout after the start. No gwent caller yet (M6).

**What's missing.** There is no loop mode. A source plays to `ENDED`. Restarting with `seek(Duration.ZERO)` on `ENDED` goes through `BUFFERING` and shows a hitch at the seam. Premium card art is a loop by design: 1,200 frames at 60 fps (20 s), or 1,131 for the newest set, made to join back onto frame 0.

**Where gwent needs it.** Every premium card on the board and in the inspect view (M6) plays its baked loop forever: VP9 270×388 on the board, up to ~48 at once, and AV1 + Opus 558×800 in the inspect view ([ADR 0016](adr/0016-premium-video-pipeline.md)).

**Expected API.** `MediaPlayer.setLooping(boolean)` (or a builder option). At the end of the stream the demuxer seeks back to the start ahead of time, and frames and audio continue with timestamps offset by the duration, so the master clock never stops. `VideoStatistics` counts on across the seam, and `status()` stays `PLAYING`. The audio of the inspect stream has to loop with the video.

**Repro.** Any looping clip, e.g. `ffmpeg -f lavfi -i testsrc2=s=64x96:r=60:d=2 -c:v libvpx-vp9 loop.webm`: there is no way to play it twice without a visible stall.

## GB-004: a paused seek near the end of a source with audio shows no picture

**Fixed** in `2026.2-20261004.195802-6`: the repro's five seeks and the same seeks on a baked inspect stream (AV1 + Opus) all land. `GoldberryFramesTest` covers it with a 6 s clip with audio.

**What's wrong.** Pause a player, then `seek(position)` (accurate) into the last ~2 s of a source that has an audio track. `currentPicture()` keeps the picture of the previous position, `bufferedAhead` stays `PT0S` and the state stays `PAUSED`, with no error. The same seeks on the same video without its audio track show the right picture. Seeks earlier in the file work, and a short (1 s) clip is not affected. `highWaterMark(100 ms)` changes nothing.

**Where gwent needs it.** `gwent-tools premium` grabs stills from the baked streams through `MediaPlayer` (alignment against the static art, card-face samples), and the inspect view (M6) will let the player scrub. The tool reads the silent board stream for now, which is the cheaper stream anyway, so it is not blocked.

**Repro.** `ffmpeg -f lavfi -i testsrc2=s=64x96:r=60:d=20 -f lavfi -i sine=f=440:d=20:r=48000 -c:v libvpx-vp9 -crf 50 -b:v 0 -g 600 -c:a libopus -b:a 24k -shortest repro.webm` (186 KB). Open it, `pause()`, then seek to 5,000, 17,000, 18,500, 19,500 and 10,000 ms, waiting 1.5 s each: the pictures are at 5,000, 17,000, **17,000, 17,000**, 10,000 ms. With `-an`, all five land.

## GB-005: no texture arrays

**What's missing.** `TextureSpec` is "a 2D texture with one mip level, one layer and one sample". It has no layer count, and `CopyPass.upload` cannot address a layer. HLSL `Texture2DArray` therefore has nothing to bind.

**Where gwent needs it.** The card-face cache (plan section 6, "Cards"): each visible card owns a layer in a card-face texture array, about 64 layers. A 2D compose pass rebuilds a layer when the card's visible state changes. The scene shader samples one texture array indexed per instance, so all cards stay one instanced draw ([ADR 0038](adr/0038-spike-a-gpu-board-in-goldberry.md), decision 6).

**Expected API.** `TextureSpec` with a `layers` count (default 1), or a `TextureSpec.array(format, width, height, layers, usages)`. Uploads and render passes take a layer: `CopyPass.upload(texture, layer, …)` and a `RenderTarget` for one layer, so a layer can be composed into. The sampler binding stays `bindFragmentSamplers`.

**Repro.** `new TextureSpec(format, w, h, usages)` has no layer argument. `SDL_GPUTextureCreateInfo.layer_count_or_depth` is always 1.

**Fixed** in `2026.2-20261006.061841-7`: `TextureSpec` has `layers` (and `TextureSpec.array`), a `TextureView` (level, layer) is a `RenderTarget`, an upload destination and a read-back source. Checked on the GTX 1660 Ti (Vulkan): a 64², 4-layer texture took an upload into layer 2 and a render pass into layer 3, each read back as written.

## GB-006: no float colour formats

**What's missing.** `TextureFormat` has `R8`, `R8G8`, `R8G8B8A8`, `R16`, `R16G16`, `B8G8R8A8` (all UNORM) and the depth formats. There is no `R16G16B16A16_FLOAT` and no `R11G11B10_UFLOAT`.

**Where gwent needs it.** The frame of plan section 6: the scene is drawn in HDR, then bloom, depth of field, grade, tonemap and vignette, then the Goldberry layer. Bloom needs values above 1 to survive until the tonemap.

**Expected API.** `TextureFormat.R16G16B16A16_FLOAT` (and ideally `R11G11B10_UFLOAT`), usable as `COLOR_TARGET` and `SAMPLER` and in `PipelineSpec.targetFormat`. The canvas's own target can stay BGRA. The renderer tonemaps into it in its last pass.

**Repro.** `TextureFormat.values()` lists no float colour format.

**Fixed** in `2026.2-20261006.061841-7`: `R16G16B16A16_FLOAT`, `R32_FLOAT` and `R11G11B10_UFLOAT`, plus `GpuDevice.supports`. Checked: an `R16G16B16A16_FLOAT` target cleared to 2.5 reads back 2.5; `R11G11B10_UFLOAT` is supported as a colour target on this device.

## GB-007: no multisampling

**What's missing.** `PipelineSpec` is "one colour target, one sample", and `TextureSpec` has one sample. Nothing resolves a multisampled target.

**Where gwent needs it.** Card edges on the board. In Spike A's capture the tilted hand cards and the rows' outlines show stair-stepping at 1600×900. A post-process AA pass (FXAA/SMAA) is the alternative, so this is low priority.

**Expected API.** A sample count on `TextureSpec` and `PipelineSpec`, and a resolve target on `GpuFrame.renderPass` (SDL_GPU's `SDL_GPU_STOREOP_RESOLVE`).

**Repro.** `PipelineSpec.builder(...)` has no sample count. `Canvas3dTarget.colour()` is single-sampled.

**Fixed** in `2026.2-20261006.061841-7`: `samples` on `TextureSpec` and `PipelineSpec.Builder.samples`, and `GpuFrame.renderPass(target, load, resolveTo[, depth], body)`. Checked: a 4× target with a 4× depth target and a 4× pipeline of the board's shaders resolved its clear colour into a single-sampled texture.

## GB-008: no compute pipelines, storage buffers or additive blending

**What's missing.** The API has graphics pipelines only: no compute pipeline, no compute pass, no storage buffer or storage texture usage (`BufferUsage` is `VERTEX` and `INDEX`). `BlendMode` is `REPLACE` and `PREMULTIPLIED_OVER`, with no additive mode.

**Where gwent needs it.** VFX (plan section 6): "particles simulate in compute pipelines". Particles, ribbons and glows are drawn additively. Distortion needs the scene colour as a texture, which `renderTarget` already allows.

**Expected API.** `GpuDevice.createComputePipeline(ComputeSpec)`, `GpuFrame.computePass(...)` with `dispatch(x, y, z)`, and `BufferUsage.STORAGE_READ` / `STORAGE_WRITE` (vertex-readable after a compute write). `BlendMode.ADDITIVE` (one, one) and, ideally, a general blend state.

**Repro.** No `ComputePipeline` type in `dev.goldberry.gpu`. `BlendMode.values()` has two entries.

**Fixed** in `2026.2-20261006.061841-7`: `ComputeCode`, `GpuDevice.createComputePipeline`, `GpuFrame.computePass` with `dispatch`, storage buffer and texture usages, `BlendMode.ADDITIVE`. Checked: a DXC-compiled compute shader filled a storage texture that read back as written; a storage buffer and an additive pipeline of the board's shaders were made.

## GB-009: depth textures cannot be sampled, and every pass needs a colour target

**What's missing.** `TextureSpec` refuses a depth format with any usage other than `DEPTH_TARGET` ("can only be a depth target"). `PipelineSpec` requires a colour `targetFormat`. `GpuFrame.renderPass` requires a colour target.

**Where gwent needs it.** The frame starts with a shadow depth pass (plan section 6): a depth-only pass from the light, then the scene samples that depth map. Depth of field also reads the scene depth.

**Expected API.** `TextureSpec.depth(...)` with `SAMPLER` allowed (SDL_GPU supports `D16`/`D32` with `SAMPLER` on all backends). A `PipelineSpec` with no colour target (depth only). `GpuFrame.renderPass(DepthTarget, body)` with no colour target. A comparison sampler (`SamplerSpec` with a `CompareOp`) for PCF.

**Repro.** `new TextureSpec(TextureFormat.D32_FLOAT, 1024, 1024, EnumSet.of(TextureUsage.DEPTH_TARGET, TextureUsage.SAMPLER))` throws `IllegalArgumentException`.

**Fixed** in `2026.2-20261006.061841-7`: `TextureSpec.sampledDepth`, `PipelineSpec.depthOnly`, `GpuFrame.renderPass(DepthTarget, body)`, `SamplerSpec.withCompare`. Checked: the repro's 1024² `D32_FLOAT` with `SAMPLER` is made, a pass with no colour target clears it to 0.25 and it reads back 0.25; a depth-only pipeline and a compare sampler are made.

## GB-010: no mip levels

**What's missing.** One mip level per texture. Uploads fill it whole or by regions. There is no way to create mips or to generate them (`SDL_GenerateMipmapsForGPUTexture`).

**Where gwent needs it.** Plan section 2: textures are baked offline into a mip-chained container and uploaded at runtime. Board textures and card faces seen at a slant shimmer without mips.

**Expected API.** A `mipLevels` count on `TextureSpec`, `CopyPass.upload(texture, level, …)`, `GpuFrame.generateMipmaps(texture)`, and a mip filter on `SamplerSpec`.

**Repro.** `TextureSpec` has no level count. `SamplerSpec` is `(filter, addressMode)`.

**Fixed** in `2026.2-20261006.061841-7`: `mipLevels` on `TextureSpec` (`maxMipLevels`), uploads and render passes per level through `TextureView`, `GpuFrame.generateMipmaps`, `SamplerSpec.withMipFilter` and `trilinear()`. Checked: a full 7-level chain generated from layers 2 and 3 reads back each layer's colour at levels 5 and 6.

## GB-011: an application cannot render a `canvas3d` offscreen, or capture a composited window

**What's missing.** `GpuDevice` "is not made by an application", and `Offscreen.gpu(GpuSurface)` needs a `GpuSurface.ReadBack`. Its implementation, `SdlReadbackSurface`, is in the unexported `dev.goldberry.gpu.composite`, and the `CompositeHarness` test fixture is not published. An application's tests therefore cannot render a `Canvas3dRenderer` and compare its picture. A composited window can't be captured either. GNOME refuses the shell's screenshot call to a script, so Spike A reads back its own scene (`FrameCapture`, through `GpuFrame.readback`), without the widgets over it.

**Where gwent needs it.** GPU golden tests of the board, from M3's first slice (camera, lighting, the face cache). The reference set of M0 compares the clone's frames with captures of the original, overlay included.

**Expected API.** Either a public read-back surface, `Offscreen.of(w, h).gpu(GpuSurfaces.readBack())`, so `session.frame()` contains the canvas's pixels. Or a published `goldberry-gpu` test fixture that does the same. And `Window.capture()` (or a `--capture=` launcher flag like `--frames=`) giving the composited frame as a `PixelBuffer`.

**Repro.** In gwent's `BoardViewTest` the offscreen session shows Goldberry's "no GPU" notice where the board is; there is no public way to hand it a device.

**Fixed** in `2026.2-20261006.061841-7`: `dev.goldberry.gpu.offscreen.OffscreenGpu` gives a device and a read-back surface for `Offscreen.gpu`, and `Window.capture()` with the launcher's `--frames=N --capture=PATH` writes the composited last frame. Checked: `Offscreen.of(1600, 900).gpu(gpu.surface()).render(...)` of Spike A's `BoardView` shows the board under its widgets (the repro's notice is gone), and `./gradlew :app:run --args="--autoplay --frames=400 --capture=…"` wrote the match with the card numbers, the board's signs and the panels. A `Session` still ignores the surface: GB-015.

## GB-012: the missing-natives error names an artifact that does not exist

**What's wrong.** Without libgoldberry on the classpath, `NativeLibrary` says: "Add the goldberry-natives-linux-x64 artifact, or set -Dgoldberry.native.library." No such artifact is published. The natives are classifier jars of `goldberry-natives` (`dev.goldberry:goldberry-natives:<version>:linux-x64`).

**Where gwent needs it.** The first run of `:app` (Spike A) failed with this message. The fix was `runtimeOnly("dev.goldberry:goldberry-natives::linux-x64")`.

**Expected.** The message names the classifier: "Add dev.goldberry:goldberry-natives with classifier linux-x64".

**Repro.** Run any Goldberry application with `goldberry-gpu` and no natives classifier jar on the classpath.

**Fixed** in `2026.2-20261006.061841-7`: the message reads "Add dev.goldberry:goldberry-natives::linux-x64 as a runtime dependency (goldberry-natives with the linux-x64 classifier)". Seen by running a GPU test in `:render`, which has no natives on its test class path.

## GB-013: a `State` cannot reach its `Host` before its first `build`

**Fixed** in `2026.2-20261006.124047-8`: `State.context()` answers from `initState`, its `host()` included. `MatchScreen` takes the host there and plays the opening from `initState`; the first build no longer schedules it (ADR 0062).

**What's missing.** `State` has `initState`, `didUpdateWidget` and `dispose`, and the `Host` comes only through `BuildContext.host()` in `build`. A state that wants to start something timed when it appears (`Host.after`, the host's `clock()`) has nowhere to do it before the first build, and a build should not schedule work.

**Where gwent needs it.** `MatchScreen` plays a match's opening (the coin, the deal) on the host's timers as soon as the screen is up (ADR 0046). `initState` has no host, so the screen marks the opening as due and its first `build` schedules it with `host.after`.

**Expected API.** `State.host()` usable from `initState` (the host is known when the element mounts), or a `didMount()` hook called once after the first build with the host available.

**Repro.** A `Widget.Stateful` whose `initState` needs `Host.after`: there is no host to call it on until `build(BuildContext)` runs.

## GB-014: `Session.advance` fires a timer set during the first build only at the end of the advance

**Fixed** in `2026.2-20261006.124047-8`: `advance` steps to each timer due on the way. `MatchScreenTest` advances 200 ms into the opening instead of 5 ms (ADR 0062).

**What's wrong.** In an offscreen session, a state's first `build` (in `session.frame()`, clock at 0) schedules `host.after(Duration.ofMillis(1), …)`. `session.advance(Duration.ofSeconds(8))` then runs that action at 8,000 ms, not at 1 ms, so whatever it schedules does not run in that advance. Advancing 5 ms first fires it at 5 ms, and every timer after it fires on time. `advance` breaks out of its stepping loop for a timer due at or before the clock ("a chain that reschedules itself"), which looks like what catches it.

**Where gwent needs it.** `MatchScreenTest`: the match screen schedules its opening from the first build (GB-013). The test steps 5 ms before running the clock on.

**Expected.** A timer pending when `advance` starts is stepped to, in order, like any other, unless it really is a chain re-armed by the last settle.

**Repro.** In gwent's `MatchScreenTest.open`, replace the 5 ms step with the 8 s `settle()`: after it, the scene shows only the opening's first keyframe and the screen is still busy; a second `settle()` finishes it.

Re-checked in `2026.2-20261006.061841-7` (GB-013, GB-014): `State` and the offscreen `Session` are unchanged from build 6, so both stay open.

## GB-015: `Offscreen.gpu(...)` is ignored by `session(...)`: a session's frames show no GPU layer

**Fixed** in `2026.2-20261006.124047-8`: a session's frames show GPU layers through the builder's surface. `MatchScreenGpuTest` plays the match screen on the device and sees a played card land on its row (ADR 0062).

**What's wrong.** `Offscreen.of(w, h).gpu(surface)` makes `render(root)` draw a `canvas3d` through the read-back surface (GB-011's fix). `session(root)` builds its `Surface` and `WidgetRenderer` without the surface, so every `session.frame()` shows the canvas empty: no notice, but no picture either.

**Where gwent needs it.** The match screen's tests run in a session, for the pointer router, the virtual clock and the timers (`MatchScreenTest`, `BoardViewTest`). GPU checks of the board after a click or an animation step need the session's frames to hold the canvas, as `render` does.

**Expected.** `session(root)` honours `gpu(...)` as `render(root)` does: each `frame()` renders the placed GPU layers and draws their pixels, and tells the surface what was placed.

**Repro.** With `OffscreenGpu.open()`, `Offscreen.of(1600, 900).gpu(gpu.surface())` on Spike A's `BoardView`: `render(view)` has the board (`#8D6D3B` at the board's centre); `session(view).frame()`, also after `advance`, has the theme's background there (`#3B4252`).

## GB-016: in an absolutely positioned box sized by `max-width`, a wrapped `Text` keeps one line's height

**Fixed** in `2026.2-20261006.124047-8`: such a box is laid out at its cap. Checked on the device: the HUD log's wrapped lines no longer overlap (seed 42 autoplay, ADR 0062).

**What's wrong.** A `Column` with `position: absolute` and `max-width` wraps a long `Text` when it paints, but lays it out one line high. The next child starts one line below the first line, over the wrapped second line. These all lay the lines out right: `width` instead of `max-width`, `max-width` without `position: absolute`, and `width` alone. The `gap` makes no difference. Seen in build 6 and build 7.

**Where gwent needs it.** Every panel of the match screen is absolute with a `max-width` (`match.css`, ADR 0046): the log at the left edge, the hovered card at the right, the prompt, the action panel. In the window (`--frames=1500 --capture=…`, seed 9) the log's wrapped lines overlap the next ones. The panels keep `max-width`, which is the layout they want, and wait for the fix.

**Expected.** As in CSS: an absolutely positioned box with `max-width` lays its children out at the width it ends up with, wrapped lines included, so each child's height is its wrapped height.

**Repro.** `Offscreen.of(300, 160).render(new Stack(List.of(new Column(List.of(new Text("The opponent plays Slave Hunter on their melee row."), new Text("Lyrian Scytheman 6 to 3 (damage).")), Attributes.NONE.id("log"))), Attributes.NONE))` with `#log { position: absolute; top: 20px; left: 16px; max-width: 220px; }`: "on their melee row." and "Lyrian Scytheman…" share a line. With `width: 220px` they don't.

## GB-017: no way to ask which sample counts a format supports

**Fixed** in `2026.2-20261006.124047-8`: `GpuDevice.supportsSamples` and `maxSamples`. `BoardRenderer` draws with the most samples the device has for the scene's colour and depth formats, up to the quality's (ADR 0062).

**What's missing.** `TextureSpec.withSamples(n)` takes 1, 2, 4 or 8, and `GpuDevice.supports(format, usages)` says whether a format can have the given usages, but nothing says whether the device can make a multisampled texture of that format at a given count. SDL has `SDL_GPUTextureSupportsSampleCount`. Asking for a count the device lacks fails only when the texture is made.

**Where gwent needs it.** The board renders at 4× MSAA by default (`BoardRenderer.SAMPLES`, ADR 0051): a multisampled `B8G8R8A8_UNORM` colour target and a `D32_FLOAT` depth target, resolved into the canvas. Every desktop GPU of the three drivers supports 4× for both formats, so the game asks for 4 and offers `--msaa=1|2|4|8` by hand. With a query, it would take the highest supported count up to the setting, without a flag.

**Expected.** `GpuDevice.supportsSamples(TextureFormat format, int samples)` (or a `maxSamples(format)`), true for 1, mirroring `SDL_GPUTextureSupportsSampleCount`.

**Repro.** None to fail today on the GTX 1660 Ti (Vulkan): `device.createTexture(TextureSpec.depth(TextureFormat.D32_FLOAT, 64, 64).withSamples(8))` succeeds there. The gap is only that the answer cannot be known before trying.

## GB-018: a pass binds one sampler for all of a shader's textures

**Fixed** in `2026.2-20261006.124047-8`: `SamplerBinding` and `bindFragmentSamplers(List)`. The card shader reads the face array trilinearly and the shadow map through a comparison sampler: cards receive shadows (ADR 0062).

**What's missing.** `RenderPass.bindFragmentSamplers(GpuSampler sampler, GpuTexture... textures)` binds every texture of the shader with the same sampler, and the count must be the shader's. SDL binds a texture–sampler pair per slot (`SDL_GPUTextureSamplerBinding`), so a shader can read one texture trilinearly and another with a comparison sampler. Through Goldberry it cannot.

**Where gwent needs it.** The card shader (`card.frag`) samples the face array with a trilinear sampler (ADR 0049). For the cards to receive the key light's shadows (ADR 0052), it must also sample the shadow map with a comparison sampler (`SamplerComparisonState`, `SampleCmp`). For now the cards cast shadows and only the play surface and the frame receive them: each of those samples the shadow map alone. The card shader's header says so.

**Expected.** A per-slot binding, as SDL has, e.g. `bindFragmentSamplers(List<SamplerBinding>)` with `record SamplerBinding(GpuTexture texture, GpuSampler sampler)`, and the same for vertex samplers. The current one-sampler method can stay as the shorthand.

**Repro.** A fragment shader declaring `Texture2DArray faces : register(t0, space2); SamplerState faceSampler : register(s0, space2); Texture2D<float> shadowMap : register(t1, space2); SamplerComparisonState shadowSampler : register(s1, space2);` (combined for SPIR-V) needs two samplers. `pass.bindFragmentSamplers(trilinear, faces, shadowMap)` reads the shadow map without the comparison, and there is no call that binds the comparison sampler to slot 1.

## GB-019: `VideoLayer` draws into a whole texture only, not a layer of an array

**What's missing.** `VideoLayer.render(GpuFrame, GpuTexture target)` draws over the whole of `target`, level 0 of layer 0. A render pass can target one level of one layer (`TextureView`, a `RenderTarget`), but the video layer cannot be told to.

**Where gwent needs it.** Premium cards on the board (ADR 0072) play up to 12 board streams at once. The card shader samples each card's video by a per-instance slot. With one 2D texture per slot (`VideoSlots`), the shader binds 12 textures beside its other two, which is near SDL's 16 per stage, and it picks the slot with a `switch`. With the slots as layers of one `Texture2DArray`, it would bind one texture and index it, and the cap could follow the quality tier alone.

**Expected.** `render(GpuFrame, RenderTarget target)` (a `GpuTexture` or a `TextureView`), drawing over the view's level and layer; the format check as now (BGRA).

**Repro.** `new VideoLayer().render(frame, texture.view(0, 3))` does not compile: there is no overload for a `TextureView`.

## GB-020: no public way to turn a decoded `Picture` into the GPU's `VideoImage`

**What's missing.** `goldberry-media` hands out `Picture`s (`VideoPicture`, `VideoPlanes`); `goldberry-gpu`'s `VideoLayer` shows `VideoImage`s (`Planes`, `Bgra`). The mapping between them (pixel format → `PlaneLayout`, `VideoFrame.ColorMatrix` → `ColorMatrix`, planes and strides borrowed) is `GpuVideoPresenter.image(Picture)`, package-private in `dev.goldberry.media.view.gpu`.

**Where gwent needs it.** Premium cards (ADR 0072) draw a `MediaPlayer`'s pictures into their own video slots through `VideoLayer`, outside a `video-view`. `app.premium.Pictures` repeats the mapping meanwhile; it is two exhaustive switches over Goldberry's enums, and `PicturesTest` checks every constant has its counterpart. It goes when this is public.

**Expected.** A public `VideoImage image(Picture)` somewhere both modules reach, e.g. `dev.goldberry.media.view.gpu.GpuVideo.image(Picture)`, with the same borrowing rule as `Picture`.

**Repro.** `GpuVideoPresenter.image(picture)` from outside `dev.goldberry.media.view.gpu` does not compile.

## GB-021: `Text` has one style: no styled runs inside a paragraph

**What's missing.** A `Text` paints its whole content in one computed style. There is no way to give part of a paragraph another colour or weight (a keyword in gold and bold in the middle of a sentence) and keep it one wrapped paragraph. A `Row` of `Text`s does not do it: each `Text` wraps inside its own box, so a sentence broken across two widgets wraps as two columns. `dev.goldberry.text.itemize.TextRun` exists inside the text engine, but no widget takes runs.

**Where gwent needs it.** The inspect view's ability text (ADR 0079). The dump's `ability_html` marks every keyword (`<span class="keyword order">Order</span>`, `<span class="keyword bleeding">Bleeding</span>`), and the original shows them in gold, bold, wherever they stand. The game styles what one style per widget allows: a paragraph's opening keyword as a gold label beside the rest (`AbilityText`). A keyword in the middle of a sentence ("give it Bleeding equal to…") keeps the sentence's style. With runs it would take its own, and the power and armor numbers could be tinted too.

**Expected.** A paragraph of styled runs, wrapping as one text, e.g. `RichText(List<Run> runs, Attributes)` with `Run(String text, Set<String> classes)`. Each run is styled by the cascade like a child node (`rich-text > run.keyword { color: … }`), the line breaking runs over the whole paragraph, and the accessible name is the plain concatenation. Markup that inflates from KDL (`rich-text { run "Order" class="keyword"; run ": Reset the power of a unit." }`) would let the game map the dump's spans one to one.

**Repro.** Put `new Row(List.of(new Text("Give it "), new Text("Bleeding", classes("keyword")), new Text(" equal to the amount of boost it lost, then …")))` in a 300 px column: the three parts wrap in three columns instead of one paragraph.

## GB-022: accelerators fire on key auto-repeat, and a binding cannot tell

**What's missing.** `PointerRouter.keyPressed(key, modifiers, repeat)` runs the bound accelerator for every press the platform reports, auto-repeats included. The `Runnable` it runs is not told whether the press is a repeat, and there is no way to bind an accelerator that ignores repeats. A widget's `onKey` sees `KeyEvent.isRepeat()`, but only on the focused chain.

**Where gwent needs it.** The game's keys (ADR 0087) are window accelerators, bound once in `app.keys.KeyBindings`, because no widget of the match screen holds the focus. Esc opens and closes the match menu and G opens and closes the graveyard browser. Holding either key down flips the panel at the platform's repeat rate. The game does not filter repeats itself (house rule).

**Expected.** Either an option on the binding, e.g. `host.shortcut(shortcut, action, owner, Repeat.IGNORE)`, or a consumer that receives the press, e.g. `host.shortcut(shortcut, (KeyEvent event) -> …)`, so that a toggle can ignore `event.isRepeat()`. A default of ignoring repeats for accelerators, as most desktop toolkits do for menu accelerators other than editing ones, would also do.

**Repro.** `host.shortcut(Shortcut.of(Key.ESCAPE), () -> count++)`; hold Esc for a second in a window: `count` rises with every auto-repeat (about 30 a second on GNOME). In an offscreen session, `router.keyPressed(Key.ESCAPE, Modifiers.NONE, true)` runs the action too.

## GB-023: an absolute child is placed against the content box, not the padding box

**What's wrong.** `Position.ABSOLUTE` says the box is "placed against its containing block's **padding** box — which is CSS's rule" (and `paint.tree` says it applies that rule where Yoga lacks it, commit `bcc36b5a`). In build 8 an absolutely positioned child is placed against the content box instead: its insets are measured from inside the padding.

**Where gwent needs it.** The cross that closes a panel (ADR 0088): `button.panel-close { position: absolute; top: 10px; right: 10px }` in a panel with `padding: 24px 32px` lands 34 px from the panel's top and 43 px from its right edge, inside the padding, instead of 10 px from the corner. The game keeps the CSS written for the documented rule (house rule), so the crosses move into the corner when this is fixed.

**Expected.** The insets measured from the padding box, as CSS and the Javadoc say: with `top: 0; right: 0` the child's corner on the containing block's padding edge (inside the border).

**Repro.** In an offscreen session:

```css
#box { position: relative; padding: 20px 40px; border: 2px solid red; width: 300px; height: 200px; }
#pin { position: absolute; top: 0; right: 0; width: 30px; height: 30px; }
```

`Column(#box) { Text("hello"), Button(#pin) }`: the session's regions give `#box` at (0, 0) 300 × 200 with content 220 × 160 at (40, 20), and `#pin` at (230, 20): the content box's corner. Expected: (268, 2), or (270, 0) if the border is not counted.
