# ADR 0187 — M12 slice 5a: the Deck builder's search pass and tech slots

Status: Accepted (2026-10-11). Part of slice 5 of the plan in [ADR 0180](0180-m12-plan-and-slice-1-the-modern-deck-rules.md), on the greedy pass of [ADR 0181](0181-m12-slice-2a-the-greedy-deck-builder.md) and the rebuilds between Series of [ADR 0185](0185-m12-slice-4a-stakes-and-the-pot.md).

## Context

Slice 5 of ADR 0180:

> The Deck builder's search pass and tech slots, in the background and seeded. A whole Modern Cup headless, game-flow scenarios 2 and 3 as tests, and the starting allowance checked against the Starter pool: M12's exit.

Game-flow 3.3 describes the Deck builder in three passes, after the greedy one:

> 2. **Search pass (T3 and up).** Propose one-card and two-card swaps. Test each candidate over 30–50 headless Matches against a gauntlet: the current decks of Characters in the same and adjacent Tiers. The Character plays with its own Profile at reduced Budget. A swap is kept only if the win rate rises by a set margin.
> 3. **Tech slots (T4).** Up to three cards are chosen against the `decklist` in the player's Dossier.
>
> - **Triggers.** A change in the Collection or the allowance, and the Lineup lock of a Cup.
> - **Execution.** Background threads at low priority; a new deck takes effect only between Series.
> - **Determinism.** Seeded from Run seed, Character id and Collection version, so a rebuild is reproducible and cacheable.

Game-flow 2.3 gives the candidates: T3 "Greedy + search, 20 candidates", T4 "Greedy + search, 60 candidates, tech slots".

Measured on the dev machine (8 cores): a headless Match between two Characters thinking with 20 iterations takes about 90 ms once warm. A T3's search (20 swaps and the deck, 30 Matches each) is about 630 Matches, roughly a minute of one core. A T4's is about 3 000 with its tech slots. That is too much for the page that begins the player's Series to wait on, but fine for background threads with a cache.

Slice 5 is split in two, like slices 2–4:

- **5a (this ADR)**: the search pass and the tech slots, in the background and seeded, used by a Modern Run.
- **5b**: M12's exit: a whole Modern Cup headless, scenarios 2 and 3 as tests, the starting allowance against the Starter pool.

## Decision

1. **`roster.build.search`**, a new package.
   - **`SearchSettings(matches, margin, iterations, gauntlet, tech)`**.
     - `STANDARD` is 30 Matches (game-flow's low end), a margin of 10 points of win rate (3 Matches in 30), 20 iterations, a gauntlet of six and twelve swaps per tech slot.
     - `OFF` searches nothing: every Tier keeps its greedy pass.
   - **`DeckBuilding`** gains `candidates()` (T3 20, T4 60, others 0) and `techSlots()` (T4 3).
2. **`SwapProposals`** proposes the swaps.
   - Out: a deck's least valued cards (8 for one-card swaps, 5 for two-card ones).
   - In: the stock's most valued spare copies (8 and 6). A spare copy is one the stock holds beyond the deck's, within the copy limits.
   - Every swap that keeps the deck legal under its `DeckRules` is ranked by the value it changes, **the least loss first**. The greedy pass already took the best value, so the swaps nearest to it are the choices its ratings were least sure of. Those are what the Matches are for.
3. **`Trials`**, a `Scorer`, plays the Matches. Every deck plays the same Matches:
   - Match `i` is against the gauntlet's opponent `i mod n`;
   - the deck sits in the first Seat for one round of opponents and in the second for the next;
   - the seed is the same for every deck, and so is the opponent's agent.

   Only the deck differs, so a swap's effect is not drowned in the luck of the draw.
   - Scoring: a win counts 1, a draw ½, a loss 0. A Match that breaks counts ½, so it moves no deck either way.
   - The Matches run on the given threads and add up in Match order, so the scores do not depend on which thread ends first.
4. **`Gauntlet`**:
   - Who: Characters of the same and adjacent Tiers, without the grand master, as many as the settings ask, drawn by the rebuild's seed.
   - Their decks: their **Predefined decks**, the Bound cores a Run never takes from them, rather than their rebuilt "current decks". With rebuilt decks, every rebuild would depend on every other Character's cards, and a Stake moving between two Characters would send the whole field searching again.
   - Everyone plays with their own Profile at the reduced Budget (20 iterations).
5. **`SearchPass.improve`**:
   - Each round plays the deck and its proposed swaps, and keeps the best swap only if its win rate is at least the deck's plus the margin.
   - Rounds go on from the deck kept, and never undo a swap: a card taken out does not come back, a card put in does not leave.
   - The search pass is one round of one- and two-card swaps.
   - The tech slots are up to three rounds of one-card swaps, played against a **`StandIn`** on the player's known list. The stand-in is a neutral Profile (game-flow 2.5's), on the archetype of the list's leader ability, at the reduced Budget. The player is nobody's Profile.
