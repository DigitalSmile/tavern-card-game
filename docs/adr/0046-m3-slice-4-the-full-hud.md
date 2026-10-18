# ADR 0046 — M3 slice 4: the full HUD

Status: Accepted (M3, 2026-10-06). The fourth slice of the M3 plan in [ADR 0043](0043-m3-slice-1-match-on-the-board.md). Amended by [ADR 0159](0159-a-larger-result-with-play-again-and-main-menu.md).

## Context

After slice 3 a match plays and animates on the board, but most of what the board should say is a block of text in the top left corner: both sides' totals, row scores, rounds won, passes and hand, deck and graveyard counts. Decks, graveyards and leaders are not on the table at all. The result is a small panel. The HUD panels also sit where the board's right column and the piles belong.

The plan's slice 4 is: score medallions and row totals, round crowns, the coin and turn banner, the pass plaque, deck and graveyard stacks on the board, the leader slot, the result screen.

The design system places these:

- 2.2: the totals, crowns and coin in a right column (1080p measurements); piles beside the hands; the leader area at the left; row tiles at the right end of each row.
- 7: the clips: coin toss, turn banner (in 200, hold 500, out 200 ms), pass plaque (300 ms), round end (result banner 1,500 ms, crown ignites 700 ms), match end.
- 9.2: the info panel at the right, left of the score column; the history strip at the left edge; the "passed" plaque at the top centre for the opponent, mirrored for the player; the result banner.

It says "Scores, crowns, deck counts and the coin with its label are 3D objects in the scene, not widgets". The scene draws cards only until the blockout board exists, and the board's meshes, lighting and textures wait on Goldberry (GB-005, GB-009, GB-010).

## Decision

1. **Piles on the board** (`render`).
   - `BoardScene.piles(Map<Pile, PileStack>)` draws each deck and graveyard as a stack of card layers: one layer per two cards, at most 12 (`BoardLayout.layers`, `pileLayer`). A deck shows backs, a graveyard its top card face up.
   - The stacks are drawn after the cards and the ghosts, and are never picked.
   - Cards drawn come off the top of the stack, and cards destroyed land on it (`BoardLayout.pileTop`).
2. **The leaders on the board.**
   - Each side's leader card lies face up in a leader slot left of its rows, level with its ranged row (`BoardLayout.leader`). It is a scene card at a free pose, after the lanes' cards, so it can be hovered and picked.
   - A click on the human's leader uses the ability when it is legal (`BoardInput`), and the leader is marked then.
   - `CardView.Known` now carries `charges` and `cooldown`. `CardLabels` paints the charges, else the cooldown, in a counter disc at the bottom of the face (design system 3), for leaders and Order cards.
   - The leader button in the panel stays too.
3. **The scoreboard is part of the table** (`app.match.view`).
   - `MatchProjection.Table` has a `Scoreboard`: the round, whose turn the coin shows (`Seat`: the viewer's or the other one), and per side the rounds won, the pass, and the deck and graveyard as `PileView`s (count, top card's look).
   - Scores are not stored. `Tally` sums the units' power per row from the views a keyframe shows, as the rules score it, so a total changes on the beat its card's number changes. The hand counts are summed the same way.
4. **Cues on their beats** (`app.match.present`).
   - The presenter's beats can carry a `Cue`: the coin toss (`CoinFlipped`, a new beat of `epic + base + fast` = 1.6 s, design system 7's match start), a turn, a pass, a round scored (seen from the viewer: scores, winner, rounds won), a round begun.
   - An Order or leader ability (`OrderUsed`) now has a `base` beat, so its charges change on it.
   - Every keyframe carries the `Scoreboard` as the cues so far left it: a plaque from the pass on, a crown from the round's end, the coin from the turn, the plaques off at the next round.
   - Each pile is the state's pile, plus the cards still to leave it, less the cards still to arrive, so a deck counts down as its cards are drawn. A graveyard keeps its old top until the card arrives.
   - The last keyframe shows the state's scoreboard, so anything no cue explains is right at the end.
5. **The opening is presented.**
   - `MatchController.opening()` is the change from an empty table to the dealt one, with the start's events: the coin, the stratagem, the draws. The screen plays it like any action, so a match begins with the coin banner, "Round 1", and both hands dealt from the decks.
   - A `State` cannot reach the host before its first build (filed as GB-013), so that build schedules the opening.
