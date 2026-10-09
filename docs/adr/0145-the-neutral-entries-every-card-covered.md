# ADR 0145 — Every Neutral card's effect entry: every scripted card covered

Status: Accepted (2026-10-10). After [ADR 0144](0144-the-nilfgaard-entries.md), with ADR 0140's drafter and the reader as ADR 0143 left it. It finishes the "per-card effect entries" work of design system 6.5 for the scripted pool (ADR 0070 left 819 moments todo).

## Context

After ADR 0144, the only todo moments left in `--pool=scripted` are Neutral's 344. Neutral has the most specials: weather and boons, the classic spells (Alzur's Thunder, Scorch, Clear Skies), the witchers, the dragons and the Shupe tokens. Its default flavor is physical (design system 6.1).

## Decision

1. **`vfx --pool=scripted --draft --faction=neutral`** wrote the 285 Neutral cards that had no entry. 252 have an own moment and 33 are all `class`. Most Neutral cards are gold or specials, and the bronze units are few.

   | Motif | Cards |
   |---|---|
   | DRAW | 45 |
   | BOOST | 40 |
   | STRIKE | 30 |
   | SPAWN | 23 |
   | VOLLEY | 20 |
   | DESTROY | 18 (Scorch, Geralt, the curses) |
   | PRESENCE | 17 (Shupe's adventures, keyword-only tokens) |
   | TRANSFORM | 11 |
   | PURIFY | 9 (Reset: Spores, Mandrake, Geralt: Yrden) |
   | SHIELD, LOCK, BANISH | 6 each |
   | MOVE, DREAM | 4 each |
   | HEAL, FROST | 3 each |
   | POISON, BLEED | 2 each |
   | STORM, SEIZE, RAIN | 1 each |

2. **Two entries tuned by hand**, because their names say more than their texts:
   - **Clear Skies** says only "Boost all units on an allied row by 1", so it drafted as a boost. It clears the weather, so it shows the `CLEAR` motif's warm motes and glow first, then the boost's green ring at 0.3 s.
   - **Alzur's Thunder** says only "Damage a unit by 5", so it drafted as a steel strike. It is a lightning spell, so it now has lightning's flash and sparks and a shake (lightning flavor).

   A later draft never touches them (ADR 0140).
3. **A test keeps the pool covered.** `VfxRunTest.everyScriptedCardHasItsEntryWithinItsBudgets` runs `--pool=scripted --strict` on the bundled entries: 1,620 moments, own 818, class 802, todo 0, none over budget. A newly scripted card without an entry fails it, and `--draft` is the way to add one.

## Consequences

- **Every scripted card of the five factions and Neutral has its effect entry.** That is 1,191 cards and 1,620 moments: own 818, class 802, todo 0. The game plays each card's own effect where it has one, and the class effect elsewhere by design, not as a placeholder.
- **M5's "per-card effect entries" item is done for the whole pool**, not just the starters. What M5 still needs is unchanged: the entries' captures against the M0 reference set, own assets (flipbooks, sounds) where a card earns them, and an audio pack.
- Checked on the GPU with the throwaway offscreen test at 0.15 s and 0.35 s: Clear Skies, Scorch, Alzur's Thunder (before its tuning), Dragon's Dream and Curse of Envy (leader).
