# ADR 0113 — Expansion slice 3c: Way of the Witcher, Iron Judgment and Merchants of Ofir for Monsters, Skellige and Scoia'tael

Status: Accepted (2026-10-09). Follows [ADR 0112](0112-expansion-slice-3b-crimson-curse-and-thronebreaker.md) (slice 3b). The content decisions are mine (`tavern-decide-content`).

## Context

After slice 3b, seven later sets remain for the three expansion factions, about 235 cards. They are scripted in three batches, each by three faction agents in parallel worktrees, merged into one tree (the procedure of ADR 0112):

| Sub-slice | Sets |
|---|---|
| 3c (this ADR) | Way of the Witcher, Iron Judgment, Merchants of Ofir |
| 3d | Master Mirror, Price of Power |
| 3e | Uroboros, Cursed Toad, the last tokens, and `st-symbiosis` (its Symbiosis units are in Iron Judgment, Master Mirror and Cursed Toad) |

## Decision

### The cards (86 and 5 tokens, none deferred)

| Faction | Classes | Tokens |
|---|---|---|
| Monsters | `MonstersWayOfTheWitcherCards` (10), `MonstersIronJudgmentCards` (10), `MonstersMerchantsOfOfirCards` (9) | Rat |
| Skellige | `SkelligeWayOfTheWitcherCards` (10), `SkelligeIronJudgmentCards` (10), `SkelligeMerchantsOfOfirCards` (9) | Crow, Gigascorpion Decoction: Condense and Spread |
| Scoia'tael | `ScoiataelWayOfTheWitcherCards` (10), `ScoiataelIronJudgmentCards` (9), `ScoiataelMerchantsOfOfirCards` (9) | Saber-Tooth Tiger: Stealth |

The keyword helpers grew: `MonstersKeywords.thrive(builder, amount, triggered)`, `triggerThrive` and `DOMINANCE` (an `Order (Dominance)`), `ScoiataelKeywords.harmony(amount, builder)` (Harmony 2). Radeyah's faction stratagems now cover five factions: Urn of Shadows, Mask of Uroboros and Aen Seidhe Saber join the first two.

### Engine additions, additive, each with a rules test

- `Reaction.ARMOR_LOST` (appended): a board unit lost armor to damage or to `LoseArmor`, not to a reset; amount: the armor lost (Dracoturtle). `ArmorLostTest`.
- `CardScript.blocksBoosts(BoostBlock)`: while on the board and not Locked, the card keeps the board units its block names from being boosted; hand and deck boosts are never blocked; the resolver looks only when some script has a block (Dire Bear). `BoostBlockTest`.
- The script table's reaction masks are `long`s: the reactions had reached 28 of the 32 an `int` holds, and the next sets add more. The table refuses to build if the enums outgrow its masks. `ScriptTableTest.everyReactionHasItsOwnBitWhateverItsOrdinal`.

No `GameState` field: the golden replay's hash stays `e1c5b1353a3eeec5`.

### A known gap

Hybrid's "if a unit was destroyed this turn" is kept by the scripts: every Hybrid and Dol Dhu Lokke remember the last turn a unit died. A Hybrid created while neither is in the match misses a death earlier in that turn. The engine has no per-turn record of destroyed units; it gets one when a further card needs it.

### Interpretations

rules.md items 376–446, to verify against the client.

## Consequences

- 91 scripts more. Left for the expansion's slice 3: Master Mirror, Price of Power, Uroboros, Cursed Toad, about 145 cards, and `st-symbiosis`.
- Tests: the nine set test classes (`…WayOfTheWitcherCardsTest`, `…IronJudgmentCardsTest`, `…MerchantsOfOfirCardsTest` per faction), the three token tests, `ArmorLostTest`, `BoostBlockTest`, `ScriptTableTest`, `ScriptRegistryTest`, `NeutralMerchantsOfOfirCardsTest`, `DecksPlayTest`.
- Next: slice 3d, Master Mirror and Price of Power.
