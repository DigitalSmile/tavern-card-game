# ADR 0082 — Exit in both menus, the hover zoom at half size, the mark thinner again

Status: Accepted (2026-10-07). The owner's requests after ADR 0081.

## Context

- **No way to quit from inside the game.** A fullscreen game (ADR 0081) had no Exit; the window's close button is not on the screen in fullscreen.
- **The hover zoom is too large.** The hovered hand card zoomed to `HAND_ZOOM` = 2 row cards, 45% of the screen's height (design system 2.2 says 42%). The owner asked for half.
- **The mark is still too wide.** The owner asked for the glowing edge a bit thinner than ADR 0081's.

## Decision

### Exit

`TavernApp` keeps the `Host` it is given in `start` and quits with `host.window().close()`. That ends Goldberry's event loop, as the window's own close button does.

- **The main menu** has an **Exit** button at the bottom, under the languages: `HomeScreen.EXIT`, the new component `HomeScreen.exit`.
- **The match menu** has an **Exit** button beside "Main menu": `MatchMenu.EXIT`, from `MatchMenu.Actions.exit` and `MatchScreen.exit`. Both are optional, so the older constructors and the tests keep matches without one.
- The text is `MENU_EXIT`: "Exit", "Выход".

### The zoom at half size

- `BoardLayout.HAND_ZOOM` 2.0 → 1.0 row cards. The zoomed card is about 23% of the screen's height, against a row card's 14% and the old 45%.
- `HAND_ZOOM_RISE` 0.55 → 0.3, so the smaller card stays just above the hand rather than floating up.
- `BoardScene.HAND_SPREAD` 0.5 → 0.25: the neighbours make room for a card half as wide.

`BoardSceneTest` now checks that the zoomed card is a fifth to a quarter of the screen high and well larger than a row card. The hand-hover golden is updated.

### The mark

`MARK_BAND` 0.018 → 0.012 and `MARK_SOFT` 0.01 → 0.007, at the same glow (`GLOW_MARK` 1.6). The GPU test's band probe moves to 0.005 card heights inside the edge.

## Consequences

- The game can be quit from the main menu or the match menu, fullscreen or not.
- The design system's 42% hover height is now the owner's half of it; the design system keeps its measured value, and this ADR records the deviation.
- Tests: `HomeScreenTest.exitQuitsFromTheMainMenu`, `MatchMenuTest` (Exit beside Main menu, and neither without them), the zoom's screen size, the mark's GPU test and the golden.
