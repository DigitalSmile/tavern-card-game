# ADR 0126 — The leader's flare leaves its card readable

Status: Accepted (2026-10-09). Amends [ADR 0067](0067-m5-slice-5a-depth-of-field-and-screen-impulses.md). The owner reported: "when using leader card, the animation on the card becomes neon".

## Context

The LEADER class effect (ADR 0067) put three things on the leader's own card for its whole second: a gold flash at full strength, a glow of the flavor's colour over the whole face at full strength, and the flare's point light (gold × 0.9) half a world unit above it. Played through the match screen on the GPU, the card washed out into a glowing gold slab, its art gone, for about a second: the centre of a mid-tone card measured about 2.4 times as bright as at rest from the first frame to the end. That is the neon.

## Decision

The flare stays on the table around the slot (the light's reach of 3 world units, the ring and the motes, the vignette pulse and the colour split); the card itself only flashes at its rim and glows faintly. `EffectLibrary`'s LEADER now plays its flash at `LEADER_FLASH` 0.2 for 0.3 s, its glow at `LEADER_GLOW` 0.15, and its light at `LEADER_LIGHT` 0.3 of gold, hung `LEADER_LIFT` 1 world unit above the slot. The cards' own leader entries (Stockpile, Imperial Formation) are unchanged: rings, dust, a shake and a sweep.

## Consequences

- Measured on a mid-tone card: the first 0.1 s flash about 1.7–2 times as bright, then at most 1.5 times, settling back over the second (was 2.4 times throughout).
- Tests: `BoardRendererGpuTest.aLeadersAbilityLeavesItsCardReadable` (fails on the old values: 199 against 83 at 0.05 s), `EffectLibraryTest.aLeadersAbilityFlaresPulsesTheVignetteAndSplitsTheColours` (the card's tracks at most 0.3, the light at most half of gold and at least 0.9 above).
- Seen offscreen with the GPU and the owner's art: the leader card's rim flashes gold, its face stays readable under the motes.
