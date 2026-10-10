# ADR 0171 — Weak Characters play badly but never pass at random

Status: Accepted (2026-10-10). Changes the slip and blunder of [ADR 0107](0107-m10-slice-4-calibration.md); needs a new calibration run.

## Context

The owner's first Tournament game: otto-bamber (T2) "lost when he had enough cards to fight". The cause is ADR 0107's levers.

- To bring Characters down to their bands, the calibration made weak Characters play mostly at random. otto-bamber, whose `st-symbiosis` is the strongest deck (2008), sits at `slip 0.93, blunder 1`: 93% of his decisions are a random allowed action, and the rest the action his search values least.
- A random action can be a pass, and with a handful of cards in hand a pass is one choice in about eight. The worst action is often a pass too.
- So he gives a round away at once, with a full hand and behind.

A throwaway measurement of 40 games for each Character against Josta on Skellige's starter counted the passes made behind or level with four cards or more in hand:

| Character | Tier | slip / blunder | such passes |
|---|---|---|---|
| dodger | T1 | 0.93 / 1 | 54 |
| otto-bamber | T2 | 0.93 / 1 | 34 |
| zyvik | T2 | 0.84 / 1 | 10 |
| vaska | T2 | 0.90 / 0 | 7 |
| cedric | T3 | 0.11 / 0 | 0 |

That is a Character giving up, not a weak player playing.

## Decision

1. **When to pass is always the search's** (`SearchAgent.weaken`):
   - every decision outside the mulligan is searched;
   - when the search passes, the Character passes;
   - otherwise a slip plays a random allowed action other than a pass, and a blunder the action the search values least other than a pass;
   - with nothing but a pass allowed, it passes.
   Weak Characters still play badly (random cards, rows and targets, wasted Orders, the worst move), but they stop where their search would. Every decision now costs a search: a few dozen milliseconds at the lower rungs' 400 iterations.
2. **Two weaker rungs at the bottom of the Ladder:**
   - 30 iterations with noise 3, blundering;
   - 100 iterations with noise 2, blundering.
   The old bottom rung became stronger once its passes stopped being random, and a strong deck may need to sink further: otto-bamber on `st-symbiosis` now won 32 of the 40 games above, where Dodger won 8. These rungs also weaken the search's judgement of when to pass. Their Elos (−1600, −1530) are guesses that the tuning measures around.
3. **A new calibration run.** The installed Budgets and `calibration.json` (2026-10-10) were measured with the old levers. They stay in place until the run replaces them, so the game's Characters are stronger than their Tiers meanwhile.
   - The owner runs a fresh calibration from a bundle of this commit: a new unzip, `calibrate.cmd` with no options. The 2026-10-10 `run` folder must not be put back: its games were played with the old levers.
   - If a Character stays outside its band even on the lowest rung (likeliest otto-bamber), the fix is content, not levers: rebalance its deck with `bench`, or give it another deck.

## Consequences

- The same measurement after the change: no T1–T3 Character in it passes behind or level with four or more cards. Velerad (T4, `slip 0.11`) still does 15 times in 40 games: his own search's passes, as before, such as a pass in round 2 after taking round 1.
- `M10ExitTest` still passes, but on the old measurements until the new run is installed.
- Tests:
  - `SearchAgentTest.whenToPassIsAlwaysTheSearchs`: the search's pass stands through a slip or a blunder; a slip plays a random action other than a pass, a blunder the worst, otherwise the search's action;
  - `SearchAgentTest.aWeakAgentNeverGivesARoundAwayWhileItsSearchPlaysOn`;
  - `aSlipIsARandomActionItsRulesAllow`: every allowed action but the pass.
