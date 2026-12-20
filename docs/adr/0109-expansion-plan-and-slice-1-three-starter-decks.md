# ADR 0109 — The expansion planned, and slice 1: starter decks for Monsters, Skellige and Scoia'tael

Status: Accepted (2026-10-09). Starts the expansion of M14 (ADR 0086, plan section 11) ahead of M11–M13, at the owner's word (2026-10-09: "let's add other factions and create decks for them"). The content decisions are mine (`tavern-decide-content`).

## Context

The game plays two factions: every Neutral, Northern Realms and Nilfgaard card is scripted (ADR 0034), with 16 Predefined decks (ADR 0098) and 24 Characters (ADR 0099). The plan keeps Monsters, Skellige and Scoia'tael for M14: "scripts, boards, per-card effects, their 24 Predefined decks and 33 Characters", and the Masters once four factions are released. The dump has 183 Monsters, 181 Skellige and 186 Scoia'tael cards; their base sets (`BaseSet` and `Unmillable`) are 75 cards each.

The engine has what the two factions needed. The three others bring keywords of their own: Consume, Thrive, Dominance, Predator and Bonded (Monsters), Bloodthirst, Berserk, Veteran and Discard (Skellige), Harmony, Barricade, Ambush and traps, movement (Scoia'tael). Most are reactions and conditions the scripts can express; a few need the engine.

## Decision

### The expansion in slices

| Slice | What |
|---|---|
| 1 (this ADR) | A starter deck per faction, built by ADR 0013's rules, every card scripted; the three starters in the deck pool, free play and the sim. |
| 2 | The rest of the three base sets, and the seven archetype decks per faction that make game-flow's 24 Predefined decks. |
| 3 | The expansion sets by set, as M2 did for the first two factions, by keyword: the primitives first, then every card they unlock. |
| 4 | The 33 Characters with their Tiers, decks, Values, Signature rules, Flaws and Memory keys; the Random game's faction filter offers them; the Masters and the grand master after four factions. |
| 5 | The boards, the per-card effect entries, the premium captures of the new cards. Packaging stays with M14. |

The engine's rule (ADR 0013) holds: expand by keyword, and never write a card's values into a script.

### Slice 1: the three starter decks

Each deck follows ADR 0013: base set cards only, 25 cards, 22 or more units, 8 golds, Tactical Advantage, about 25 provisions below the limit so won cards can be added, one plan a new player can read, and every card scripted.

| Deck | Faction, name (en / ru) | Leader | The plan | Cards · units · provisions |
|---|---|---|---|---|
| `mo-starter` | Monsters, Hungry Hollow / Голодная лощина | Carapace (15) | Units that eat allies (Consume: Ghoul, Slyzard, Celaeno Harpy, Toad Prince, Ozzrel, Kayran) and allies that reward dying (Deathwish: Foglet, Bridge Troll, Rotfiend, Imperial Manticore, Miruna, Werecat); Thrive (Nekker, Abaya); Vran Warrior, Griffin, Hideous Feast, Predatory Dive, Mourntart | 25 · 23 · 136/165 |
| `sk-starter` | Skellige, Raiders of An Craite / Налётчики ан Крайтов | Reckless Flurry (16) | Warriors that wound the enemy and themselves (Heymaey Spearmaiden, Tuirseach Veteran, Jutta an Dimun), then cash in on damaged units with Bloodthirst and Berserk (An Craite Warcrier, Donar an Hindar, Madman Lugos, Gutting Slash, Brokvar Archer, Tuirseach Axeman); Bleeding (Savage Bear, An Craite Warrior); Heymaey Protector, Mardroeme, Drummond Warmonger, Djenge Frett, Blueboy Lugos, Hjalmar, Hemdall, Wild Boar of the Sea | 25 · 23 · 135/166 |
| `st-starter` | Scoia'tael, Elven Vanguard / Эльфийский авангард | Guerilla Tactics (15) | Elves that strike from the right row (Vrihedd Officer, Hawker Healer, Dol Blathanna Archer and Bowman, Milaen, Toruviel) and punish or reward movement (Vrihedd Dragoon and Brigade, Dol Blathanna Sentry, Malena, Ciaran, Milva); Elven Deadeyes (Waylay); Elven Wardancer, Blue Mountain Elite, Vrihedd Vanguard, Ida Emean, Yaevinn, Isengrim | 25 · 24 · 128/165 |

The pairs: Monsters Nekker, Ghoul, Slyzard, Foglet, Bridge Troll, Rotfiend; Skellige An Craite Warcrier, Heymaey Spearmaiden, Tuirseach Axeman, Brokvar Archer, Tuirseach Veteran, Heymaey Protector; Scoia'tael Vrihedd Dragoon, Vrihedd Brigade, Vrihedd Officer, Dol Blathanna Bowman, Hawker Healer, Dol Blathanna Archer. The lists are in `cards.starter.StarterDecks`; the pool's `mo-starter`, `sk-starter` and `st-starter` take them as the first two starters do.

**Scripts** (62, with the tokens): `cards.script.monsters.MonstersStarterCards` (21, Harpy Egg included) with `MonstersKeywords` (Thrive, Consume, Dominance) and the Harpy token in `MonstersTokenCards`; `cards.script.skellige.SkelligeStarterCards` (20) with `SkelligeKeywords` (damaged units, Bloodthirst, Berserk as a reaction and as an Order's availability); `cards.script.scoiatael.ScoiataelStarterCards` (20) with `ScoiataelTokenCards` (Elven Deadeye). Every card scripted; a plain body (Harpy, Elven Deadeye) is a Doomed token.

**Engine additions**, all additive, each with a `rules` test:
- `EffectContext.triggerDeathwish(target)`: a unit's Deathwish fired for its side from its row while it stays on the board (Abaya; Maerolorn and Weavess: Incantation later).
- `Reaction.UNIT_MOVED` (appended): a `CardMoved` between two row zones (`Move`, `MoveAcross`, `Seize`), for the side the unit lands on; the moved unit sees its own move (Vrihedd Brigade, Dol Blathanna Sentry, Milva).
- `Effect.DamageRandom` may ignore armor; `EffectContext.splitDamageIgnoringArmor(side, amount)` and `splitDamageOnRow(rowCode, amount)` (Reckless Flurry, Hemdall).
- The zone a unit was played from is kept on it while it is on the board (`GameState.playedFrom`, set by `EffectResolver.placePlayed`, read by `EffectContext.playedFrom()`): "if played from the graveyard" (An Craite Warrior). It joined the state hash: the golden replay's hash is `fa21a8a82d9d08c5` (was `92c69990d3de1ae5`); the match is unchanged.

**Interpretations**: rules.md items 268–289, to verify against the client.

**Where the decks show.** The deck pool lists the three starters after the 16 (`pool.json`), so free play offers five factions, and the T1 beliefs deal from them. The sim's `starters` set plays the five starters against each other, the ordered pair rotating with the seed. The Random game is unchanged until the Characters come (slice 4): it offers the factions Characters play.

**Balance.** Checked coarsely with the tier 1 lookahead (a throwaway probe, not kept): every ordered pair of starters, 40 matches each, so 320 matches a deck. The three new starters sit below the two old ones at this tier: the lookahead's evaluation was tuned on Northern Realms and Nilfgaard and values eating an ally or wounding oneself poorly, and the decks spend fewer provisions (128–136 against 139–142). They play, they are legal, and every deck's strength is set by the calibration (ADR 0107), which the owner runs on another machine with the deck bench; the lists are tuned there, not here.

| Starter | Wins at tier 1, of 320 |
|---|---|
| Siege Engineers (Northern Realms) | 215 (67%) |
| Imperial Formation (Nilfgaard) | 197 (62%) |
| Raiders of An Craite (Skellige) | 132 (41%) |
| Hungry Hollow (Monsters) | 120 (38%) |
| Elven Vanguard (Scoia'tael) | 114 (36%) |

## Consequences

- `StarterDecks.all()` has five decks: free play's choices begin with them, the loading screen makes their cards ahead (three more decks' faces), and the Random game may hand the player any of them against the first release's Characters (`RollerTest`). The default match is still Siege Engineers against Imperial Formation.
- Tests: `MonstersStarterCardsTest` (22), `MonstersKeywordsTest`, `SkelligeStarterCardsTest` (20), `SkelligeKeywordsTest`, `ScoiataelStarterCardsTest` (21), `ScoiataelTokenCardsTest`, `TriggerDeathwishTest`, `MoveReactionTest`, `PlayedFromAndSplitDamageTest`, `StarterDecksTest` (five legal decks of the shape), `ScriptRegistryTest` (the names against the dump, the classes' factions), `DeckPoolTest` (19 decks, five factions, each starter first), `DecksPlayTest` (every deck against every deck of every other faction, 230 matches on the host), `BatchRunnerTest` (the starters with both tiers).
- `tavern-tools vfx`'s `starter` pool stays the first release's two starters (todo 0, ADR 0070); the new starters' per-card effect entries come with slice 5.
- The plan's M14 line and game-flow's "when those factions land" now point here.
- Next: slice 2, the rest of the base sets and the archetype decks.
