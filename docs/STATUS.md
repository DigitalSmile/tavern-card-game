# Status

Last updated 2026-12-20. [`./gradlew prepareCardData`](adr/0237-prepare-card-data.md) sets up the local card database from gwent.one. [Tavern Card Game uses Apache-2.0 for its original source](adr/0236-tavern-card-game-and-apache-2.md) and [loads art from optional local packs](adr/0235-source-only-checkout.md). [M13 slice 4d](adr/0234-m13-slice-4d-the-next-hosted-cup.md) is the latest gameplay slice.

Premium card art and board chips render on Metal. The turn label accepts clicks and holds alongside the coin ([ADR 0238](adr/0238-metal-card-art-and-turn-controls.md)). Local players can choose **Let AI finish** in the match menu. The [performance overlay](render.md#performance-overlay) tracks frame rate, CPU, GPU and memory use.

| Milestone | State |
|---|---|
| M0 — Inventory and spikes | **In progress**: the grab, card-import, the premium bake, Spikes A–C, the frame atlases, the cue map draft and the palette sampler are done (ADR 0002–0042). Left: the owner's reference set, then the colours and the camera fitted to it. |
| M1 — Rules core | **Done**: a vanilla match in the console, replays to the same hash (ADR 0004). |
| M2 — Effect engine and starter pool | **Done**: 10,000 tier 1 matches without violations; every card scripted since the expansion (ADR 0018–0036, ADR 0109–0115). |
| M3 — 3D vertical slice | **Done but sound** (ADR 0043–0056, ADR 0062): the match on the 3D board, its timeline, HUD, faces and inspect view. Left: the core card sounds, which wait on an audio pack. |
| M4 — Complete match UX | **Done** (ADR 0057–0059). |
| M5 — Boards, VFX, audio and post | **Done but its inputs** (ADR 0060–0071, ADR 0139–0145): HDR and post, particles, the VFX library, every card's effect entry and the lab. Left: per-board rigs, props and LUTs, the full cue map, music and ambience, and the entries' captures, which wait on the reference set and an audio pack. |
| M6 — Premium cards | **Done** (ADR 0072–0074). |
| M7 — Deck builder and collection | **Done** (ADR 0075–0078). |
| M8 — Engine boundary and the new shell | **Done** (ADR 0093–0097). |
| M9 — Characters and the Classic Random game | **Done** (ADR 0098–0102). |
| M10 — The search | **Done** (ADR 0103–0107, ADR 0165). The calibration's fifth run is due (Next). |
| M11 — Classic Tournament | **Done** (ADR 0166–0170, ADR 0173, ADR 0177–0179). |
| M12 — Modern | **Done** (ADR 0180–0188). |
| M13 — Multiplayer | **In progress** (ADR 0197–0202, ADR 0231–0232, ADR 0234): the wire, reconnects and timers, the lobby, Series over the network, `tavern-host`, multiplayer Cups, hosted Runs across Cups, and pause, save and Load with scenario 5 headless are done. Left: slice 5, the Multiplayer pages and M13's exit. |
| M14 — Records, replays and expansion | **Started**: the expansion is done but slice 4b, the Masters and the grand master (ADR 0109–0146). Left: 4b, the replay store and viewer on the Records tab. |

## Next

0. **The global refactoring is done** ([ADR 0204](adr/0204-global-refactoring-plan.md), phases in ADRs 0207–0230). Left from it, for a later change that spans ai, host, app and net: `Action.Choose` with one index ([ADR 0230](adr/0230-refactoring-phase-8-the-card-files-by-set.md)), and the three texts no code shows (`STAKES_OFF`, `FREE_DECKS`, `FREE_NEW_DECK`, [ADR 0218](adr/0218-refactoring-phase-5f-the-apps-ui-pieces-and-the-msg-split.md)).
1. **The fifth calibration run** (owner, [ADR 0206](adr/0206-the-fourth-calibrations-outsiders.md)): the tuning aims 40 points inside each band, two new rungs between the plain search and two turns ahead, and four T4s on stronger decks (count-tybalt `ng-knights`, patricia-vegelbud `ng-control`, longlocks `mo-vampires`, josta `sk-selfwound`). A fresh bundle of this commit, a new unzip, `calibrate.cmd` with no options, the 2026-10-12 `run` folder not put back (its `decks.json` would be replayed anyway: the code changed); about 16–18 hours. Then install, run `./gradlew -q :sim:calibrate --args=check` (ADR 0208).
2. **Multiplayer slice 5** ([ADR 0197](adr/0197-m13-plan-and-slice-1-the-wire.md)): Host and Join, the lobby, timed Deck building, the MatchClient-backed match screen, reconnects and results. M13 exits when scenarios 4 and 5 run between two clients on one machine and on a `tavern-host`.
3. **The expansion's slice 4b** ([ADR 0109](adr/0109-expansion-plan-and-slice-1-three-starter-decks.md)): the Masters and the grand master, Count Monnier's avatar with them. Its check: every scripted ownable card in the Starter pool or some Character's pool (`CoverageTest`'s uncovered cards none).
4. Premium intro and loop ([ADR 0138](adr/0138-premium-intro-and-loop.md), proposed): the recordings are an intro (art → scene, 0.3–1.5 s) and then about 20 s of a looping scene with random particles; looping the whole file jumps by a median of 15 frames of motion every ~20 s and replays the intro. The owner deferred the choice of playback model on 2026-10-09 (A: intro once then loop, needs a loop range from Goldberry, not filed until A is chosen; B: loop only, buildable now). Then: the baker's `tools.premium.loop` (seam search, 0.5 s cross-fade, manifest schema 3) and a rebake.
5. Rules: resolve the 577 "to verify against the client" items in [rules.md](rules.md). The client research of 2026-10-05 ([rules.md](rules.md#client-research-sweep-of-2026-10-05)) settled about 25 of them and found 18 differences; D1–D9 (official evidence) are done (ADR 0035); D10–D18 are rule variants (ADR 0036). Next: check the variants and the "not found" items in the client, then make the confirmed variants the rule.
6. **Waits on the owner's inputs**: the M0 reference set (60 fps captures and 1080p screenshots of the original), then `tavern-tools palette --write`, the board camera and layout fitted to it, the effect entries' captures and the lab's reference video; an audio pack, then the core card sounds, the full cue map, loop sounds, music and ambience.

## Open items

Smaller things left open by earlier slices, each with the ADR it came from.

- The borders' normal, roughness and metal maps, for the `card_surface` shader ([ADR 0040](adr/0040-frame-atlases.md)).
- Pages that overrun: the custom Cup's left column by ~70 px with a hand-picked field ([ADR 0186](adr/0186-m12-slice-4b-the-stakes-pages.md)); the builder's leader and stratagem steppers for long names at 1600 × 900 ([ADR 0184](adr/0184-m12-slice-3b-the-modern-runs-pages.md)); free play's wrapped deck rows by ~10 px at 1280 × 720 ([ADR 0099](adr/0099-m9-slice-2-the-characters-and-the-character-seat.md)); the hub's watch buttons outside the panel for some Run seeds ([ADR 0184](adr/0184-m12-slice-3b-the-modern-runs-pages.md)).
- The allowance numbers on the tournament's setup, game-flow 7.3 step 3 ([ADR 0184](adr/0184-m12-slice-3b-the-modern-runs-pages.md)).
- Replays kept in the Record and a replay viewer on the Records tab, M14 ([ADR 0179](adr/0179-the-characters-series-to-watch.md), [ADR 0102](adr/0102-m9-slice-5-saves-and-m9-done.md)).
- The player's avatar: the art set has none, and the owner skipped it ([ADR 0136](adr/0136-expansion-slice-5c-the-characters-avatars.md), [ADR 0137](adr/0137-larger-avatars-the-two-sides-and-the-left-column.md)).
- The menu backdrop's moonlit windows: the mask's alpha is premultiplied away ([ADR 0131](adr/0131-the-backdrop-finished.md)).
- The neutral `card-back` is unused, and a count covers its tile's emblem ([ADR 0119](adr/0119-expansion-slice-5b-the-table-objects-on-the-signs.md)).
- The boards: the plates' values span 0.21 to 0.76 under one rig (per-board rigs and LUTs), no block compression, the joint at the centre line ([ADR 0117](adr/0117-expansion-slice-5a-the-boards-art-on-the-table.md)).
- The expansion Characters' Russian names are unverified transliterations ([ADR 0116](adr/0116-expansion-slice-4a-the-expansion-characters.md)).
- The per-card infusion mask is full: the next infusion widens it to `long`, with a new golden hash ([ADR 0115](adr/0115-expansion-slice-3e-uroboros-cursed-toad-every-card.md)).
- Two forms of "Choose one" (Red Riders plays a token special, Shaping Nature runs inline); Eredin's bonus unknown to the AI's row-effect estimate; Cataclysm's hits unreported ([ADR 0114](adr/0114-expansion-slice-3d-master-mirror-and-price-of-power.md)).
- Hybrid's "a unit was destroyed this turn" is kept by the scripts; the engine keeps no record per turn ([ADR 0113](adr/0113-expansion-slice-3c-witchers-iron-judgment-ofir.md)).
- A multiplayer `run`'s Characters build by the greedy pass alone, not the Deck builder's search pass, and a flagged deck's repair has no time limit ([ADR 0231](adr/0231-m13-slice-4b-the-run-rule-set.md)).
- The calibration counts neither the tree's recall nor pondering ([ADR 0106](adr/0106-m10-slice-3-pondering-and-difficulty.md)).
- Dossier keys the search does not read (`pass-point`, `bleed-rate`, `mulligan-pattern`) or that are not recorded (`row-preference`, ADR 0213), and Barnabas's Modern Flaw ([ADR 0105](adr/0105-m10-slice-2b-card-classes-rules-and-plans.md)); known-but-hidden cards in the beliefs ([ADR 0104](adr/0104-m10-slice-2a-beliefs.md)).
- Gameplay settings not built yet: the think-time cap and the Dossier reset ([ADR 0097](adr/0097-m8-slice-5-settings-and-m8-done.md)).
- A disk cache of the scaled art, and the atlas off the UI thread ([ADR 0092](adr/0092-cards-made-ahead-behind-a-loading-screen.md)).
- The lab's keyboard shortcuts ([ADR 0071](adr/0071-m5-slice-6b-vfx-lab.md)); soft particles when an effect needs them ([ADR 0069](adr/0069-m5-slice-5c-row-effects.md)).
- Lock greying the trigger mark, and the other marks in the inspect portrait ([ADR 0068](adr/0068-m5-slice-5b-statuses-on-the-cards.md)); power and armor digits in 3D, with the design system's MSDF digits ([ADR 0049](adr/0049-card-artwork-and-the-face-cache.md)).

## Tests

The [Metal verification run on Goldberry build 27](adr/0238-metal-card-art-and-turn-controls.md#verification) passed 51 of 52 GPU tests on the macOS first thread. The remaining test found a difference in the row-weather reference image.

4,187 registered cases (`./gradlew build`, `test` and `slowTest` count each parameterized case). A source checkout skips optional pack checks. `./gradlew test -Ptavern.withoutData` also skips the tests that require the card dump. Counts by module are json 47 · rules 448 · cards 1,337 · profile 115 · roster 230 · ai 227 · host 67 · sim 146 · tools 254 · faces 12 · render 477 · tournament 133 · app 555 · audio 9 · net 126 · dedicated 4.

## Documents

- [The ADRs' index](adr/README.md), generated from their Status lines.
- [rules.md](rules.md): how the rules core works, and what is still to verify against the client.
- [game-flow.md](game-flow.md), the plan and the design system in [design/](design/).
- [render.md](render.md): playing the game, the renderer and its arguments; the tools in [tools/](tools/).
- [findings.md](findings.md): what the dump and the site hold.
- [Goldberry issues](goldberry-issues.md) and [upstream proposals](goldberry-proposals.md).
- [calibration/](calibration/): the calibration runs' records.
