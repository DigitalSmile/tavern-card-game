# ADR 0052 — The blockout board: the light rig and shadows

Status: Accepted (M3, 2026-10-06). The plan's M3 item "blockout board, lighting and shadows" (section 11), unblocked by Goldberry build 7's sampled depth and depth-only passes (GB-009, ADR 0047).

## Context

The board was a play surface hanging in the dark. The cards were lit by one hard-coded direction (`0.5 + 0.6 × diffuse`) and nothing cast a shadow, so a lifted or dragged card did not read as above the board.

The design system gives the blockout board's light rig (2.3):

- a warm key light `#FFD9A8` at azimuth −35°, elevation 55°, which casts the shadows;
- a hemisphere fill, sky `#5B6B80` × 0.35, ground `#2A2018` × 0.2;
- a cool rim light `#8FB4FF` × 0.6 from behind.

It also asks for 2048² shadow maps with PCF (section 4), and a blockout board before the modelled faction boards (2.4). The HDR pipeline and tone mapping are not here yet.

## Decision

1. **`render.light.LightRig`**, the rig as data (`blockout()`).
   - Colours are pre-multiplied by their intensities, and the fill is scaled by an `exposure` (2.9) so the LDR picture keeps its brightness until tone mapping arrives. The key is 0.72.
   - `put` writes the rig in the order of the shaders' `Rig` struct (`lighting.hlsli`). The renderer adds the eye and the time, the shadow map's view-projection, and its parameters (texel, bias 0.0015, strength 0.8).
2. **One lighting function for every lit shader** (`lighting.hlsli`: `shade`): hemisphere ambient, key diffuse times the light that reaches the point, a specular glint, and a rim term at grazing angles. The card, play-surface and frame shaders include it.
   - Shaders now have includes, so `:render:compileShaders` and `ShaderManifestTest` hash a source followed by the files it includes, recursively. Editing an include makes the manifest stale.
3. **Shadows.**
   - `ShadowFrustum` fits an orthographic view along the key light around the board's box: the hands, piles and frame, from under the table to above a dragged card. `Mat4.orthographic` is new.
   - A depth-only pass draws the frame and the cards into a 2048² `D32_FLOAT` sampled depth texture. Cards are drawn without culling, since they are thin.
   - The play surface and the frame read it with a comparison sampler (`LESS_OR_EQUAL`) and 3 × 3 PCF (`shadow.hlsli`).
   - The cards cast shadows but do not receive them: their shader already samples the face array with its own sampler, and Goldberry binds one sampler for all of a shader's textures (**GB-018**, filed).
4. **The blockout frame** (`render.board.BlockoutMesh`): a table slab under the surface, wide enough for the piles and the hands, and four rails around the play surface, under the hand's height. These are flat-coloured boxes (36 bytes a vertex: position, normal, colour), drawn by `prop.vert`/`prop.frag`, lit and shadowed. The background is darker so the table reads.
5. **The renderer's frame**: copy pass (meshes once, the instances) → shadow pass (frame, then cards) → main pass (frame, surface, cards), multisampled as in ADR 0051.
6. The inspect hint moved to its own line at the bottom left. Under the wrapped prompt it was drawn over it (GB-016).

## Rejected

- **Blob shadows.** They are the design system's Low tier. Medium/High is a shadow map, and Goldberry now has everything a shadow map needs except GB-018.
- **Reading the shadow map in the card shader with `Load` and a manual comparison.** It would get round GB-018 in the game's code. The gap is filed, and the cards will receive shadows when the binding exists.
- **Modelling the blockout in Blender now.** Board authoring by Blender scripts and glTF is deferred until after the vertical slice (design system 2.4). Boxes from code are enough to judge lights and shadows on.

## Consequences

- A lifted, hovered or dragged card now shows its height by its shadow. The hand's shadows fall on the near rail and the table, and the opponent's hand's on the far rail.
- The golden pictures of ADR 0051 were rewritten for the lit board (`-Ptavern.golden.update`).
- Tests: `Mat4Test` (orthographic), `LightRigTest` (directions, colours, packing), `ShadowFrustumTest` (the box fills the map and the depth range, nearer the light is shallower, a light straight above), `BlockoutMeshTest` (every triangle faces its normal; the table under the piles and hands; the rails clear of the surface and under the hand), `BoardRendererGpuTest` (a card lifted over the board darkens the board beside it in its shadow; the goldens), `ShaderManifestTest` (includes hashed).
