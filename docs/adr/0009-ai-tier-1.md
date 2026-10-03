# ADR 0009: AI tier 1: one-turn lookahead over a sampled state, rule-based pass and mulligan

Status: Accepted (M2, 2026-10-03). Implements plan section 7, tier 1. Decision 2 amended by [ADR 0015](0015-turn-plan-search-memory.md): one sample per turn, not per decision.

## Context

M2's exit criterion is 10,000 AI-vs-AI matches without invariant violations, with AI tiers 0 and 1. Until now only tier 0 existed (`RandomAgent` in `:sim`). M3 needs a tier 1 opponent on the 3D board, and tier 2 (MCTS) will use tier 1 for rollouts. The plan's description is: "One-turn lookahead: enumerate action sequences for the turn, score by point swing, engine value, card advantage; rule-based pass and mulligan logic", with hidden information sampled, not read, and branching kept under control.

A turn in this engine is several actions: orders and the leader ability, one card, the answers to its choices, more orders, `EndTurn`. Choices can also belong to the other player in the middle of a turn (a Deathwish of theirs).

## Decision

1. **Module `:ai`** (plan section 4), depending on `:rules` only. `Agent` and `RandomAgent` move there from `:sim` (package `ai.agent`). `Tier` names the tiers (`RANDOM` = 0, `LOOKAHEAD` = 1) and creates their agents. Packages: `agent`, `search`, `eval`, `policy`, `sampling`.

2. **Sampling (`Determinizer`).** Before every search the agent works on a copy of the state that hides what it can't know. Its own deck is put in random order. The opponent's hand and deck are pooled and dealt again, keeping both sizes. The match PRNG is replaced (new `GameState.setRng`), so random effects can't foresee the real outcome. Zones are sorted by instance id before shuffling, so the sample depends only on public information and the agent's seed. Tier 1 knows the opponent's remaining cards (hand ∪ deck), but not which of them are in hand. One sample per decision.

3. **Search (`TurnSearch`).** The search is depth-first over `Engine.legalActions` on state copies. A line ends when the opponent gets a free decision, when the round or match ends, or after `Pass`. Choices of the opponent inside the turn are min nodes. Positions are cached by state hash, so orders used in either order are searched once. The search returns two lines: the best that **plays on** and the best that **passes**. It does not compare them: card advantage makes passing look best in any single turn. The budget is 1,500 applied actions per decision (`TurnSearch.DEFAULT_BUDGET`). Past it, positions are evaluated as they stand, but every action of the searched state is still tried once.

4. **Branching (`Branching`).** Identical hand cards (same definition, power, armor, statuses) are tried once. Units are tried at the left end, the middle and the right end of each row. Search order: card plays, choices, orders, leader, `EndTurn`, `Pass`, so a search cut short has seen the card plays.

5. **Evaluation (`Evaluator`, `Weights`)**, in board points, from the searching player's view:
   - A finished match is ±1,000,000.
   - A line that ended the round is worth 60 per round win gained, plus card advantage.
   - Otherwise: score difference, plus 8 per card of hand advantage, plus engine value. Engine value counts armor 0.5, Shield 3, Vitality/Bleeding ±1 per point, and 0.5 per usable Order or leader charge (a cooldown order counts as one charge; Locked units' charges don't count).
   - The charge weight has to stay below what an order typically does. At 2 the AI never spent charges, and order-heavy Northern Realms lost 70% of mirror matches; at 0.5 it uses them.

6. **Pass rule (`PassPolicy`)**, asked while passing is legal, with the margin the best play-on line reaches this turn:
   - Nothing to play: pass.
   - The opponent has passed:
     - ahead: pass;
     - play if this turn takes the lead, or if losing the round loses the match;
     - else chase a gap of at most 8 with 2+ cards, otherwise pass.
   - The opponent has no cards and I'm ahead: pass.
   - The opponent is one round from the match, or this is the last round: never pass with cards.
   - Ahead by 15 or more: pass.
   - Up a round and more than 20 behind after this turn: pass to save cards.
   - Otherwise play.

7. **Mulligan rule (`MulliganPolicy`).**
   - Keep value = provision + 0.25 × power, minus 2 if another copy is in hand.
   - The replacement value is the average base value of the deck cards that aren't blacklisted. The agent knows its own deck list, but not the deck's order.
   - It mulligans the lowest keep value while that is more than 0.5 below the replacement value.

8. **Batches and console.**
   - `BatchRunner` takes a tier per player (`[matches] [seed] [decks] [tier0] [tier1]`).
   - Matches run in parallel (`IntStream.parallel`). Seeds are drawn up front and the reports are aggregated in match order, so a batch's summary depends only on its arguments.
   - The console opponent is tier 1 by default; `--ai random` gives tier 0.

## Consequences

- Results (scripted demo decks, Northern Realms = player 0, Nilfgaard = player 1). See STATUS for the current numbers:
  - **M2 exit criterion:** two 10,000-match tier-1 mirrors (seeds 1 and 2026) had 0 failures. Northern Realms won 61–62%, Nilfgaard 35–36%, and about 3% were draws.
  - Tier 1 against random (1,000 matches each): 989 wins as player 0 and 944 as player 1, 0 failures.
  - Random against random (10,000 matches): Northern Realms wins 55%, so part of the mirror's lean is the decks. Vanilla mirror: about even (503 vs. 445 in 1,000).
- Speed: about 12 ms per scripted tier-1 mirror match on 8 cores (10,000 matches in 2 minutes).
- The weights and thresholds are first guesses, checked only against random play and the mirror. Tuning against the original's behaviour belongs to M8 (opponent roster) and M9 (tier 2).
- Known limits:
  - The search doesn't model the opponent's next turn, so it doesn't protect units from removal.
  - It uses one determinization per decision.
  - Leader charges are valued like order charges, so leaders are used early.
  - Placement is pruned to three positions per row.
- Tier 2 (M9) can reuse `Determinizer`, `Evaluator` and `TurnSearch` as its rollout policy.
