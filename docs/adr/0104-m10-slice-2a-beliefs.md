# ADR 0104 — M10 slice 2a: beliefs

Status: Accepted (M10, 2026-10-08). Slice 2 of the plan in [ADR 0103](0103-m10-plan-and-slice-1-the-search.md), split in two: 2a, the beliefs (this ADR); 2b, card classes, `answers`, the remaining Signature rules and Flaws, and Plans.

## Context

Game-flow 2.3 gives each Tier a belief about the player's deck: T1 the Home faction only, T2 the archetype inferred from cards seen, T3 the archetype plus exact card counting, T4 the exact list once the Dossier has it, T5 the exact list (the mirror). 2.4: "no Character reads the player's hand or deck order", and the belief over the player's hand is updated from every card seen. Three Flaws are beliefs: Stjepan "does not count cards", Shakeslock's "paranoia: his belief overweights cards the player does not hold", and Raymond Maarloeve's "belief assumes a consistent list; an off-archetype tech card beats it once".

Until now every sample kept the opponent's real remaining cards and only dealt them anew between hand and deck (ADR 0009's `Determinizer`). That is T5's belief, and every Character had it.

## Decision

### `ai.belief`

- `Archetype(faction, leader, cards)`: a deck a Character knows of. `Knowledge`: the decks it knows, by faction, and each faction's pool, every card of its decks once per copy, so a card most decks play weighs most.
- `Source`: `FACTION` (T1), `ARCHETYPE` (T2, T3), `REMEMBERED` (T4), `EXACT` (T5, and tier 1).
- `Belief(source, knowledge, remembered, counting, flaws)`, prepared once per search into a `Dealer` from what the searching player may know:
  - the faction is the opponent's leader ability's; a faction it knows no deck of is dealt as it is (`EXACT`);
  - the cards seen are the opponent's own starting cards on either side's rows, in either graveyard and banished;
  - `FACTION`: the faction's pool;
  - `ARCHETYPE`: the faction's decks that best explain the leader (1,000 points for the same leader ability) and the cards seen (one point per card the list holds, copy for copy); all of them alike when nothing tells them apart, each sample picking one;
  - `REMEMBERED`: the Dossier's list while the opponent plays its faction, the archetype otherwise;
  - counting takes one copy per card seen out of the pool (never to nothing).
- **Off-list cards.** When the archetype or remembered list does not hold every card seen, the share of the cards seen it does not hold comes from the faction's pool: a tech card makes room for others like it. `BeliefFlaw.CONSISTENT` (Raymond) never makes room.
- **The two other Flaws.** `PARANOID` (Shakeslock) deals a third of the unknown cards from the faction's golds the list does not hold. `NO_COUNTING` (Stjepan) keeps the cards seen in the pool.
- `Dealer.deal(count, rng)`: one pool picked at random, drawn without replacement while it lasts (then from all of it again), each card from the extra pool with its share's chance.

### Sampling

`Determinizer.sample(state, player, rng, dealer)`. With an exact dealer it is ADR 0009's sample. Otherwise the opponent's hidden cards (hand and deck, in instance order) each take a dealt card at that card's power and armor, and their deck is put in a random order. Everything read is public, so two states that differ only in hidden cards give the same sample (`DeterminizerTest`). `TreeSearch` prepares its dealer once per search and deals every iteration from it. `SearchAgent.Settings.belief` and `Persona.belief` carry it, `Belief.EXACT` by default, so tier 1, the plain tier 2 and a Persona without a belief play as before.

### `:roster`

- `StrengthTier.source()` and `counting()`: T1 the faction, counting; T2 the archetype, not counting ("inferred from cards seen"); T3 the archetype, counting; T4 the remembered list, counting; T5 exact.
- `Flaw.belief`: a file's `"belief": ["no-counting" | "paranoid" | "consistent"]`. Stjepan, Shakeslock and Raymond Maarloeve have theirs.
- `DeckPool.knowledge(catalog)`: the pool's 16 decks with the catalog's cards. `DeckPool.archetype(list, catalog)` turns the Dossier's `decklist` into one (empty if a card is missing).
- `CharacterProfile.belief(catalog, known)`: the Tier's source over the pool, the Dossier's list if the Character remembers lists (all four T4 do), and the Flaws' mistakes. The Seat's agent (`agent(engine, …)`) builds it with the engine's catalog. `persona()` alone still believes exactly, for the tests that read its filters.

In Classic every deck is a Predefined deck with its own leader ability, so from the first turn T3 and T4 believe in the exact list, T2 in the full list without what was played, and T1 in the faction's sixteen-deck mixture. Free play's builder decks and Modern's (M12) are where inference and the off-list share matter.

### Measurements

The same 800-iteration search (no noise, `λ` 0.5, depth 1) with a belief against itself believing exactly, on the roster's decks from both seats (a throwaway probe, not kept):

| Belief | Against | 64 matches | 256 matches |
|---|---|---|---|
| the faction's pool, counting | exact | 0.531 | 0.471 (−20 Elo) |
| the archetype, counting | exact | 0.641 | 0.521 (+15 Elo) |

Both are within the noise of 256 matches (±6 % at 95 %). The 64-match line's 0.641 was not: at 64 matches the interval is ±12 %, too wide to tell a lever from luck, and slice 4 needs more matches per comparison than slice 1's probes had. Knowing the opponent's cards exactly is worth about 20 Elo at this Budget. So the beliefs shape how a Character plays (what it plays around) more than how strong it is, and the Tiers' strength stays with the Budget.

### Checks

- `ai`: `BeliefTest` (exact; the faction's pool, with and without counting, Stjepan's flaw; the archetype by its leader, counting or not; the cards seen telling decks apart; an off-list card's share, Raymond's flaw; Shakeslock's threats; the remembered list and another faction's; an unknown faction), `DealerTest` (without replacement, the extra share, equally likely decks, a seed), `DeterminizerTest` (a belief's cards in the hidden places at their power, public and own cards real, no peeking).
- `roster`: `RosterTest` (the three belief Flaws; every Tier's source and counting, both factions' eight decks known; a Master reads the remembered list, and one who does not remember lists reads none), `CharacterFileTest` (`belief` read, an unknown word refused). `CharactersPlayTest` and the app's Character matches now play with their beliefs.

## Consequences

- A belief that deals cards the opponent does not hold lets the search answer threats that are not there, but the measurements say it costs little; slice 4's calibration measures it with the Budgets all the same.
- The opponent's cards that are known though hidden (a card returned to the hand, a revealed card) are dealt anew like the others; the host's tracker knows them, the agent does not yet.
- Barnabas-Basil Foulty's Flaw ("in Modern his belief ignores Off-faction cards") waits for Modern (M12).
