# ADR 0183 — M12 slice 3a: Collections in a Modern Run, headless

Status: Accepted (2026-10-11). Part of slice 3 of the plan in [ADR 0180](0180-m12-plan-and-slice-1-the-modern-deck-rules.md), on the Deck builder of [ADR 0181](0181-m12-slice-2a-the-greedy-deck-builder.md) and [ADR 0182](0182-m12-slice-2b-the-modern-random-game.md). Amended by [ADR 0231](0231-m13-slice-4b-the-run-rule-set.md): the Holdings of a multiplayer `run` hold its people, and a Run checks that its own hold the player.

## Context

Slice 3 of ADR 0180:

> Collections in a Modern Run: the Starter pool, the player's starting deck built under `S − 20`, Bound and Unbound cards, Conscripts, the Characters' Collections and allowances by Tier, allowance growth, the Mode and Modern rules on the Tournament's setup.

Game-flow's glossary and 4.3 define the Starter pool ("the cards of the starter decks of every released faction"), Conscripts ("a free 4-provision bronze from the Starter pool that fills a hole in a person's deck"), and Bound cards ("a Conscript, any card available as a Conscript, or a card of a Character's Predefined deck"). Other Collection cards are Unbound.

- 4.3, Collections: a person's starting deck is their Collection; a Character starts with its Predefined deck (Bound) and its Unbound pool.
- 4.4, the allowance: a person and a T1 start at `S − 20`, a T2 at `S − 12`, a T3 at `S − 5`, a T4 at `S`, a T5 at the player's. Every Series won adds 2, a Cup won 4 more, up to `S + 10`. It never falls.
- 7.3: "Modern, first Cup of a Run: the player builds the starting deck from the Starter pool … With a Lineup of several decks, each deck is checked against the Collection on its own, so decks may share cards." Character Lineups in Modern: "the same decks as Bound cores on loan for the Cup, each rebuilt by the Deck builder with the Character's Unbound cards".
- 7.3, persistence: "A Run is seed + Mode + rules + Cups played + current Bracket, Lineups and Pot + every entrant's Collection, decks and allowance."

That is a model and a set of pages. Like slice 2, slice 3 is split in two:

- **3a (this ADR)**: the headless model in `:roster` and `:tournament`. A whole Modern Cup plays through `RunSession`, saves and reads back.
- **3b**: the pages. The Mode and the Modern rules on the Tournament's setup, the starting-deck builder on the Starter pool, the Collection and allowance in the Run hub.

## Decision

1. **`roster.build.StarterPool`**: the main cards of the pool's starter decks, 94 cards.
   - Each card is held as many times as a deck may hold it (`stock(rules)`).
   - Leader abilities and stratagems are not Collection cards. A person picks any, as a Character keeps its own. Game-flow never names them among a Collection's cards, and a Collection without a leader ability could build no deck.
   - **Conscripts** are its bronzes of exactly 4 provisions: 37 cards, 28 of them units. `isConscript` marks the cards that are Bound for a person.
2. **The Deck builder around another deck**:
   - `CharacterDecks.deck(character, archetype, stock, rules)` builds around a Lineup deck's leader ability and stratagem. It uses that deck's ratings and taste at the Character's `μ`.
   - `ModernDecks.player(archetype, stock, rules)` suggests a person's deck from any stock, here the Starter pool. Every leader ability makes a legal starting deck from the Starter pool at `S − 20` under all three `off-faction` values.
3. **`PredefinedDeck.withList`, `DeckPool.archetype(leader)`**:
   - A deck built in a Run is the Predefined deck it is built around, holding another list. It keeps that deck's id, faction, names, Plan and Habits, and its leader ability.
   - A person's deck is named by the archetype deck of its leader ability. Every leader ability has one (game-flow 5); a starter shares its leader with an archetype deck.
   - The Series, the Bans, the Dossier's records (by list) and the screens therefore work on built decks unchanged.
4. **`tournament.collection`**, a new package:
   - `CardCollection(bound, unbound)`:
     - a person's starts as their starting decks: per card, the most copies any of them holds, Conscript cards Bound;
     - a Character's is its Predefined deck Bound and its Unbound pool;
     - `missing(list)` tells the copies a deck lacks.
   - `AllowanceRules`: game-flow 4.4's numbers from `S`: the starts, `grown(allowance, seriesWon, cupWon)`.
   - `Holding(collection, allowance)` and `Holdings(rules, entrants)`, the Run's world:
     - the player from the start;
     - a Character from the first Cup it enters, with its Collection and its Tier's allowance (T5: the player's);
     - `allowance(entrant, bracket)` is the allowance with the Cup's gains so far;
     - `afterCup(bracket)` keeps them once the Cup is over.
   - `DeckCheck`: a person's deck is legal under the Cup's `off-faction` value at their allowance (`DeckProblem.Illegal`), and within their Collection (`DeckProblem.NotOwned`).
