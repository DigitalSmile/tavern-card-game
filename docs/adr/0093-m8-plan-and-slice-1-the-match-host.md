# ADR 0093 — M8 planned in five slices, and slice 1: the Match Host, Seats, Intents and Views

Status: Accepted (M8, 2026-10-07). Starts M8, "Engine boundary and the new shell" (ADR 0086, plan section 11). Slice 1 is the one ADR 0086 named: `:host` headless, with the sim running through it.

## Context

ADR 0086 put the Match Host / Seat / Intent / View boundary of game-flow section 8 first, because every later flow (Random game, Series, background Cups, multiplayer) starts a host with Seats. What existed:

- `Engine.apply(state, action)` validates and throws `IllegalActionException` with the state unchanged. An `Action` carries no player; it is always the active player's.
- Events "carry everything a view needs …, including hidden information (drawn card ids): hiding the opponent's cards is the view's job" (`Event`'s documentation). No view did that job: `MatchSession`, the console and the AI all read the full `GameState`.
- `BatchRunner` drove two `Agent`s directly on the state.

Three findings shaped slice 1:

1. **Instance ids leak hidden cards.** `GameState.create` numbers instances in deck-list order: player 0's cards are 0–24 in list order, player 1's 25–49. A View that names the other hand by instance ids tells which cards of a known list (the starters are public) are in it, and drawing instance 31 tells where it sat in the list. Hiding the card ids is not enough.
2. **A card's past follows its id.** If a card seen on the board is shuffled back into a deck, the same id drawn later says that card was on top. In the real game a returned card is anonymous once it is in the deck.
3. **`CardCreated` did not say where the card went.** `createInto` puts it in a hand, a deck or (for `playCreated`) banished before it is played, and the event had no zone. A redactor cannot know who may see the new card.

## Decision

### M8 in five slices

The owner delegated scope (`tavern-decide-content`). The boundary comes first and is headless; the screens move onto it next.

| Slice | What |
|---|---|
| 1 (this ADR) | `:host`: `MatchHost`, `Intent`, `Seat`, the Character and player occupants, the `Redactor` with aliases, the opening and step Views for both Seats and spectators. `CardCreated` gets its zone. `:sim` batches run through the host. The leak test. |
| 2 | The match screen plays from its Local Seat's View: a client-side table built from Views (and a View snapshot for the screen's start), the AI as a Character Seat, `MatchSession` replaced by a host with a Local occupant. The app's clashing names are renamed (`match.input.Intent` → `ClickMeaning`, `match.view.Seat` → `Side`). A test drives a match in the game and checks the screen never reads the real state. |
| 3 | Replay format 2 with the RuleSet. Concede as a host verdict (no rules action). The pause menu with Concede and Save and exit (exit only; saves arrive with the Record in M9). |
| 4 | The Flow controller (`app.flow` replaces `app.home.Page`) and the main menu: New game, Load, Settings, Quit. Free play moves under New game as the sandbox; the out-of-Run collection and deck list go away (ADR 0086, decided 1). Load is an empty list until M9. |
| 5 | The Settings screen: Gameplay and Video groups, Audio as levels without output. Settings stay in Java preferences until the Record exists (M9). M8's exit is checked. |

### Slice 1: what was built

**Module `:host`** (`api :rules, :ai`), three packages, as ADR 0086 named them:

- `host.seat`: `Seat` (`FIRST`, `SECOND`, the engine's players 0 and 1). `Occupant` is sealed: a `CharacterOccupant(Agent)` is run by the host on a copy of its state (the agent samples what its player may not know, as `LookaheadAgent` does with the `Determinizer`); a `PlayerOccupant` sees only its Seat's `View`s and is given a `Prompt` (the legal actions in its aliases) when it is to act. It answers at once or later through `MatchHost.submit`, as clicks and network frames will. `RandomPlayer` is tier 0 played from Views (`RandomAgent.pick`, the new state-free half of `choose`).
- `host.match`: `Intent(Seat, Action)`, the action in the Seat's aliases. `MatchHost` (built with `seat`, `watch`, `viewSeed`, `audit`, `verifyViews`) starts the match and sends the opening Views. `submit` rejects an Intent of the Seat not to act, one naming no current alias, or an illegal one (the engine's reason). The match is unchanged then. `step` runs a Character or prompts a player once; `run(limit)` steps until the match is over or a player answers later. The host records the replay in real ids. `Audit` is a trusted look at the real state after every step, for the sim's invariants and for tests, never for a Seat. One thread for now.
- `host.view`: `Viewer` (`FIRST`, `SECOND`, `SPECTATOR`), `View(viewer, sequence, facts)`, and `Fact`, sealed: `Happened(Event)` and `Identified(alias, cardId)`. `Redactor` is the one redaction point, built from `MatchSetup` and a secret seed. Package-private: `Aliases`, `Tracker`, `Place`.

