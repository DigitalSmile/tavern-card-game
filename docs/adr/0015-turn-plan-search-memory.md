# ADR 0015: AI tier 1 samples once per turn and keeps its search memory for the turn

Status: Accepted (M2, 2026-10-04). Follows [ADR 0014](0014-engine-and-search-performance.md); amends [ADR 0009](0009-ai-tier-1.md) decision 2 ("one sample per decision").

## Context

After ADR 0014 the tier 1 mirror on the starter decks takes 59 ms per match. Over 100 such matches, follow-up decisions within a turn (an order after the card, the card's target, `EndTurn` against another order) made up 6,169 of 9,427 searches and 47% of all search nodes. Each one sampled the hidden information afresh (ADR 0009), so it searched a different world from scratch, even when the previous search had just explored the same position.

A time cap was rejected in ADR 0014 (batches must be reproducible).

## Decision

1. **One sample per turn.** `LookaheadAgent` draws one sampling seed per turn of the match (`GameState.turn()`). It samples every decision of that turn with `Determinizer.sample(state, me, Pcg32.seeded(turnSeed))`. The sample depends only on public information and the seed (ADR 0009). So after an action that drew no card and used no randomness, the new sample **is** the child position the previous search already reached. After a draw or a random effect it is a different, still consistent, world.
2. **`TurnSearch.Memory`** keeps the transposition table for the turn. Each entry records whether its whole subtree was searched (no budget cut-off below it, children included) and which search made it. A search uses its own entries as before. It takes an entry from an **earlier** search only if that entry is complete, so it never knows less than a fresh search would. Incomplete positions are searched again with the new search's budget. `TurnSearch.search(root, me)` without a memory behaves as before.
3. **`Settings.turnPlan`**, default `true`. With `false` the agent samples per decision, as in ADR 0009. That mode is kept for comparisons and tests.

## Results

- **Reuse:** over 100 starter mirror matches, 76% of follow-up decisions (4,626 of 6,109) are answered from memory without a single node. All search nodes: 3.13M → 2.65M.
- **Time:** the 1,000-match starter mirror went from 59.0 s to 52.3 s (−11%). The 10,000-match scripted mirror went from 107.0 s to 92.0 s (−14%). From the original 162.4 s, that is −43% over both ADRs.
- **Strength, head to head:** 8,000 matches per deck set, 4,000 per seat, turn plan against per-decision sampling:

  | Decks | Turn plan wins | Per-decision wins | Draws |
  |---|---|---|---|
  | starter | 3,864 | 3,919 | 217 |
  | scripted | 3,903 | 3,882 | 215 |
  | total | 7,767 (48.5%) | 7,801 (48.8%) | 432 |

  Equal within noise (one standard error is about 0.6 points).
- **Strength against tier 0** (starter, 1,000 per seat): 994 and 978 wins (992 and 978 before).
- **Mirror balance:** starter 548 / 433 / 19 (543 / 435 / 22 before); scripted 6,095 / 3,603 / 302 (6,097 / 3,604 / 299 before).

## Consequences

- Batch results differ from those recorded before this ADR; the numbers above are the new reference.
- Most of the remaining follow-up cost comes after a first search the budget cut short (24% of first searches hit the 1,500-action budget). A cheaper evaluation or a better move order would help there, not more caching.
- A tier 2 (MCTS) can use the same memory idea per determinization.