5. **Within a Cup the Holdings stand as they were at its start**:
   - The Characters' Lineups for the Cup are fixed by them. They are built once per Cup (`ModernLineups`), and the Cup's Series replay from its seed whatever order the background threads finish in.
   - The allowance an entrant gains in a Series counts at once in `Run.allowance`, and joins the Holdings when the Cup is finished.
   - Rebuilds between the Series of one Cup come with slice 4, together with the Stakes that move cards between Series.
6. **`tournament.lineup.ModernLineups`**, a `LineupSource`. `CharacterLineups` is the other.
   - Each deck of the Character's Classic Lineup is rebuilt from its own cards and the Character's Unbound cards, under the Cup's `off-faction` value and the Character's allowance.
   - A deck the Deck builder cannot make stays as it is ("a Character never drops below its Predefined deck"), as does every deck of a Tier that does not build (T1).
   - `SeriesPlayer` and `PlayerSeries` take any `LineupSource`. `SeriesPlayer.withLineups` gives the controller the Cup's.
7. **The Run**:
   - `Run.holdings` is present exactly in a Modern Run (`Run.modern(seed, holdings)`).
   - `CurrentCup.offFaction` is a Classic Cup's `none`, or a Modern Cup's value.
   - `RunSession.enter(rules, offFaction, lineup)`, in a Modern Run:
     - takes up the field's new Characters;
     - checks each deck of the player's Lineup on its own and refuses the Lineup when a deck has a problem (`problems(deck, offFaction)` tells them);
     - plays the Characters' Series on `ModernLineups`.
   - A saved Match goes on from the Series' own decks, no longer from the pool's.
8. **The Run file, schema 2** (schema 1 still reads):
   - `modern` holds the allowance numbers and each entrant's allowance, Bound and Unbound cards;
   - a Cup's `offFaction` is written when it is not `none`;
   - a built deck is written with its list (`{"deck": "nr-siege", "leader": …, "stratagem": …, "cards": […]}`), while a pool deck stays its id.
9. **The coverage guard** (`Coverage.uncovered`, game-flow 4.3):
   - The Starter pool and the 56 Characters' derived pools leave 857 scripted, ownable cards uncovered (943 outside the Starter pool alone). A Predefined deck's cards do not count: they are Bound.
   - The full-coverage test is disabled until the T5 Character's backstop, with the grand master (expansion slice 4b), as ADR 0181 foresaw.

**The floor of Conscripts.** A deck of Conscripts is legal for every leader ability under `free`. Under `none` or `limited` a faction's own Conscripts are too few for a whole deck: Nilfgaard has five and Neutral two, so seven cards at two copies each. Conscripts there can only fill holes. The repair is slice 4. Its floor under `none` and `limited` is decided there, and recorded as an open point until then.

## Consequences

- A Modern Run can be created, enter Cups and play them headless: the player on decks from their Collection, the Characters on decks rebuilt from theirs, allowances growing Cup by Cup, saved and read back. Nothing in the app starts one yet; slice 3b adds the pages.
- Tests:
  - `StarterPoolTest`: the starter decks' main cards, the Conscripts, a deck of Conscripts under `free`, every leader's legal starting deck at `S − 20`;
  - `DeckPoolTest`: every leader's archetype, `withList`;
  - `CharacterDecksTest`: another archetype rebuilt legally within its stock;
  - `CoverageTest`;
  - `AllowanceRulesTest`, `CardCollectionTest`, `HoldingsTest`, `DeckCheckTest`, `ModernLineupsTest`;
  - `RunTest.aModernRunHoldsItsEntrantsAndTheirAllowancesGrowAtTheCupsEnd`;
  - `RunCodecTest`: a Modern Run read back with its built decks, a schema 1 file;
  - `RunSessionTest.aModernRunPlaysACupOnTheEntrantsCollectionsAndGrowsTheirAllowances`.
- Next: slice 3b, the Modern Run's pages.
