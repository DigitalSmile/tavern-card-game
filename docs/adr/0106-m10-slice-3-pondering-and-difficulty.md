# ADR 0106 — M10 slice 3: pondering and difficulty

Status: Accepted (M10, 2026-10-08). Slice 3 of the plan in [ADR 0103](0103-m10-plan-and-slice-1-the-search.md).

## Context

Game-flow 2.2: "The search ponders during the opponent's turn and animations." 2.3: "A global difficulty setting scales iterations only (Story ×0.25, Normal ×1, Hard ×4). Profiles stay unchanged." Score's `D` (4.1) is the difficulty's too; `profile.record.Difficulty` has carried it since ADR 0100, always Normal. Since ADR 0103 every decision of the search starts a new tree, and the game's Characters keep to their time cap by the system clock.

Pondering only pays if what was thought is still there at the next decision, so the tree must follow the match between decisions.

## Decision

### The tree follows the match

- `ai.tree.Recall`: `NONE` (every decision a new tree), `TREE` (the tree follows the match), `PONDER` (it follows and grows while others are to act). `SearchAgent.Settings.recall`, `NONE` by default: batches, tests and the calibration give each decision its Budget's iterations and no more.
- `TreeSearch.Tree`: a root node with the round and the real state it stands for (`GameState.searchKey`, compared only for equality). `search(…, tree)` grows a kept tree. `advance(tree, before, action, after)` steps the root down the edge of the action played, keyed as the tree keys it (`ActionKey` with the acting player's view, so the opponent's played card by what it is). It gives up when the tree stood for another position, the action was never tried, or the round ended. `ponder(state, me, rng, stop, tree, cap)` runs iterations from a root where the opponent is to act until stopped or until the root has `cap` visits; the horizon counts from the player's turn before.
- `Agent` gets three default hooks: `watches()`, `observed(before, action, after)` and `ponder(state, me, stop)`. `SearchAgent` keeps its tree between decisions when it recalls, steps it down in `observed`, and when it ponders grows it up to `PONDER_CAP` (4) times its Budget's iterations. The three methods are synchronized: a pondering agent makes `observed` and `choose` wait until it stops.

### The host

- `MatchHost.apply` copies the state before an action only when a Character's agent watches, and tells each watching agent the action after it is applied, its own included.
- `MatchHost.pondering()`: while a player is to act, a watching Character's `Pondering(seat, sequence, think)` over a copy of the state. Whoever runs it stops it before the player's answer is submitted.

### The game

- `Opponent.OfCharacter` seats the Character with `Recall.PONDER` (`CharacterProfile.agent(…, recall)`, `Persona.agent(…, recall)`).
- `MatchSession` starts the pondering on a virtual thread whenever the human is prompted, and stops it (and waits, at most an iteration) before the human's action or concession is submitted. The Character therefore thinks while the human thinks and while the animations of its own move play out, since the human is prompted as soon as that move is applied.
- **Difficulty.** `Difficulty` gains its iteration factor (`STORY` 0.25, `NORMAL` 1, `HARD` 4) and its word. `Settings.difficulty`, stored in the Record as `difficulty` (a stored value that does not parse is Normal), is under Settings → Gameplay as Story / Normal / Hard (Сюжетная / Обычная / Высокая), and the page says that speed, difficulty and detail apply from the next match. `TavernApp.newMatch` gives the opponent `--think × difficulty` times its iterations, and the Classic Random game books the match at its difficulty (`ClassicBooking.book(…, difficulty)`), so Score's `D` is 0.5 at Story and 1.5 at Hard.

### Strength

Recall and pondering add iterations the calibration does not count, so a Character in the game plays a little above its calibrated Elo. Slice 1 measured that iterations beyond about 800 buy little, so the difference stays small for every Tier above T1. The difficulty is a deliberate move off the calibration; at Normal the Budgets are the calibrated ones.

### Checks

- `ai`: `RecallTest` (a kept tree grows decision by decision, the root steps down what was played, pondering grows the tree up to its cap and the opponent's reply leads into it), `SearchAgentTest` (a recalling agent still plays the same match from a seed; only a pondering agent thinks ahead).
- `host`: `MatchHostTest` (a watching Character hears every action, its own and the player's, and ponders while the player is to act; one that does not watch does neither).
- `app`: `MatchSessionTest` (the Character ponders while the human thinks and stops before their action), `FlowScreenTest` (the difficulty chosen and kept), `RecordSettingsStoreTest` (the difficulty's round trip, a broken value read as Normal), `RandomGameTest` (the difficulty booked with the Score). The Settings page was looked at offscreen at 1280 × 720: no overrun.
- `profile`: `ScoreTest` (the factors and words).

## Consequences

- A pondering Character in the game is no longer reproducible from its seed. The replay still is, since it records the actions, and so are saves.
- The Character's time cap now bounds a decision after pondering; how much pondering helps depends on how long the player thinks.
- Slice 4 calibrates with `Recall.NONE` and Normal.
