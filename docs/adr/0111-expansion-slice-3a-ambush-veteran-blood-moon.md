# ADR 0111 — Expansion slice 3a: Ambush and the Traps, Veteran, Blood Moon; the base sets complete

Status: Accepted (2026-10-09). Follows [ADR 0110](0110-expansion-slice-2-base-sets-and-archetype-decks.md) (slice 2). The content decisions are mine (`tavern-decide-content`).

## Context

Slice 2 scripted the three base sets but for the cards that need something the engine lacked: Dettlaff van der Eretein (the Blood Moon row effect), the Skellige Veterans (An Craite Greatsword, King Bran, Eist Tuirseach, Draig Bon-Dhu) and the Scoia'tael Ambush cards (Serpent, Pitfall, Crushing and Incinerating Traps, Mahakam Horn, Iorveth, Iorveth's Gambit, Eldain, Elven Scout). Slice 3 of the plan (ADR 0109) is "the expansion sets by keyword, the primitives first". The rest of slice 3 is ten sets per faction, about 330 cards; it is split into sub-slices, one ADR each.

| Sub-slice | What |
|---|---|
| 3a (this ADR) | The deferred base set cards and their primitives (Ambush, Veteran, Blood Moon), and the deck they unlock, `st-traps` |
| 3b | Thronebreaker and Crimson Curse for the three factions: their leaders make six of the seven missing decks (`mo-vampires`, `mo-relicts`, `sk-selfwound`, `sk-fury`, `st-elves`, `st-harmony`) |
| 3c… | The later sets (Way of the Witcher, Iron Judgment, Merchants of Ofir, Master Mirror, Price of Power, Uroboros, Cursed Toad) and the tokens they make; `st-symbiosis` once its Symbiosis units are in |

## Decision

### Ambush: face-down cards

The client's glossary: "Ambush: played face down, then flips over when the ability's condition is met. Spring: manual activation of a face-down Trap. Spring is activated automatically on a Trap played next to an Artifact. Cards with Spring are flipped over after use."

- **State.** `GameState.faceDown(id)` is board data (cleared when the card leaves the board, in the hash). The golden replay's hash is `e1c5b1353a3eeec5`; the match is unchanged.
- **Script.** `CardScript.Builder.ambush()` marks a card that is played face down: `placePlayed` emits `FacedDown` before its `CardPlayed`, sets the flag and runs no Deploy. Its conditions are ordinary reactions (or a Timer) that check `ctx.faceDown()` and call `ctx.flip(step[, memo])`. The `Flip` effect turns the card face up (`CardFlipped`), runs the step, then the new reaction `CARD_FLIPPED` ("whenever an allied Trap is triggered"); it fizzles when the card is face up by then, so a condition met twice triggers once.
- **Spring** is the card's Order with `Availability.SPRING` (usable while face down): `OrderSpec.once()`, so it counts for Initiative and waits a turn without Zeal like any Order. Played next to an artifact, the engine fires that Order at once (no charge spent; it is face up afterwards). `ScoiataelKeywords.trap(ambush, spring)` builds a Trap: the Ambush as step 1, the Spring as step 2.
- **A Transform of a face-down card** shows it first (`CardFlipped` before `CardTransformed`, no `CARD_FLIPPED`).
- **Hidden information.** The host's `Tracker` follows `FacedDown`/`CardFlipped`: a face-down row card is visible only to its holder; the `Redactor` hides its card id in `CardPlayed` and Identifies it to the others when it flips or leaves the rows for a public zone (not when it goes back to a hand). `Snapshot.Seen.faceDown` tells a screen. The AI's `Determinizer` deals the opponent's face-down cards among their hidden Ambush cards (with none hidden, from the traps of the decks a belief holds), so the search knows a trap lies there, not which.
- **The screen** draws a face-down card's back for both players; its holder still reads it on hover. The log says "You set X face down …", "The opponent sets a card face down …", "X flips face up" (`Msg.LOG_YOU_SET_FACE_DOWN`, `LOG_OPPONENT_SETS_FACE_DOWN`, `LOG_FLIPPED`); the hover panel of the other player's face-down card says "A face-down card" (`FACE_DOWN_CARD`).

