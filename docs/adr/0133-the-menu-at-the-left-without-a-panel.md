# ADR 0133 — The menus at the left of the room, without a panel; the main menu as words

Status: Accepted (2026-10-09). Amends [ADR 0096](0096-m8-slice-4-the-flow-and-the-new-main-menu.md), [ADR 0127](0127-the-owners-ui-kit-on-the-widgets.md) and [ADR 0128](0128-the-loading-bar-and-a-wider-menu.md). The owner asked: "make menu without panel / buttons and move it to the left (on free space of background)".

## Decision

1. **Every menu page is a column at the window's left** (`#home`: content from 7% of the width, centred vertically), not a panel in the middle. the backdrop plan measured the rooms' left third as their quiet side (the salon's curtain and panelling, mean brightness 25 of 255), and the rooms are cut so that their right edge is kept.
2. **No panel.** `#home-panel` leaves the ornate panel lists of `tavern.css` and `kit.css`: no border image, no leather, no shadow. Over the backdrop, `#home` darkens the menus' side of the room with a gradient (86% at the left edge, 70% at 38%, nothing from 72%), so the text reads and the fire stays bright. The deck builder keeps its two panels on the whole window, over the room dimmed evenly.
3. **The main menu and New game are lists of words** (`FlowScreen.MENU` on the column, `FlowScreen.ITEM` on each entry). They are still Goldberry buttons, so focus, keys and clicks are as before, but `#home button.menu-item` takes off every plate. Each entry is a word in Spectral SC Bold at 34 px (28 px in a short window), cream, turning gold and stepping 10 px to the right under the pointer. Exit and Back are a size smaller and set apart. The main menu's title, the reference game, is 88 px (64 px). A kind of game still to come is a dimmed word. What each kind is stays written under it.
4. **The other pages keep their controls**: free play, the Random game, Load and Settings choose among options. Their choice buttons stay, without the panel around them. For room, the column's gap is 12 px (10 px in a short window). Free play's deck rows wrap at 900 px, not 680, so Northern Realms' nine decks take three rows. Every page fits without overruns at 1280 × 720 and 1600 × 900.
5. **Fixed on the way:** the short window's 27 px title (ADR 0128 said 30 px) never applied. The base `.home-title` rule came after the `@media` block, and both have the same weight. It now comes first.

## Consequences

- Seen in a real run at 1600 × 900: the reference game and the four words at the left over the tavern's dark wall, the hearth and candles bright at the right. Offscreen, without the GPU: the Random game and free play in a left column at both sizes.
- Tests: `FlowScreenTest.theMainMenuAndNewGameAreListsOfWordsAndTheOtherPagesHaveNoPanelChrome` checks the main menu's and New game's entries. Each is an item, not a primary or outlined button. Free play keeps its controls and nothing overruns. The flow's other tests pass unchanged (ids and labels are the same).
