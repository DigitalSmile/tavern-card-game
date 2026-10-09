# ADR 0110 — Expansion slice 2: the three base sets and thirteen archetype decks

Status: Accepted (2026-10-09). Follows [ADR 0109](0109-expansion-plan-and-slice-1-three-starter-decks.md) (slice 1).

## Context

Slice 1 scripted a starter deck per faction. Slice 2 of the plan is "the rest of the three base sets, and the seven archetype decks per faction that make game-flow's 24 Predefined decks". Game-flow section 5 names each archetype with its leader ability, Plan and Habits. Seven of the 21 leaders are not base set cards (Blood Scent, Fruits of Ysgith, Ursine Ritual, Patricidal Fury, Deadeye Ambush, Call of Harmony), one archetype needs Ambush (`st-traps`) and one needs the Symbiosis units of later sets (`st-symbiosis`): those eight decks come with the sets that bring them (slice 3).

## Decision

1. **The base sets are scripted** (`BaseSet` and `Unmillable`, with the tokens their cards make and the later-set cards they spawn and play): `cards.script.monsters.MonstersBaseSetCards` (49) and `MonstersLeaderCards` (4), `cards.script.skellige.SkelligeBaseSetCards` (47), `SkelligeLeaderCards` (4) and `SkelligeTokenCards`, `cards.script.scoiatael.ScoiataelBaseSetCards` (42), `ScoiataelLeaderCards` (4) and the grown `ScoiataelTokenCards`. The keyword helpers grew: `MonstersKeywords` (Predator, Might, Drain, a Deathwish test), `SkelligeKeywords` (own boost, Clash), `ScoiataelKeywords` (Symbiosis for units and the leader, Harmony, primary categories, the Barricade Order). Ice Giant and Old Speartip ("No ability") are empty scripts, as Chort and Elder Bear are.
2. **Deferred**, each to the slice that brings what it needs:
   - Monsters: Dettlaff van der Eretein (the Blood Moon row effect).
   - Skellige: An Craite Greatsword, King Bran, Eist Tuirseach (Veteran: the base-power primitive landed in the same slice, on the Monsters branch, so Veteran is the first thing slice 3 scripts) and Draig Bon-Dhu (triggers a Veteran).
   - Scoia'tael: the five Traps, Iorveth, Iorveth's Gambit, Eldain and Elven Scout (Ambush: face-down cards, which the engine and the host's Views do not have).
   - Tokens nothing in the base sets makes are not scripted (Red Riders, Rat, Gernichora's, Dagon's, Auberon's; Gigascorpion Decoctions, Bear Abomination, Crow, Skellige Wolves, Arnjolf, Harald's forms, Bjorn's Drakkar, Tyr).
3. **Engine additions**, additive, each with a rules test:
   - A unit's base power is its own: `GameState.basePower(id)` (the definition's by default, in the state hash), `Effect.ChangeBasePower`, `EffectContext.increaseBasePower(target, amount)`; healing, resetting, "damaged" and "boosted" read it (Morvudd, Regis: Reborn, Old Speartip: Asleep, Fiend). The golden replay's hash is `0d231cbdd6e7afe5`; the match is unchanged.
   - A Deathwish `Fire` carries the dying unit's neighbours (`Fire.memo`, `EffectContext.neighboursAtDeath()`): Siren.
   - `Reaction.ROW_EFFECT_APPLIED` (Ancient Foglet) and `Reaction.CARD_DISCARDED` (Coral, Tuirseach Skirmisher, Morkvarg, Svanrige), appended.
   - `EffectContext.createInGraveyard(cardId)` (Delirium).
   - The leader ability's `GAME_START` runs from the command zone after the starting decks' cards (Mahakam Forge).
   - `Infusions.THRIVE` (Nekker Warrior).
   - **A rule change**: a Doomed unit's Deathwish runs when it is destroyed; it is still banished. ADR 0006 had "Doomed: banished, no Deathwish", read from the glossary's "banished units are not sent to the graveyard". The client's Harald's Pal ("Doomed. Deathwish: …"), Skellige Wolves and Dagon: Risen exist only because a Doomed unit's Deathwish fires (rules.md item 291).
4. **Thirteen archetype decks** in the pool (`pool.json`, the files in `roster/deck/`), each with game-flow's leader, Plan and Habits as leans, English and Russian names, 155–165 provisions used, legal and played on the host against every deck of the other factions (`DecksPlayTest`, 32 decks now):

| Deck | Name (en / ru) | Leader | Cards · units · provisions |
|---|---|---|---|
| `mo-thrive` | Thriving Wilds / Цветущая глушь | Force of Nature | 29 · 26 · 160/166 |
| `mo-swarm` | Arachas Brood / Выводок арахасов | Arachas Swarm | 29 · 23 · 163/165 |
| `mo-wildhunt` | Riders of the Frost / Всадники стужи | White Frost | 29 · 26 · 164/165 |
| `mo-deathwish` | Last Breath / Последний вздох | Overwhelming Hunger | 28 · 26 · 162/166 |
| `mo-carapace` | Hardened Hollow / Закалённая лощина | Carapace | 29 · 28 · 162/165 |
| `sk-warriors` | Warriors of An Craite / Воины ан Крайтов | Reckless Flurry | 28 · 25 · 157/166 |
| `sk-pirates` | Dimun Onslaught / Натиск Димунов | Onslaught | 28 · 27 · 161/166 |
| `sk-alchemy` | Druids' Battle Trance / Боевой транс друидов | Battle Trance | 30 · 22 · 158/166 |
| `sk-rain` | Rage of the Sea / Ярость моря | Rage of the Sea | 29 · 26 · 160/166 |
| `sk-graveyard` | Blaze of Glory / Пламя славы | Blaze of Glory | 28 · 25 · 157/166 |
| `st-dwarves` | Mahakam Anvil / Махакамская наковальня | Mahakam Forge | 28 · 26 · 158/168 |
| `st-handbuff` | Sharpened in Hand / Заточенные в руке | Invigorate | 27 · 26 · 158/168 |
| `st-movement` | Restless Rows / Беспокойные ряды | Guerilla Tactics | 28 · 25 · 157/165 |

The lists are in the files. The pool has 8 Northern Realms, 8 Nilfgaard, 6 Monsters, 6 Skellige and 4 Scoia'tael decks; the missing eight are named above.

5. **Interpretations**: rules.md items 290–319, to verify against the client.

## Consequences

- 189 scripts and 13 decks more; three factions' base sets are playable in free play and the Random game's deck choice.
- The scripted Runestones offer each other's factions now: Runemage's widened Create shows all five.
- Tests: `MonstersBaseSetCardsTest` (47), `MonstersLeaderCardsTest`, `SkelligeBaseSetCardsTest` (47), `SkelligeLeaderCardsTest`, `SkelligeTokenCardsTest`, `ScoiataelBaseSetCardsTest` (43), `ScoiataelLeaderCardsTest`, `ScoiataelKeywordsTest`, `BasePowerTest`, `DeathwishNeighboursTest`, `RowEffectReactionTest`, `DiscardReactionTest`, `CreateInGraveyardTest`, `StartTriggersTest`, `EffectResolverTest` (the Doomed Deathwish), `DeckPoolTest` (32 decks), `DecksPlayTest`.
- Next, slice 3: the expansion sets by keyword, Veteran and the deferred cards first, Ambush and the traps, and the eight remaining archetype decks with their leaders.
