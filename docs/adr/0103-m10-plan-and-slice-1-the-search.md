# ADR 0103 — M10 planned in five slices, and slice 1: the search

Status: Accepted (M10, 2026-10-08). Starts M10, "The search" (ADR 0086, plan section 11). M9 is done (ADR 0098–0102).

## Context

The plan's M10 line: determinized tree search with the Habit prior, Budgets, the time cap, pondering, the belief by Tier, and the remaining Flaws. Calibration round-robin in `:sim` (200 Matches per pair), Elo → Tier bands, card ratings per archetype, deck strength ratings for the Classic picker. Difficulty scaling. The Rating per Mode, and the Random game's roll by rating band.

Exit: each of the 24 Characters sits in its Tier's Elo band.

Game-flow 2.1 gives the selection rule, `score(a) = Q(a) + c · sqrt(ln N / n(a)) + λ · H(a) / (1 + n(a))`, with `H` the Habit score, `λ` the prior strength and `Q` the Character's evaluation plus Gaussian noise `σ`. 2.2 and 2.3 give the Budget fields and each Tier's starting values (iterations 150 / 800 / 4,000 / 15,000 / time cap only, `λ` 0.90 / 0.70 / 0.45 / 0.25 / 0, `σ` 3 / 1.5 / 0.5 / 0 / 0, a 1.5 s cap for T1–T3 and 3 s for T4–T5), the beliefs by Tier and the difficulty factor. 2.5 describes the calibration. Since ADR 0099 every Character has played tier 1's one-turn lookahead ("Budget 0") with what of its Profile tier 1 can express. The deck files' Habits were words (ADR 0098).

## Decision

### M10 in five slices

| Slice | What |
|---|---|
| 1 (this ADR) | The search: a determinized tree search with the Habit prior, Budgets with a time cap, the deck Habits as data, every Character seated on it with its Tier's Budget. |
| 2 | Beliefs and the remaining Profile: the opponent's unknown cards sampled by Tier (Home faction, archetype inferred, card counting, the Dossier's list, mirror), card classes (removal, engines) for `answers` and the waiting Signature rules and Flaws, Plans as round weights, the Dossier keys read by the search. |
| 3 | Thinking in the game: pondering during the opponent's turn and the animations, the difficulty setting (Story ×0.25, Normal ×1, Hard ×4) under Settings → Gameplay. |
| 4 | Calibration: the round-robin in `:sim` (alternating coin, fixed seeds, Classic decks), Elo by maximum likelihood, the Budgets tuned until each Character sits in its band, deck strength from a neutral Profile on every deck, card ratings per archetype; the results as data in `:roster`. The exit criterion is checked on those results. |
| 5 | Using the calibration: the Rating against each Character's calibrated Elo, the roll by rating band, deck strength in the Classic deck picker. M10 done. |

### Slice 1: the search

**`ai.tree`** — `TreeSearch`, one search per decision:

