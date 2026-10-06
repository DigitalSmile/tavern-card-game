# ADR 0045 — M3 slice 3: drag-to-play and the hand

Status: Accepted (M3, 2026-10-06). The third slice of the M3 plan in [ADR 0043](0043-m3-slice-1-match-on-the-board.md).

## Context

After slice 2 every action is animated, but the human plays by clicking a card and then a row, and between clips the cards snap: a hover lift appears at once, the hand does not react to the pointer. The plan's M3 list includes "drag-to-play". Design system 1.3 gives `spring-ui` (stiffness 220, damping 22) for "hover lift, hand reflow, drag follow". Design system 7 has "Hover hand: lift and spread" and "Play (human): release → arc 0.6 wu high to the slot, … `ease-slam` landing".

## Decision

1. **Springs between clips** (`render.anim.Spring`). This is a damped spring of unit mass on a point, stepped by the frame's time in steps of at most 1/240 s, so it stays stable after a stall. The constants come from `motion.json` (`MotionTokens.springStiffness/springDamping`). The speed setting does not scale springs (design system 1.3).
2. **Every card follows its target on a spring when no tween moves it.** That covers a hover lift, a selection lift, the hand spreading, a row reflowing, a gap opening, a dragged card following the pointer. A tween's end resets the spring to where the card is, so nothing jumps where the clip ends at rest. Placing cards at once (`cards(list)`) clears the springs. `animating()` also counts springs not yet at rest. A play's slam still lands at full speed, by design.
3. **The hand spreads around the hovered card.** The cards left and right of it move 0.16 units aside. It is a straight line still: design system 2.2's fan (radius 14 wu, 28°) is marked E, and the hand's look is fitted with the reference set (M0).
4. **A dragged card floats over the pointer** (`BoardScene.drag(key, point)`, `drop()`). It hangs 0.45 units over the surface point under the pointer, leaning 25° towards the camera, and its lane closes up behind it. **A gap opens where it would land** (`BoardScene.gap(Gap(lane, index))`): the lane's cards from that slot on move one slot right, unless the lane is full.
5. **The drag gesture** (`MatchScreen`, `SceneInput`, `ScenePointer.pressed/dragged/released`).
   - A primary press on a hand card arms a drag. Moving 6 px (`DRAG_THRESHOLD`) picks the card up if a click would (`MatchController.pickUp`). Goldberry's implicit capture keeps the moves and the release coming to `SceneInput`, so the drag goes on over HUD panels too.
   - While it is held, the surface point under the pointer gives the target row and slot. The gap shows the slot a click there would play into (`MatchController.dropIndex`: the nearest legal slot, as for clicks).
   - Letting go over a row plays the unit there. The play is animated from where the card floats, with the slam. A special plays when let go anywhere on the board, in front of the hand's edge. Anywhere else the card is put back (`putBack`) and springs home.
   - Goldberry also sends a click after a drag that ends over the scene. The screen ignores the click that ends a drag.

   Click-to-play from slice 1 stays as it was.

## Rejected

- **Springs for pitch and scale.** Hover and drag only move positions. Pitch changes come with the clips' tweens.
- **A drag-and-drop API in the widget layer.** The scene, not a widget, is the drag source and target. Goldberry's capture and `dragX/dragY` are all the gesture needs.
- **Pointer capture asked for explicitly.** The press's implicit capture lasts exactly until the release, which is the drag.
- **The fan layout now.** Its numbers are estimates; it waits for the reference set's measured hand.

## Consequences

- The hand reacts to the pointer, cards can be dragged onto rows with a preview of the slot, and every lift and reflow eases in.
- Soak: `--autoplay --seed=4 --speed=2`, 3,000 frames with the springs active and no error, 2.53 ms mean paint. Dragging by hand needs a human. The offscreen test drives real drags through Goldberry's pointer router.
- Tests:
  - `SpringTest`: settles with a slight overshoot, stable after a stall, reset.
  - `BoardSceneMotionTest`: drag and close-up, gap, spread, the spring taking over from an in-out tween.
  - `BoardSceneTest`: hover and selection lifts on the spring, on a hand-set clock.
  - `MotionTokensTest`: spring constants.
  - `MatchControllerTest`: pick up, drop slot, put back, no picking of the opponent's cards.
  - `MatchScreenTest`: a press, moves and a release through `PointerRouter` play a card on the melee row with the gap shown on the way; a drag let go over the hand puts the card back and its trailing click does nothing.
