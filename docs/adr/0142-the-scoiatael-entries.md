# ADR 0142 — Every Scoia'tael card's effect entry; the three new factions done

Status: Accepted (2026-10-10). After [ADR 0141](0141-the-skellige-entries.md), with ADR 0140's drafter.

## Context

After ADR 0141, Scoia'tael has 229 todo moments in `--pool=scripted`. Elven Vanguard's 21 entries are hand-written ([ADR 0139](0139-expansion-slice-5d-the-new-starters-effect-entries.md)). Many Scoia'tael texts wait on a play ("Whenever you play a Dwarf, …"; a Scenario's "Progress whenever you play an Elf") and only then act.

## Decision

1. **Two reader changes** found by reading the Scoia'tael drafts against their cards:
   - **"Play" in a trigger is not the effect.** In "whenever/when/after/each time/if … play(s)", the play is what the trigger waits for, so that phrase is left out like "takes damage". Éibhear Hattori ("Whenever you play an artifact, boost …") was `DRAW` and is `BOOST`. Francesca Findabair was `DRAW` and is `SPAWN`.
   - **"Damages"** is the damage verb too. Vernossiel's Deadeyes "damage a random enemy unit": a volley.
2. **Five Monsters and Skellige drafts change with them, and are drafted again.** The four Scenario artifacts (Haunt, The Manor's Dark Secret, In Gedyneith's Shadow, Endless Voyage) read their "Progress whenever you play …" as a draw; now they read their Prologue's Spawn. Rat Catcheress read "Whenever you play a Relict" as a draw and is now `PRESENCE`. Every other drafted file of ADR 0140 and ADR 0141 stays as it was (checked by drafting both factions into an empty directory).
3. **`vfx --pool=scripted --draft --faction=scoiatael`** wrote the 166 Scoia'tael cards that had no entry. 106 have an own moment and 60 are all `class`. Scoia'tael is at own 116, class 134, todo 0, with none over budget.

   | Motif | Cards |
   |---|---|
   | SPAWN | 22 (Deadeyes, Dryads, Rowdy Dwarves) |
   | BOOST | 21 (Harmony, the Dwarves) |
   | STRIKE | 15 |
   | DRAW | 15 (the Traps, Create, the deck) |
   | PRESENCE | 9 (keyword-only: Harmony, Symbiosis, Doomed tokens) |
   | MOVE | 5 |
   | DESTROY | 4 |
   | VOLLEY, TRANSFORM, SHIELD, HEAL | 3 each |
   | POISON | 2 |
   | PURIFY | 1 |

## Consequences

- Monsters, Skellige and Scoia'tael are all at todo 0: own 344, class 403. `--pool=scripted` has 818 todo left, all of them the first release's: Northern Realms 263, Nilfgaard 211, Neutral 344. The same drafter can take them next.
- Checked on the GPU with the throwaway offscreen test at 0.15 s and 0.35 s: Weeping Willow (poison), Gaetan (move), Nature's Gift (leader, Vitality), Shaping Nature: Boost (boost), Barclay Els (shield).
- Known, left as drafted: Pitfall Trap's "split damage equal to its provision cost randomly between all enemy units" names its targets after 48 characters, so it is a strike rather than a volley.
- Tests: `MotifReaderTest` covers the play a trigger waits for and "damages".
