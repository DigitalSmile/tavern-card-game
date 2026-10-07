# ADR 0094 — M8 slice 2: the match screen plays from its Seat's View

Status: Accepted (M8, 2026-10-07). Slice 2 of the plan in ADR 0093.

## Context

After slice 1 the game still ran its own `MatchSession` on the engine. Eleven classes of `app.match` read the real `GameState`, using about thirty of its methods: card definitions, zones and positions, numbers and statuses, the pending choice, round wins, passes, mulligans, scores and row effects. Among them were the projection to the scene, the HUD's status, the board input, the card picker, the graveyard browser, the inspect view, the log, the history strip and the presenter. `faceKeys` even walked every instance of the match, the opponent's deck included. The screen hid the opponent's hand by convention, not by construction.

A View of slice 1 holds facts (redacted events and identities). A screen needs more than events: when the opponent plays a card boosted in their hand, the event names the card, but its power was never shown to the human. The screen needs the table as it is after each step.

## Decision

### A snapshot in every View

`View` gets a fourth component, `Snapshot`: the table after the step as its viewer may know it, in the View's aliases.

- `Snapshot(phase, round, activePlayer, firstPlayer, result, players, cards, rows, question)`. `Player` holds round wins, passed, mulligans left, the deck size, the leader and stratagem aliases, the round scores, and the aliases of the hand, the rows, the graveyard, the banished cards and the command zone, in order. `Seen(side, zone, Optional<Card>)` describes a listed card. `Card(def, power, armor, statuses, charges, cooldown, timer, counter, vitality)` is present only when the viewer may see the card. `RowState` gives the row effects and their turns.
- A deck is a count. The chooser's options are listed wherever they are, also in a deck, with their cards. A placement question lists the card waiting for its row.
- `Question(player, kind, options, source, remaining, placement)` replaces `PendingChoice` for a viewer. The chooser sees every option. The others see the targets they can see, rows and yes/no, and no Create offers.
- Its reading methods follow `GameState`'s (`def`, `power`, `zoneOf`, `cards`, `zoneSize`, `leaderInstance`, `pendingChoice`, …), plus `has`, `knows`, `find` and `instances`. Asking a hidden card's numbers throws.
- `Snapshots.of(state, viewer, alias, visible)` builds one from the real state after the step. The `Redactor` passes its aliases and the `Tracker`'s visibility, which is the same as the state's at the step's end. `Snapshot.of(state, viewer)` uses the instance ids as aliases and the zones for visibility. It is meant for tests that set a state up by hand; the app's code never calls it (`ViewsOnlyTest`).
- The redactor makes Views only for the viewers it serves: a Seat with a player, or a watcher. The sim's Character-only batches therefore build no snapshots.

The leak test (`ViewLeakTest`) now compares the snapshots as well as the facts. Showing every hand card in a snapshot makes it fail.

### A Character's turn off the UI thread

`MatchHost.deliberation()` returns a `Deliberation(seat, sequence, search)` for the Character to act: a search over a copy of the state taken now, which may run on any thread. `decide(deliberation, action)` applies the answer if no step was applied since, and rejects a stale one. `step()` uses the same path synchronously.

### The app on the host

- `MatchSession` keeps its name and wraps a `MatchHost`. The human sits at the first Seat as a `PlayerOccupant` that keeps the host's `Prompt` until a click answers it. The AI is a `CharacterOccupant` at the second Seat. With `--autoplay` a Character sits at the first Seat too, and the screen still watches only the first Seat's View. View aliases are seeded from `SecureRandom`.
- Its API is `snapshot()`, `legalActions()` (the prompt's actions in aliases, empty unless the human is to act), `play(action)` (an Intent; a rejection throws `IllegalActionException` with the host's reason), `aiTurn()` and `answer(revision, action)` (the deliberation), `events()` (everything the human's Seat has seen), `replay()`, `deck()` (the human's own list) and `hash()` (for tests). `state()` is gone.
- `MatchProjection`, `RowWeather`, `MatchStatusBuilder`, `BoardInput`, `Picks`, `Browser`, `Inspector`, `EventLines` and `Presenter` read a `Snapshot`.
- `Presenter` finds where a card that left the table went from the step's events (`CardMoved`, `ShuffledIntoDeck`, `CardPutInDeck`, a mulligan's return). A card that went into a deck has a new alias and is no longer in the snapshot. The snapshot is only the fallback. A card's flavor and id come from the snapshot when the human knows the card; otherwise the effect is physical and has no per-card entry.
- `PlayHistory` prints a played card as the snapshot shows it, or from the catalog when the card is out of sight again.
- `faceKeys` makes ahead the backs, the human's hand, their own deck list and every card they can see. The opponent's other cards are composed when they show; the loading screen of ADR 0092 makes both starters ahead anyway.
- The app's clashing names from ADR 0086 are renamed. `match.input.Intent` becomes `ClickMeaning`, as planned. `match.view.Seat` becomes **`TableSide`**, not `Side`: `render.sign.Side` (near/far) is used next to it in `SignModel`.

`Identified` facts are not used by the app: the snapshot already says what the human knows. They remain for a client that keeps its own table from facts alone (a remote client, M13).

### Checks

- `ViewsOnlyTest`: no source of `:app` names `rules.state.GameState` or calls `Snapshot.of`.
- App tests: `MatchSessionTest` covers the human seeing only their Seat (the AI's hand unknown at every step, its draws hidden in the events), stale answers, and nothing legal while the AI is to act. The projection tests set a real state up by hand (`MatchFixture.vanillaState`, `playedState`) and read it through `Snapshot.of`.
- Host tests: `SnapshotTest`, plus `MatchHostTest` for a snapshot per Seat, a deliberation decided and a stale one dropped.
- A real run: `--autoplay --frames=1500 --capture` shows the match as before. The board, the opponent's backs, the log, the history strip and the scores all come from the human Seat's snapshot.

## Consequences

- The screen cannot show what the human may not know: it has no way to reach the real state. The host is the single place where hidden cards are decided.
- The UI thread still copies the state for each AI turn, as before, now inside the host.
- Next is slice 3: replay format 2 with the RuleSet, Concede as a host verdict, and the pause menu with Concede and Save and exit.
