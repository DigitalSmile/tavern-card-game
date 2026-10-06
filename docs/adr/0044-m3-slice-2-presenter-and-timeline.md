# ADR 0044 — M3 slice 2: the presenter and the timeline

Status: Accepted (M3, 2026-10-06). The second slice of the M3 plan in [ADR 0043](0043-m3-slice-1-match-on-the-board.md).

## Context

After slice 1 a match is playable on the board, but every action jumps: the engine resolves an action at once and the scene shows the state after it. The opponent's moves were held back by an artificial 700 ms pace so the human could follow them.

The plan (section 4) has a presenter that turns events into a timeline played on a virtual clock. Durations and easings are motion tokens (design system 1.3), the clips and their blocking times are design system 7, and input is locked during blocking clips. The rules never wait for animation.

## Decision

1. **Motion tokens are data** (`render.motion`). `motion.json` holds the durations of design system 1.3 (instant 80, fast 150, base 250, move 380, slow 600, epic 1200, stagger 70 ms) and the named easings. Epic is "1000–1500" in the table; 1200 is the middle. `MotionTokens.seconds` divides by the speed setting (×1–×2, `--speed`), which scales every clip. `Easing` holds the curves: cubic in, out and in-out, back-out with the design's 1.3 overshoot, and the slam (an easy glide over three quarters of the time, then a quartic fall onto the slot). Goldberry's `motion.Easing` has the CSS curves only, so the game keeps its own. These are game tokens, not a toolkit gap.
2. **Poses, not matrices** (`render.anim.CardPose`: position, pitch, scale). Every board pose is a translation and a turn about x, so `BoardLayout.cardPose` and `Placement.Free` use `CardPose`, and a tween interpolates the angle. A card from the opponent's face-down hand to a row turns over on its way, upright half way, instead of collapsing as interpolated matrices would. `CardPose.lifted` replaces the hand's hand-written normal.
3. **The scene moves its cards** (`BoardScene.cards(cards, Motion)`), on the scene's clock, in seconds. Spike A's `cards(cards)` still places at once.
   - A card whose place changed travels from where it is drawn now. A tween reads its end every frame, so a row reflowing or a hover lift is where the card lands. A move from a hand to a row is a play: an arc of 0.6 card widths (design system 7) and the slam. Other moves use `travel`.
   - A new card enters from its pile when the motion names one (`Pile`: each side's deck right of its hand, graveyard left, design system 2.2; `BoardLayout.pile`). Otherwise it pops in with back-out from 0.6 scale.
   - A gone card becomes a ghost that flies to its pile, or shrinks away when it has none (banished). Ghosts are drawn, never picked, and never anchored.
   - `animating()` and `settledAt()` tell the screen when everything has arrived.
4. **The presenter** (`app.match.present.Presenter`) turns one action's events into a `Timeline` of keyframes. It does not replay the rules. Per card on the table it decides the beat at which its place changes and the beat at which its numbers change, and shows the table before the action until then and the table after it from then on. The beats follow the events in order, with design system 7's timings in tokens:

   | Event | Beat |
   |---|---|
   | draw | `move`; the next draw a `stagger` later |
   | mulligan swap | `base + move` |
   | the human's play | `move` |
   | the opponent's play | `base + slow + move` (flip, hold, travel) |
   | special | `base + move` (the opponent's: `base + slow + move`) |
   | move | `move` |
   | destroy | `fast + move` |
   | banish | `fast + base` |
   | spawn, create | `base + fast` |
   | summon, back to the deck | `move` |
   | damage | `slow − fast` |
   | boost, heal | `slow / 2` |
   | armor, status, transform | `base` |
   | turn change | `base + fast` |
   | pass | `2 fast` |
   | round end | `slow + epic`, then the sweep to the graveyards 30 ms apart |

   A card's place changes at the first beat that moves it, or at the last when it leaves the table. Its numbers change at the last beat that changes them. Changes no event explains happen at once. A new card's origin is the first event naming it (a draw or summon: its deck; a move out of a graveyard or deck: that pile). A gone card's destination is its zone in the state after the action. A keyframe that would overfill a lane, mixing a card's old and new places, shows the new ones only.
5. **The screen plays every action** (`MatchScreen`). After the controller acts, it takes the action's change (`MatchController.takeChange`: the table before and after, the events), asks the presenter for its timeline, shows keyframe 0, and schedules the rest with `Host.after` on the UI thread. Input is locked until the timeline's blocking time: clicks and buttons do nothing. Marks and selection are hidden while it plays, and the HUD is rebuilt when it ends. The card numbers come from the keyframe's views, so a number changes on its beat. The AI may search during the human's animation; its answer waits for the animation to end. `--ai-pace` stays but defaults to 0, because the timeline shows the opponent's moves.
6. **Time is the host's clock.** The scene's clock is `Host.clock()`: the system clock in a window, the virtual clock in an offscreen session. Tests drive whole timelines with `Session.advance` and check the locks between.

## Rejected

- **A view-side reducer that replays every event onto a copy of the view.** It would need a second implementation of about 60 event types and drift from the engine. The two tables plus per-card beats show everything that ends on the table. Intermediate states (a card played and destroyed in one action) are not shown, as decision 4 says, which is acceptable until the showcase (slice 4 / M4).
- **Asking the engine for intermediate states.** The engine stays "resolve instantly, never wait"; snapshots per event would cost every AI search.
- **Interpolating matrices.** Flips collapse (decision 2).
- **Timers off the UI thread or a frame-driven queue inside the scene.** `Host.after` is Goldberry's way to run something later on the UI thread, and offscreen sessions fire it on their virtual clock.

## Consequences

- Draws arrive from the deck one after the other. Plays arc and slam; the opponent's cards turn over on the way. Destroyed cards fly to the graveyard, numbers change on their beats, and the board reflows smoothly. The opponent's moves need no artificial pace.
- Soak: `--autoplay --speed=2` played whole matches on seeds 1, 2 and 3 (4,500 frames each) on the GTX 1660 Ti with no error. Seed 1's 4,500 frames took 49 s, with a 2.02 ms mean paint and 10 late frames. One earlier run of the same seed took 3 minutes; it was started right after a parallel Gradle build and did not reproduce.
- Not yet: hover springs and the hand's fan (slice 3), the showcase of played cards, number punches, dissolves and the round banner (later slices and M5 VFX). These clips need the face cache and VFX; the timeline already gives them their beats.
- Tests:
  - `:render`: `EasingTest` (ends, clamping, overshoot, the slam), `MotionTokensTest`, `CardPoseTest` (matrix, flip through the angle, arc, lift), `TweenTest`, `BoardSceneMotionTest` on a hand-set clock (a play arcs and lands, a draw comes from the deck, a spawn pops, a destroyed card's ghost flies and is never picked, a stagger, placing at once stops everything), and `BoardLayoutTest` (piles in view, face down or up; `cardPose` equals `pose`).
  - `:app`: `PresenterTest` (draw stagger, the opponent's longer play, value beats, speed, entrance from the deck and exit to the graveyard with their times, unexplained changes at once, numbers on their beat, no overfilled lane), `MatchControllerTest` (a change handed out once; no marks on a stand-in's turn), and `MatchScreenTest` (busy while the play animates, a click during it does nothing, settled after the virtual clock runs).
