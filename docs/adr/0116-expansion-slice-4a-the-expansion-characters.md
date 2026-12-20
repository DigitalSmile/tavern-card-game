# ADR 0116 — Expansion slice 4a: the 32 Characters of Monsters, Skellige and Scoia'tael

Status: Accepted (2026-10-09). Slice 4 of the expansion planned in [ADR 0109](0109-expansion-plan-and-slice-1-three-starter-decks.md); slice 3 ended with every card scripted and all 40 decks in the pool ([ADR 0115](0115-expansion-slice-3e-uroboros-cursed-toad-every-card.md)). The content decisions are mine (`tavern-decide-content`).

## Context

Game-flow section 6 names 33 more Characters: eleven of Monsters, ten of Skellige, eleven of Scoia'tael (6.3–6.5), and the grand master Count Monnier (6.6). Each has a Tier, a deck, the Values that lean, a Signature rule or two, a Flaw or two and the Dossier keys it remembers. The first release's 24 (ADR 0099) play on the search (ADR 0103) with beliefs by Tier (ADR 0104), card classes, Signature rules as filters or conducts, Flaw rules and Plans (ADR 0105). The expansion's decks exist with their Plans and Habits (ADR 0110–0115).

The grand master fields a copy of the player's deck and is invited only after a Masters preset is won; the Masters wait for four factions and for the Tournament. The Tournament is M11, not built yet.

## Decision

### Slice 4 in two

| Sub-slice | What |
|---|---|
| 4a (this ADR) | The 32 Characters of the three factions as data, every Signature rule played, every Flaw that is more than a consequence of the Character's own rules played, in free play, the Random game and the calibration. |
| 4b | The Masters preset and the grand master, with M11's Tournament (the Masters need 15 Characters at T3–T4: there are now 28). |

The roster has 56 Characters: T1 10, T2 18, T3 18, T4 10, game-flow's counts without the T5.

### What the search learnt

Additive, each with tests:

