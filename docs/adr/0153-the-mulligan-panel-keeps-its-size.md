# ADR 0153 — The mulligan panel keeps its size

Status: Accepted (2026-10-10). Amends [ADR 0151](0151-the-mulligan-reads-out-its-cards.md). The owner said: "If text in mulling is longer, the dialog jumps".

## Context

ADR 0151 put a pane beside the picker's cards that reads out the card under the pointer, in a scroll view capped by `max-height`. A card with a short text made the pane, and with it the panel, shorter than one with a long text. The panel is centred on the scrim, so every move from one card to another could move its top and its buttons.

## Decision

The pane's scroll view has a fixed height (`.pick-read-scroll`: 600, 560 and 440 px at the three widths, the caps of ADR 0151), not a cap. The pane's width was already fixed, and the cards do not change while the pointer moves, so the panel keeps its size and place whichever card it reads. A short text leaves room under it; a long one scrolls as before.

## Consequences

- Tests: `PickViewTest.thePanelKeepsItsSizeWhicheverCardItReads` (a card with no ability and one with a long name, a long ability and twelve keywords: the panel at the same place and size). It fails with the caps of ADR 0151.