**The redaction rules**:

| Rule | Why |
|---|---|
| Every instance id in a View is an alias drawn at random (`0 ..< 2^20`) from the host's own `Pcg32`, never the match's | Finding 1. The same alias for every viewer: it hides nothing from one that it shows another |
| A card that goes into a deck, and every card of a shuffled deck, gets a new alias after the event that moves it | Finding 2. The move itself is shown with the old alias, so a client can animate it |
| The card id is `View.HIDDEN` (−1) in `CardDrawn`, `CardCreated` and `CardTransformed` when the viewer may not see the card after the event | The other hand, any deck (also one's own: its order is unknown to its owner) |
| `PowerChanged`, `ArmorChanged`, `StatusChanged`, `PendingStatusChanged`, `AbilityTriggered`, counters, charges, cooldowns, timers, Vitality, infusions, categories, Doomed and memory events about a card the viewer may not see are left out | Numbers and triggers identify a card |
| A `CardMoved` into a deck has no index (`HIDDEN`) | The position of a card shuffled in |
| A `ChoiceRequested` shows the other viewers only the options they can see. The chooser is told every option's card (`Identified`), also cards in a deck. A `PlacementRequested` card is identified for its chooser. `CreateRequested` offers go to the chooser only | The chooser looks at them; nobody else does |
| `Identified(alias, cardId)` comes before the event that lets the viewer see the card. It comes again only when the viewer's knowledge changes (a transform) | Some events carry no card id: `MulliganSwapped`, a `CardMoved` from a deck to the graveyard |
| The opening identifies what is public from the start: leaders and stratagems | The command zone is public |

Visibility at an event is decided by the `Tracker`. It follows every instance's place (deck, hand or public), holder, card id and revealed flag from the events alone, because the engine returns all of an action's events after the state has moved on. A card is visible to a viewer when it is public, in the viewer's own hand, or revealed (`CardRevealed`) and not moved since. `Tracker.verify(state)` compares it with the real state; `verifyViews(true)` does that after every step, and every sim batch turns it on.

**`CardCreated(instanceId, cardId, player, zone)`**: finding 3. `createInto` passes its zone, `playCreated` `BANISHED`. The console's narrator now reads the zone from the event instead of the state after the action. `EffectResolver`'s `DECK_CHANGED` reaction still reads the state.

**`:sim`** runs every batch match on a `MatchHost`: `Contender` replaces the tier arguments (`random`/`0`, `lookahead`/`1` as Characters, `view` for a `RandomPlayer`). The view seed comes from the agent seeds, the audit runs the `InvariantChecker`, and `verifyViews` is on. A player that stops answering is a failure. `./gradlew :sim:batch --args='1000 1 scripted view random'`.

### Checks

- **Same play as before.** `3000 2026 scripted lookahead random` gives the same summary through the host as on the previous commit: 2,971 / 26 / 3, 222,173 actions, 7,042 rounds. The host does not change what Characters see or do.
- **No card is lost.** All 21 deck sets, 1,000 matches each with a View-played Seat against a Character, have no failures. The tracker agrees with the state after every action, every alias translates back, and every replay hash matches.
- **The leak test** (`ViewLeakTest`, M8's exit test). The first Seat plays the Northern Realms starter from its Views; the second keeps its hand and passes every round. The first Seat's Views and the spectator's must be identical, fact for fact, whether the second Seat holds the Nilfgaard starter, the same deck in reverse list order, or the Northern Realms cards in its place. Cards that act at the game's start are kept, because their creations change the deck's size, which is public. Twelve seeds. A spectator's Views are also identical when both Seats pass and both decks are swapped. Showing drawn card ids to everyone makes it fail. Aliases equal to instance ids are caught by `AliasesTest`, `RedactorTest` and `MatchHostTest`, which check that aliases are not ids, are not in list order, and are renewed.

## Consequences

- The host is the only place that turns events into what a player sees. A new `Event` type does not compile until `Redactor` says how to redact it: both switches are exhaustive over the sealed interface.
- A View client keeps its own table: aliases, card ids learned from `Identified`, and unknown aliases for cards drawn from a deck. Slice 2 builds that table for the match screen. `MatchProjection` reads the real state today and has to move onto it.
- The Character Seat still gets the real state, as ADR 0086 kept it. A Character on a dedicated host (M13) stays in the host process, so it is never sent anything.
- Aliases go up to 2^20, so a client keys cards by map, not by array index.
- Not in slice 1: a View snapshot for reconnecting or for a screen's start (slice 2), and spectator delay (M13).
