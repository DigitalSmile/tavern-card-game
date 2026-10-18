# ADR 0216 — Refactoring phase 5e: one owner for the GPU's resources, one growing buffer, one stream pass

Status: Accepted (2026-10-18). Part of phase 5 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0215](0215-refactoring-phase-5d-rules-and-cards-shared-logic.md).

## Context

ADR 0204 found the render module's GPU code copied in three ways:

- nine classes each kept a list of GPU resources (`own()` or `keep()`) and closed it in reverse;
- three grew a vertex buffer by powers of two;
- three streamed vertices through the same pipeline and the same prepare, upload and draw cycle.

Nothing drawn may change. The golden pictures are the check, and they are not rewritten.

## Decision

New in `render.gpu`:

- **`GpuOwner`** owns a pass's resources. `own(resource)` keeps one, `release(resource)` closes one now and drops it, and `close()` closes everything still owned in reverse order, each once, skipping what is already closed. After `close()` it can own again, which `MenuBackdrop` needs: the backdrop can be disposed and set up again. Its core is the package-private `Ownership<R>`. `GpuResource` is a sealed class that a test cannot fake, so `OwnershipTest` checks the close order on `Ownership` without a GPU.
- **`GrowableVertexBuffer`** keeps a buffer room for `count` elements. The room is the smallest power of two that holds them, and at least each user's own minimum:
  - the cards: 64;
  - the signs' props and digits: 32 each;
  - the ribbons: 256.

  A grown buffer is released, and the new one is owned after everything else, so close order and sizes are as before. It also remakes a buffer its owner has closed. Before, reuse after a close would have failed.
- **`VertexStreamPass`** is the sealed base of `DecalPass`, `RibbonPass` and `RowEffectPass`, which shared their pipeline (no culling, depth tested but not written, premultiplied blending) and their cycle. The pass's vertices are either fixed in size (decals, row effects) or growing (ribbons). Subclasses build their bytes and call `stream(count, data)`.

Users:

- `GpuOwner`: `BoardRenderer`, `SignPass`, `GroundPass`, `ParticlePass`, `PostChain`, `MenuBackdrop` and the three stream passes.
- `GrowableVertexBuffer`: the cards' instance buffer in `BoardRenderer`, `SignPass`'s props and digits, and `RibbonPass`.

Left as they are:

- `VideoSlots` and `FaceTextures` close a fixed texture-and-sampler pair by hand. `VideoSlots` closes its renderers first, which is not the reverse of creation, and an owner would change that.
- The per-board texture records of `GroundPass` and `MenuBackdrop` are cache entries closed one at a time.

The only difference between the copies was the ribbons' growth rule. It lacked the floor at one element, which matters only for a count of 0, and that never occurs. A test checks that both rules give the same room for counts of 1 and up.

Also: `Ribbons` clamps with `Math.clamp` (a JDK 25 spot fix of ADR 0204).

## Consequences

- 36 tests more in render (416 → 452):
  - `OwnershipTest` and `GrowableVertexBufferTest`, without a GPU;
  - `GpuOwnerGpuTest` and `VertexStreamPassGpuTest` on the GPU.
- The goldens are identical and the shaders unchanged.
- A new pass takes a `GpuOwner`, and a new streamed effect extends `VertexStreamPass`.
