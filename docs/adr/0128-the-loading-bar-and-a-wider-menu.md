# ADR 0128 — The loading bar from the toolkit, dressed by the kit; a wider menu in a larger type

Status: Accepted (2026-10-09). Amends [ADR 0092](0092-cards-made-ahead-behind-a-loading-screen.md) and [ADR 0127](0127-the-owners-ui-kit-on-the-widgets.md). The owner asked: "use [a progress bar] when loading the game, and style it also" and "make menu more wider and increase font size a bit in menu".

## Decision

1. **The loading screen's bar is Goldberry's `Progress`** (`#loading-bar`), with the count under it as text (`#loading-count`). `LoadingMark` keeps only the turning gold arc. While the preload runs the screen is built again every 100 ms (`LoadingScreen.TICK`, on the host's timers), so the bar's value and the count follow it.
2. **The kit dresses the bar** (`kit.css`): the track is `progress-frame`, the fill `progress-fill-gold`, inside the frame's padding. Without the kit (`flow.css`) it is a dark gold track with a bright gold fill, rounded.
3. **The menu is wider and its type larger.** The flow's panel (`#home-panel`): at least 560 px wide (was 420), at most 900 (was 760), 17 px text and buttons 40 px tall in 17 px (was the toolkit's), the title 36 px (was 30), a little more padding. The match's pause menu (`#menu-panel`): at least 420 px (was 320), 16 px, buttons 36 px, its title 30 px.
4. **A short window keeps the tighter type**: below 800 px of height (`@media (max-height: 799px)`) the flow's panel goes back to the toolkit's type (13 px) and button height and a 30 px title (corrected with ADR 0130: 15 px still overran the Random game's deck rows on some rolls), so every page still fits at 1280 × 720 (`FlowScreenTest` checks the Random game's rows and free play's decks there).

## Consequences

- Seen offscreen at 1600 × 900 with the kit: the loading screen's framed gold bar at a third; the main menu and the Random game wider, in the larger type.
- Tests: `LoadingScreenTest.theMenuShowsOnceTheCardsAreMade` (the bar at 0 then 0.5 and the count as the first of two faces is made).
