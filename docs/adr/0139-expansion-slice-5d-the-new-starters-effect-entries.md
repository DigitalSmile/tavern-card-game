# ADR 0139 — Expansion slice 5d: the effect entries of the Monsters, Skellige and Scoia'tael starters

Status: Accepted (2026-10-09). Slice 5 of the expansion ([ADR 0109](0109-expansion-plan-and-slice-1-three-starter-decks.md)), after 5c ([ADR 0136](0136-expansion-slice-5c-the-characters-avatars.md)). ADR 0109 deferred "the new starters' per-card effect entries" to this slice. Amends [ADR 0070](0070-m5-slice-6a-per-card-effect-entries.md)'s `starter` pool. The owner deferred the premium playback model ([ADR 0138](0138-premium-intro-and-loop.md)) and asked for this slice next.

## Context

- **The starter pool.** `tavern-tools vfx --pool=starter` covered the first release's two starters only (`VfxRun.FIRST_RELEASE`, Northern Realms and Nilfgaard: 40 cards, 55 moments, todo 0). Hungry Hollow, Raiders of An Craite and Elven Vanguard (ADR 0109) had no entries. All 70 of their moments were `todo` and played their class effect in the faction's default flavor (design system 6.1: Monsters blood, Skellige frost, Scoia'tael nature).
- **The scripted pool.** `--pool=scripted` reports 747 todo moments for the three factions. Design system 6.5 orders the work "leaders and gold cards first, then their bronzes". The starters are the decks a new player meets first.
- **No captures.** The M0 reference set still does not exist, so as in ADR 0070 nothing can be matched against the original.

## Decision

1. **The `starter` pool is all five starter decks** (`StarterDecks.all()`: 100 cards, 125 moments). `FIRST_RELEASE` is gone. `--strict` now holds every starter to todo 0.
2. **60 new entries** in `render/.../vfx/cards`, one per card of the three decks, listed in `index.txt`. The content follows ADR 0070's rule, decided by me (the owner's rule for content):
   - **Leaders: own.**
     - Carapace: a chitin ring and the Veil's violet glow.
     - Reckless Flurry: scattered steel sparks, a shake and a frost sweep.
     - Guerilla Tactics: a swirl of leaves and a green sweep.
   - **Gold cards: own on their signature moment, `class` on the others.**

     | Card | Moment | Effect |
     |---|---|---|
     | Abaya | deploy | ghost-green motes and a glow |
     | Imperial Manticore | deathwish | venom droplets and a green light (poison) |
     | Miruna | deathwish | violet motes and a sweep (arcane) |
     | Werecat | deploy | red claw sparks and a flash |
     | Toad Prince | deploy | swamp droplets and a glow (poison) |
     | Ozzrel | deploy | ash, a dark red glow and light |
     | Kayran | deploy | ink droplets, dust, a heavy shake, a violet glow |
     | Mourntart | deploy | ghost motes and ash, a green glow |
     | Djenge Frett | deploy | Lock's steel flash and jolt, sparks |
     | Jutta an Dimun | deploy | a steel ring and an icy glow |
     | Blueboy Lugos | deploy | ice shards and a glow |
     | Donar an Hindar | deploy | a steel flash, sparks and a light |
     | Madman Lugos | deploy | embers and a rage glow (fire) |
     | Hjalmar an Craite | deploy | an ice ring, a heavy shake and a light |
     | Hemdall | deploy | a lightning ring, flash, light and shake (lightning) |
     | Wild Boar of the Sea | deploy | sea spray, a sweep and a heavy shake |
     | Malena | order | a green sweep and leaves |
     | Ciaran aep Easnillen | deploy | Lock's steel flash and jolt, then a green sweep |
     | Ida Emean aep Sivney | deploy | a pale green ring, a glow and a light |
     | Milva | deploy | steel sparks and a flash, a green glow |
     | Yaevinn | deploy | sparks and a green glow |
     | Isengrim Faoiltiarna | deploy | a gold ring, a green glow and a light |
     | Toruviel | deploy | sparks and a green flash |
     | Milaen | deploy | sparks and leaves |

   - **Bronze specials with a strong identity: own.**
     - Hideous Feast: blood droplets and a red glow.
     - Predatory Dive: a red sweep, a shake and dark motes.
     - Gutting Slash: blood and a steel flash (blood).
     - Mardroeme: mushroom-violet spores, then a boost glow.
     - Waylay: an arrow's steel sparks and flash, leaves.
   - **One bronze unit: own.** Rotfiend's Deathwish is the card's whole picture (it bursts), so it gets venom droplets and a shake (poison). The rule's other bronze units are `class`.
   - **Everything else is `class`:** the other bronze units' deploys, Orders (Slyzard, Savage Bear), Deathwishes (Foglet, Bridge Troll) and ticks (An Craite Warcrier), and the gold cards' other moments.

   Where an effect gives a status (Lock, Veil), it uses that status's own colours from the class library (ADR 0068), so the two read as one.

## Consequences

- `./gradlew :tools:run --args="vfx --strict"`: 100 cards, 125 moments, own 56, class 69, todo 0; every faction todo 0; no effect over budget.
- `--pool=scripted` drops from 747 to 677 todo moments for the three factions.
- While I wrote the entries, the report caught Predatory Dive at 1.6 s, over its 1.2 s bronze budget, because its ash lives long. Short dark motes replaced the ash.
- Checked on the GPU with a throwaway offscreen test (`BoardRenderer`, 0.15 s and 0.35 s into the effect). My first "dark" glow (Kayran, Djenge Frett, Ciaran) read as pink on the bloom, so Lock's steel jolt and a violet ink took its place. Mourntart's first dissolve track made a landing card look as if it were leaving, so it became a glow. A venom flash on Rotfiend and the Manticore doubled the Deathwish class's glow into a flat green card, so it went. The lab (`--lab-card=<id>`) plays every entry within its budget.
- Tests:
  - `VfxRunTest.theStarterPoolHasNoTodoAndKeepsToItsBudgets`: the pool is 100 cards and 125 moments, every starter faction is in the report, and there is no todo list.
  - `VfxRunTest.everyStartersLeaderPlaysAnEffectOfItsOwn`: the five starters' leaders are `own`.
  - `VfxRunTest.aTodoFailsAStrictRunAndAnEntrysUnknownMomentAnyRun`: todo 124 with one entry.
  - `CardEffectsTest`: the index and the directory agree, and the 100 bundled entries read.

## Deferred

- **Captures**, as in ADR 0070: on the M0 reference set.
- **The three factions' other cards** (677 moments) follow with the lab, leaders and gold cards first.

## Rejected

- **Own effects for every bronze unit.** The class effect in the faction's flavor is the design's answer for plain units (ADR 0070). Rotfiend is the one exception, because its burst is the card.
- **Keeping the starter pool at two decks and adding a third pool.** The starter pool is M5's exit criterion and the decks a new player meets. The expansion's starters belong in it.
