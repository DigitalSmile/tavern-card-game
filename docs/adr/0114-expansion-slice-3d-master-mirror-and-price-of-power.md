# ADR 0114 — Expansion slice 3d: Master Mirror and Price of Power for Monsters, Skellige and Scoia'tael

Status: Accepted (2026-10-09). Follows [ADR 0113](0113-expansion-slice-3c-witchers-iron-judgment-ofir.md) (slice 3c). The content decisions are mine (`tavern-decide-content`).

## Context

The second of slice 3's three batches (ADR 0113): the Master Mirror and Price of Power sets of the three expansion factions, scripted by three faction agents in parallel worktrees and merged into one tree.

## Decision

### The cards (66 and 14 tokens, none deferred)

| Faction | Classes | Tokens |
|---|---|---|
| Monsters | `MonstersMasterMirrorCards` (10), `MonstersPriceOfPowerCards` (12) | Auberon: Invader, Auberon: Conqueror, Red Riders: Precision, Spread and Charge, Gernichora |
| Skellige | `SkelligeMasterMirrorCards` (10), `SkelligePriceOfPowerCards` (12) | Harald: Warmonger, Harald the Cripple |
| Scoia'tael | `ScoiataelMasterMirrorCards` (10), `ScoiataelPriceOfPowerCards` (12) | Eithné: Mother, Eithné: Wrath of Brokilon, Shaping Nature: Veil, Boost and Vitality, Saov Ainmhi'dh: Unity |

Keyword helpers: `MonstersKeywords.sabbath` (a row of yours at 25 power or more), `SkelligeKeywords.devotionVeteran`; `ScoiataelKeywords.symbioses` counts Eithné: Wrath of Brokilon as 3.

### Engine additions, additive, each with a rules test

- `CardScript.rowEffectBonus(RowEffectBonus)`: extra damage on every hit of a row effect's tick while the card is on the board and not Locked (Eredin Bréacc Glas: Frost under Dominance). `RowEffectBonusTest`.
- `Status.RUPTURE` (appended): at the end of its controller's turn the unit takes damage equal to its base power from nobody, then loses the status. The app shows it in the inspect view's status list ("rupture" / "брешь") without a mark of its own; the cue map has `status.rupture` (88 cues). `RuptureTest`.
- `Reaction.HEALED` (appended): a Heal restored power. `HealedReactionTest`.
- `Effect.RowEffectHit` and `Reaction.ROW_EFFECT_DAMAGED` (appended): Frost, Fog, Rain, Storm, Dragon's Dream and Blood Moon damage through it and report the effect and the damage dealt; `ctx.triggerRowEffect(rowCode)` makes a row effect act once more (Messenger of the Sea, Rioghan). The two agents' changes to the tick were merged: each hit carries Eredin's bonus. `RowEffectDamagedTest`.
- A Summoned ability knows where the card came from: the `SUMMONED` Fire's memo is the source zone, `ctx.summonedFrom()`. `SummonedFromTest`.
- A fix: a special created and played with Doomed ("play a copy and give it Doomed", Francesca Findabair) was given Doomed after its play and so went to the graveyard; it is now Doomed before and is banished. `DoomedCreatedSpecialTest`.

No `GameState` field: the golden replay's hash stays `e1c5b1353a3eeec5`.

### Known gaps and inconsistencies

- "Choose one" has two forms: Red Riders spawns and plays the chosen token special (the older Avallach pattern: a played special, so a Serpent Trap springs on it); Shaping Nature and the Gigascorpion Decoction run the chosen mode inside the card. Which one the client does is in rules.md; unify then.
- The AI's `RowEffect.expectedDamage` does not know Eredin's bonus.
- Cataclysm's split damage does not report `ROW_EFFECT_DAMAGED`.
- `ctx.summonedFrom()` holds only inside the Summoned ability itself, not in a question it asks.

### Interpretations

rules.md items 447–510, to verify against the client.

## Consequences

- 80 scripts more. Left for slice 3: Uroboros and Cursed Toad (about 72 cards), the last tokens, and `st-symbiosis` (slice 3e).
- `LoadingScreenTest.aPreloadPastTheLimitIsLeftToGoOnBehindTheMenu` sleeps 300 ms for a 50 ms limit and failed once under the full parallel build; it passed three runs on its own. It is timing-sensitive, not affected by this slice.
- Tests: the six set test classes, `SkelligeTokenCardsTest`, `MarkingTest`, `CuesRunTest` (88 cues), `EffectResolverTest`, `RowEffectBonusTest`, `RuptureTest`, `HealedReactionTest`, `RowEffectDamagedTest`, `SummonedFromTest`, `DoomedCreatedSpecialTest`, `ScriptRegistryTest`, `DecksPlayTest`.
- Next: slice 3e, Uroboros and Cursed Toad, the last NonOwnable tokens and `st-symbiosis`.