6. **The board's signs** (`app.match.overlay`).
   - A second Goldberry `canvas` over the scene, like the card numbers, draws `SignLayout`: a pure function from the scoreboard, the tally and the `Moment` to `Sign`s (ovals, plates, crowns, diamonds, labels) in pixels.
   - The right column takes the design system's 1080p measurements, scaled with the height and kept to the right edge:
     - the opponent's total at y 379 and the player's at 698, each a plate in the side colour. The leading score is in `gold-200` with a glow, the trailing one in `score-trailing`;
     - two crowns per side at 436 and 628, lit in `crown` with the `gem` when won, `text-500` until then. The design measures one crown per side, but a match takes two rounds, so each side gets two;
     - the coin at 540, its face the colour of the side to act. It narrows and widens as a turn begins (400 ms), and on the player's turn it is ringed in `turn-active`;
     - the hand counts `n/10` at the column's top and bottom.
   - Pinned to the board through the camera:
     - each row's total, in a disc at the row's right end (`BoardLayout.rowTotal`, the row tile's place);
     - each pile's count, in a diamond on its top.
   - The "PASSED" plaque sits at the top centre for the opponent and the bottom centre for the player. It is stamped down from 1.6× and transparent over 300 ms.
   - Banners go across the middle, over everything, with fades:
     - the coin: "You go first" (in 0.2, hold 0.9, out 0.3 s);
     - a turn: "Your turn" (0.2, 0.5, 0.2 s);
     - a round's start: "Round 2" (0.2, 0.6, 0.2 s);
     - a round's result: "Round won" with "Round 1 · 34 – 28" (0.2, 1.5, 0.3 s). The winner's newest crown glows for 700 ms.
   - Banner cloths: the side's colour for the coin and turns, `banner` for a round won, `side-opponent` for one lost, `ink-700` for a draw or a round's start. All colours are tokens (`OverlayInks`), and every clip is shortened by the speed setting.
   - `Announcements` keeps what fired and when, and the screen fires a keyframe's cues as it shows it.
7. **The widgets make room** (`MatchHud`, `match.css`).
   - The top left keeps the round and the prompt. The text with both sides' numbers is gone, since the board shows them, and so is `SideStatus` in `MatchStatus`.
   - The log moves to the left edge (the history strip's place).
   - The hovered card and the action panel move to the right side, left of the score column (the info panel's place).
8. **The result screen.**
   - `MatchStatus.result` is a `MatchResult`: the verdict (Victory, Defeat, Draw), the summary line, every round's scores (`GameState.roundScore`) and the rounds won.
   - `MatchHud` draws it as a banner on a scrim that stops the pointer: the cloth by verdict (`banner`, `side-opponent`, `ink-700`), a `banner-trim` border, the title in `crown`, the rounds, and "New match".
   - It waits until the last action has been shown: no result while the screen is busy.

## Rejected

- **Scores, crowns and the coin as 3D meshes now.** The design wants them in the scene. But the scene has a card pipeline only, and the blockout board with its props, lighting and materials waits on Goldberry (GB-005, GB-009, GB-010). A 2D layer pinned through the same camera shows the same information at the measured places, and goes away with the board, like the card numbers.
- **The HUD's numbers from the rules state.** The state is the one after the action. Totals, crowns and plaques would change before the animation shows why. Totals come from the keyframe's views, and the rest from cues on their beats.
- **Replaying every event onto the scoreboard.** Only five cues change it. Piles follow the cards' own entrances and exits, and the last keyframe is the state's. Nothing else needs the event stream (ADR 0044's reasoning for cards).
- **Piles as scene cards keyed by instance.** The presenter would treat every draw and destroy as a move between placements, and decks would need dozens of keys. A pile is a count and a look.
- **A label on the coin.** The design system mentions one but does not say what it reads. That waits for the reference set.

## Consequences

- The board says what the text said, where the design system puts it. The stacks show how much is left. The leader is a card you can hover and click. Turns, passes and rounds are announced on their beats, and a match opens with its coin and deal and ends on a result banner.
- Seen on the GTX 1660 Ti (`--capture`): deck stacks right of the hands, graveyards left with their top card, the leaders in their slots. The overlay is in the offscreen test's `build/reports/match-screen-turn.png`, since a window cannot be captured with its widgets (GB-011).
- Soak: `--autoplay --seed=4 --speed=2` for 150 s with no error in the log.
- Goldberry: GB-013 (a state reaches its host only from `build`) and GB-014 (an offscreen `advance` fires a timer set during the first build only at its end) are filed. The test steps 5 ms before running the clock on.
- Not yet: the reward flip after the result (M8), the graveyard browser (M4), the turn camera shift (a setting), the coin's label, and real 3D props for all of this (the board).
- Tests:
  - `:render`:
    - `BoardLayoutTest`: layers, pile top, leader slots in view and clear of the rows, row totals on the board and off the rows.
    - `BoardSceneMotionTest`: cards to and from a pile's top, piles drawn layer by layer and never picked, no revision for the same piles.
  - `:app`:
    - `PresenterTest`: the coin's and an Order's beats, a round seen from either seat, the board following pass, round over, round start and turn on their beats, the deck counting down, the graveyard keeping its top.
    - `MatchProjectionTest`: the leaders in their slots, the scoreboard's piles, round and turn, seats.
    - `TallyTest`: the views' tally equals the rules' scores from both seats.
    - `SignLayoutTest`: the column's places and inks, row totals pinned to their rows, crowns, the coin and its glow, counts, plaques, the banner on top, scaling.
    - `BannerTest`, `AnnouncementsTest`, `OverlayInksTest`.
    - `BoardInputTest`: the leader clicked and marked.
    - `MatchControllerTest`: the opening.
    - `MatchStatusBuilderTest`: the result's rounds and verdict, charges and cooldown.
    - `CardLabelsTest`: the counter.
    - `MatchScreenTest`: the opening deals and leaves the state's board, the piles and the leaders. A whole match by clicks: the result waits for the last pass, then offers a new match, which opens with its deal.