- **`Conduct`** gains three terms: `unitsFirst` (points: a special card picked by the search gives way to the best unit play within that many points, Seherim), `hunger` (risk gained once the Character has played `Conduct.HUNGRY` = 2 cards without a Consume, counted by `SearchAgent` from its own choices, Vetala) and `gamble` (risk gained per round lost, Patrick Hazelnutt). `SearchAgent.risk` adds tilt, gamble and hunger, clamped to `[-1, 1]`. `TreeSearch.pick` applies units first after the worst case and before the safe pass.
- **`Mask.HAZARD_HALVED`** (`hazard-halved`): the row hazard at half weight (Vaska). Mask words now replace `_` with `-`.
- **`BeliefFlaw.FROZEN`** (`frozen`): from Round 2 on the cards seen no longer leave the belief (Cedric). The cards seen keep no time, so Round 1's stop counting too.
- **`Flaw`** carries a `Conduct` (tilt, hunger, gamble; only risk) instead of the tilt alone, and a `noise` factor (1–4) on the Budget's noise (Wham-a-Wham's "σ doubled"). `CharacterProfile.thinking()` is the Budget the Character thinks with; `persona()` and the Seat's agent use it, so the calibration's Budgets are multiplied the same way. `Budget.withNoise`.
- **Card classes**: `WOUND` (damages an allied unit, itself, or the unit beside it, outside quoted Infusions), `MOVE` (moves a unit, "it" or a row's units to the other row) and `TRIGGER` (consumes or destroys an allied unit, or triggers a Deathwish), read by `CardClassifier`.
- **`RowEffectOn(aim)`** (`row-effect-on`, `fullest` or `latest`): at a row question of the Character's own card or leader, an enemy row picked is the one with the most units, or the one where the unit that entered last stands; own rows stay open.

### The Signature rules and Flaws

New records in `ai.character.rule` (all filters at every own node of the search; those reading classes learn them with `knowing`):

| Character | Tier, deck | Signature rule | Flaw |
|---|---|---|---|
| Haddy of Midcopse | T1 `mo-starter` | `never-pass-first` round 1 | hazard masked; `StackOneRow`: units to the row holding more of his |
| Dodger, rock troll | T1 `mo-thrive` | `PlayStrongest`: every card play of the highest power | `RandomTargets`: one target or row option kept, by a hash of public facts the search cannot steer |
| Niellen | T2 `mo-thrive` | `riposte` (ADR 0105's record) | follows from the rule |
| Vaska | T2 `mo-swarm` | `NoPassBeforePlays(3)` | `hazard-halved` |
| Wham-a-Wham | T2 `mo-wildhunt` | `row-effect-on` fullest | `noise` 2 |
| Eustace | T2 `mo-deathwish` | `KeepForLastSay`: his only TRIGGER card stays while the opponent plays | follows from his Values |
| Vetala | T3 `mo-deathwish` | `ConsumeLargest`: his Consume picks the highest power | `hunger` 0.3 |
| Salma | T3 `mo-vampires` | `PassAtMargin(8)`: a lead of the margin banked in any round; `max-burst` makes it the burst + 2 | follows from the rule |
| Corinne Tilly | T3 `mo-carapace` | `NoPassWhileEngines`: no pass while an unlocked ENGINE unit of hers stands | follows |
| Abigail | T4 `mo-relicts` | `HoldAnswerToTheirLast`: her only REMOVAL card stays while the opponent holds cards | `EngineOrder`: her ENGINE cards in rising provision |
| Longlocks | T4 `mo-wildhunt` | `BleedAfterWinning`: no pass in Round 2 after winning Round 1 | follows |
| Jonas | T1 `sk-starter` | — | `NeverPassBehind(0)` as a Flaw rule |
| Simun Brambling | T1 `sk-starter` | `PassWhenAhead` | follows |
| Folan | T2 `sk-warriors` | `NeverPassBehind(0)` | follows |
| Valgard | T2 `sk-selfwound` | `WoundBeforePayoff`: a WOUND card first while none of his units is damaged | `BiggestPlay`: the card of the most provisions |
| Uve Jabberjaw | T2 `sk-rain` | `row-effect-on` latest | follows |
| Sjusta | T3 `sk-pirates` | `FinishWounded`: her REMOVAL picks the lowest damaged enemy | follows |
| Grim | T3 `sk-fury` | `FinisherLast(true)`: the best gold waits for last say or the last card | follows |
| Jorulf | T3 `sk-warriors` | `NeverPassBehind(1)` | follows from `finisher` 0.6 |
| Josta | T4 `sk-graveyard` | `SpareGolds`: her discards, consumes and removal never pick her golds | follows from risk − |
| Hjort | T4 `sk-alchemy` | `FinisherLast(false)` | follows |
| Elihal | T1 `st-starter` | `BalanceRows`: units to his row with fewer | hazard masked |
| Willis | T1 `st-starter` | `OpenWithEngine` | follows |
| Fergus Graem | T2 `st-dwarves` | `hold-best-gold-until` 3, and `NoBleed`: pass Round 2 after winning Round 1 | follows |
| Finneas | T2 `st-elves` | `AnswerDamage`: REMOVAL first while more of his units are damaged | `RemoveLowest` |
| Otto Bamber | T2 `st-symbiosis` | `protect-first` (ADR 0105) | `ReactiveRemoval`: removal waits unless the opponent leads |
| Patrick Hazelnutt | T2 `st-movement` | `MoveFromFullestRow`: MOVE cards first and on the fuller enemy row | `gamble` 0.25 |
| Vimme Vivaldi | T3 `st-handbuff` | `NoCardDown`: pass once the opponent has, unless the round may decide the match | follows from tempo 0.6 |
| Cedric | T3 `st-traps` | `NoPassHolding("Trap")` | belief `frozen` |
| Seherim | T3 `st-elves` | conduct `units-first` 2 | `cards` masked |
| Chireadan | T4 `st-harmony` | `NewCategoryFirst` | follows |
| Cecil Burdon | T4 `st-dwarves` | `BleedToPassPoint(6)`: bleed Round 2 to the player's hand at their pass; `pass-point` moves it | `BuildOne`: boosts and armor on his most armored unit |

`NeverPassBehind` is both a Signature rule and a Flaw rule. Three rules read the Dossier (`CharacterProfile.read`): Renuald's `PassAtLead` (ADR 0100), Salma's margin (`max-burst`) and Cecil's pass point (`pass-point`, Round 2's mean, rounded). Fergus's one line in game-flow is two rules. Game-flow seats Dodger at the Tavern (T1) with `mo-thrive`, not the starter: the table is kept, and `RosterTest` now checks that only T1s play starters and that each faction's starter has one.

Of the 32: 32 Signature rules, all played (31 filters, 1 conduct; Jonas has none, Fergus two); 15 Flaws played (4 masks, 8 rules, 1 belief, 2 risk terms, 1 noise; Haddy's has a mask and a rule), 17 follow from the Character's own rule, Values or deck. Across the roster: 54 filters and 3 conducts.

### Readings

These are how a Character's words became a filter; none is a rule of the game, so they are not rules.md items. Changing one is a Character file or a record, with its test.

- Haddy: the row holding more of his units; both when equal. Dodger: "highest power" as power in hand (specials and artifacts 0); his random pick covers target and row questions, not Create offers or yes/no questions, and declines only when that is the sole answer.
- Vaska counts her card plays this round, even after the opponent has passed. Eustace's trigger stays while the opponent plays, unless it is the only card he can play. Vetala's Consume picks the highest power on either side; Ruehin's automatic Consume is not steered. Salma banks in any round, Round 3 included. Corinne's engine needs no charges left to tick. Abigail's held answer may leave her only the pass or the leader; her ritual order is read from the hand, so an unplayable engine blocks the rest. Longlocks and Fergus: a drawn Round 1 is not won.
- Simun passes on any lead, in any round. `NeverPassBehind` leaves the pass when nothing else is legal. Valgard's payoff is everything that is not a wound: a WOUND card first while none of his units is below base power (Bleeding is not damage); the WOUND class also takes Imperial Golem and Jutta an Dimun, outside his deck. "Biggest" is provisions. Sjusta's damage "reaches" the lowest damaged enemy offered; the amount is not read. A finisher is the gold of the most provisions in hand; "last say" is the opponent having passed. Josta spares her own golds from discards, consumes and removal; a seized gold is not hers; her rule reads the keywords even without classes.
- Elihal counts units only, the engine's placement question included. Willis's engine opening also keeps him from passing before it. Finneas reads damage standing on the board, not who hit last. Otto's removal waits while he is level or ahead; Orders of removal units on the board are free. Patrick's fuller row has strictly more units. Vimme passes once the opponent has, even behind, outside a deciding round. Chireadan counts every category, printed or added. Cecil's armor building covers every card or Order with the keyword `armor`, even without classes.

The Russian names and titles are transliterations where the games' Russian localisation was not known to me (Chireadan is Sapkowski's Шираддан); the owner may correct them in the Character files.

### Where they show

- Free play's Opponent stepper steps through the 56; the Random game's faction filter offers the five factions (it reads `Roster.factions()`), and its roll draws among 28 Characters for a new player (T1–T2).
- Every Tier's belief knows the 40 decks, 8 per faction.
- The calibration measures every Character of the roster: the round-robin grows from 276 pairs to 1,540, about 5.6 times the games. `M10ExitTest` (still disabled, ADR 0107) checks all 56.

## Consequences

- Tests: `ai` — `ConductTest` (units first, the new terms), `SearchAgentTest` (gamble, hunger), `ValuesTest` (halved hazard), `BeliefTest` (frozen), `RowEffectOnTest`, `MonstersRulesTest` (13), `SkelligeRulesTest` (12), `ScoiataelRulesTest` (16). `roster` — `CharacterFileTest` (the new Flaw fields and `units-first`), `MonstersCharactersTest`, `SkelligeCharactersTest` (19), `ScoiataelCharactersTest` (32): each faction's Characters as game-flow has them, their filters, masks, conducts, beliefs and Dossier-moved parameters, the new classes pinned on cards, and at least three cards in each deck for every class or keyword a rule reads; `RosterTest` (56, five factions, the Tiers, 54 filters and 3 conducts, seven masks, four beliefs, starters); `CharactersPlayTest` plays all 56 from both seats on a Match Host and audits every action against the Character's rules. `app` — `FlowControllerTest` (56 decks found), `M9ExitTest` (a Random game against every Character). `profile` — `RollerTest` (28 candidates for a new player).
- The calibration bundle made from this commit measures the 56; the owner runs it (ADR 0107).
- Next: slice 5 of the expansion (boards, per-card effects, premium captures); 4b with M11.
