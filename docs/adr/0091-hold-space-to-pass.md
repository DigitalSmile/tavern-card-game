# ADR 0091 — Hold Space for a second to pass, with a filling ring

Status: Accepted (2026-10-07). The owner's request: "Space bar for pass should be hold for a second, show animation on this". Changes ADR 0087, where a press of Space passed at once.

## Context

ADR 0087 bound Space as a window accelerator. Accelerators hear presses only, never releases, and every auto-repeat as another press (GB-022). A hold cannot be told from a tap that way, which is why ADR 0087 left "hold Space" out.

Goldberry's focus does give both. A key goes first to the focused node's ancestors in the capture phase (`Handles.onKeyCapture`), root first, then bubbles. The event says pressed or released and whether it is a repeat. `SceneInput` (ADR 0038) is the ancestor of every widget of the match screen. When the keyboard is anywhere in the screen, on its root or on a button over the board, `SceneInput` hears Space go down and up before the button does. When the focused element leaves the tree (a panel's button that closed it), Goldberry lets go of the focus: nothing is focused until something takes it.

## Decision

- **`SceneInput`** is focusable. Its capture phase hands each key to `ScenePointer.key(KeyEvent)` and consumes it when the scene takes it. `onFocusWithin` is passed on as `ScenePointer.focusWithin(boolean)`. Both are defaults that do nothing, so Spike A's `BoardView` is unchanged.
- **`MatchScreen` keeps the keyboard.** A moment after mounting, and whenever the keyboard leaves the screen, it focuses its root (`Host.focus(ROOT, false)`: no focus ring).
- **Space, any time in the match, is the scene's**, so a focused button never takes it for a press.
  - **Down** (not a repeat), when Pass is offered and neither the menu, the inspect view nor the browser is open, and nothing is being played: the hold starts (`app.match.hold.PassHold`), and so does a timer of `PassHold.SECONDS` (1 s).
  - **Up**: the hold ends and the timer is cancelled.
  - **The timer**: if the hold is still on and has lasted the second, the hold ends and Pass is submitted through the buttons' path.
  - A new match also ends a hold.
- **The ring** (`PassRing`): over the middle of the hand while the key is held. It is a dark disc with a faint gold track, a bright gold arc filling clockwise from the top over the second, and "Pass" (or "Пас") in the middle. It is painted every frame from `PassHold.progress`.
- `Control.PASS` is gone: Space is no longer an accelerator. The bottom-left hint says "hold Space pass" ("держать Пробел пас").

## Consequences

- `PassHoldTest` covers the hold's model:
  - it fills over a second and is then due;
  - an auto-repeat keeps its start;
  - a release ends it.
- `MatchScreenTest.enterEndsTheMulliganAndSpaceHeldForASecondPasses` goes through the router's real key path:
  - a tap does not pass;
  - held half a second, the ring shows, and let go, there is no pass and the ring goes;
  - with focus on the Menu button, a second's hold passes and the button is not pressed.
- `KeyBindingsTest` uses L where it used Space.
- The game-flow setting "confirm before pass" (7.2) may now be unnecessary. The hold is the confirmation.
