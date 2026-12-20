# ADR 0043 — M3 plan, and slice 1: a match against the AI on the 3D board

Status: Accepted (M3, 2026-10-06).

## Context

M3's exit criterion (plan section 11) is: "a full match against Tier 1 is playable on the 3D board." Its parts are listed as: blockout board, glTF baking and scene loading, lighting and shadows, card mesh, `card_surface` and face cache, hand and rows, drag-to-play, presenter and timeline, picking, core card sounds, minimal HUD.

Where things stood:
- Spike A (ADR 0038) left a board scene, picking and a widget overlay with fall-through input, showing a static demo board.
- The rules engine, the starter decks and the Tier 1 agent are done (M1, M2).
- Several M3 parts wait on Goldberry: GB-005 for the face cache's texture arrays, GB-009 for shadows, GB-010 for mips, GB-007 for MSAA. No audio pack exists either (ADR 0041). By the house rule those wait upstream and are not worked around.

## Decision: M3 in slices

Like M2, M3 goes in slices, each with an ADR. The exit criterion is met as early as possible, and the rest makes it look and feel right.

1. **Slice 1 (this ADR): the match on the board.** A real match from the 3D scene, instantly redrawn after each action.
2. **Slice 2: presenter and timeline.** The engine's events become clips on a virtual clock, with motion tokens as data (design system 1.3, 7). Input is locked during blocking clips. The AI pace goes away.
3. **Slice 3: drag-to-play and the hand.** Drag with spring follow, hover lift and spread, a drop preview on the rows.
4. **Slice 4: the full HUD.** Score medallions and row totals, round crowns, the coin and turn banner, the pass plaque, deck and graveyard stacks on the board, the leader slot, the result screen.
5. **When Goldberry allows:** the face cache with the atlases of ADR 0040 (GB-005), lighting and shadows (GB-009), the blockout board. Core card sounds come once an audio pack exists.

## Decision: slice 1

1. **`app.match.MatchSession`.** It holds the engine, the live `GameState`, the opponent agent and a `ReplayRecorder`. The deck pair is the frozen starter decks (ADR 0013), Northern Realms for the human (seat 0) and Nilfgaard for the AI (seat 1), with every script (`ScriptRegistry.standard()`) and the dump's pool. The AI's move is an `AiTurn`: a copy of the state and the legal actions, taken on the UI thread, and a search that runs anywhere. Its answer is applied only if the session's revision is unchanged. A stand-in agent can take the human's seat (`--autoplay`).
2. **`app.match.view.MatchProjection`.** It maps the state to scene cards, keyed by instance id, from the human's seat: the near lanes are theirs. The opponent's hand lies face down with no look and an empty `CardView`, so no hidden information reaches the view. Decks, graveyards and the command zone are not on the table in this slice; the HUD counts them. The faction tints are now the colour tokens (`app.card.CardLooks`, ADR 0042), not Spike A's placeholders.
3. **`app.match.input.BoardInput`.** A pure function from (state, legal actions, picked-up card, click target) to an `Intent`: submit an action, pick up, put back, or nothing with a reason. The targets are a card, the free surface of a row lane with an insertion index, or elsewhere.
   - Mulligan: a click swaps the card.
   - Target questions: a click on a marked card chooses it.
   - Turns: a click on a playable hand card picks it up. A click on a row or on a card in a row plays a picked-up unit at the nearest legal slot. A picked-up special is played by a click on the board or on itself. A click on a card with a usable Order uses it.
   - Which side a unit lands on is the rules' decision (a Spying unit goes to the opponent), so a click on either side's row of the same kind plays it there.
4. **What a click can act on is marked.** `BoardInput.marks`: mulligan-able and playable hand cards, cards with a usable Order, legal targets on the table. `CardInstance` carries a `mark` in its spare parameter. The card shader draws a pulsing green rim (recompiled; ADR 0038's toolchain). `BoardScene` gained `marked`, `surface` (the pointer's ray meeting the play surface), `anchors` (where a card-space point lands on screen). `BoardLayout` gained `laneAt` and `insertionIndex`, and the row rectangle constants moved there from the renderer.
5. **Choices the table cannot show get a panel.** The HUD's choice panel has one button per option, labelled by kind:
   - targets: name and place ("Kaedweni Knight (your deck)"), plus "Skip" for the decline option;
   - rows: "Ranged", or "Enemy melee";
   - Create offers: card names;
   - yes/no questions.

   Every pending choice can be answered, including picks from decks and graveyards.