- **Iterations.** Each iteration deals the hidden cards anew (`Determinizer`, one sample per iteration) and walks the tree from the root. Edges are **`ActionKey`s**: an action with each card it names as its acting player sees it (definition, power, armor, statuses, side and zone, and on a row its place), and a card hidden from the actor (the other player's hand or deck) as its place alone. A node therefore gathers every sample in which its action was possible, and two identical cards are one edge. A child counts the samples in which it was available, and that count is the `N` of game-flow's rule (the information-set form of UCT).
- **Selection.** At a node whose actions all have children, the actor takes the highest `Q + c · sqrt(ln A / n) + λ · H / (1 + n)`, with `Q` from its own view and `c` 0.5. The opponent has no prior, since its Habits are not known. Otherwise the action without a child of the highest `H` (then in `Branching`'s order: card plays first) gets one: every action is tried once before any is tried twice, in the Habits' order. `Branching` prunes identical cards and row places as for tier 1. The searching player's Signature filter holds at each of its own nodes.
- **Horizon.** A line ends at the end of the round, or, while neither player has passed, at the searching player's turn after `depth` turns of the opponent. Every leaf of a round still being played then lies at the same point, after the opponent's replies, so their static values compare. A pass plays the rest of the round out. A new node's line is finished by **`Playout`**: a choice at random, the end of the turn after a card, and otherwise tier 1's `PassPolicy` with the strongest hand card as the turn's projection, or the hand card of the most points.
- **Value.** The `Evaluator`'s points with the Character's weights, plus `σ` times a standard normal number, squashed to `0..1` by `0.5 + 0.5 · tanh(v / 60)`: about a round's worth of points reaches 0.88. A won match is 1, a lost one 0.
- **Choice.** The root action of the most visits. With `risk`, among the actions within half of the most visits, the best `Q + 0.5 · risk · spread`: a risky Character takes the wilder line, a careful one the steadier.
- **`Budget(iterations, noise, prior, depth, timeCap)`**. `depth` is mine, not game-flow's: the opponent's turns a line looks past, or `Budget.ROUND` to play every line to the round's end. The measurements below show that iterations stop buying strength at a fixed horizon, and depth does not. The time cap binds only where a clock is given (the game). Batches, tests and the calibration count iterations, so a seed reproduces a search.

**`ai.habit`** — Habits as data. A `Habit(text, leans)` holds `Lean(move, card, rounds, weight)`s. A move is `play`, `order`, `leader`, `target-enemy`, `target-ally`, `pass`, or `efficient` (a unit's points per provision, ranked within the hand). The card test takes keywords and categories (any of each list), color and type. `Prior` gives `H(a) = clamp(0.5 + Σ weights of the leans that hold, 0, 1)` and reads only what the actor may know.

**`ai.agent`** — `SearchAgent(engine, seed, settings, clock)`: the mulligan keeps tier 1's `MulliganPolicy`, and every other decision is a search seeded from the agent's own PRNG. `Tier.SEARCH` (tier 2, `search`/`2`) is the plain search on `Budget.DEFAULT` (800 iterations, no noise, `λ` 0.5, depth 1), for `:sim` (`Contender.SEARCH`, `--args='200 1 roster search lookahead'`) and free play's third AI button, "Searches the game tree" / «Просчитывает дерево ходов».

**`ai.character.Persona`** gains the deck's `Prior` and an optional `Budget`. With a Budget the Character runs the search: its Values become the weights and the playouts' pass rules, its masks zero their terms, its Signature rules filter its nodes, and `risk` picks the root action. Without one it is tier 1, as in ADR 0099.

**`:roster`**:

- The deck files' Habits are objects with their words and leans (`HabitFile`; a plain string is still read, as a Habit in words only). `PredefinedDeck.habits()` is `List<Habit>`, and `prior()` is the search's. The leans, mine to write:

| Deck | Leans |
|---|---|
| both starters | "Highest points per provision first": efficient +0.5 |
| `nr-siege` | play cooldown +0.3, order cooldown +0.2; leader +0.2 |
| `nr-commandos` | play bronze Soldier +0.3; leader +0.2 |
| `nr-orders` | play zeal +0.3, order +0.2; target an enemy with order, cooldown, zeal or charge +0.3 |
| `nr-shields` | play shield +0.3; play heal or vitality +0.2 |
| `nr-control` | play a special +0.2; play a Mage or Spell +0.3 |
| `nr-knights` | play grace +0.4; leader +0.1 |
| `nr-uprising` | play bronze +0.2; play inspired or formation +0.2 |
| `ng-tactics` | play spying or disloyal +0.3 in Rounds 2–3, −0.2 in Round 1; play seize +0.3 |
| `ng-soldiers` | play a Soldier +0.4; play flanking or formation +0.2 |
| `ng-status` | play bleeding, poison or lock +0.3; leader +0.2 |
| `ng-lockup` | play lock +0.2, target an enemy engine +0.3; play deathblow or seize +0.2 |
| `ng-assimilate` | play create, assimilate or seize +0.3; leader −0.3 in Round 1 |
| `ng-control` | play spying or reveal +0.2 in Round 1; play a gold −0.3 in Rounds 1–2 |
| `ng-knights` | play exposed or grace +0.2; play a Knight +0.3 |

- `StrengthTier.budget()` holds each Tier's starting Budget: game-flow 2.3's iterations, `σ`, `λ` and caps, with depth 1 for T1–T2 and 2 for T3–T5. T5's "time cap only" is 60,000 iterations, the most 3 s allow, so that a batch without a clock still ends. `CharacterProfile.budget` is the Tier's unless the Character file's `budget` (`iterations`, `noise`, `prior`, `depth`) moves it, as the calibration will. `persona()` carries the Budget and the deck's prior. `agent(engine, seed, known, effort, clock)` is the game's: `effort` times the iterations, the time cap by `clock`.

**`app`** — `Opponent.OfCharacter` gains an `effort` (1 by default; `thinking(factor)` multiplies it), and its agents keep to their time cap by `System::nanoTime`. A dev option `--think=<factor>` scales every Character's iterations for one run. Tests and captures that play whole matches against Characters think less with it (`M9ExitTest` and `RandomGameMatchTest` run at 0.01), and slice 3's difficulty multiplies the same factor. The search already runs off the UI thread (ADR 0094).

**A faster engine.** A first profile spent a third of the search inside `EffectResolver.reactions`. After every event its zone loop walked each hand, deck, graveyard and command card of both players through two immutable-map lookups (`CardScript.reaction`), and it probed an immutable set for the infusions' zones. `ScriptTable` now keeps per-zone reaction masks (`reactsIn`, `heardIn`), so a zone that nobody reacts from is skipped and a card is one bit test, and the infusion zones are an `EnumSet`. An iteration went from about 36 µs to 30 µs. The starter random batch is unchanged by it: 5,095 / 4,600 / 305 at seed 1 before and after. STATUS's 5,091 / 4,605 / 304 was stale; HEAD already gave 5,095.

### Measurements

The roster's decks, a Northern Realms deck against a Nilfgaard one rotating with the pair, both seats each (64 matches a line: one standard error is about 6 %, so only a difference of about 12 % is clear; a throwaway probe, not kept):

| Search | Against | Score | Elo |
|---|---|---|---|
| 150 iterations, depth 1 | tier 1 | 0.516 | +11 |
| 800, depth 1 | tier 1 | 0.594 | +66 |
| 4,000, depth 1 | tier 1 | 0.578 | +55 |
| 4,000, depth 1 | 800, depth 1 | 0.500 | 0 |
| 800, depth 2 | 800, depth 1 | 0.672 | +124 |
| 800, round | 800, depth 1 | 0.625 | +89 |
| 4,000, depth 2 | 800, depth 1 | 0.688 | +137 |
| 4,000, round | 800, depth 1 | 0.656 | +112 |

`:sim:batch` with the plain search against tier 1 on the roster decks, 100 matches from each seat at seed 1: 68 / 29 / 3 as player 0 and 50 / 46 / 4 as player 1, so the search wins 118 of 200 (59 %), with no failures. An iteration costs about 30 µs at depth 1 and about 1.7 times that at depth 2; playing the round out costs about 3 times as much. A decision takes about 25 ms on 800 iterations, and a match has about 43 decisions per side.

### Checks

- `ai`: `PriorTest` (neutral, play and efficiency leans, sums clamped, rounds, targets, leader, pass), `CardTestTest`, `BudgetTest`, `ActionKeyTest` (identical cards, hidden cards, a unit's place), `TreeSearchTest` (the stronger unit, its own choice, passing ahead of a passed opponent, playing on to take the lead, the filter at every own node, a low budget following its Habits both ways, same seed same search, no peeking at hidden cards, the time cap by a clock, one action without a search), `SearchAgentTest` (beats random from either seat, same seed same play, a clock, the mulligan, a filter that leaves the pass, no action), `PersonaTest` (a Budget seats the search with the Values, masks, rules, prior and risk; a Character on the search plays a match within its rule), `TierTest`.
- `rules`: `ScriptTableTest` (the zone masks).
- `roster`: `HabitFileTest`, `DeckFileTest`, `DeckPoolTest` (every Habit leans, and every play or order lean names something its deck holds), `CharacterFileTest` (a Budget read over the Tier's, the Tiers' Budgets rising), `CharactersPlayTest` (all 24 on the search at 5 % effort, from both Seats, within their rules, replaying to the live hash).
- `sim`: `ContenderTest`. `app`: `MatchConfigTest` (effort), `GameOptionsTest` (`--think`, `--ai=2`), and the Character-playing tests at a lower effort.

## Consequences

- Strength stops growing with iterations at a fixed depth (4,000 against 800 is even), so game-flow's Budgets alone will not spread the Tiers 300 Elo apart. Slice 4's calibration has depth, noise and the prior to work with as well, and the iterations mostly set what a Tier costs.
- The calibration's cost decides its shape. At the starting Budgets a T4 side alone costs about 33 core-seconds a match (15,000 iterations at depth 2, 43 decisions), and a match of the 24 averages about 18, so 200 matches for each of the 276 pairs would take about 35 hours on this machine's eight cores. Slice 4 will tune on fewer matches per pair and run the full round-robin once.
- The search does not reuse its tree between decisions of one turn, and it does not ponder; slice 3 takes pondering up.
- Tier 1 stays: the sim's `lookahead`, `--ai=1` and free play's second button, and every Persona without a Budget.
