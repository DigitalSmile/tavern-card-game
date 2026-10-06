# ADR 0054 — The number sheet reads exactly: flat marks, explicit gradients, gutters

Status: Accepted (M3, 2026-10-06). Owner's report of 2026-10-06: "The number of power is flickering on some cards". It fixes ADR 0053.

## Context

The card shader draws a card's power and armor from the number sheet (ADR 0053). Three defects made some digits flicker or vanish:

1. **Interpolated marks.** The marks went from the vertex to the fragment shader as ordinary, perspective-interpolated floats: `power + 1000 × tone`, and `armor + 1000` when shielded. An interpolated constant can arrive as 4.9999997. The cell lookup did `fmod(number, columns)` on it. With 5 columns, every power that is a multiple of 5 (5, 10, 15, 20) then landed in column ~5 of the row above: the empty strip right of the grid. Which pixels were hit changed as cards moved and settled, so the digit flickered or was gone. In a seed-7 capture the second hand card's power 5 was missing. The new GPU test found 118 of 165 pixels of a power 5 reading the wrong cell.
2. **Mip level from a branch.** The digit was sampled after a per-pixel early return (outside its box), where implicit derivatives are undefined in SPIR-V and HLSL.
3. **No gutters.** Cells touched their neighbours, so small or tilted cards, which read coarse mip levels, blended the neighbouring digits in: faint ghost digits beside the real one.

## Decision

1. The card's per-instance varyings (`tint`, `params`, `faces`) are `nointerpolation`, and the shader rounds the packed numbers. `cellOf` computes the row from the rounded number and the column as the remainder, never by `fmod` on a fraction.
2. `main` takes the face's gradients (`ddx`, `ddy`) before any branch. The digit lookups are `SampleGrad` with them, scaled from the face box to the cell, everywhere, and masked outside the box.
3. **Gutters.**
   - The armor's shield icon moves to a third layer of its own (`FaceKey.armorIcon`, `FaceRequest.ArmorIcon`). That leaves the power and armor layers room for a gutter around every cell.
   - `FaceComposer.Grid.widestGutter` picks the column count whose narrowest gutter is widest. For the real sheet that is 4 columns by 6 rows, with 8 × 6 px gutters.
   - `NumberSheet` carries the stride and the gutter, and `cellOf` gives a cell's inside.
   - The shader caps the gradients so the filter's footprint stays within the gutter, so a coarse mip level never reaches a neighbour.

## Consequences

- A far or grazing digit uses at most mip level ~2.5 (a 6-texel gutter): a little sharper than trilinear would make it, and never mixed with other digits.
- Tests:
  - `BoardRendererGpuTest.thePackedNumbersReadTheirOwnCellWhereverTheCardIs`: a sheet whose only blue texels are the inside of the expected cell, with power 4 and 5 and shielded armor 8 (the boundary numbers of the 4-column grid), at sub-pixel offsets and on a lifted, grazing card. Every pixel in the box must read blue. It fails on the ADR 0053 shaders and passes now.
  - `NumberSheetTest`: gutters and the inside of a cell. `FaceComposerTest`: the widest-gutter layout, clear gutters, the icon alone on its layer. `FaceKeyTest`, `FaceCacheTest`: the icon layer.
- Checked on the GPU: the seed-7 capture shows the power 5 that was missing.
