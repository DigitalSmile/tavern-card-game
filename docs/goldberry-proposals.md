# Proposals for Goldberry from the Tavern Card Game

Written 2026-10-24 against `dev.goldberry:*:2026.2-20261011.204446-14` (build 14 of `2026.2-SNAPSHOT`).

Goldberry 2026.3 ships compute sampler bindings (GB-035) and adds hardware and software ray tracing. The API sketches and the ray tracing discussion below describe the October audit. [Release notes](https://github.com/DigitalSmile/goldberry/releases/tag/v2026.3)

The [build 27 review](adr/0238-metal-card-art-and-turn-controls.md#goldberry) on 2026-11-28 already found the sampler overloads proposed in P-0 and both [ray tracing backends](https://github.com/DigitalSmile/goldberry/blob/21a04a79/docs/snapshot/adr/0674-rays-are-traced-in-software-behind-the-same-ray-tracer.md).

The Tavern Card Game draws its 3D board in a `canvas3d` through a `Canvas3dRenderer` on goldberry-gpu. It plays the premium
cards' videos with goldberry-media, and builds every menu and HUD with goldberry-core and goldberry-widgets. Along the
way it wrote pieces on top of Goldberry's public API that any application doing the same would write again. This file
lists them, says what each does, and sketches the API Tavern Card Game would switch to if Goldberry shipped it.

The audit filed P-0 as GB-035 in [Goldberry issues](goldberry-issues.md). The other items are proposals Tavern Card Game can adopt when Goldberry ships equivalents.

## Summary

| Id | Module | Proposal | Priority | Tavern Card Game source today |
|---|---|---|---|---|
| P-0 (GB-035) | goldberry-gpu, goldberry-natives | `ComputePass` sampler binding shipped in 2026.3 | Medium | No Tavern Card Game call site |
| P-1 | goldberry-gpu | Vector and matrix math in SDL_GPU's conventions | High | `render/math/Vec3`, `Mat4`, `Ray` |
| P-2 | goldberry-gpu | A perspective camera with unprojection in pointer coordinates | High | `render/camera/Camera` |
| P-3 | goldberry-gpu | Ray intersection helpers for picking | Medium | `render/pick/Picker`, `render/scene/ScenePicker.surface` |
| P-4 | goldberry-gpu | An owner that closes a renderer's resources in order | High | `render/gpu/GpuOwner`, `Ownership` |
| P-5 | goldberry-gpu | A growable vertex buffer and a per-frame stream | Medium | `render/gpu/GrowableVertexBuffer`, `VertexStreamPass` |
| P-6 | goldberry-gpu | A texture-array layer cache with an upload budget | Medium | `render/face/FaceTextures`, `FaceLayers` |
| P-7 | goldberry-gpu | Built-in post-processing: HDR target, bloom, tonemap, depth of field | Low | `render/gpu/PostChain`, `render/post/*`, `bloom_*`, `post_final`, `dof_blur` shaders |
| P-8 | goldberry-media | Several videos into the layers of one texture array | Low | `render/video/VideoSlots`, `SlotTable` |
| P-9 | goldberry-widgets / core | Small widgets: located, hover watch, floating anchor, shrink-only space | Medium | `app/widget/Spot`, `HoverWatch`, `Floating`, `Give` |
| P-10 | goldberry-core | Accelerators answered by a stack of handlers | Medium | `app/keys/KeyBindings`, `KeyHandler` |
| P-11 | new `goldberry-test` | A JUnit 5 extension for `OffscreenGpu` and a golden-picture comparer | Medium | `render` test fixtures `GpuTest`, `OffscreenGpuExtension`, `Golden`, `Pixels` |
| P-12 | new Gradle plugin | Shader compilation, the natives classifier, pinning a snapshot | Low | `build-logic`: `CompileShaders`, `ShaderTool`, `NativeTarget`, `tavern.goldberry` |

The [ray tracing](#ray-tracing) section after the proposals answers whether Goldberry can do ray tracing at all.

---

## P-0 (GB-035): `ComputePass` cannot bind samplers

**What's missing.** `ComputeCode` declares a compute shader's `samplers` count (`ComputeCode.Builder.samplers(int)`),
and a `ComputePipeline` is made from it. `ComputePass`, however, only offers `bindPipeline`, `bindStorageBuffers`,
`bindStorageTextures`, `pushUniforms` and `dispatch`, so nothing can bind those samplers. One layer down,
goldberry-natives' `SdlGpuComputeCalls` binds `BeginGPUComputePass`, `BindGPUComputePipeline`,
`BindGPUComputeStorageBuffers` and `BindGPUComputeStorageTextures`, but not `SDL_BindGPUComputeSamplers`.

**Why it matters.** SDL_GPU does not let depth formats be storage textures, so a compute shader can read a depth
buffer only through a sampler. Without samplers, compute cannot:
- read the scene depth: screen-space AO, ray-traced shadows, depth-aware upsampling;
- filter a texture: mip or trilinear reads of a texture array, a cubemap, or a 3D LUT.

**Expected API.** The same shape as `RenderPass.bindFragmentSamplers`:

```java
public void bindSamplers(GpuSampler sampler, GpuTexture... textures);
public void bindSamplers(List<SamplerBinding> slots);
```

These would check the count against the bound pipeline's `samplers` and each texture's `SAMPLER` usage, as the
fragment form does. The binding is `SDL_BindGPUComputeSamplers(pass, firstSlot, bindings, count)`.

**Repro.** A `.comp.hlsl` with `Texture2D<float> depth : register(t0, space0); SamplerState s : register(s0, space0);`,
compiled and loaded with `samplers(1)`, then a `ComputePipeline` made from it. Inside `GpuFrame.computePass(...)`
there is no call that binds `t0`/`s0` before `dispatch`.

---

## P-1: Vector and matrix math in SDL_GPU's conventions

**What Tavern Card Game wrote.** Immutable `Vec3` (record), `Mat4` (row-major `float[16]`) and `Ray` (origin plus a unit
direction):
- `Mat4`: `identity`, `translation`, `scaling`, `rotationX`, `perspective(fovY, aspect, near, far)`,
  `orthographic(...)`, `lookAt(eye, target, up)`, `times`, `inverse` (throws when singular), `transformPoint`,
  `transformDirection`, `project` (divides by w), `rows()`, `putRows(ByteBuffer, count)` and `near(other, tolerance)`.
- The conventions are SDL_GPU's clip space: y up, depth 0 at the near plane and 1 at the far plane, right-handed.
- Rows are pushed in order, so HLSL reads them as `row_major float4x4`.

**Why upstream.** Every `Canvas3dRenderer` needs this, and the details that are easy to get wrong are Goldberry's
own: the clip-space depth range, the y direction, and the matrix layout `RenderPass.pushVertexUniforms(slot, float...)`
expects. One shared set also lets the docs' examples (`Canvas3d(new Cube())`) show a real camera.

**Sketch.** A `dev.goldberry.gpu.math` package: `Vec2`, `Vec3`, `Vec4`, `Mat4`, `Quat` and `Ray`, all immutable
records or value-like finals. Factories name the convention (`Mat4.perspective` documents depth 0..1). There would be
a `putTo(ByteBuffer)`, plus an overload `pushVertexUniforms(int slot, Mat4... matrices)`. Allocation-free variants
(`times(Mat4, Mat4, float[] out)`) would help a renderer that builds hundreds of instance matrices per frame.

## P-2: A perspective camera with unprojection in pointer coordinates

**What Tavern Card Game wrote.** `record Camera(Vec3 eye, Vec3 target, Vec3 up, double fovY, double near, double far, double fitAspect)`:
- `view()`, `projection(aspect)` and `viewProjection(aspect)`;
- `ray(fx, fy, aspect)`: the ray from the eye through a screen position given as fractions of the view, `(0, 0)`
  top-left to `(1, 1)` bottom-right, exactly as `PointerEvent.Local` reports them. It unprojects depth 0 and depth 1
  through the inverse view-projection;
- `screen(point, aspect)`: the reverse, a world point to view fractions plus its depth, used to place widgets over
  3D objects;
- `fitAspect`: below this aspect the vertical field of view widens, so a narrow window keeps the horizontal field and
  shows more above and below instead of cropping the sides;
- `pitched(target, pitch, distance, ...)` and `moved(offset)` (for a camera shake).

**Why upstream.** Mapping a `canvas3d`'s pointer events to world rays depends only on Goldberry's contracts: the
pointer's local fractions, the canvas's aspect, and the clip space. A `Canvas3dRenderer` that wants clicks on its
scene needs exactly this.

**Sketch.** `dev.goldberry.gpu.math.Camera` (or `gpu.view`), with `ray(PointerEvent.Local, Canvas3dTarget)`-style
overloads beside the fractional ones.

## P-3: Ray intersection helpers for picking

**What Tavern Card Game does.** Picking runs on the CPU against the same model matrices the GPU draws with:
- `Picker.distance(ray, instance)` moves the ray into the instance's space through `model.inverse()` and intersects
  the plane z = 0. It tests a rounded rectangle, corners included, and maps the hit back to world space, so the
  distance is right for scaled instances.
- `Picker.pick` returns the nearest hit (index and distance).
- `ScenePicker.surface(ray)` intersects the ground plane y = 0, for drop targets and areas on the table.

**Why upstream.** These are the usual first picking needs of a 3D view: quads, cards, tiles, a ground plane. They are
exact, work headless, and need no GPU readback.

**Sketch.** In `dev.goldberry.gpu.math`:
- `Ray.hitPlane(Vec3 point, Vec3 normal)`, returning `OptionalDouble`;
- `Ray.hitRect(Mat4 model, float halfWidth, float halfHeight, float cornerRadius)`;
- `Ray.hitBox(...)` and `Ray.hitSphere(...)`;
- `Picking.nearest(Ray, List<T>, ToDoubleFunction-or-hit-function)`, returning `Optional<Hit<T>>`.

Application rules, such as Tavern Card Game's hand cards that keep the hover on their slot, stay in the application.

**Not proposed.** GPU ID-buffer picking. It would work with `GpuFrame.readback` and `Readback.isDone()`, but it adds
a frame of latency and is harder to test. For scenes of tens to hundreds of objects the CPU test is better.

## P-4: An owner that closes a renderer's resources in order

**What Tavern Card Game wrote.** `GpuOwner implements AutoCloseable`:
- `<T extends GpuResource> T own(T)` keeps each resource as it is made;
- `release(resource)` closes and forgets one replaced early, such as a grown buffer;
- `close()` closes the rest in reverse order, each once, skipping those already closed (for example with their
  device);
- after `close` it may own again, for a renderer whose `init` runs again after `dispose` when the device comes back.

**Why upstream.** Every `Canvas3dRenderer` makes pipelines, buffers, textures and samplers in `init` and must close
them in `dispose`, correctly also on a lost device. Tavern Card Game has about a dozen passes, and each would otherwise repeat
this.

**Sketch.** `dev.goldberry.gpu.GpuResources` (or a method on `GpuDevice` returning a scope). Or `Canvas3dRenderer` gets
an owner handed to `init` that the canvas closes after `dispose`.

## P-5: A growable vertex buffer and a per-frame stream

**What Tavern Card Game wrote.**
- `GrowableVertexBuffer(device, owner, stride, minimum)`: `holding(count)` returns a buffer that holds at least
  `count` elements. It grows to the next power of two, never below `minimum`, and releases the old buffer.
- `VertexStreamPass`: a subclass packs the frame's elements in `prepare`; the base uploads them in the frame's copy
  pass and draws them with one pipeline. Its storage is fixed-size or growing. With no elements nothing is uploaded or
  drawn.

Tavern Card Game's ribbons, decals, row volumes and signs all stream this way.

**Why upstream.** Streaming dynamic geometry (trails, debug lines, sprites, text quads) through a transfer buffer
into a vertex buffer that sometimes has to grow is boilerplate around `StagingBuffer`.

**Sketch.** `dev.goldberry.gpu.render.DynamicBuffer` with `ensure(count)` and `upload(CopyPass, ByteBuffer)`, using a
power-of-two growth policy.

## P-6: A texture-array layer cache with an upload budget

**What Tavern Card Game wrote.** `FaceTextures`/`FaceLayers` hold one 2D texture array (96 layers, each with its mip chain,
sampled trilinearly with 8× anisotropy):
- each frame the renderer names the keys it wants;
- keys that already have a layer keep it; a new key takes a free layer, else the one drawn longest ago, never one
  drawn in the frame being made;
- a provider is asked for missing keys, and at most `UPLOADS_PER_FRAME` (6) ready images are uploaded and their mips
  generated per frame, so a burst of new content never stalls a frame;
- shaders index the array by layer.

**Why upstream.** Card games, inventories, thumbnails, avatars and glyph pages all need many small images bound as one
texture with a stable index. Building on GB-005 (texture arrays) and GB-010 (mips), this is the reusable part.

**Sketch.** `dev.goldberry.gpu.render.LayerCache<K>` with:
- `update(GpuFrame, Collection<K> wanted, Function<K, Optional<Image>> provider)`;
- `layerOf(K)`, returning `OptionalInt`;
- `texture()` and `sampler()`;
- the layer count, format, mips and per-frame budget as options.

## P-7: Built-in post-processing

**What Tavern Card Game wrote.** `PostChain` draws the scene into an HDR target (`R16G16B16A16_FLOAT`), then runs:
- an optional distortion pass (shockwaves);
- a 5-level bloom chain: `bloom_down` halves the scene five times, keeping only what passes a threshold at the first
  level, then `bloom_up` adds each level, spread by a tent filter, onto the one above;
- an optional depth-of-field blur (the board out of focus behind a panel), at half size, separable, twice;
- `post_final`: chromatic split, the blend towards the blurred copy, the bloom added, the tone curve, vignette and
  grain, into the canvas's BGRA target.

It is resized with the canvas.

**Why upstream.** `gpu/render` already has `BuiltInShader`, `Quad` and `ShaderLibrary`. An HDR target, bloom and a
tonemap are the next built-ins most 3D views want, and they need multi-level render targets, which GB-006/GB-010
provide.

**Sketch.** `dev.goldberry.gpu.render.PostChain` with `scene()` (the HDR target to draw into) and `resolve(GpuFrame,
Canvas3dTarget, PostSettings)`. `PostSettings` would hold bloom threshold, intensity and levels, exposure, the tonemap
curve, and optional DOF. Applications keep their own effect passes and parameters.

## P-8: Several videos into the layers of one texture array

**What Tavern Card Game wrote.** `VideoSlots` keeps one texture array at the stream's size (up to 12 layers, each with mips).
Each layer is a slot showing one video:
- Goldberry's `PictureRenderer` converts a picture's Y'CbCr planes into the slot's layer (GB-019, GB-020);
- the slot's mips are regenerated, so a small on-screen card does not shimmer;
- a slot is drawn again only when its picture changes.

`SlotTable` assigns videos to slots and tracks each one's fade-in.

**Why upstream.** Showing many small looping videos in a 3D scene (cards, screens, portraits) is the media/GPU bridge
Goldberry already half provides. The slot management is the remaining generic part.

**Sketch.** `dev.goldberry.media.view.gpu.VideoArray(device, width, height, layers)` with `show(slot, Picture)`, which
renders into the layer and fills its mips, plus `texture()`.

## P-9: Small widgets

These are written against Goldberry's public extension points (`Widget.Leaf`, `Handles`, `Located`, `Paints`). They are
not workarounds, but they are generic.

- **`Spot(content, Consumer<LogicalRect> at, Runnable secondary)`.** Once per frame, whenever the box has moved, it
  reports the rectangle it was painted at in window logical coordinates. It also runs `secondary` when the secondary
  button is pressed on it. It consumes nothing. Uses: a description floating beside the hovered grid card, and a right
  click that opens details.
  Sketch: attributes on any element, `on-located` and `on-context` (or `on-secondary-press`).
- **`HoverWatch(content, Runnable pointed)`.** Runs on `ENTERED` and `MOVED`, consuming nothing, so the content's own
  handling goes on.
  Sketch: `on-pointer-over` / `on-pointer-move` attributes.
- **`Floating(content, left, top, right, bottom)`.** An absolutely placed anchor of no size, or spanning two opposite
  edges when both are given. Its content hangs from it and is drawn as scenery, so the pointer passes through to what
  lies under it. A description over neighbouring cards then never takes the pointer from them.
  Goldberry's `pointer-events: none` may already cover this. If it applies to content that overflows a zero-size box,
  this widget can go; otherwise, document it or make it apply there.
- **`Give(length)`.** Space that starts at `length` and can only shrink (`basis(length).shrink(1).grow(0)`).
  Sketch: a `spacer` with `shrink-only`, or document the CSS (`flex: 0 1 <length>`) if it works on a childless box.

## P-10: Accelerators answered by a stack of handlers

**What Tavern Card Game wrote.** `KeyBindings` binds each game key once through `Host.shortcut`. Screens `push(KeyHandler)` while
mounted; the push returns an `AutoCloseable` binding. A key goes to the newest handler first and on down to the first
that handles it.

**Why.** A window keeps one binding per accelerator, and the last one bound wins. The main menu and the match it opens
both answer Esc: the match's binding would replace the menu's, and removing it when the match ends would leave the
menu with none. `Host.shortcut(accelerator, action, owner)` records who bound a key, but it does not restore the
previous binding or fall through when the newest handler declines.

**Sketch.** `Host.shortcut(Shortcut, Predicate<Shortcut> handler, Object owner)`, where returning `false` passes the key
to the binding below, plus unbinding by owner that restores the previous binding. Or tie the binding to a widget's
mount, so it lives exactly as long as the screen that made it.

## P-11: Test support (`goldberry-test`)

- **`OffscreenGpuExtension`.** A JUnit 5 extension (`BeforeAllCallback`, `AfterAllCallback`, `ParameterResolver`). It
  opens `OffscreenGpu.open()` once per test class, injects it into constructors and methods, and closes it after the
  last test. Where no device can be opened (no driver, no device, no libgoldberry: `IllegalStateException` or
  `UnsatisfiedLinkError`) it aborts the class's tests through an assumption instead of failing them. Tavern Card Game puts it
  behind a `@GpuTest` meta-annotation that also adds a `gpu` tag.
- **`Golden`.** Compares a rendered picture with `src/test/resources/golden/<name>.png`:
  - a pixel differs when any channel is off by more than 24 out of 255;
  - the picture fails when more than 1% of its pixels differ, because drivers rasterise and resolve slightly
    differently;
  - with a system property set, it rewrites the golden instead of failing;
  - when the golden is missing, it fails and names where the new picture was written.
- **`Pixels`.** Reads channels and brightness from `0xAARRGGBB`, for assertions such as "the bloom brightened this
  area".

**Why upstream.** `Offscreen`'s own docs say golden pictures are what it is for, but Goldberry ships no comparer and no
test-framework glue. Every application with GPU tests writes both.

**Sketch.** An artifact `dev.goldberry:goldberry-test` with:
- `@GoldberryGpuTest` / `OffscreenGpuExtension`;
- `Goldens.assertMatches(name, image, Tolerance)` with an update switch;
- optionally, the same for `Offscreen.session` pictures.

## P-12: A Gradle plugin

- **Shader compilation (`CompileShaders`, `ShaderTool`).** Compiles HLSL in `src/main/shaders` (`.vert`, `.frag` and
  `.comp`, with `.hlsli` includes) with DXC to SPIR-V and DXIL, and through SPIRV-Cross to MSL, into the module's
  resources, where the outputs are committed. It finds the tools from properties, then `$DXC`/`$SPIRV_CROSS`, then the
  `PATH`. It runs on purpose, not as part of `build`; a test (`ShaderManifestTest`) fails when a source and its
  committed bytecode disagree, so machines without the tools still build. This follows Goldberry's own ADR-0476, so
  every application with shaders reimplements Goldberry's pipeline.
- **The natives classifier (`NativeTarget`).** Maps `os.name`/`os.arch` to the `goldberry-natives` classifier
  (`aarch64`/`x64` per OS) for `testRuntimeOnly` and the application's runtime.
- **Pinning a snapshot (`tavern.goldberry`).** Applies the BOM and forces every `dev.goldberry` module to one
  timestamped snapshot build, also where metadata asks for the moving `-SNAPSHOT`. It is needed only while Goldberry
  ships snapshots.

**Sketch.** A plugin `dev.goldberry.gradle` with:
- `goldberry { version = "..."; natives() }`;
- a `compileShaders` task (inputs, outputs, tool lookup);
- a check that the committed bytecode is current.

---

## Ray tracing

**Hardware ray tracing (DXR, Vulkan RT, Metal RT): not possible through goldberry-gpu as built.** goldberry-gpu sits on
SDL_GPU, which offers only what Metal, Direct3D 12 and Vulkan share. It has no acceleration structures, no
ray-tracing pipelines and no inline ray queries, and goldberry-gpu offers no way to reach the native device and mix in
raw API calls. Adding it would mean a separate ray-tracing backend per API, each with a different acceleration-structure
model. On the shader side, DXC emits ray queries to SPIR-V, but SPIRV-Cross's MSL support for them is limited. GPUs
without ray-tracing hardware (integrated parts, older Macs) would still need a fallback. Tavern Card Game does not ask for this.

**Ray tracing in shaders: possible today, and worth documenting.** Goldberry already has compute pipelines with
read/write storage buffers and textures (GB-008), and storage buffers and textures readable from fragment shaders
(`RenderPass.bindFragmentStorageBuffers`/`Textures`). For small scenes, a shader can test every primitive directly from
a storage buffer with no BVH. Tavern Card Game's board is such a scene: about 60 cards as rounded rectangles (P-3's test, on the
GPU), the table plane, and a few props. Effects that would improve:
- soft shadows from an area light, with penumbrae that widen with a card's height;
- contact darkening under and between cards;
- reflections of nearby cards on foil and metal, which an environment cubemap cannot show.

Cost grows with pixels × primitives × samples, so such a pass is a quality-tier feature, typically at half resolution
and upsampled.

**What Goldberry could do for it:**
1. Fix GB-035 (P-0), so a compute pass can read the scene depth and sample textures. Until then the pass has to be a
   full-screen fragment pass.
2. Ship P-1 to P-3, so the CPU picker and a shader-side tracer share one ray and intersection convention.
3. Optionally, add a docs example: ray-traced shadows for a few hundred analytic primitives read from a storage buffer,
   in a fragment or compute pass.

---

## What stays in Tavern Card Game

- The game rules of picking: hand cards keep the hover on their slot.
- The particle emitters, the VFX library, the weather and row volumes.
- The board art and its layout, the light rig.
- The UI kit's sprites (`KitPlate`, `UiKit`), the cursors (`CursorSet`) and `MenuArt`: they read Tavern Card Game's own art set.
  The Goldberry primitives under them (nine-slice, sprite rectangles, picture cursors: GB-024, GB-026, GB-032, GB-033)
  are already fixed.
- The i18n, the `json` module and the audio cue map: game content, or outside a UI toolkit's scope.
