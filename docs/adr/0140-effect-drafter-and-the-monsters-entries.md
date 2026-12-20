# ADR 0140 — The effect drafter, and every Monsters card's entry

Status: Accepted (2026-10-09). After [ADR 0139](0139-expansion-slice-5d-the-new-starters-effect-entries.md). The owner asked to "go with effects": the rest of the three new factions' entries. Builds on [ADR 0070](0070-m5-slice-6a-per-card-effect-entries.md) (entries, coverage, budgets) and [ADR 0071](0071-m5-slice-6b-vfx-lab.md) (the lab).

## Context

- **What is left.** After the starters, `--pool=scripted` has 677 todo moments for Monsters (231), Skellige (217) and Scoia'tael (229), and 818 for Northern Realms, Nilfgaard and Neutral.
  - By ADR 0070's rule, about 290 of the three factions' moments want an effect of their own: per faction 6 leaders, about 90 gold cards and 8 or 9 bronze specials.
  - The rest are bronze units' and artifacts' moments that play the class effect.
- **Too many to write by hand.** For the 60 starter cards I wrote every entry by hand, and the GPU check still found three that read wrongly. Writing the remaining ~1,500 moments that way would be slow and uneven.
- **The text already says what an ability does.** The dump's English ability text names it with a few dozen verbs (Damage, Boost, Consume, Lock, Spawn, …) and hazards (Frost, Fog, Blood Moon, …). The class library (ADR 0063, ADR 0068) already has a look for most of them: a hit's sparks and flash, a boost's green, Lock's steel jolt, Bleeding's blood, Poison's venom.

## Decision

### `tavern-tools vfx --draft` (`tools.vfx.draft`)

1. **`--draft --entries <dir> [--faction <list>]`** drafts an entry for every card of the pool that has none in `<dir>` (only of the listed factions). It writes `<card>.json` and adds the file to the directory's `index.txt`. It never writes over a file, so hand-written and hand-tuned entries stay. It prints each draft (`id name: deploy STRIKE`, or `class`), and then the usual report checks every draft against its budget.
2. **`EntryDrafter`** applies ADR 0070's rule:
   - a leader's ability is `own`;
   - a gold card's signature moment is `own`, and its other moments are `class`. The signature is:
     - a special's or a stratagem's cast;
     - for a unit or an artifact, its deploy when its text has a Deploy or it has no other moment;
     - otherwise the first of its Order, Deathwish and tick;
   - a bronze special's cast is `own`;
   - a bronze unit's or artifact's moments are `class`.
3. **`AbilityClauses`** cuts the English text into each moment's sentences:
   - "Deploy …" goes to deploy, "Order …" to the Order and "Deathwish …" to the Deathwish;
   - a turn's end or start or a Timer goes to the tick;
   - an unmarked sentence goes on with the one before it ("Bonded: Also …");
   - a moment with no sentence of its own reads the whole text (a special, a leader, a passive gold unit).
4. **`MotifReader`** picks the moment's `Motif` from its clause:
   - **A hazard the clause names wins:** Frost, Fog, Rain, Storm, Blood Moon, Dragon's Dream, Clear Skies or a Boon.
   - **Otherwise the verb that comes first wins.** In priority order: Lock; Poison; Bleeding/Drain; Seize/Charm; Banish; Consume; Duel/Clash; Destroy(s); Purify/Reset; Shield/Armor/Resilience; Heal/Vitality; Damage; Boost/Strengthen; Spawn/Summon; Transform; Trigger; Move; then Create/Draw/Play/Return/Swap/Shuffle.
   - **Words that only describe a unit are not verbs:** "takes damage", "damaged", "boosted", "destroyed".
   - **A damage whose targets are many is a volley.** Its targets are the words between "damage" and its amount: all, each, a row, split, random, units, enemies.
   - **With no verb at all** (keyword-only gold units: "Defender.", "Immunity.") the motif is `PRESENCE`.
5. **`Motif`** gives each its layers, in the class library's colour tokens, so a drafted effect reads as the hit or status it shows:

   | Motif | Layers |
   |---|---|
   | STRIKE | steel sparks, a steel flash |
   | VOLLEY | more steel sparks, a flash, a shake |
   | DUEL | two clashes of sparks, a flash on the second |
   | LOCK | a steel flash, a jolt, shards |
   | POISON | venom droplets, a green glow (poison) |
   | BLEED | blood droplets, a red glow (blood) |
   | SEIZE | arcane motes, a violet sweep (arcane) |
   | BANISH | ghostly motes, a pale glow |
   | CONSUME | dark blood, the faction's glow |
   | DESTROY | a fire flash, ember sparks, a shake; embers on a gold card (fire) |
   | PURIFY | white motes, a soft flash |
   | SHIELD | a golden ring and glow |
   | HEAL | green-white motes, a vitality glow |
   | BOOST | a green ring and glow |
   | SPAWN | dust, the faction's motes and glow |
   | DRAW | golden motes and a sweep |
   | MOVE | the faction's sweep and motes |
   | TRANSFORM | the faction's motes, a flash and a sweep |
   | RITUAL | ghostly motes, a violet glow |
   | FROST | ice shards, a cold glow (frost) |
   | FOG | grey motes; the class light dropped and none added |
   | RAIN | blue droplets, a glow |
   | STORM | lightning's flash and sparks (lightning) |
   | BLOOD_MOON | blood droplets, a deep red glow (blood) |
   | DREAM | fire sparks, a glow (fire) |
   | CLEAR | warm motes, a glow |
   | PRESENCE | the faction's ring and glow |

   - **Flavor.** A flavor in brackets is written into the entry only when it is not the faction's own.
   - **The faction's colours** (`Palette`) are its default flavor's (design system 6.1).
