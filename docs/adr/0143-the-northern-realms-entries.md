# ADR 0143 — Every Northern Realms card's effect entry; the reader's last cues

Status: Accepted (2026-10-10). After [ADR 0142](0142-the-scoiatael-entries.md), with ADR 0140's drafter. The owner asked to go on with the first release's factions.

## Context

After ADR 0142, `--pool=scripted` has 818 todo moments, all in the first release's factions: Northern Realms 263, Nilfgaard 211 and Neutral 344. The starter decks' entries of Northern Realms and Nilfgaard, and Tactical Advantage's, are hand-written (ADR 0070). I read all three factions' drafts before writing any of them into the sources, so this round's reader changes come together here.

## Decision

1. **Reader changes**, from reading the Northern Realms, Nilfgaard and Neutral drafts against their cards:
   - **Spying** reads as `SEIZE`, the arcane look of taking a unit over. It is Nilfgaard's signature status: Fergus var Emreis and Treason.
   - **"Set … power"** reads as `TRANSFORM`. This covers Vivienne de Tabris, Wolfsbane, Vincent Meis and King Belohun, which had no verb.
   - **"Give … Doomed"** reads as `BANISH`'s ghostly look (Gaunter O'Dimm).
   - **Cataclysm** is a hazard and reads as `DREAM`'s fire, which matches its red cinders in the weather (ADR 0069). This covers Ragh Nar Roog and Ocvist.
   - **"Draws"** is the draw verb too (Stregobor's "Each player draws").
   - **A Scenario's deploy is its Prologue alone.** Its chapters come with progress, and Endless Voyage's Chapter 1 names a Cataclysm that playing it does not spawn.
2. **Three drafts change with them**, and I drafted them again:
   - Udalryk an Brokvar (Skellige): "Set an enemy unit's power", now `TRANSFORM`;
   - Vincent Meis and King Belohun (Northern Realms), likewise.

   Drafting Monsters, Skellige, Scoia'tael and Northern Realms into empty directories leaves every other drafted file as it is.
3. **`vfx --pool=scripted --draft --faction=northern-realms`** wrote the 157 Northern Realms cards that had no entry. 99 have an own moment and 58 are all `class`. Northern Realms is at own 109, class 183, todo 0, with none over budget.

   | Motif | Cards |
   |---|---|
   | BOOST | 26 (Inspired, Grace, the Knights) |
   | DRAW | 18 |
   | SPAWN | 13 |
   | STRIKE | 11 |
   | SHIELD | 6 (the Shield units) |
   | PURIFY | 5 (Viraxas resetting Orders, Coodcoodak, Tissaia) |
   | TRANSFORM | 5 |
   | PRESENCE | 3 |
   | VOLLEY | 3 |
   | LOCK, DUEL, BLEED | 2 each |
   | HEAL, DESTROY, BANISH | 1 each |

## Consequences

- `--pool=scripted` is at 555 todo: Nilfgaard (ADR 0144) and Neutral (ADR 0145) follow.
- Tests: `MotifReaderTest` covers Spying, a power set, Doomed given, Cataclysm and "draws"; `AbilityClausesTest` covers a Scenario's Prologue.
