# ADR 0127 — The owner's UI kit on the widgets

Status: Accepted (2026-10-09). Builds on [ADR 0079](0079-table-and-menus-polish.md) and [ADR 0117](0117-expansion-slice-5a-the-boards-art-on-the-table.md). The owner asked: "let's redo the UI using the assets provided". Amended by [ADR 0160](0160-the-huds-blocks-on-the-kits-plates.md).

## Context

The owner's art set has a UI kit: `assets-local/ui` holds two concept sheets, three component sheets and 87 sprites in `UI Elements` (riveted leather buttons in four states, a gold "primary" plate, outlined buttons, an ornate panel with corner pieces, plain panels, list entries, fields, tabs, rules, close plate, the victory, defeat and draw banners on their rods, toggles, sliders, …). `assets-local/game/manifest.json` lists every one under `ui` with the density it was drawn at and its nine-slice insets (board-art.md section 8). Until Goldberry build 9 a box could not take a picture cut in nine (GB-024), so `tavern.css` (ADR 0079) drew the leather and gold from colours and gradients. Build 9, the pinned build, has `border-image` and picture backgrounds.

## Decision

1. **The kit is optional.** `UiKit` loads the images and slice insets from the local pack manifest.
2. **The look is written in CSS** (`app/theme/kit/kit.css`) with two placeholders that `UiKit.expand` turns into CSS: `kit(KEY)` is the sprite's `url("…")` (absolute, forward slashes), `kit-border(KEY F)` its whole `border-image`: picture, insets with `fill`, each side drawn at its inset's layout size (inset ÷ density) times `F`. `TavernStyle.stylesheets()` adds the expanded sheet last, after `tavern.css`, when the kit is there; `TavernStyle.base()` is the look without it.
3. **What wears which sprite.**
   - Buttons: `button-normal`, and `-hover`, `-pressed` (`:active`), `-disabled`; the affirmative command (`.primary`) the gold plate in its four states, its ink cream (dark ink on the mid-toned gold reads poorly); a chosen choice (a `.primary` button the screens disable) the gold plate at full opacity (the toolkit fades disabled controls to 0.45); the other choices (`.outlined`) the outlined frame in its four states; the panel's cross the `close-normal` plate.
   - Fields: the list entry's dark inset, the teal-framed entry while focused.
   - Panels (`#home-panel`, `#menu-panel`, the picker, the browser, the inspect view, the builder's two halves, the collection): `panel-ornate` with its corner pieces, its leather middle stretched (tiled, its seams show); the builder's halves get more padding for the corners. Their titles are underlined with `rule-gold`.
   - The result: the verdict's cloth banner on its rod (`banner-victory`, `-defeat`, `-draw`), at least 460 px wide.
   - Lists: a free-play deck's row and the builder's deck entries the list entry; a gold card's entry the brighter frame over a gold wash.
   - The inspect view's ability plate `panel-plain-small`; the match's red message (ADR 0125) on `panel-plain-wide`.
   - The box under each sprite is transparent (the toolkit's button gradients are set to `transparent`), and the border widths keep deciding the layout, so the screens' sheets and their tests keep their sizes.
4. **The plates painted over the board stay as they are**: the hovered card's name plate and ability box and the coin's caption are drawn on canvases that follow the 3D scene, and a painter cannot draw a picture cut in nine (GB-032, filed). They keep their dark plates with the kit's colours until it is fixed.

## Consequences

- Seen offscreen at 1600 × 900 with the owner's art set: the main menu, New game, the Random game, free play, the deck builder, Settings and Load; the match's Menu button, pause menu, picker, inspect view and message; the three result banners.
- Without the art set (a missing local pack or image) the game keeps ADR 0079's look.
- Tests: `UiKitTest` (sprites read with density and insets; a border's insets in CSS order and its sides at layout size; a missing picture or no section is no kit; the repository's kit: 87 sprites, every placeholder expanded, `kit.css` parsed strictly, the sheet last in `TavernStyle`), `BoardArtManifestTest` (the root found as the manifest is), `TavernStyleTest` (ADR 0079's look on `base()`; with the kit, the plain button's dark leather and the primary's gold plate in pixels).
- Open: GB-032 for the painted plates; the kit's toggles, sliders, radios, steppers, tabs and scrollbars wait for screens that use them (the lab's controls keep the toolkit's look).
