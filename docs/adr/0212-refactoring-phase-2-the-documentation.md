# ADR 0212 — Refactoring phase 2: the documentation says what is

Status: Accepted (2026-10-18). Phase 2 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0211](0211-refactoring-phase-1d-the-giant-test-classes-split.md).

## Context

ADR 0204's audit found three things wrong with the documentation:

- about 35 comments that contradicted their code;
- about 120 files whose comments told the code's history (milestones, slices, calibration runs) instead of what it does;
- project documents that kept history in present-tense text. STATUS.md was 257 KB, the README's module rows ran to 3–11 KB each, and the ADRs had no index and few back-links.

Phase 2 applies ADR 0204's two documentation rules:

- A `///` comment describes the code as it is.
- "For now", "until Mx" and "(slice N)" stay only where they name something still open.

## Decision

### Comments

The comments were fixed module by module, in parallel: json/rules/cards, ai to tournament, and app/render/audio/tools. Only `//` and `///` lines changed, which was checked on the diffs, and two usage texts.

- **ADR 0204's list of wrong statements is fixed, each checked against the code.** Examples:
  - `UseLeader` was "not legal yet";
  - `PlayCard` was "units only", where artifacts play too;
  - summoning was "from the deck" only;
  - `RunCodec` showed schema 1 and 2 where the code writes 3;
  - `SeriesView` numbered entrants as the lobby does, not by Series side;
  - `CueMap` and `:audio` described a mixer and playback that do not exist;
  - `TavernApp` described the menu of M7;
  - `Msg` and `Texts` said they held the HUD's texts only.
- **More wrong statements were found on the way**, among them:
  - `Engine.isPlayable` left out artifacts;
  - `SkelligeBaseSetCards` called its Veteran cards deferred, though they are scripted;
  - `SpikeA` gave a run command that starts the game instead;
  - `LightRig` said the HDR pipeline "comes later";
  - `ConsoleMatch` and `BatchRunner` listed six deck sets of the twenty;
  - `BudgetFiles` named the exit test that ADR 0208 retired.

  The two tool usage texts are fixed too: card-import reports and converts nothing, and the media probe's text no longer names Spike C.
- **History is gone from about 190 files' comments:** the card classes' "M2 slice N" headers, the demo decks' batch numbers, the Ladder's and the Bands' calibration narrative, `ReplayRunnerTest`'s dated changelog (one sentence now says what the golden hash pins), and the M-tags of the build files' headers.

  Kept:
  - ADR pointers;
  - the names of exit criteria the exit tests check;
  - format versions the code still reads;
  - game-patch citations;
  - "M13 slice 4b/5", which names open work.

### Project documents

- **STATUS.md** is cut from 257 KB to 10 KB. It holds a one-sentence "Last updated", the milestone table one line each, Next, the open items, the test count, and links. The 962 "Done" bullets are in the ADRs and in git. Their 51 unchecked items were sorted:
  - 19 still open: an "Open items" list, each with its ADR;
  - the reference set and the audio pack: "Waits on the owner's inputs" in Next;
  - done or superseded since: dropped. Examples are the pause menu's Settings, difficulty, the loading screen's boards, the old calibration runs, and `LoadingScreenTest`'s timing.
- **The findings from the dump and the site** are in `docs/findings.md`.
- **The batch reference figures** (17 bullets: seeds and outcomes per deck set) are in the ADRs their slices belong to, under "Reference batches".
- **The README** is cut from 45 KB to 17 KB:
  - each module row is one sentence with its ADR;
  - the introduction no longer calls Characters, tournaments and multiplayer "planned";
  - the run arguments, keys and the screen's notes live only in `docs/render.md`, whose argument table gains `--windowed`, `--think` and the lab's three;
  - the console commands lost their milestone tags.
- **The ADRs:**
  - `docs/adr/README.md` is their index. The root build's `adrIndex` makes it from each ADR's title and Status line, listing the later ADRs that amend, supersede, replace or re-pin one. `checkAdrIndex`, part of `check`, fails when it is out of date.
  - 27 amended ADRs gained the back-link their Status line lacked ("Amended by", "Superseded in part by", "Its pin updated by"). That includes the pairs 0049/0053 and 0056/0066.
  - ADR 0107's Status line, which grew with every calibration run, is one sentence that points to the run sections.
  - ADR 0001 notes how it was amended: Goldberry and Logback as dependencies, `:meta` never made, 16 modules, the tags and fixtures of ADR 0208.
- **goldberry-issues.md:** all 34 issues are fixed. An empty "Open" section heads the file, and the fixed issues follow under "Fixed (archive)".
- **grabber.md** documents `--user-agent`.

## Consequences

- STATUS.md is now read for what is next. What was done is found through the ADRs' index.
- A new ADR needs `./gradlew adrIndex` before the build passes.
- Phase 3, dead and test-only code, follows.
