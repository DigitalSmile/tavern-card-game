# ADR 0098 — M9 planned in five slices, and slice 1: the deck pool

Status: Accepted (M9, 2026-10-07). Starts M9, "Characters and the Classic Random game" (ADR 0086, plan section 11). M8 is done (ADR 0093–0097).

## Context

The plan's M9 line: `:roster` with the 16 Northern Realms and Nilfgaard Predefined decks and the 24 first-release Characters. A Character Seat on Budget 0 (tier 1) with Values mapped to the lookahead's weights, Signature rules as action filters, and the Flaws that Budget 0 can express. Score. The Record with ladders and Dossiers. New game → Random game in Classic, with roll, reroll and adjust. An unfinished match saved and resumed by replay, shown under Load. Since ADR 0097, Save and exit in the pause menu belongs here too.

Exit: a new player plays a Classic Random game against any of the 24, Score is booked, the Dossier is kept, and a match quit halfway resumes.

Game-flow section 5 names the decks: per faction one starter and seven archetype decks, each with a leader ability, a Plan and Habits. Section 6 names the Characters. Authoring the decks and Profiles is mine to decide (`tavern-decide-content`; game-flow's open point 1).

## Decision

### M9 in five slices

| Slice | What |
|---|---|
| 1 (this ADR) | `:roster` and the 16 Predefined decks as data, each legal and played; free play offers them by faction. |
| 2 | The 24 Characters as data (Profiles: Tier, deck, Values, Signature rules, Flaws, Memory keys), and a Character Seat on tier 1. Values become `Weights`, Signature rules become action filters, and the Flaws tier 1 can express are masked terms and filtered actions. Free play may seat any Character. |
| 3 | Score (4.1) and the Record: the ladders, the Dossiers each Character records and reads after a match, the Rating placeholder (calibration is M10), and the settings moved from Java preferences into the Record, imported once. |
| 4 | The Classic Random game: New game → Random game with the Tier and faction filters, the roll (by the Tier filter until M10), reroll, adjust (another Predefined deck), a Bo1 against the Character, and the result with Score, "again". |
| 5 | Saves: Save and exit in the pause menu writes the unfinished Random game (seed, decks, Intents, the Character); Load's Saves tab resumes it by replay on a host, and deletes it. M9's exit criterion is checked. |

### Slice 1: the deck pool

**Module `:roster`** (`api :cards`), package `roster.deck`:

- `PredefinedDeck(id, faction, names, plan, habits, list)`. Names are by language code (`en`, `ru`), with English as the fallback. The Plan is empty for a starter. Habits are words for now; the search's prior (M10) will give them a structure. `deck(catalog)` resolves the list.
- `Plan`: game-flow's five, by their words (`r1-all-in`, `r1-tempo-bleed`, `r1-cheap-long-r3`, `cards-first`, `adaptive`).
- `DeckFile` reads one deck file. `DeckPool.standard()` reads the index `deck/pool.json` and the files, once; it offers `all()` in the picker's order (each faction's starter first), `find(id)`, `of(faction)` and `factions()`.

**The files** (`roster/src/main/resources/…/roster/deck/<id>.json`) are JSON, as all data in the repository. Leader, stratagem and every card carry their English name next to the id, for the reader; `DeckPoolTest` checks the names against the dump. A starter's file names its faction (`"starter": "nilfgaard"`) and takes the frozen list of ADR 0013, so that list stays in one place.

**The 14 archetype decks**, built from the implemented pool along game-flow's Habits. Each stays within the deck rules (25 cards or more, 13 units or more, 150 provisions plus the leader's, two copies of a bronze, one of a gold). The stratagem is Tactical Advantage unless the deck's idea calls for its faction's: Engineering Solution for the shields, Collar for the lockup.