6. **`DeckSearch`**, the Deck builder in full:
   - **The passes**: the greedy pass, then the search pass for T3 and up, then the tech slots for a T4 given the player's list.
   - **Seeded**: a request (Character, the deck it builds around, the cards it builds from, its deck rules, the player's list) gets its seed from the Run's seed and those values. Only hashes that do not change between runs are used: strings, numbers, card ids. The cards it builds from stand for game-flow's "Collection version": they change exactly when its Collection or allowance does.
   - **Cached**: each request is built once. Asking again waits for the same build.
   - **In the background**: the builds that play Matches run on virtual threads. Their Matches run on a pool of daemon threads at the lowest priority, one fewer than the processors (`DeckSearch.background()`). A request that plays none (T1, T2, the search off) is built at once: the greedy pass takes milliseconds, and the hub never waits for it.
   - `deck` waits, `ready` tells whether it would, and `close` stops the Matches and fails whoever waits.
7. **In a Modern Run**:
   - `RunServices.search` holds the settings. The app plays `STANDARD`; tests pass `OFF` or a few Matches.
   - `RunSession` makes one `DeckSearch` for a Modern Run, from its seed, and closes it on `stop`.
   - `ModernSeries` and `ModernLineups` build the Characters' decks through it. A Lineup waits for its decks. The Characters' Series already run on background threads, so their wait costs the player nothing. The decks still follow from the Holdings when a Series begins (ADR 0185), so **a Cup plays the same from its seed whichever thread ends first**, search or not.
   - **The trigger is the request itself**: a Character's Collection or allowance changing, or a Cup's Lineups, makes a new request, and an old one is served from the cache.
   - **Tech slots in the player's Series**: `LineupSource.against(character, size, dossier)`. `ModernLineups` builds against the Dossier's `decklist` for a Tier with tech slots that remembers it (its `decklist` key). Every other Character's Lineup is the same as without the Dossier.
   - **`RunSession.opponentReady()`**: whether the next opponent's Lineup is built, and it starts building it if not. While it is not built, the Run hub says "Irina Renarde is building a deck for the Series…" (`HUB_BUILDING`, English and Russian), Play is disabled, and the hub looks again every half second.

## Consequences

- T3 and T4 Characters in a Modern Run play decks their Matches chose, not only their ratings. A T4 that knows the player's deck fits up to three cards against it. T1 and T2 play as before.
- A T3's rebuild costs about a minute of one core, a T4's several. They are spread over the background threads and done once per Collection.
- The Modern Random game still builds by the greedy pass at once: its page cannot wait for a search, and game-flow gives it "the greedy pass with the archetype's default taste".
- Tests:
  - `SwapTest`, `SwapProposalsTest` (legal, least loss first, singles and pairs, spare copies only), `SearchPassTest` (kept at the margin, not below, rounds never undoing a swap);
  - `TrialsTest` (the same scores whichever threads play; the same deck scores the same; a weaker deck scores less), `GauntletTest`;
  - `DeckSearchTest` (T1 and T2 unchanged; one swap at most for a T3, reproducible and built once; tech slots for a T4);
  - `ModernLineupsTest.withASearchTheDecksAreTheDeckBuildersAndAT4BuildsAgainstThePlayersKnownDeck`;
  - `RunSessionTest.aModernCupsCharactersSearchTheirDecksAndTheHubWaitsForTheNextOpponents`.
- Next: slice 5b, M12's exit.