### Veteran

"At the start of the second and third round, increase the base power of this unit by 1." `SkelligeKeywords.veteran(builder)` adds it as a round-start ability (wherever the card is, not banished), `triggerVeteran(ctx, target)` is "trigger the Veteran ability" (King Bran at the game's start, Draig Bon-Dhu from the graveyard). No engine change: slice 2's base power does it.

### Blood Moon and excess damage

- `RowEffect.BLOOD_MOON` (appended): at the start of the row owner's turn, a random unit on the row gets Bleeding (2), or 2 damage if it already bleeds. Expected damage for the AI: 2 a turn. Shupe's "random row effect" may now draw it (rules.md item 112).
- `Weather.BLOOD_MOON` (code 7): the design's Blood Moon, a glowing red volume over ground stained dark red (`board.frag`); Cataclysm keeps its embers and scorched ground. The cue map draft (ADR 0041) has its `row.blood_moon.start` and `.loop`: 87 cues.
- `Reaction.EXCESS_DAMAGE` (appended): damage destroyed a unit with some to spare; amount: the excess (King Bran).

### The cards

`cards.script.monsters.MonstersBloodMoonCards` (Dettlaff), `cards.script.skellige.SkelligeVeteranCards` (4), `cards.script.scoiatael.ScoiataelAmbushCards` (9). The Monsters, Skellige and Scoia'tael base sets are now complete: every `BaseSet` and `Unmillable` card of the five factions and Neutral is scripted.

A fix on the way: White Frost's "whenever you play a Wild Hunt unit opposite Frost" read the played unit's row while an Incinerating Trap had already destroyed it; it now checks that the unit is still on the board.

### The deck: `st-traps`

| Deck | Name (en / ru) | Leader | Plan | Cards · units · provisions |
|---|---|---|---|---|
| `st-traps` | Hidden Snares / Скрытые силки | Precision Strike | `adaptive` | 27 · 19 · 156/164 |

Seven Traps (Serpent, Pitfall, Mahakam Horn, Crushing ×2, Incinerating ×2), so Iorveth's Gambit lets you choose; Elven Scouts and Iorveth to trigger and replay them, Eldain to turn the sprung ones into Deadeyes; Elves around them (Brigade, Officer, Bowman, Archer, Wardancer, Isengrim, Yaevinn, Toruviel, Malena, Ida Emean). Habits, from game-flow's "A trap before every pass; weak traps as decoys": play Traps and Spring them; bronze Traps in Round 1, golds held. The pool has 33 decks (5 Scoia'tael); six archetypes wait for slice 3b, `st-symbiosis` for the Symbiosis units.

### Interpretations

rules.md items 320–332, to verify against the client.

## Consequences

- 14 scripts more; the base sets are complete. The engine has face-down cards end to end: rules, the host's Views, the AI's samples, the screen and the log.
- A Trap's Spring keeps its controller's turn open after their card (a usable Order), so the turn ends with End turn, as with any Order.
- Tests: `CuesRunTest` and `CueCatalogTest` (87 cues), `AmbushTest`, `BloodMoonAndExcessDamageTest`, `ReplayRunnerTest` (the hash), `RedactorTest` (face-down cards and their flip), `DeterminizerTest` (face-down identities), `ScoiataelAmbushCardsTest` (16), `SkelligeVeteranCardsTest` (6), `MonstersBloodMoonCardsTest` (2), `ScriptRegistryTest`, `DeckPoolTest` (33 decks), `RosterFilesTest`, `DecksPlayTest`, `EventLinesTest`, `MatchProjectionTest`, `WeatherTest`.
- Next: slice 3b, Thronebreaker and Crimson Curse with their leaders and six archetype decks.
