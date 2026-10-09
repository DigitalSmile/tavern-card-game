# ADR 0141 — Every Skellige card's effect entry

Status: Accepted (2026-10-09). After [ADR 0140](0140-effect-drafter-and-the-monsters-entries.md), with its drafter.

## Context

After ADR 0140, Skellige has 217 todo moments in `--pool=scripted`. Raiders of An Craite's 22 entries are hand-written ([ADR 0139](0139-expansion-slice-5d-the-new-starters-effect-entries.md)). Skellige's texts lean on self-damage (Bloodthirst, Berserk), the graveyard (Doomed replays, Discard) and Rain and Storm from the sea.

## Decision

1. **Three reader changes** found by reading the Skellige drafts against their cards:
   - **"Discard"** reads as card play (`DRAW`). Kambi had no verb and was `PRESENCE`.
   - **A Move to or from a deck, a hand or a graveyard** moves a card, not a unit on the board, so it reads as `DRAW`. This covers Blaze of Glory, Tyr: Master of An Skellig and Draig Bon-Dhu, which were `MOVE`. A Move between rows stays `MOVE`.
   - **A damage's targets end at a comma or a full stop as well as at its amount.** "Damage self down to 1, then play all copies …" (Otkell) was a volley because of the later "all".

   Redrafting Monsters into an empty directory with these changes gives the same 163 files, so ADR 0140's entries stand.
2. **`vfx --pool=scripted --draft --faction=skellige`** wrote the 161 Skellige cards that had no entry. 103 have an own moment and 58 are all `class`. Skellige is at own 114, class 125, todo 0, with none over budget.

   | Motif | Cards |
   |---|---|
   | STRIKE | 23 |
   | DRAW | 23 (Doomed replays, Discard, the graveyard) |
   | SPAWN | 17 (Sirens, Crows, Bears) |
   | BOOST | 7 |
   | RAIN | 6 (the sea) |
   | SHIELD | 5 (Armor) |
   | VOLLEY, PRESENCE, HEAL | 4 each |
   | DESTROY | 3 |
   | TRANSFORM, DUEL | 2 each |
   | STORM, PURIFY, BLEED | 1 each |

   I read every own pick against its card. Self-damage cards (Derran, Yustianna) show a strike on themselves, which is what they do. Rain's cards that only count Rain (Bride of the Sea, Rioghan) take the rain look as the sea's signature, as the Wild Hunt's Frost does (ADR 0140).

## Consequences

- `--pool=scripted` is at 1,047 todo: Monsters and Skellige are done, and Scoia'tael follows (ADR 0142).
- Checked on the GPU with the throwaway offscreen test at 0.15 s and 0.35 s: Rage of the Sea (leader, rain), Kraken (storm), Restore (heal), Bjorn Stormursson (duel), Svalblod (volley).
- Tests: `MotifReaderTest` covers Discard, a Move between rows against a Move to the graveyard, and a damage's targets ending at a comma.
