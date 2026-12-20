# ADR 0132 — The game's faces: Spectral and Spectral SC in place of Inter

Status: Accepted (2026-10-09). Amends design system 1.2 and section 11. The owner asked: "use fonts in assets for game (leave only numbers on cards and special things alone)". The five static Spectral faces come from Google Fonts under SIL OFL 1.1.

## Decision

1. **The fonts ship as application resources.** The source-only checkout stores them beside `GameFace` with their license.
2. **`GameFace`** names the five faces: Spectral SC 700 and 600, and Spectral 600, 500 and 500 italic. `sources()` gives them to the font book as `FontSource.stream`, read with the game's own access when first drawn. `TavernApp.fonts()` returns them and warns when a file is missing (its text is then drawn in Inter). Offscreen tests whose sessions use the game's sheets pass them too (`.fonts(GameFace.sources())`), so they measure the faces the window draws.
3. **Who wears what** (`tavern.css`):
   - All text is Spectral 500 (`:root`), lines set at 1.25. Spectral's own line, ascender to descender, is 1.52 of the size, a third taller than Inter's, and every page would grow by that much.
   - Spectral SC 700: buttons, titles, the match's titles, the settings' group names.
   - Spectral SC 600: the inspect view's headings and kinds, the settings' bus names.
   - Spectral 600: card and deck names, and the menus' labels (some of them are sentences, which read badly in small capitals).
   - Spectral 500 italic: flavour text and categories.
4. **What stays as it was:**
   - The numbers on cards: the board's labels (`#match-labels`) and the portraits' badges (`#inspect-face`, `.inspect-overlay`, `.browse-face`, `.pick-face`, `.history-face`, `.builder-face`) keep Inter at its normal weight.
   - The faces' digits from the card database's sheets are pictures and stay too.
   - The hovered card's name plate and ability box were painted on the numbers' canvas. They move to a canvas of their own, `#match-tags` (`CardTags`), so they take the text face.
   - The special signs the game writes are all in Spectral: ◀ ▶ × → … « » №. A test holds every character of both languages' texts to it.
5. **The short window's menu is a little tighter** (below 800 px tall: the panel's gap 10 px, its padding 24 px, the title 27 px). Spectral SC's capitals are wider, and free play's saved decks would otherwise leave the scroll view at 1280 × 720.

## Consequences

- Seen offscreen at 1280 × 720 and 1600 × 900: the main menu, the Random game and free play in Spectral SC buttons and titles, with Spectral text.
- Free play at 1600 × 900 wraps its deck buttons into four rows, which overrun the label under them. Inter had three rows, 15 px over. ADR 0133's menu gives the pages room.
- Tests: `GameFaceTest` (the five faces and their licence among the resources, TrueType files; every character of the English and Russian texts, the steppers' arrows, the close cross and the digits in each face). `MatchScreenTest` sees the tags' canvas fill the window. The flow, menu, inspect, browse, loading and match tests run with the faces.
