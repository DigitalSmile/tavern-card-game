# ADR 0195 — The deck builder at a reading size, with slightly larger cards

Status: Accepted (2026-10-11). Follows [ADR 0194](0194-larger-text-in-the-deck-and-the-description.md) and the grid by the window's size of [ADR 0191](0191-a-builder-grid-by-the-window-and-premium-previews.md).

## Context

The owner: "Make it even bigger, include the interface texts. Make the cards slightly bigger."

After ADR 0194 the deck panel and the description were larger, but the rest of the builder kept the toolkit's sizes:

- the filters' segments (13 px), their captions (11) and the search;
- the pager, the refusal line and the notes;
- Save and Cancel.

The grid's cards were 160 × 230 at 1080 and up. Each card stacked its name and its copies' pips on two lines under the face, so larger faces would have cost a row at 1920 × 1080.

## Decision

1. **The interface at a reading size** (on a window under 800 high, a step smaller):
   - the filters' segments at 15 px (13), their captions at 14, the search at 16;
   - the pager at 18 px, the refusal line and the notes at 17;
   - the builder's buttons at 18 px, 44 high (15, 36).
   - The bars are wider so the words fit (type 390, colour 250, provisions 280, power 220): at 1920 × 1080 the search and the four bars stand on one line.
2. **The deck and the description larger again:**
   - the deck panel at 20 px (16), its strips' names at 20 px in 46 px strips, its plates and cost discs at 17;
   - the leader's name at 27 px, its caption at 16;
   - the description 460 px wide (360) at 20 px, its name at 28 and its lines and keywords at 17.
3. **Slightly larger cards:**
   - faces of 168 × 241, 126 × 181 and 96 × 138 at the three sizes (from 160 × 230, 120 × 172 and 92 × 132);
   - each card's name at 16 px (13) with its pips **beside it on one line**, so the faces grow without costing a row.
   - The card's box is no wider than before (176, 134 and 104), so the column counts of ADR 0191 hold: 7 × 3 at 1920 × 1080.

## Consequences

- The builder reads at about the inspect view's scale, and its cards are about 5 % larger.
- A long card name is cut with an ellipsis sooner, beside its pips.
- On a window below 1464 wide the toolbar takes three lines.
- Pictured offscreen at 1920 × 1080, 1600 × 900 and 1280 × 720 without overruns; the build's page tests pass unchanged.
