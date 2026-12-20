# ADR 0205 — Goldberry build 14: `text-align` reads left and right, the art panels show their frames

Status: Accepted (2026-10-12). Updates the pin of [ADR 0164](0164-goldberry-build-10.md). Updated by [ADR 0233](0233-goldberry-2026-3.md).

## Context

Goldberry published build 14 of `2026.2-SNAPSHOT` (`2026.2-20261011.204446-14`, Goldberry commit `cf8933ab`). Builds 11 to 13 were never pinned. Since build 10 Goldberry has:

- answered the last open issue of [goldberry-issues.md](../goldberry-issues.md), GB-034. `text-align` takes `left` and `right` as the sides of the box, and `justify` as well (Goldberry ADR-0598, ADR-0615);
- rewritten its stylesheet engine to read most of modern CSS (`calc()`, viewport units, nesting, `:is`/`:where`/`:not`/`:has`, `z-index`, `@layer`, `@font-face`, `filter`, …, ADR-0600 to ADR-0619);
- made a border take room, with `box-sizing: border-box` (ADR-0620), and made a box with `overflow` and a `border-radius` clip its children to the curve (ADR-0596);
- added drags between widgets, widgets over a `canvas`, measured list rows, fallback faces, Lottie and WebM stickers, and right-to-left text in reading order;
- raised the native ABI to 24 and moved to SDL 3.4.18, HarfBuzz 14.6.0 and Logback 1.6.5.

Goldberry lists its breaking changes in `docs/snapshot/changelog-breaking-changes.md`. One of them reaches tavern: `TrackParams.Video` (`goldberry-media`) gained a component, whether a WebM has an alpha stream (ADR-0599).

## Decision

1. **Pin build 14** (`gradle.properties`).
2. **The one break.** `GoldberryProber.video` takes `TrackParams.Video` apart with a record pattern. The pattern gets one more `_`, because `tavern-tools probe-media` does not report alpha.
3. **GB-034 fixed, nothing to adopt.** The name plate under the Character's avatar has been centred since ADR 0162, and no stylesheet of the game writes `left` or `right`. The fix was checked against the issue's repro with a throwaway offscreen test: a 400 px `text` box with `text-align: left` and `start` puts its ink at x 2–27, `right` and `end` at x 373–398, and `center` in the middle. No "dropping" warning is logged.
4. **What looks different, and why it stays.** Six menu pages (main menu, New game, Settings, Load, Decks and the deck builder) were pictured offscreen at 1600×900 with the kit's stylesheets under both builds, using a throwaway test. Nothing overruns on either build. The differences:
   - Most boxes move by 1–2 px, because a border now takes room.
   - The deck builder's leader banner (`stack.art-panel`) now shows its rounded frame. `controls.css` has asked for `border: 2px solid #8A6A32` with an 8 px radius since ADR 0189. Build 10 painted the art over that border; build 14 places the art inside it and clips it to the curve. The pixels at the frame are `#8A6A32`, so the stylesheet is drawn as written, and nothing is changed.

## Consequences

- No Goldberry issue is open.
- ADR 0164's note still holds: ADR 0138's playback model A needs a loop range from Goldberry, filed under a new number when the owner chooses A.
- The new CSS (`calc()`, `vw`/`vh`, `:has()`, `z-index`, nesting) is open to the game's stylesheets. ADR 0137's workarounds for the old subset (steps at fixed widths, `flex-shrink: 0` on capped columns) stay until a change needs them gone.
- Tests: the whole build passes on build 14 (`./gradlew build`; `:app` 523, `:render` 416 with every GPU golden unchanged, `:tools` 278 including `GoldberryProberTest` on real H.264 and VP9 files). No test was added, since the only code change is the arity of one record pattern, and that pattern's existing tests run on real media.
- Not pictured: the match HUD on a real window. At 01:00 the display was not presenting, so real-run captures waited forever on the swapchain under build 10 as well as build 14. A real-run capture of the HUD (`--autoplay --character=zyvik`) is still worth a look on the next session in front of the screen.