| Deck | Name (en / ru) | Leader | Built around | Cards · units · provisions |
|---|---|---|---|---|
| `nr-siege` | Kaedweni Siege / Каэдвенская осада | Stockpile | Siege Engines and Cooldown: Ballistas, Siege Masters, Carroballistas, Kerack Frigates; Foltest's Pride, King Henselt, Raffard's Vengeance, War Elephant, the Siege scenario | 26 · 23 · 160/166 |
| `nr-commandos` | Blue Stripes / Синие Полоски | Mobilization | Bronze Soldier engines: Blue Stripes Commandos and Scouts, Dun Banners, Drummers, Reaver Scouts; Roche: Merciless, Boholt, Kennet and Gar, Queen Adalia | 25 · 22 · 160/165 |
| `nr-orders` | Zealous Orders / Рьяные приказы | Inspired Zeal | Order units and Zeal: Maulers, Lyrian Cavalry, Kerack Marines, Pikemen, Onager; Ildiko, Black Rayla, Egmund, Vissegerd, both Radovids | 26 · 25 · 152/165 |
| `nr-shields` | Shield Wall / Стена щитов | Shieldwall | Shields and healing: Kaedweni and Immortal Cavalry, Artificers, Watchmen, Medics; Immortals, Windhalm, Donimir, Vandergrift, Priscilla | 26 · 23 · 152/165 |
| `nr-control` | Ban Ard Circle / Круг Бан Арда | Pincer Maneuver | Mages and spells as answers: Ban Ard and Aretuza students, Spellweavers, Alzur's Thunder; Síle, Margarita, Philippa, Keira Metz, Tissaia, Sabrina's Inferno | 27 · 22 · 157/165 |
| `nr-knights` | Knights of Grace / Рыцари милости | Royal Inspiration | Grace and Knights: Redanian and Cintrian Knights, Squires, Knights-Errant; Reynard Odo, Windhalm, Vandergrift, the Maiden's Shield, Knighthood, Damsel in Distress | 25 · 22 · 153/166 |
| `nr-uprising` | Lyrian Uprising / Лирийское восстание | Uprising | Going wide on one row: Scythemen, the Flanks, Militia, Smoke Them Out!; Anna Strenger, Queen Meve, King Belohun, Commander's Horn, King Foltest | 27 · 22 · 155/167 |
| `ng-tactics` | Enslavers / Работорговцы | Enslave | Tactics and spies: Magne Division, Venendal Elite, Fire Scorpions, Emissaries; Menno, Vattier, Joachim de Wett, Cantarella, Treason, Bribery, Stefan Skellen | 27 · 21 · 163/165 |
| `ng-soldiers` | Daerlan Legion / Даэрланский легион | Imperial Formation | Soldiers with turn-end abilities: Daerlan Soldiers, Alba Pikemen, Ducal Guards, Recruits, Ointment; Vrygheff, Vreemde, Affan, Ramon, Ffion, Tibor, Emhyr | 27 · 24 · 160/166 |
| `ng-status` | Masquerade / Маскарад | Imposter | Statuses on enemies: Arbalests, Spearmen, Van Moorlehem Hunters, Hunting Packs, Thirsty Dames; Philippe and Vincent van Moorlehem, the Masquerade Ball, Admiral Rompally | 26 · 22 · 152/165 |
| `ng-lockup` | Imperial Prison / Имперская тюрьма | Imprisonment | Locks and punishing them: Alba Armored Cavalry, Masters of Disguise, Slave Hunters, Shackles; Vanhemar, Auckes, Letho, Serrit, Vattier, Prophet, Leo Bonhart | 27 · 24 · 153/165 |
| `ng-assimilate` | Double Cross / Двойная игра | Double Cross | Create and steal: Diviners, Mage Torturers, Practitioners, Illusionists, Experimental Remedy; Artorius, Braathens, Lydia, Rosa and Edna, Henry var Attre, Bribery, Artaud | 25 · 20 · 161/167 |
| `ng-control` | Tactical Decision / Тактическое решение | Tactical Decision | Hand sculpting and late golds: Vicovaro Novices, Magne Division, Spotters, Battle Preparation; Xarthisius, Isbel, Ardal, Jan Calveit, Shilard, Battle Stations! | 25 · 21 · 159/166 |
| `ng-knights` | Toussaint Tourney / Турнир в Туссенте | Toussaintois Hospitality | Boosting enemies for payoffs: Toussaint Knights-Errant, Knight Challengers, Nilfgaardian Knights, Standard Bearers, Buhurt; Cahir, Milton, the Launfals, Damien, Beauclair | 26 · 22 · 151/166 |

The starters are Siege Engineers / Осадные инженеры and Imperial Formation / Имперский строй (ADR 0013), with the Habit "highest points per provision first".

**Free play offers the pool** (game-flow 7.7: "a Predefined deck, or a deck built in the deck builder"). `FlowController.freePlayChoices(code)` lists the 16 decks, named in the player's language, then the playable free-play decks, then an M7 profile's decks. Sixteen buttons per side do not fit one row, so each side picks a faction first and then one of its decks. Pressing a faction puts its first deck on that side. A Predefined deck is labelled by its name, and a player's deck by its name and where it comes from (`DeckChoice.Origin.PREDEFINED` replaces `STARTER`). The default is still the Northern Realms starter against the Nilfgaard one, and so is the loading screen's preload.

**The sim** gets a deck set `roster`: a Northern Realms deck of the pool against a Nilfgaard one, the pair rotating with the match seed (`:sim:batch --args='2000 9 roster'`).

### Checks

- `DeckPoolTest`: 16 decks, 8 per faction, the starter first; every archetype has game-flow's leader ability and Plan, with Habits; every deck passes `DeckValidator` with no violation; every deck has an English and a Russian name; the names in the files are the dump's.
- `DeckFileTest`: an archetype file and a starter file read as written; a bad Plan, zero copies, an unknown faction or a missing English name are refused.
- `DecksPlayTest`: every deck plays every deck of the other faction, in both seats (128 matches), on a Match Host with the invariants as its audit, and every replay reaches the live hash.
- `:sim:batch` over `roster`: 2,000 random and 200 lookahead-vs-lookahead matches, no failures.
- `FlowControllerTest`, `FlowScreenTest`: free play's choices in both languages, the faction rows, the default opponent. The page was looked at offscreen.

## Consequences

- The Classic deck picker of slice 4 and the Characters of slice 2 read the same pool.
- Monsters, Skellige and Scoia'tael add their eight decks each to `pool.json` when they are released (M14).
