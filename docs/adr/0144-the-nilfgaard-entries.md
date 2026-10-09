# ADR 0144 — Every Nilfgaard card's effect entry

Status: Accepted (2026-10-10). After [ADR 0143](0143-the-northern-realms-entries.md), with ADR 0140's drafter and the reader as ADR 0143 left it.

## Context

After ADR 0143, Nilfgaard has 211 todo moments. Imperial Formation's 22 entries are hand-written (ADR 0070). Nilfgaard's texts are about taking things: Lock, Seize, Spying, Poison, and creating and playing cards from either side.

## Decision

`vfx --pool=scripted --draft --faction=nilfgaard` wrote the 159 Nilfgaard cards that had no entry. 100 have an own moment and 59 are all `class`. Nilfgaard is at own 110, class 123, todo 0, with none over budget. No reader change was needed: I read every pick against its card in ADR 0143's round, which added Spying and "set … power" for Nilfgaard.

| Motif | Cards |
|---|---|
| DRAW | 31 (Create, play from either deck, swap) |
| SPAWN | 15 |
| STRIKE | 11 |
| BOOST | 10 |
| LOCK | 7 (Imprisonment, Collar, Auckes, Vattier, Admiral Rompally) |
| SEIZE | 6 (Seize, Spying: Fergus, Treason, Sweers, Enslave) |
| PRESENCE | 5 |
| TRANSFORM | 4 (Letho: Kingslayer, Vivienne, Beauclair, Urcheon) |
| POISON, DESTROY | 3 each |
| PURIFY | 2 |
| SHIELD, MOVE, BANISH | 1 each |

Seize and Spying draw in the arcane flavor, which is Nilfgaard's own (design system 6.1), so their entries name no flavor.

## Consequences

- `--pool=scripted` is at 344 todo, all of them Neutral (ADR 0145).
- Checked on the GPU with the throwaway offscreen test at 0.15 s and 0.35 s: Fergus var Emreis (Spying), Imprisonment (leader, Lock), Vivienne de Tabris (power set) and Bribery (create and play).
