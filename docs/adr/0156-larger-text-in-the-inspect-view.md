# ADR 0156 — Larger text in the inspect view

Status: Accepted (2026-10-10). Amends [ADR 0050](0050-card-inspect-view.md) and [ADR 0079](0079-table-and-menus-polish.md). The owner asked: "Make text larger in card details panel".

## Context

The inspect view (a right click on a card) shows the card's face at 372 × 534 px beside its name, kind, categories, place, ability, keywords, effects and flavour. Apart from the 30 px name, the text was the toolkit's body size, about 14 px. That is small beside a face that size, and smaller than the hovered card's ability box since ADR 0152.

## Decision

1. **The text column is larger**: 21 px for the text and 22 px for the ability at 1920 wide, a 36 px name and an 18 px kind line, in a 600 px column (`#inspect-text`, was 520). The panel may be 1240 px wide (was 1100).
2. **It steps with the HUD's widths** (ADR 0137). At 1600 wide: 19/20 px, a 32 px name, a 520 px column, the face 330 × 474. At 1280 wide: 17/18 px, a 26 px name, a 450 px column, the face 260 × 373.
3. **The text scrolls** past the window's room (`.inspect-scroll`, at most 820, 700 and 560 px high), so a card with a long ability and many keywords keeps the panel inside a 720-pixel window.

## Consequences

- Offscreen GPU pictures of John Natalis at 1920 × 1080 and 1280 × 720 with the real faces: the text reads at a glance beside the face at both sizes.
- Tests: `InspectViewTest.aLongCardStaysInsideASmallWindowAndItsTextGrowsWithTheWindow` (fourteen keywords and a long ability: the panel inside 1280 × 720; the name's line at least 36 px at 1920 and a quarter taller than at 1280).
