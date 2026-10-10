# ADR 0176 — The engine's hot spots under the search

Status: Accepted (2026-10-10). Follows the listener work of [ADR 0103](0103-m10-plan-and-slice-1-the-search.md). The rules are unchanged.

## Context

The calibration's games are search against search: thousands of state copies and playouts per decision, so the engine's per-event work multiplies. A JFR profile of a neutral-Profile probe (`i800,d2`, four decks) showed where that work goes:

- **`EffectResolver.listen`, 17.6% of the samples.** After every event it walks both hands, decks and graveyards whenever any script in the whole card pool hears that reaction from that zone. The infused cards make it worse: any infusion in the pool that reacts from a hand or a deck made every event walk them, whatever the reaction.
- **`GameState.zoneOf` and `Zone.values()`.** `zoneOf` called `Zone.values()`, which copies the enum's array on every call. The copies were 17% of all allocation, and `zoneOf` runs after almost every effect.
- **`EffectResolver.graces`, about 4–6%.** It walks both boards after every batch of events, even in matches without a Grace card.
- **`Engine.checkOrder`, about 2–3% with its strings.** `legalActions` and `hasUsableOrder` asked it about every board card, and it wrote an error message such as `"card 12 has no order"` for each card that couldn't act, only to throw the message away. `Board.cards` also boxed the ids into a new list on each of those calls.

## Decision

1. **Per match, what its cards' scripts do.** `EffectResolver.matchScripts` works out two things from the match's instances:
   - by zone, the reactions some card of the match hears from there (`ScriptTable.zoneReactions`, a mask of `ScriptTable.bit`s);
   - whether any card of the match has a Grace.

   `listen` skips a zone's scan when no card of the match hears the reaction there, and `graces` skips the board when no card has a Grace. The result is kept in the state's new `definitionsMemo`, tagged with the resolver's `ScriptTable`. Copies share it, so it is computed once for a search's copies. `addInstance` (spawned and created cards) and `setDef` (Transform, belief sampling) clear it. These are the only two places a definition changes.
2. **Infusions by reaction.** The resolver builds, per zone, the mask of reactions some infusion hears there (`infusionsHear`). A hand or deck is scanned for infused cards only after those reactions, not after every event.
3. **Enum arrays kept.** `GameState` keeps `Zone.values()` and `RowEffect.values()` in constants for `zoneOf`, `playedFrom` and the row effects.
4. **The order check without strings.** `Engine.orderRefusal` returns an `OrderRefusal` constant. Only `checkOrder`, the path of an action being refused, writes the message, and the wording is unchanged. `legalActions` and `hasUsableOrder` walk the rows directly instead of `Board.cards`. `legalActions` sizes its list for 32 actions.

## Consequences

- Benchmark: a two-thread probe (`i800,d2` mirror, `nr-control` and `mo-thrive`, 4 games each, seed 3), run three times alternately on the old and new jars:
  - before: 85.2, 85.4 and 84.7 s of CPU;
  - after: 72.4, 78.8 and 66.6 s, about 15% less. Another session's builds were running on the same machine, hence the spread.

  The games and their results are identical: the same probes, the same scores. Deck games, the dearest of the calibration, should be about 15% faster too.
- The remaining profile is broad. `listen`'s board walk, small list growth (`TurnEnd` per unit, the effect lists), `HashMap` lookups in `TreeSearch.select` and state copies are 1–5% each, with no single fix left in sight.
- A future way to change a definition must clear `definitionsMemo`, or reactions from the hand, deck or graveyard and Graces of the changed card could be missed. `MatchScriptsTest` fails when `setDef` does not clear it; this was checked by removing the clearing.
- Tests:
  - `MatchScriptsTest`: a card transformed into a listener from the hand is heard; a board card transformed into a Graced one reaches its Grace; a copy plays like the original;
  - `GameStateTest.theDefinitionsMemoIsSharedByACopyUntilADefinitionChanges`;
  - `ScriptTableTest.aCardsZoneReactionsAreAMaskOfBits`;
  - `OrderRefusalTest`: the messages are unchanged.

  The rules, cards, AI and sim suites pass, and a 3,000-game fuzzing batch (`:sim:batch 3000 7`) ran without failures.