6. **`app.match.hud`.** `MatchStatusBuilder` turns the state into a plain `MatchStatus`:
   - the round and a prompt saying what to do;
   - both sides' total, melee and ranged scores, rounds won, passes and hand, deck and graveyard counts;
   - the command buttons (Done, Pass or End turn, the leader ability by name);
   - the question and its options;
   - the hovered card (name, power against base, armor, provision, statuses, ability text from the dump);
   - why the last click did nothing;
   - the last 8 log lines;
   - the result.

   `EventLines` writes the log from the human's seat and says nothing of the opponent's mulligans or draws.
7. **`app.match.MatchController`** is the screen without a window: session, selection, hover, log, the AI hand-off. **`app.match.screen.MatchScreen`** is the Goldberry shell. It holds the `canvas3d` and a 2D `canvas` of card numbers (`CardLabels`). That canvas paints each visible unit's power at its badge, in the `digit`, `boost` or `damage` token colour, plus armor at the top right. It handles no pointer, so clicks reach the scene. `MatchHud` holds the widgets, placed by `match.css` (token colours). It all sits inside Spike A's `SceneInput`, so the fall-through works as there. The numbers are a stand-in until the face cache draws digits on the cards.
8. **The AI runs off the UI thread at a pace.** `AiRunner.background` runs the search on a virtual thread through `Goldberry.async`, and the answer lands back on the UI thread. It takes at least `--ai-pace` (700 ms by default) so the human can follow the opponent's moves until slice 2 animates them. Tests use a queue and answer it themselves.
9. **`TavernApp` is the game's main class.** `./gradlew run` starts a match. The options are `--seed=N`, `--ai=lookahead|random`, `--ai-pace=MS`, `--autoplay` (an agent plays the human's seat: a match that plays itself) and `--capture=<png>` / `--capture-frame=N` (the scene, as in the spike). `--spike` runs Spike A. After the match, the result panel offers a new match with a fresh seed.

## Rejected

- **Waiting for the timeline before playing on the board.** Slice 1 makes the exit criterion reachable now, and every later slice is then tested against a playable match.
- **The AI on the UI thread.** Tier 1 searches up to 1,500 actions per turn, which would stall frames. A copy and a revision check make the background search safe without locks.
- **Clicks on lanes deciding the side.** The rules already decide (Spying units). Restricting the click to the "right" side would duplicate the engine's private rule in the view.
- **Numbers as 3D text, or digits in the procedural shader now.** The design puts digits in the face cache (MSDF), which waits on GB-005. A Goldberry canvas over the scene is cheap, follows the cards through the same matrices, and goes away later.
- **Moving the console's `EventNarrator` out of `:sim` for the log.** It narrates for a console player and reveals more. The HUD's log is shorter and seat-aware, and `:app` should not depend on `:sim`.

## Consequences

- A full match against Tier 1 can be played on the 3D board with the mouse. `--autoplay` runs whole matches on the board, for example `--autoplay --ai-pace=60` for a quick look.
- Not yet: animation (state changes jump), drag, the 3D HUD elements, the leader and stratagem on the board, card faces, sound. That is slices 2 to 5.
- Measured: `--autoplay --seed=7 --ai-pace=60` played its match on the GTX 1660 Ti at 99.9 Hz, with a 3.78 ms mean paint and the first frame slow as in Spike A (device creation).
- Tests:
  - `:render`: lanes and insertion index, marks, surface point, anchors, the packed mark.
  - `:app`: `MatchSessionTest` (start, illegal actions change nothing, the AI's search on a copy, a whole match replays to the same hash, stand-in), `MatchConfigTest`, `MatchControllerTest` (AI hand-off once, stale answers dropped, mulligan button, pick up and play on a row, reasons, no clicks on the opponent's move, marks, hover), `MatchProjectionTest`, `BoardInputTest` (mulligan, unit to the nearest slot, target, special, order, the opponent's move), `EventLinesTest`, `MatchStatusBuilderTest`, `CardLooksTest`, `LabelInksTest`, `CardLabelsTest`, `GameOptionsTest`.
  - `MatchScreenTest` drives the real widget tree in an offscreen session: Done, pick up and play by clicks on the projected card and row, Pass. It writes `build/reports/match-screen-turn.png` (the overlay; there is no GPU offscreen, GB-011).
