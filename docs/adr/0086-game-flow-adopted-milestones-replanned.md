# ADR 0086 — Game flow v0.5 adopted: the milestones after M7 replanned

Status: Accepted (2026-10-07). The owner asked to make the docs consistent with game-flow; the plan (v1.0), game-flow (v0.5.1), the design system (v0.7), the README and `rules.md` now follow it. The questions this ADR asked were not answered; the defaults under "Decided" apply. Replaces the plan's M8–M10 (plan section 11) with the milestones below; M0, M3 and M5 keep their open items.

## Context

The owner wrote [game-flow.md](../game-flow.md) v0.5: Classic and Modern Modes, 57 Characters with AI Profiles, a pool of 40 Predefined decks, Runs of Cups of Series with Stakes, a Pot and a growing Provision allowance, a Random game, multiplayer with an embedded or dedicated host, a Load screen with Saves and Records, and Settings. It names six deltas to the plan. The biggest are multiplayer and the Match Host / Seat / Intent / View boundary from the first milestone.

### What the code has today

| Area | Today | Against game-flow |
|---|---|---|
| Rules | `Engine.apply(state, Action)` validates and throws `IllegalActionException` with the state unchanged. Seeded `Pcg32`, `GameState.copy()` and `hash()`. `Replay(seed, decks, actions)` in a text format (`tavern-replay 1`), RuleSet not stored. | The validation step of an Intent exists already. An `Action` carries no player (it is always the active player's), so an Intent is `(Seat, Action)`. No View: events are not redacted per player. |
| Deck validation | `DeckValidator(RuleSet)`: faction (leader's or Neutral), size, units, provisions ≤ `RuleSet.baseProvisions()` (150) + leader, copies, coverage gate. | No per-entrant allowance (the RuleSet is shared), no `off-faction` values, no Predefined-deck check. Devotion = "no Neutral card". It also has to fail on Off-faction cards. "Your faction" text has not been checked against a Home faction. |
| AI (`:ai`) | Tier 0 random, tier 1 `LookaheadAgent` (one-turn `TurnSearch`, 1,500 applied actions, `Weights`, `PassPolicy`, `MulliganPolicy`). The agent gets the real state and hides it itself (`Determinizer`). | No MCTS, prior, Habits, Signature rules, Flaws, time cap or Profiles. Tier 1 is game-flow's "Budget 0" case. |
| Player data (`:profile`) | `profile.json`: starter, collection, saved decks, free-play decks. Settings live in Java preferences (language, card style, premium). | No Record (ladders, Dossiers, finished Runs, replays), no Run store, no save of a match in progress. In game-flow a Collection exists only inside a Run, and Settings go into the Record. |
| Screens (`:app`) | `home.Page` (sealed) is the flow: main menu with Play, Decks, Collection, Free play, languages, Exit. The match menu has no Concede and no Save and exit. There is no settings screen. | Main menu becomes New game / Load / Settings / Quit, with a Flow controller over 7.1's map. |
| Content | Every Neutral, Northern Realms and Nilfgaard card is scripted (557 collectible). Two starter decks exist in Java (`StarterDecks`). The sim has about 20 demo deck pairs. All data is JSON (no KDL). | 16 Predefined decks and 24 Characters for the first release, as data. The rest waits on Monsters, Skellige and Scoia'tael. |
| Network | None (only the grabber's HTTP). | Transport, lobby, `tavern-host`. |

### Naming clashes

These names already mean something else in the code:

- `app.match.input.Intent` is "what a click means".
- `app.match.view.Seat` is PLAYER/OPPONENT.
- The `:profile` module is the player's data, while a game-flow Profile is a Character's AI data.

### Problems found in game-flow.md itself

All five are fixed in game-flow v0.5.1 and plan v1.0 (see "Decided").

1. **Masters cannot run in the first release.** It needs 16 entrants at T3–T4, so 15 Characters, and Northern Realms plus Nilfgaard have 13 (NR 6, NG 7). It also needs four factions for its Lineups. The grand master is unlocked by winning a Masters preset, so he is unreachable in the first release too.
2. **Scenario 3 has two inconsistencies.** It continues scenario 2's Tavern Cup (T1–T2), but Vimme Vivaldi is T3 and Scoia'tael. Its custom Cup also has Lineups of three decks, which needs three Home factions.
3. **"The player's rating band" is undefined.** 7.4's roll draws within one Tier of it, and the result updates it. The only rating game-flow defines is the multiplayer one.
4. **Version reference.** The header names plan v0.8; the plan is v0.9.
5. **Scope conflict.** The plan's section 1 still lists multiplayer and the turn timer as out of scope.

The counts check out: Tier counts 10/18/18/10/1 = 57, first release 24, and the Pot examples (6 → 4/1/1, 8 → 5/2/1, 16 → 10/4/2).

## Decision

### Names and modules

| game-flow term | Where |
|---|---|
| Match Host, Seat, Intent, View | New module `:host`: package `host.match` (MatchHost, escrow later), `host.seat` (Seat, the Local / Character / Remote adapters), `host.view` (View, the event redaction per Seat and for spectators). The app's clashing types are renamed: `Intent` → `ClickMeaning`, `match.view.Seat` → `Side`. |
| Profile, Character, deck pool, Starter pool | New module `:roster`: `roster.profile`, `roster.character`, `roster.deck` (Predefined decks with id, Plan, Habits). Data is JSON resources, as everywhere else in the repo. |
| Search with Profiles | `:ai`: new `ai.mcts` (the search with the Habit prior, noise, time cap and pondering) and `ai.profile` (Values → evaluation terms, Signature filters, Flaws). Tier 1 stays as Budget 0. |
| Run, Cup, Series, Bracket, Reward service, Score | New module `:tournament` (the plan's `:meta`): `tournament.series`, `tournament.cup`, `tournament.reward`, `tournament.score`. |
| Record store, Run store, Dossiers | `:profile` grows into the Record: `profile.record` (ladders, finished Runs, replays), `profile.dossier`, `profile.run`. Settings move from Java preferences into the Record, imported once. |
| Transport, lobby, `tavern-host` | New module `:net` (frames, TLS, lobby protocol) and an application `tavern-host` (headless, same jars). |
| Flow controller | `app.flow` replaces `app.home.Page`. |

### Milestones

Each milestone is planned in slices in its first ADR, as M5–M7 were.

| Milestone | Content | Exit |
|---|---|---|
| **M8 — Engine boundary and the new shell** | `:host` in-process: `MatchHost` applies `Intent(Seat, Action)`, rejects illegal ones, emits one redacted View per Seat plus a spectator View, writes the replay. Character Seats run in the host on its state through the `Determinizer`, as today. The match screen plays from its Local Seat's View instead of `GameState`. Flow controller and main menu: New game, Load, Settings, Quit. Free play moves under New game as a sandbox; the out-of-Run collection and deck list go away. Settings screen (Gameplay and Video groups, Audio as levels without output). Pause menu with Concede and Save and exit. Replay format 2 stores the RuleSet. | `:sim` batches run through `MatchHost` and replay to the same hashes. A match in the game sees only its Seat's View (a test proves that no View leaks the other hand or deck order). |
| **M9 — Characters and the Classic Random game** | `:roster` with the 16 Northern Realms and Nilfgaard Predefined decks (the two starters plus 14 archetype decks, authored by me per `tavern-decide-content`) and the 24 first-release Characters. A Character Seat on tier 1 with Values mapped to `Weights`, Signature rules as action filters, and the Flaws that tier 1 can express. Score (4.1). The Record with ladders and Dossiers (recorded and read). New game → Random game in Classic, with roll (by the Tier filter until M10), reroll and adjust. An unfinished match is saved as seed + decks + Intents and resumed by replay, shown under Load. | A new player plays a Classic Random game against any of the 24, Score is booked, the Dossier is kept, and a match quit halfway resumes. |
| **M10 — The search (was M9)** | Determinized MCTS with `score(a)` of 2.1, Budgets, the time cap, pondering, the belief by Tier, and the remaining Flaws. Calibration round-robin in `:sim` (200 Matches per pair), Elo → Tier bands, card ratings per archetype, deck strength ratings for the Classic picker. Difficulty scaling. The single-player Rating per Mode, and the Random game's roll by rating band. | Each of the 24 Characters sits in its Tier's Elo band. |
| **M11 — Classic Tournament** | `:tournament`: the Series controller (Bo1/3/5, Conquest, Lineups, Bans), Brackets (knockout seeded by Elo, league), the Tournament Controller running other Series on headless hosts in background threads, Cup bonus. Run store, Run hub, Cup result, next Cup, end of Run. Load's Saves tab. Presets Tavern Cup and High Stakes, and custom Cups. | A Run of two Classic Cups is played, saved and resumed at the Run hub and inside a Match. |
| **M12 — Modern** | Rules: the Home faction for "your faction" text and Devotion, the `off-faction` values in the validator, a per-entrant provision limit. Starter pool, Conscripts, Bound and Unbound, Collections in the Run, Stakes and the Pot in escrow, allowance growth, deck repair flags. The Deck builder (AI): greedy pass, search pass, tech slots, seeded and in the background. The Modern Random game. | Game-flow scenarios 2 and 3 run as tests, and a whole Modern Cup runs headless. Starting allowance checked against the Starter pool (game-flow open point 2). |
| **M13 — Multiplayer** | `:net`: length-prefixed frames over TCP with optional TLS, Remote Seat, lobby with code or address, identity, no-shows, reconnect within 120 s with a View snapshot, spectators. Embedded and dedicated `tavern-host`. Turn, mulligan and deck-building timers (a rules change). Rule sets `open` and `run`, Characters as entrants, the multiplayer rating with `E`. | Game-flow scenarios 4 and 5 run between two clients on one machine and on a `tavern-host`. |
| **M14 — Records, replays and expansion (continuous)** | Records tab, replay viewer with pause and step, replay export. Monsters, Skellige and Scoia'tael: scripts, boards, their 24 Predefined decks and 33 Characters. Then Masters and the grand master, once four factions are released. Packaging. | — |

The first slice is M8 slice 1: `:host` headless (MatchHost, Intent, Seat, View redaction) with the sim running through it. It touches no screen, and it proves the boundary before the match screen moves onto Views.

### Why this order

- The boundary comes first (game-flow delta 6). Every later flow (Random game, Series, background Cups, multiplayer) is "start a MatchHost with Seats". Building flows on today's `MatchSession` would mean building them twice.
- Classic before Modern. Classic needs no rules change and no Deck builder, and it is the fair format for calibrating the search (2.5).
- The search before the Tournament. Cups seed by calibrated Elo, and knockout seeding needs it.
- Multiplayer last. It needs every earlier layer, and only the transport and the lobby are new by then (game-flow section 8).

### Changes to the documents

Done in this ADR:

- The plan went to v1.0. Section 1: multiplayer and the turn timer moved into scope. Section 3: a note on Modern's deck rules and the timers. Section 4: `:host`, `:roster`, `:tournament`, `:net` and `tavern-host` added, `:meta` replaced, `:profile` grown into the Record; the data flow goes through Match Host, Seat, Intent and View. Section 4.3 and sections 6, 7 and 9 were shortened to point to game-flow. Section 11: M8–M10 replaced with M8–M14 above. Sections 12 and 13 got new risks and game-flow's open points.
- Game-flow went to v0.5.1: the header names plan v1.0 and design system v0.7, and the decisions below are applied. Its starter decks now name the house lists of ADR 0013, which plan v0.9 had already adopted.
- The design system went to v0.7: screens, pause menu and Settings follow game-flow.
- The README names game-flow and the planned modules; `rules.md` lists the planned rule changes.

## Decided

The owner did not answer the questions this ADR asked, so these defaults apply. They are open to change.

1. **Today's player data outside a Run.** Free play stays as a sandbox and development mode under New game: any decks, AI and seed; no Score, no Dossier (game-flow 7.7). The out-of-Run collection and deck list go away when the M8 shell lands; decks then live in Runs, Random games and lobbies.
2. **Masters in the first release.** Masters and the grand master are hidden until four factions are released. The first release offers the Tavern Cup, High Stakes and custom Cups.
3. **The single-player rating.** One Elo per Mode (Classic, Modern) in the Record, updated after every Match against a calibrated Character. The rating band is the Tier whose Elo band (game-flow 2.5) contains it. A new player starts at 900, in the T1 band. It arrives with calibration in M10; until then the Random game rolls by the Tier filter.
4. **Game-flow's own inconsistencies** are fixed by me: scenario 3 stays in the Tavern Cup, with Irina Renarde (`ng-tactics`, T2) instead of Vimme Vivaldi, and its custom Cup uses Lineups of two decks without Bans; the header's version references are corrected.

## Consequences

- STATUS "Next" points to M8 slice 1 instead of the plan's old M8.
- Content authoring (16 decks and 24 Profiles first) is mine to decide and record per slice. It is game-flow's open point 1.
- Turning the match screen into a pure View client is the riskiest step. `MatchProjection` already builds a per-viewer table, but from the full `GameState`. M8 has to split that dependency.
