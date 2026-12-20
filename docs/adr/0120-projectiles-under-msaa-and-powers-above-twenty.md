# ADR 0120 — Projectiles under MSAA, and powers above 20 on the face

Status: Accepted (2026-10-09). Two bugs the owner reported after playing with the board art (ADR 0117 to 0119): "Order action is not showing (just animated black quads)", the animation that moves from card to card, and "the power is broken if it is augmented on card": a power above 20 showed as a disc.

## Context

**The black squares.** A sourced effect, an Order's damage from one unit to another for instance, flies a projectile ribbon from its source to its target ([ADR 0064](0064-m5-slice-4-ribbons-decals-lights-distortion.md)). `ribbon.frag` softens the ribbon across with `across = 1 - abs(v)` and gives it a white core with `pow(across, 8)`. Under MSAA (4× on Medium, ADR 0051) a pixel the strip only partly covers is shaded at its centre, which can lie outside the strip, where `v` runs past ±1. `across` turns negative, and `pow` of a negative is NaN on the GPU (`exp2(log2(x) · y)`). The NaN in the HDR scene went through the bloom's down and up chain, which turned it into black squares, or a black frame. Without MSAA a shaded pixel's centre is inside its triangle, so the existing GPU tests (one sample, or no sourced damage) never saw it. Two other shaders used `pow(x, 2.0)` on a value that can be negative (`card.frag`'s foil glint, `decal.frag`'s ring). That is undefined in SPIR-V, even where DXC happened to emit a square.

**The disc.** The face's number sheet holds the card database's digit sprites, 0 to 20 ([ADR 0053](0053-hover-names-zoom-and-card-marks.md)). A power above 20 had no cell: the shader drew nothing in the badge, and the label overlay painted the number on a dark disc over the card. The inspect view did the same on its portrait.

## Decision

1. **`ribbon.frag` holds `across` to 0..1** (`saturate`). `card.frag` and `decal.frag` square explicitly (`off * off`) instead of `pow(off, 2.0)`.
2. **A power from 21 to 999 is written on the face from the digit sheet**, the signs' digits in tavern's number font (ADR 0056):
   - `card.frag` gets the digit sheet's layer, a line height and the ten glyphs' boxes and aspects (`DigitSheet.uniforms`, 56 floats after the number sheet's 24; `DigitSheet.noUniforms` without one). `writtenPower` lays the digits side by side, centred on the power box, a line of `WRITTEN_POWER_LINE` = 1.0 of the box high, narrowed to the box's width, and draws them like a cell: white, or green or red by the power's tone.
   - `Marking.WRITTEN` = 999: the marks carry a power up to it, and the label overlay paints only above it.
   - `FaceComposer` writes such a power on the portrait in the number font, 0.6 of the badge box high and in its tint, so the inspect view needs no badge either (`InspectView.powerOnFace`). An armor above 20 is still painted by the views.

## Consequences

- A projectile flies from card to card under MSAA. `BoardRendererGpuTest.aProjectileFliesFromCardToCardWithoutBlackingTheSceneUnderMsaa` renders a sourced damage at 4× MSAA and counts black pixels. It failed with 130,722 of them on the old shader and passes with none.
- Offscreen, with the real faces, powers 19, 20, 21 (boosted), 35 and 120 (damaged) stand in the badge at about one size. The written digits are the number font's, close to the card database's but without their outline.
- Tests: `DigitSheetTest` (the uniforms), `BoardRendererGpuTest.aPowerAboveTheSheetsCellsIsWrittenFromTheDigitSheet` (35 lit only by the digit layer, in its tone), `MarkingTest` (25 on the face, 1000 not), `CardLabelsTest` (the overlay paints only past 999), `FaceComposerTest` (35 written in its tint).
