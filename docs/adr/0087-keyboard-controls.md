# ADR 0087 — Keyboard controls for the menus and the match

Status: Accepted (2026-10-07). The owner's request: "Wire keyboard controls on opening/closing menus, game controls".

## Context

Before this ADR the only key the game answered was F11, which toggles fullscreen (ADR 0081). Every menu, panel and match command needed the mouse.

Goldberry offers window accelerators: `Host.shortcut(Shortcut, Runnable, owner)` and `removeShortcut(Shortcut, owner)`. They run after the focused widget chain has declined the key, so a text field keeps the keys it uses. No widget of the match screen holds the focus, so `onKey` on a widget would never be called there: the keys have to be accelerators.

A window holds **one** binding per key, and the last one made wins. The main menu and the match it opens both answer Esc. If each bound Esc itself, the match's binding would replace the menu's. Unbinding it when the match ends (by owner) would then leave the menu with no Esc at all.

## Decision

### `app.keys`

- `Control`: what a key asks for, with its `Shortcut`.
- `KeyHandler`: a screen's answer. It returns whether it did anything.
- `KeyBindings.of(host)`: one per window. It binds every `Control` once, the first time a screen pushes a handler. A key goes to the newest handler first, then down the stack to the first handler that does something with it.
  - Screens push their handler in `initState` and close the binding in `dispose`.
  - The bindings hold the host weakly, because they are its value in a weak map.

### The keys

| Key | In the match | In the menus |
|---|---|---|
| Esc | Closes the menu if it is open. Otherwise closes the inspect view, else the graveyard browser. Otherwise puts back a card picked up (not while dragging). With nothing else to do, opens the menu. | Back a page (deck list, collection, free play, a new deck's leader choice), or out of renaming a deck. Nothing on the main menu, so Esc never quits. Nothing in the deck builder, where Cancel loses the changes. |
| Enter | On the result screen, a new match. Otherwise Done (mulligan, picker) or End turn, whichever is offered. | — |
| Space | Pass. | — |
| L | The leader ability, when offered. | — |
| H | Hides the card picker to look at the board, and brings it back. | — |
| G / Shift+G | Opens or closes your graveyard / the opponent's. | — |
| F11 | Fullscreen (ADR 0081, unchanged). | Same. |

- With the match menu open, only Esc does anything.
- Behind the inspect view or the browser, nothing is played (no Enter, Space, L or H).
- The match's commands go through the same `command` path as the buttons, so a key does nothing while an animation blocks input.
- The bottom-left hint lists the keys in English and Russian.

### Left out on purpose

- **Hold Space to pass**, as the original does. An accelerator sees presses only, never releases, so a hold cannot be told from a tap. Game-flow's planned "confirm before pass" setting (7.2) is the guard against an accidental pass.
- **Playing cards from the keyboard** (arrows along the hand, Enter to play). This waits for focus inside the scene.

### Filed

**GB-022.** Accelerators also fire on auto-repeat, and a binding cannot tell. Holding Esc or G flips the panel at the repeat rate. The game does not filter repeats itself (house rule).

## Consequences

- `KeyBindingsTest`:
  - every key is bound once, when the first screen answers;
  - the newest handler answers first, and the one under it gets what it leaves;
  - a closed binding stops answering.
- `MatchScreenTest` goes through the offscreen session's real key path (`session.key`):
  - `escapeOpensAndClosesTheMenuAndClosesTheTopmostPanel`: H, Esc for the menu, keys ignored behind the menu, Esc for the inspect view, G and Shift+G;
  - `enterEndsTheMulliganAndSpacePasses`.
- `HomeScreenTest.escapeGoesBackAPageButNotOutOfTheBuilderOrTheMatch`.
- Any later screen pushes its own handler. Game-flow's Flow controller (ADR 0086, M8) does the same.