6. **`Scale`** sizes a motif by the card's budget:
   - **bronze:** the base counts, from 0.05 s;
   - **gold:** 1.5× the particles and a light in the motif's colour, from 0.1 s;
   - **leader:** 2× the particles, a larger, longer light and a sweep at 0.4 s, from 0.2 s, after the flare has risen.
7. **A drafted glow tints at 0.6.** It lies over the class effect's own glow. On the GPU check, a full-strength one flooded a card with one colour (Crimson Curse, Arachas Nest, Blood Scent) for most of the effect, as Rotfiend's flash did in ADR 0139.
8. **`DraftLayer`** writes the house layout: one layer a line, the shortest decimals.

### The Monsters entries

`vfx --pool=scripted --draft --faction=monsters` wrote the 163 Monsters cards that had no entry. Of these, 102 have an own moment and 61 are all `class` (bronze units and artifacts). The 20 Hungry Hollow entries of ADR 0139 stay as I wrote them. Monsters is at own 114, class 144, todo 0, with none over budget.

| Motif | Cards |
|---|---|
| SPAWN | 23 |
| FROST | 11 (the Wild Hunt) |
| DRAW | 11 |
| BOOST | 11 |
| PRESENCE | 8 |
| BLEED | 7 (the vampires) |
| STRIKE | 7 |
| CONSUME | 6 |
| DESTROY | 4 |
| SHIELD | 3 |
| RITUAL, BLOOD_MOON, BANISH | 2 each |
| TRANSFORM, STORM, PURIFY, LOCK, DUEL | 1 each |

I read each own pick against its card's text. That reading added four cues to the reader:
- Drain reads as Bleeding (Regis: Reborn).
- Clash reads as a duel (Lord Riptide).
- Resilience reads as a Shield (King Chrum, She Who Knows).
- "Trigger … Deathwish" reads as a ritual (Necromancer's Tome).

It also made "destroys" a verb (Predatory Dive). The rest read as their cards. The Wild Hunt cards that name Frost only in a condition (Imlerith's Wrath, Lara Dorren, Caranthir: Golden Child) take the frost look on purpose, as their faction's signature.

## Consequences

- `--pool=scripted` is at 1,264 todo, down from 1,495 (the 231 Monsters moments). Skellige and Scoia'tael follow with the same tool (ADR 0141, ADR 0142); Northern Realms, Nilfgaard and Neutral can follow after.
- A drafted entry is an ordinary file. The lab hot-reloads it and anyone can tune it by hand, and a later draft never touches it.
- The entries' `capture` stays empty until the M0 reference set (ADR 0070).
- Checked on the GPU with a throwaway offscreen test at 0.15 s and 0.35 s: Eredin (frost), Crimson Curse (Blood Moon), Glustyworp (destroy), Arachas Nest (spawn), Blood Scent (leader, Bleeding), Mammuna (banish), Yghern (shield) and Arachas Queen (consume).
- Tests:
  - `MotifReaderTest`: the first verb, hazards first, descriptions are not verbs, a volley's targets, the added cues.
  - `AbilityClausesTest`: sentences per moment, continuations, the whole text for an unmarked moment, tick markers.
  - `EntryDrafterTest`: ADR 0070's rule for leaders, gold units (deploy, then Order, Deathwish, tick), bronze specials, bronze units and artifacts.
  - `EntryDraftTest`: every motif at every scale in every faction reads back through `EntryCodec` and keeps to its budget over every class it may extend; flavors only when not the faction's; fog unlit; class moments; a leader's light and sweep; number format.
  - `DraftWriterTest`: never over a file, the index sorted with its comments, no index made where there was none.
  - `VfxRunTest`: `--draft` on Hungry Hollow into an empty directory (20 entries, Monsters todo 0, a second run drafts nothing); the options.

## Rejected

- **Writing every entry by hand.** About 290 own effects for the three factions alone, before the 818 moments of the first release's factions. The drafter does the reading, and hand-tuning stays open for the cards that deserve more.
- **Drafting at runtime instead of into files.** Design system 6.5 wants per-card files that the lab edits and a capture is matched against, so the entries stay data.
- **An override table for the drafter.** A drafted file is the override: edit it and later drafts leave it alone.
