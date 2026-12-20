# ADR 0112 — Expansion slice 3b: Crimson Curse and Thronebreaker for Monsters, Skellige and Scoia'tael; six archetype decks

Status: Accepted (2026-10-09). Follows [ADR 0111](0111-expansion-slice-3a-ambush-veteran-blood-moon.md) (slice 3a). The content decisions are mine (`tavern-decide-content`).

## Context

Slice 3b of the plan in ADR 0111: the Crimson Curse and Thronebreaker sets of the three expansion factions, whose leaders make six of the seven archetype decks still missing from game-flow section 5. The work ran as three faction agents in parallel worktrees (as in ADR 0109), merged into one tree; the shared files (`ScriptRegistry`, `ScriptRegistryTest.SOURCES`, `pool.json`, `DeckPoolTest`, `RosterFilesTest`) were reconciled at the merge.

## Decision

### The cards (52 and 6 tokens, none deferred)

| Faction | Classes | Cards |
|---|---|---|
| Monsters | `MonstersCrimsonCurseCards` (14), `MonstersThronebreakerCards` (2); Blood Scent and Fruits of Ysgith in `MonstersLeaderCards`; Gernichora's Fruit in `MonstersTokenCards` | the Vampires and Bleeding (Katakan, Orianna, Protofleder, Fleder, Alp, Plumard, Nekurat, Bruxa, Garkain, Gael, Queen of the Night, Dettlaff: Higher Vampire, Crimson Curse, Feast of Blood), Keltullis, Glustyworp |
| Skellige | `SkelligeCrimsonCurseCards` (14), `SkelligeThronebreakerCards` (2); Ursine Ritual and Patricidal Fury in `SkelligeLeaderCards`; Bear Abomination, Champion of Svalblod, Arnjolf the Patricide in `SkelligeTokenCards` | the Svalblod cult and its Bears (Ravager, Butcher, Totem, Priest, Cultist, Fanatic, Knut, Artis, Vildkaarl, Arnvald, Sigvald, Corrupted Flaminica, Primal Savagery, Disgraced Brawler), Lippy Gudmund, Dagur Two Blades |
| Scoia'tael | `ScoiataelCrimsonCurseCards` (13, Call of Harmony with them), `ScoiataelThronebreakerCards` (3, Deadeye Ambush with them); Dana Méadbh and Treant Mantis: Strike in `ScoiataelTokenCards` | the Dryads and Treants of Brokilon (Fauve, The Great Oak, Weeping Willow, Water of Brokilon, Sirssa, Treant Boar, Dryad Grovekeeper, Treant Mantis: Stalk, a Trap, Forest Whisperer, Dryad Ranger, Dryad Matron, Dryad Fledgling), Gabor Zigrin, Barnabas Beckenbauer |

### Engine additions, additive, each with a rules test

- `Reaction.BLEEDING_APPLIED` (appended): a board unit got Bleeding and still bleeds afterwards; amount: the turns applied. A tick, a Purify or a Vitality that cancels it all do not count (Katakan, Fleder). `BleedingAppliedTest`.
- `CardScript.bleedsInstead()`: damage from another card's ability that reaches the unit's power becomes Bleeding of as many turns; Shield and armor first; damage from nobody (Bleeding, row effects) and from its own abilities still damages; a Locked unit is damaged (Sigvald). `BleedsInsteadTest`.
- `Effect.MoveInRow` with `ctx.moveInRow(target, delta)`: a board card moves along its row, stopping at the ends (`CardMoved` within one zone; Dryad Matron). `UNIT_MOVED` now needs another row or side, so such a step is no move. `MoveInRowTest`.

No `GameState` field: the golden replay's hash stays `e1c5b1353a3eeec5`.

### The six decks

| Deck | Name (en / ru) | Leader | Plan | Cards · units · provisions |
|---|---|---|---|---|
| `mo-vampires` | Crimson Thirst / Багровая жажда | Blood Scent | `r1-cheap-long-r3` | 26 · 21 · 163/167 |
| `mo-relicts` | Ysgith Relicts / Реликты Ийсгита | Fruits of Ysgith | `r1-cheap-long-r3` | 26 · 23 · 156/164 |
| `sk-selfwound` | Blood of Svalblod / Кровь Свальблода | Ursine Ritual | `r1-cheap-long-r3` | 27 · 24 · 159/166 |
| `sk-fury` | The Patricide's Wrath / Гнев отцеубийцы | Patricidal Fury | `cards-first` | 28 · 25 · 158/165 |
| `st-elves` | Elven Volley / Эльфийский залп | Deadeye Ambush | `r1-all-in` | 27 · 25 · 158/166 |
| `st-harmony` | Grove in Harmony / Роща в гармонии | Call of Harmony | `r1-cheap-long-r3` | 27 · 24 · 157/167 |

- `mo-vampires`: Bleeding every turn so Fleder, Garkain, Orianna and Katakan grow; no early pass in Rounds 2 and 3.
- `mo-relicts`: a Fruit whenever the leader is ready; Thrive units and Relicts grow behind it, Consume eats the Fruits, Glustyworp clears the 1-power bodies.
- `sk-selfwound`: wound your own Berserk and Cultist units (Butcher, Totem, Knut, the leader) into Bears and Champions; Olaf, Sigvald and Cerys cash in.
- `sk-fury`: the wounded Sirens switch Bloodthirst on cheaply; Dagur grows on every hit; the last charge brings Arnjolf late in Round 3.
- `st-elves`: go wide early with bronze Elves, Deadeyes from the leader, Waylay and Hunters; Isengrim, Yaevinn and Aelirenn pay off.
- `st-harmony`: nine primary categories (and Dana's Relict), Harmony units early; Fauve fetches Water of Brokilon or Dryad's Caress.

The lists and Habits are in the files. The pool has 39 decks: 8 Northern Realms, 8 Nilfgaard, 8 Monsters, 8 Skellige, 7 Scoia'tael; `st-symbiosis` waits for the Symbiosis units of the later sets. `DeckPoolTest`'s "not released" check names `st-symbiosis` now.

### Interpretations

rules.md items 333–375, to verify against the client.

## Consequences

- 58 scripts more; game-flow's Predefined decks all exist but one.
- The app's presenter still treats a step along a row (`MoveInRow`) as a move cue; it stays so until it matters to the look.
- Tests: `MonstersCrimsonCurseCardsTest` (16), `MonstersThronebreakerCardsTest` (4), `MonstersLeaderCardsTest`, `SkelligeCrimsonCurseCardsTest` (14), `SkelligeThronebreakerCardsTest` (2), `SkelligeLeaderCardsTest`, `SkelligeTokenCardsTest`, `ScoiataelCrimsonCurseCardsTest` (19), `ScoiataelThronebreakerCardsTest` (4), `BleedingAppliedTest`, `BleedsInsteadTest`, `MoveInRowTest`, `ScriptRegistryTest`, `DeckPoolTest` (39 decks), `RosterFilesTest`, `DecksPlayTest`.
- Next: slice 3c, the later sets by set (Way of the Witcher, Iron Judgment, Merchants of Ofir, Master Mirror, Price of Power, Uroboros, Cursed Toad), with `st-symbiosis`.
