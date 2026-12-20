# ADR 0070 — M5 slice 6a: per-card effect entries and their coverage report

Status: Accepted (M5, 2026-10-06). Slice 6 of ADR 0060, split in two: 6a the entries and their report (this), 6b the VFX lab (ADR 0071). Amended by [ADR 0139](0139-expansion-slice-5d-the-new-starters-effect-entries.md).

## Context

Design system 6.5 describes the per-card effects:

- **Definition.** Each card has an entry at `vfx/cards/<cardId>`, one per ability moment: deploy, order, deathwish, passive tick, leader. An entry "extends a class effect and overrides or adds layers"; it may also bring its own assets.
- **Reference.** "Each entry is matched against a capture of the original card being played; the entry stores the capture id."
- **Budgets.** Blocking time up to 1.2 s for a bronze card, 2.0 s for a gold one, 3.0 s for a leader. At most 2,000 particles per effect, at most one distortion layer and two dynamic lights.
- **Coverage.** Each moment is `own`, `class` (the class effect is the right answer, e.g. plain units) or `todo`. The coverage report lists `todo` per faction.
- **Order.** Leaders and gold cards of Nilfgaard and Northern Realms first, then their bronzes.

M5's exit criterion includes: "no card of the starter pool has a `todo` effect entry".

What the game had after slice 5:

- **Units landing.** The scene played the `DEPLOY` class itself when a card landed from a hand on a row.
- **Other events.** The presenter played class cues for other events: Orders (`ORDER`, `LEADER`), hits, boosts and so on.
- **Gaps.**
  - A special card's resolving played nothing.
  - Deathwishes and turn-end abilities played nothing either.
  - No cue knew which card it was for, so nothing could look up a card's entry.
- **No captures.** The reference set is still M0's open item, so there are no captures of the original to match against.

## Decision

### Entries as data (`render.vfx.card`)

1. **One file per card** at `vfx/cards/<cardId>.json` in `:render`'s resources (`CardEffects.DIRECTORY`), listed in `index.txt` because resources cannot be listed. A test checks that the index and the directory agree.
   - **`CardEntry`** holds the card, its name (for the reader) and its moments.
   - **`CardMoment`**: `deploy`, `order`, `deathwish`, `tick`, `leader`.
   - **`MomentEntry`** holds:
     - a `Coverage` (`own`, `class` or `todo`);
     - for an own effect: the class it extends (default: the cue's), its flavor, the layer kinds it drops (`LayerKind`) and the layers it adds;
     - the capture's id, empty until the reference set exists.

   A `class` or `todo` entry can change nothing, and an `own` one must change something.
2. **`EntryCodec`** reads the files. Every layer kind of `Layer` can be written, with emitters named from the `Bursts` catalogue. An unknown member is an error, so a misspelt one never passes silently. Each layer sits on one line of its file.
3. **`CardEffects`** is the registry: the bundled entries, `read(dir)` for a working tree, and `NONE`. `effect(cue, gold, sourced)` plays a cue's card's entry for the cue's moment when there is one, and otherwise the class effect.
4. **`Budget`** (bronze 1.2 s, gold 2.0 s, leader 3.0 s) checks an effect:
   - its time: the end of its last layer, marks on the table aside;
   - its particles, its lights and its distortion layers.

### Cues know their card

1. **`VfxCue.card`** is the card's id (the dump's), or `NO_CARD`.
2. **`SceneCard.card`** is the same. `MatchProjection` sets it for every visible card and every leader. A hidden card has `NO_CARD`. `Marking` keeps it.
3. **Three new classes** cover the moments that had no effect:
   - `CAST`, a special resolving: a flash and a glow of its flavor, a light;
   - `DEATHWISH`: a glow and wisps of its flavor;
   - `TICK`, a passive ability acting: a short glow and a small ring.
4. **The presenter** names the card in every cue of a card's own moment:
   - an `OrderUsed` (`ORDER`, or `LEADER` for a leader);
   - a `SpecialPlayed` (`CAST`);
   - an `AbilityTriggered` for a turn's end or start or a Timer (`TICK`, in a `fast` beat).
5. **A Deathwish plays with its card's destroy.** `AbilityTriggered(DEATHWISH)` comes after the destroy's beat, when the card has already flown to its graveyard. The presenter finds the Deathwishes of the action (`deathwishes`) and adds the `DEATHWISH` cue to the destroy, while the card burns in sight.
6. **`BoardScene`** plays cues and a unit's landing through `CardEffects` (bundled by default, set with `effects(...)`). The landing asks for the card's `deploy` entry.

### The coverage report: `tavern-tools vfx`

`tools.vfx`:

