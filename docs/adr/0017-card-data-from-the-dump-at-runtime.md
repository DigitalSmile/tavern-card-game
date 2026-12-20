# ADR 0017 — Card data from the dump at runtime

Status: Accepted (M2, 2026-10-04). Supersedes the "reference definitions" part of ADR 0006–0013 and decision 1/4 of ADR 0003 (`cards.json` as the runtime source). Updated by [ADR 0237](0237-prepare-card-data.md).

## Context

Until now every script carried a copy of its card's values next to the behaviour:

```java
unit(GERALT_OF_RIVIA, "Geralt of Rivia", NEUTRAL, GOLD, 3, 0, 10, CardScript.builder()…)
```

Categories, keywords and the token flag lived in `ReferenceTags`, a 340-line table that `scripts/reference-tags.py` regenerated from card-import output. These "reference definitions" let tests, the demo decks and the fuzzing batches run without the dump. A test (`referenceMismatches`) compared them with the dump when it was present.

The owner asked to drop the hardcoding and use `data.json` at runtime. The copies were a second source of truth for 325 cards, with a generator step to keep them in line. They also stood in the way of the plan's "values as in the dump" (plan section 1): a new dump version would have meant re-editing code.

## Decision

1. **The game reads `data.json` itself.** `cards.data.CardData` reads the card database dump once per process and builds the `CardPool` (stats, types, colors, rarities, categories, keywords, tokens, art and audio ids, related cards) and the English and Russian `StringTable`s. Nothing reads `cards.json` any more.
2. **Where the dump is:** `cards.data.DataFile` checks the system property `tavern.data`, then the environment variable `TAVERN_DATA`, then `./data.json`. Gradle passes `-Dtavern.data=<repo>/data.json` (or `$TAVERN_DATA`) to every test and `JavaExec` task. The file stays git-ignored (CD PROJEKT RED data). Without it, `MissingCardDataException` says how to provide one.
3. **The dump reader moved from `:tools` to `:cards`** (package `cards.dump`: `DumpReader`, `DumpCard`, `DumpMapping`, `ExclusionRules`, …). `CardPool.from(Dump, AbilityScripts)` applies the faction filter and the mapping that card-import used to apply. `:tools` depends on `:cards`.
4. **A script is only an id and behaviour.** `ScriptedCard(int id, CardScript script)`, built with `card(ID, CardScript.builder()…)`. The constants (`GERALT_OF_RIVIA = 112103`) stay: scripts need ids to refer to each other (spawned tokens, Create filters, Crew partners). Comments still quote the ability text each script implements. `ReferenceTags`, `ScriptRegistry.referenceCatalog/reference/label/referenceMismatches` and `scripts/reference-tags.py` are gone.
5. **The id guard is now a name check.** Without the copied stats, a typo in an id would silently attach a script to another card. `ScriptRegistryTest` checks three things:
   - every card constant's name equals the dump's English name, comparing letters and digits only, with accents removed (`SILE_DE_TANSARVILLE` ↔ "Síle de Tansarville");
   - every script class holds only cards of its own faction;
   - every constant has a script.

   All 325 matched on the first run.
6. **Tests and demos use the real pool.** The card tests' `Harness`, the starter deck tests and the sim's demo decks resolve card ids against `CardData.standard().pool()`. Synthetic cards stay where they are really synthetic: the rules engine's `TestCards`/`TestScripts`, and the M1 vanilla decks (`DemoDecks`, ids 910000+).
7. **Without `data.json` the card tests fail rather than skip.** A silent skip of 300 card tests would hide breakage, and the repository has no CI that lacks the dump. The pool, string, dump-reader and card-import tests use a synthetic six-card dump that is committed as a `:cards` test fixture (`cards.fixture.FixtureDump`), which `:tools` tests share.
8. **card-import becomes a report.** It builds the pool with `CardPool.from` and the standard scripts, and still writes `cards.json` (schema 2, now with `implemented`), the string tables and `keywords.json` for inspection. It also prints the coverage report. The game doesn't read these files.

## Consequences

- One source of truth: changing dumps changes card values without touching code. A card whose dump values change in a way its script can't handle shows up in the card tests.
- Loading the 22 MB dump takes about 1.5 s on a cold JVM, once per process (tests, console, batches).
- Same matches: with the dump's values the scripted random batch (10,000, seed 1) is still 5,549 / 4,205 / 246; the starter random batch 5,091 / 4,605 / 304; the starter tier 1 mirror (1,000, seed 1) 548 / 433 / 19; keyword and utility batches unchanged (5,816 / 3,957 / 227 and 5,389 / 4,313 / 298).
- Create offers now come from the pool in card-id order (before: script registration order). The set of offerable cards is the same, but the order feeds the match PRNG, so decks with Create cards play differently. The standard batch (10,000, seed 1) went from 5,766 / 3,893 / 341 to 5,716 / 3,924 / 360, 0 failures.
- Runtime premium flags are `false` for now: the dump has no premium information. The asset layer (M3+) will set them from the grabber's index or the premium manifest. card-import still takes `--grabbed` for its report.
- Adding a script no longer needs a generator run: write `card(ID, …)` with an `ID` constant named after the card, and the name check catches a wrong id.
