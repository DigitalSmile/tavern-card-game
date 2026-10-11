# ADR 0196 — The deck's count plates: the caption over the number

Status: Accepted (2026-10-11). Follows the larger deck panel of [ADR 0195](0195-the-deck-builder-at-a-reading-size.md).

## Context

The owner: "The counters in the right panel are overflowing now."

ADR 0195 set the deck's three count plates at 17 px. Each plate held its caption and its count on one line: "Cards 11 / 40", "Units 5 / 13", "Provisions 163 / 165". Three of them did not fit the 430 px panel, and in Russian ("Провизия 163 из 165") even less. The offscreen overflow check did not catch it, because the plates shrank and cut their text rather than overrunning their row.

## Decision

1. **A plate is two lines:** a small caption (14 px, 12 on a short window) over its number (20 px bold, 16). The three plates share the panel's width equally (`flex-basis: 0`, `min-width: 0`). A plate outside the rules has a red rim and a red number.
2. **The texts:**
   - `BUILDER_CARDS`, `BUILDER_UNITS` and `BUILDER_PROVISIONS` are the captions alone (Cards, Units, Provisions).
   - A new `BUILDER_STAT_VALUE` is the number: `11 / 40`, in Russian `11 из 40`.
   - The ids `builder-cards`, `builder-units` and `builder-provisions` name the numbers.

## Consequences

- The counts fit at every window size and in both languages, and read larger than before.
- `FlowScreenTest` reads the provisions as `n / m`. `TournamentFlowTest` already read them by their end, ` / limit`.
- Pictured offscreen at 1920 × 1080, 1600 × 900 and 1280 × 720, in English and Russian.