- **`CardMoments`** works out a card's moments from its definition and script:
  - a leader's ability has `leader` alone;
  - every other card has `deploy`, plus `order`, `deathwish` and `tick` (a turn's end or start, a Timer) when its script has them.

  It also gives the class a moment extends (a unit or an artifact lands with `DEPLOY`, any other card resolves with `CAST`) and the card's budget.
- **`VfxCoverage`** builds the report:
  - every moment of the pool, own, class or todo (no entry means todo);
  - counts per faction;
  - own effects over their budget;
  - the entries' moments their card does not have.
- **Pools.** `--pool=starter` covers both starter decks with their leaders and stratagem (40 cards, 55 moments). `--pool=scripted` covers every scripted card (642).
- **Exit status.** Over-budget effects and unneeded moments make it exit 1. With `--strict`, so does a todo.

### The starter pool's entries

| Coverage | Moments |
|---|---|
| Own | 23 |
| Class | 32 |
| Todo | 0 |

I decided the content myself (the owner's rule for content); there are no captures yet to match against.

- **Leaders (own).**
  - Stockpile: dust thrown up, a shake and a gold ring on top of the leader flare.
  - Imperial Formation: a gold ring and a sweep.
- **Gold cards (own):** each one's signature moment.

  | Card | Moment | Effect |
  |---|---|---|
  | Ves | deploy | sparks and a steel flash |
  | John Natalis | deploy | a gold ring and a light |
  | Foltest's Pride | order | a cannon flash with a shake |
  | Dandelion | deploy | gold motes and a glow |
  | Bloody Baron | order | blood droplets and a red glow |
  | Queen Meve | deploy | a royal ring, a light and a glow |
  | King Henselt | deploy | a heavy landing |
  | Odrin | deploy | a crew stomp |
  | Peter Saar Gwynleve | deploy | an arcane ring |
  | Vreemde | deploy | gold motes and a light |
  | Vrygheff | order | a gold ring |
  | Menno Coehoorn | deploy | an arcane ring and glow |
  | Leo Bonhart | deploy | steel sparks, a flash and a light |
  | Cahir Dyffryn | deploy | a dark red glow and embers |
  | Shilard Fitz-Oesterlen | deploy | arcane motes |
  | Joachim de Wett | deploy | a violet sweep |
  | Tactical Advantage | deploy | a gold ring |

  Their other moments are `class`.
- **Bronze specials with a strong identity (own).**
  - Bombardment: fire, embers, a shake, a light.
  - Biting Frost: frost and ice shards.
  - Impenetrable Fog: grey motes, no light.
  - Assassination: blood sparks and a dark flash.
- **Everything else is `class`:** every bronze unit, Winch and Ointment.

The report found one effect over budget while I wrote the entries: Bombardment's embers ran to 1.3 s, and now start at once. Float times made a 1.2 s end read as over 1.2 s, so the check allows 0.1 ms.

## Deferred

- **Captures.** Every entry's `capture` is empty until the M0 reference set exists. Then each own entry is matched against it.
- **Own assets** (flipbooks, meshes, trail strips, decals, sounds): the layers use the shared emitters and shaders until an entry needs more.
- **The rest of the scripted pool:** 819 moments are `todo`. They follow faction by faction, as design system 6.5 orders them, with the VFX lab (ADR 0071).

## Rejected

- **One file for all entries.** Per-card files match design system 6.5's `vfx/cards/<cardId>`. They also keep edits and hot reload to one card, and diffs small.
- **Moments worked out in `:render`.** `:render` sees no rules. The moments come from scripts, so `:tools` works them out, and the scene only looks entries up by card id and cue class.
- **A Deathwish as a beat of its own.** By its event the card is gone, so its effect would play on nothing.
- **Leaving Bombardment's embers late and widening its budget.** The budget is the design's.

## Consequences

- Leaders, gold cards and four specials of the starter decks play their own effects. Specials resolve with a cast, passive abilities tick, and Deathwishes play as their cards burn.
- `./gradlew :tools:run --args="vfx --strict"` reports `todo 0` for the starter pool. M5's exit criterion for effects holds for the starter pool.
- Tests:
  - `EntryCodecTest`: every layer kind; coverage rules; mistakes refused.
  - `CardEffectsTest`: the index against the directory; the bundled entries read; own, class and other cues; directories; file names.
  - `BudgetTest`: the class effects within every budget; each limit; marks not counted.
  - `BoardSceneMotionTest`: a landing and a cue play their card's entry.
  - `CardMomentsTest`, `VfxCoverageTest`.
  - `VfxRunTest`: the starter pool on the real dump is `todo 0` with no errors; a strict failure; options.
  - `PresenterTest`: the cues name their card; cast, tick, Deathwish with the destroy, tick beats.
  - `MatchProjectionTest`: card ids, none for hidden cards. `MarkingTest`: the id is kept.
- Checked on the GPU: seed 42 autoplay at High (Vreemde lands with its gold motes).
