# ADR 0211 — Refactoring phase 1d: the giant test classes split

Status: Accepted (2026-10-18). Slice 1d of phase 1 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0210](0210-refactoring-phase-1c-shared-test-fixtures.md). Phase 1 is done.

## Context

Two app test classes held a whole screen each: `MatchScreenTest` had 1,250 lines and 33 tests, and `FlowScreenTest` had 1,000 lines and 36 tests. Three base-set card test classes ran to 800–900 lines each. Cards had one parameterized test file, while dozens of tests built two variants of one situation by hand.

## Decision

- **The match screen's tests are five classes over one base.** `MatchScreenTestBase` (package-private, abstract) opens the screen. It holds the queued AI, the stub premium cards and faces, `settle()`, `answerTheAi()` and the coordinate helpers. The tests are split by subject:
  - `MatchScreenInputTest` (9): hover, zoom, drag and keys;
  - `MatchScreenMenuTest` (4);
  - `MatchScreenPanelsTest` (11): picker, browser, inspect view, panes and messages;
  - `MatchScreenTurnTest` (7): the deal, the coin, a round and the result;
  - `MatchScreenBanterTest` (2).

  The pointer tests that model a real mouse now live in `MatchScreenInputTest`.
- **The flow's tests are seven classes, one per page, over `FlowScreenTestBase`:**
  - `FlowScreenMenuTest` (8);
  - `FlowScreenRandomGameTest` (4);
  - `FlowScreenFreePlayTest` (7);
  - `FlowScreenLoadTest` (6);
  - `FlowScreenSettingsTest` (2);
  - `FlowScreenDecksTest` (2);
  - `FlowScreenBuilderTest` (7).
- **Every moved test kept its body.** The tests were moved by line ranges. The only edits are the bases' fields and helpers, which became package-private.
- **The Skellige, Monsters and Scoia'tael base sets are split by colour.** Each faction has one class for its specials and artifacts, one for its golds and one for its bronzes, checked against the dump's colours. The helpers two classes share are in a package-private `…BaseSetFixtures`. Scoia'tael's private `ofCard` was the same as `Harness.instancesOf`, and that is used instead.
- **15 card tests are parameterized:** in each, one method built the same situation twice and checked it the same way. Each case is now a row of a `@CsvSource` or `@MethodSource`, with the old message as a `why` column. In a few of them the plain case now also calls the setter, with the value it already had. The other 100 tests that build several variants check different things in each, and stay as they are.

## Consequences

- The app's tests stay at 521. The cards' tests run 1,332 times instead of 1,317, one more case per parameterized test, and no check disappeared.
- The older ADRs that name `MatchScreenTest`, `FlowScreenTest` or the three base-set classes are history; the classes are now the ones above.
- Phase 2 follows: the stale documentation.
