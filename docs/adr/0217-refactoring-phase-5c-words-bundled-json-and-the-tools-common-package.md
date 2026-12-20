# ADR 0217 — Refactoring phase 5c: enum words, bundled JSON and the tools' common package

Status: Accepted (2026-10-18). Part of phase 5 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0216](0216-refactoring-phase-5e-gpu-resource-ownership.md).

## Context

ADR 0204 found three groups of copies outside the game's core:

- **About a dozen conversions between an enum constant and its word.** The codecs, deck files, Character files and command lines each wrote `name().toLowerCase(...).replace('_', '-')` and its inverse.
- **Three readers of a bundled JSON resource:** `ColorTokens`, `MotionTokens` and `CueMap`.
- **The tools' shared pieces:** argument parsing, the `dump` default, picture reading and the grabber's index, spread over the tool packages.

Constraint: every save, deck file, Character file, wire message and tool output keeps its text.

## Decision

### `json.Words`

- `Words.of(constant)` gives a constant's word: lower case, `-` for `_`.
- `Words.find(type, word)` gives the constant whose word matches exactly, or empty.
- `Words.parse(type, word)` throws `JsonException("unknown <type> '<word>'")`, the message `ProfileCodec` and `RunCodec` gave before.

Users:

- **Enum word methods:** the `word()`/`key()` and `parse` of `Payout`, `CupPreset`, `BeliefFlaw`, `Move`, `Mask`, `MemoryKey`, `Plan`, `Easing` and `ToolPool`. Each `parse` keeps its old failure: an `IllegalArgumentException` with its own message, or `CupPreset`'s empty result.
- **The codecs:** `ProfileCodec`, `SaveCodec`, `FinishedRunCodec`, `RecordCodec` and `RunCodec` (faction, placing, bracket, mode, the escrow's reason), and `DeckFile`'s faction.
- **The app's CSS ids built from words:** the same strings as before.
- **Build:** `:ai` gains `:json` as a dependency.

What is written is unchanged; `RunCodecTest` and `ProfileCodecTest` pin the words.

On reading, `RunCodec`'s placing, mode, bracket and reason, and `DeckFile`'s faction, used to accept a word in any case. Now the word must match exactly. The game has only ever written them in lower case, and every enum read there has one-word constants or was already written with `-`, so every existing file reads as before. An unknown word now fails with `unknown placing 'x'`, still a `JsonException`.

Left as they are:

- `RuleVariant` and `OffFaction`: `:rules` takes no dependency on `:json`.
- The readers of hand-written text, which accept any case or another separator: `EntryCodec`, sim's `DeckSet.parse`, `HabitFile`, the Character file's aims. `HabitFile`'s card types read `leader_ability`, so `Words` would change what they accept.
- About 25 one-word `name().toLowerCase` uses, which are not this pattern.

### `JsonReader.resource(anchor, name)`

`JsonReader.resource(anchor, name)` reads a JSON resource beside a class. It throws `IllegalStateException` when the resource is missing, `UncheckedIOException` when it cannot be read and `JsonException` when it is not JSON. Users: `ColorTokens`, `MotionTokens`, `CueMap` and app's `BanterBook`, which had the same copy.

Left as they are:

- `RosterFiles`, whose missing resource is a `JsonException`;
- `CardEffects`, which reads several resources through a function.

### `tools.common`

The tools' shared pieces move to `tools.common`:

- **`Args` and `UsageException`,** from `tools.cli`. `Args` gains:
  - `DUMP` and `dump()`, the `dump` default of five tools;
  - `dataFileOrDefault()` and `requireDataFile()`;
  - `choice(name, type, fallback)` for `--pool`;
  - `cardIds(name)` for `--cards`.
- **`PngFiles`,** from the atlas baker. Its `read` replaces three copies of "ImageIO.read, null is not a picture" in `PlaceholderArt`, `PaletteRun` and `SpriteLoader`.
- **`CardFace`,** from the premium baker. It was shared, not copied.
- **The new `GrabberIndex`:** the grabber's `index.json`, read with its "run tavern-tools grab first" message, and a card's premium video. These were copied in `PremiumSources`, `PremiumIndex` and `VoiceCoverage`.

Notes:

- **Defect D2,** the data file's lookup order, was already fixed in phase 0 ([ADR 0207](0207-refactoring-phase-0-defects-and-hygiene.md)). The documented order is unchanged.
- **`--pool`'s errors:**
  - An unknown pool now says `--pool takes one of starter, scripted, got 'x'`, with the pools in their order.
  - `--pool=` with no word is a usage error. Before, it crashed.
- **Probing** has one home already (`tools.probe`).
- **JDK 25 spot fixes:**
  - `FetchResult.available` is a pattern switch;
  - `RunCodec`'s unused catch parameter is `_`.

## Consequences

- 21 tests more:
  - `WordsTest` 11;
  - `JsonReaderTest` 2;
  - `ArgsTest` 3;
  - `GrabberIndexTest` 3;
  - `PngFilesTest` 2;
  - `RunCodecTest` 1;
  - `ProfileCodecTest`'s faction cases are one fewer.
- A new enum that is written to a file takes its word from `Words`.
- A new tool takes its options through `tools.common.Args`.
