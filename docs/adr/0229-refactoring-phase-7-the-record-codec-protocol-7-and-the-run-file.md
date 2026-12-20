# ADR 0229 — Refactoring phase 7: one record codec in :json, protocol 7, and the Run file on adapters

Status: Accepted (2026-10-18). Phase 7 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0228](0228-refactoring-phase-6-3-card-scripts-abilities-rule-set-withers.md). Supersedes in part [ADR 0202](0202-m13-slice-4a-multiplayer-cups.md): `CupSeries` carries a `SeriesOutcome`, and the Series' sides are named on the wire.

## Context

Three problems with the codecs:

- **The wire codec.** `net.wire.WireCodec` wrote, read and checked the wire's records with three parallel if-chains, and it could not carry a generic record.
- **The wire's records** paired the two sides of a Series as two-element `List`s and named a side by 0 or 1 in an `Optional<Integer>`. `CupSeries` had about 10 flat fields for its outcome.
- **`RunCodec`** wrote and read the Run file by hand in about 430 lines.

The constraints:

- Every Run file the game has written must read to the same Run.
- The wire may change, which is the protocol's bump, but nothing played over it may.

## Decision

### `json.codec`

The record codec lives in `:json`, package `json.codec`:

- **`WireCodec`** keeps its API: `builder()`, `write`, `read`, `check`.
- **`Shapes`** builds one `Shape` tree per type and caches it. The tree is built under a lock and published only when complete.
- **The sealed `Shape`** has a node per kind: scalar, constant, `Maybe`, list, set, map, `Struct` (a record and its members), `Union` (a sealed interface), adapted, mapped, and a reference for types that refer to themselves.
- **One switch** writes and one reads. Generic records have their type variables bound, so `Pair<List<DeckLabel>>` works.
- **The builder's new options:**
  - `via(type, fileType, to, from)`: write a type as another record;
  - `naming(DECLARED | WORDS)`: `WORDS` uses [`Words`](0217-refactoring-phase-5c-words-bundled-json-and-the-tools-common-package.md) for constants, and `Words.ofType` for record names (`HandPicked` → `hand-picked`);
  - `typeMember(name)`;
  - `omitEmpty()`.
- **Errors:** `Adapter.of(write, read)` makes an adapter. An adapter's or a `via`'s refusal becomes a `WireException`.

The wire's settings are as before (names as declared, `@type`, `null` for empty), so unchanged messages are the same text.

### Protocol 7

`Protocol.VERSION` is 7, and a host refuses any other version ("protocol 6, the host speaks 7").

`tournament.series.Pair<T>(a, b)` is a value for each side, with `get(side)` and `of(side -> …)`. On the wire it is `{"a": …, "b": …}`, and a side is `"A"` or `"B"`.

| Record | Change |
|---|---|
| `SeriesView` | `lineups`, `banned`, `chosen`, `forfeits` are `Pair`s; `you` is a `Side`; `winner` is `Optional<Side>` |
| `PlayedMatch` | `winner` is `Optional<Side>` |
| `CupSeries` | `(round, slot, a, b, status, Optional<SeriesOutcome> outcome)`; a bye's outcome is `SeriesOutcome(A, 0, 0, 0, 0)` |
| `SeriesResult` (the host's, not sent) | `winner` is `Optional<Side>`, forfeits and points are `Pair<Integer>`, with `wins(side)` |

There are no new messages. `SeriesHost` and `CupHost` no longer turn sides into ordinals.

### The Run file

`RunCodec` keeps the file's form:

- **File records.** It is written through private file records with the file's members in the file's order. They cover the Run, a finished Cup, the rules and their sealed field rule, the current Cup, played Series and Matches, the Stakes, the payouts and the Modern world.
- **Adapters** are left only for the deck, the Stake, a card moved and the allowances, plus string forms of Tiers, bands, Characters, entrants and replays.
- **Older schemas:** `migrate` lifts schema 1 and 2 to 3, adding schema 2's missing ledger, and then the strict read runs.

The reading is stricter than before:

- unknown members are refused;
- `wins` and `points` must be pairs, and a card moved must be three values;
- a missing `won` or Stakes `on` is no longer read as false.

The game's writers always wrote these, so only a hand-edited file can tell.

One difference in the written text: the old codec wrote a Modern Collection's bound and unbound cards in hash-map order, which changed from one process to the next. The new codec writes them sorted by card id. Reading never cared, so the schema stays 3.

18 saves written by the old codec are test resources:

- Classic at five stages;
- a gathered multiplayer Cup;
- Modern at eight stages, through every kind of escrow;
- schema 1 and 2 files as their writers produced them, which the git history of `RunCodec` confirms.

`RunSavesTest` passed on the old codec first and then on the new one:

- each file reads to its Run;
- the text written is the file, with the Collections sorted;
- the older schemas read to the same Run and write the current file.

## Consequences

- **Sizes:** the codec is 399 lines (`WireCodec`) + 273 (`Shapes`) + 113 (`Shape`) + 75 (`Adapter`). It does more than before: generics, recursion, `via`, naming and empty members. `RunCodec` is 481 lines, with four adapters left of its hand-written JSON.
- **Tests:**
  - json 35 → 47: `WireCodecTest` 11, moved from net and extended; `WordsTest` 1;
  - net 103 → 99: `ProtocolCodecTest` keeps the protocol's own tests;
  - tournament 119 → 124: `PairTest` 2, `RunSavesTest` 2, `RunCodecTest` 1.
- **Checks:** `:net:test` passed three times, with the whole-game scenario tests and tavern-host's.
- **Compatibility:** a client of protocol 6 cannot join a host of protocol 7.
- **Next:** phase 8, the card files' layout, is the last.
