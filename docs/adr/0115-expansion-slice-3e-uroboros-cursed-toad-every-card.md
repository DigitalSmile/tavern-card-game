# ADR 0115 — Expansion slice 3e: Uroboros and Cursed Toad, every card scripted, `st-symbiosis`; slice 3 done

Status: Accepted (2026-10-09). Follows [ADR 0114](0114-expansion-slice-3d-master-mirror-and-price-of-power.md) (slice 3d). The content decisions are mine (`tavern-decide-content`).

## Context

The last of slice 3's batches (ADR 0113): the Uroboros and Cursed Toad sets of the three expansion factions, every token still unscripted, and `st-symbiosis`, the last of game-flow's archetype decks, whose Symbiosis units are spread over Iron Judgment, Master Mirror and Cursed Toad. Three faction agents worked in parallel worktrees; their work was merged into one tree.

## Decision

### The cards (71 and 10 tokens, none deferred): every card scripted

| Faction | Classes | Tokens |
|---|---|---|
| Monsters | `MonstersUroborosCards` (12), `MonstersCursedToadCards` (12) | Dagon: Risen, Call of the Depths |
| Skellige | `SkelligeUroborosCards` (12), `SkelligeCursedToadCards` (11) | Bjorn's Drakkar, Skellige Wolves, Tyr: Master of An Skellig |
| Scoia'tael | `ScoiataelUroborosCards` (12), `ScoiataelCursedToadCards` (12) | Lake Guardian: Dawn Aspect, Frog, Loc Feainn: Convergence, Dana Méadbh: Caretaker, Cargo |

With them every card of the dump's five factions and Neutral is scripted: `ScriptRegistryTest.theCoverageGateMarksScriptedCardsImplemented` now asserts that no pool card is left unimplemented (it asserted the opposite until now).

Keyword and helper growth: `MonstersKeywords.triggersThrive` (Sir Scratch-a-Lot), `thriveUnit`, `deathwishUnit`; `SkelligeKeywords.bloodthirstOrder`, `raidDamage` (Highland Warlord's bonus, used by every Raid card); `ScoiataelKeywords` with Infused Harmony and Symbiosis, Symbiosis on Nature units, the Chameleon's primary category, `PRIMARY_CATEGORIES`; `Scenarios.story`. Ten infusions (21–31: Harmony, Symbiosis, Elven Trick, Eudora; Cataclysm Wake, Long Cataclysm Wake, Drakkar Grapple, Sove's Prey; Worship, Slave Mark, Acid), renumbered at the merge. **The per-card infusion mask (`int`) is now full**: the next infusion makes it a `long` (a `GameState` change, with a new golden hash).

### Engine additions, additive, each with a rules test

- `Reaction.DAMAGED_BY_CARD`: damage from a card's ability took armor or power; amount packs the source and the damage. `DamagedByCardTest`.
- `Reaction.UNIT_TRANSFORMED`: a board card transformed. `UnitTransformedTest`.
- `Reaction.GRAVEYARD_CHANGED`: a card entered (+1) or left (−1) a graveyard. `GraveyardChangedTest`.
- `Reaction.UNIT_PLAYED_EARLY`: a unit's play is heard by every card before any hears `UNIT_PLAYED` (The Manor's Dark Secret: "boost it by 2 first"). The two agents' changes to the play reactions were merged into one. `UnitPlayedEarlyTest`.
- `EffectContext.hearAgain(…)` (Orchard Mantrap: "triggers Thrive an additional time") and `playFromGraveyard(target, player)` (Lara Dorren). `HearAgainTest`.

No `GameState` field: the golden replay's hash stays `e1c5b1353a3eeec5`.

### The deck: `st-symbiosis`

| Deck | Name (en / ru) | Leader | Plan | Cards · units · provisions |
|---|---|---|---|---|
| `st-symbiosis` | Roots of Brokilon / Корни Брокилона | Nature's Gift | `r1-cheap-long-r3` | 26 · 17 · 161/165 |

Bronze Symbiosis engines first (Dryad Enchantress, Hamadryad, Duén Canell Guardian, the Naiads), then Nature spells that each spawn Treants scaled by the Symbioses; Aucwenn turns the Naiads into Nature cards; Forest Protector and Fauve replay or fetch the spells; no Neutral card, so Devotion holds. The Habit "Nature spells only with a symbiosis engine down" leans on Symbiosis units first and Nature specials in Rounds 2 and 3. The pool holds all 40 of game-flow's Predefined decks, 8 per faction; `DeckPoolTest` checks every deck of game-flow's table is in it.

### Known gaps

- "The last unit played by your opponent" is approximated (the engine keeps no per-instance play record).
- Angus Bri Cri misses Deadeyes arriving by Summon, Seize, move or transform.
- `GRAVEYARD_CHANGED` misses a graveyard card shuffled into a deck and is not heard during the round's board clear.
- An infused-only Deathwish is not offered by Necromancer's Tome; `triggerDeathwish` does not fire infusions.
- The Aristocrat's Frost detection can misfire when both enemy rows have Frost of equal turns.
- Sea Serpents created mid-round and Svalblod miss what happened before they arrived.

### Tests made robust

`NeutralProgressCardsTest.alzur…` assumed Alzur's random 6-provision unit makes nothing; an Endrega Queen (now scripted) spawns Drones. It now checks the first card made and that no unit of the Spell's cost follows.

### Interpretations

rules.md items 511–577, to verify against the client.

## Consequences

- Slice 3 of the expansion is done: every Monsters, Skellige and Scoia'tael card is scripted (with the Neutral, Northern Realms and Nilfgaard cards of M2), and the deck pool is complete.
- Next in the expansion: slice 4, the 33 Characters (Tiers, decks, Values, Signature rules, Flaws, Memory keys), the Random game's faction filter offering them, the Masters and the grand master; then slice 5, the boards and effects.
- Tests: the six set test classes, the token tests, `ScoiataelKeywordsTest`, `InfusionsTest`, `DamagedByCardTest`, `UnitTransformedTest`, `GraveyardChangedTest`, `UnitPlayedEarlyTest`, `HearAgainTest`, `ScriptRegistryTest`, `NeutralProgressCardsTest`, `DeckPoolTest` (40), `RosterFilesTest`, `DecksPlayTest`.
