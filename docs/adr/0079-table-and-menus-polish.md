# ADR 0079 — Polish of the table and the menus: marks, hand, hover, premium fade, card text, Tavern Card Game styling

Status: Accepted (2026-10-07). The owner's requests after M7 (ADR 0078), in six points. Superseded in part by [ADR 0080](0080-mark-glow-back-softer.md).

## Context

The owner played the game after M7 and asked for six changes:

1. the green outline thicker and not glowing as much;
2. the cards in hand smaller;
3. a premium card's video to stop when the pointer leaves it, eased;
4. the hover zoom's animation more precise;
5. more styles in the card description's text;
6. buttons and panels styled more like Tavern.

What the code did before:

1. **The mark** was a band about 0.05 card heights deep that faded out from the very edge, lerped 0.85 towards a near-white green times `GLOW_MARK` = 3.0. The bloom starts at 0.8 (threshold 1, knee 0.2), so the band bloomed into a wide halo, and the visible line itself was thin.
2. **The hand** was 1.3 row cards (ADR 0055). Being nearer the camera than the rows, that showed at about 1.55 times a row card on the screen. The design system has "Hand size: as board size while resting".
3. **Under the "in focus" policy**, a hovered card and a card an effect played on shared one flag. Both kept playing for `LINGER` = 4 s after they were last focused, so a hovered video went on for 4 s after the pointer left. Then it froze on its last picture and faded out linearly over 0.35 s.
4. **Every card's position, pitch and scale** followed its target on `spring-ui` (stiffness 220, damping 22: ζ ≈ 0.74). The zoom overshot its size and pitch and wobbled before settling. Picking used the cards where they were drawn, mid-flight, so the hovered card, zoomed to twice the size and in front, covered its neighbours. The hover clung to it, and changed back and forth as the cards moved.
5. **The inspect view** showed the ability as one plain `Text`, and keywords and effects as "Title: text" lines.
6. **The controls** wore Goldberry's Nord dark theme: blue-grey buttons with a light-blue primary. Each panel had its own flat background and border in `match.css` or `home.css`.

## Decision

### 1. The mark: a solid band under the bloom

*Superseded by [ADR 0080](0080-mark-glow-back-softer.md): the glow is back, softer, on a thicker band.*

`card.frag` draws the mark as a solid band `MARK_BAND` = 0.04 card heights deep. Its inner edge fades over a further `MARK_SOFT` = 0.015, and it breathes by ±10% (it was ±35%). The colour is `MARK_GREEN` (0.22, 0.78, 0.30), lerped at 0.92, with `GLOW_MARK` = 1.0. Its brightest channel stays under the bloom's knee, so it reads as an outline, not a glow. The GPU test `aMarkedCardsRimBloomsOntoTheBoardAroundIt` asserted the old halo. It is now `aMarkedCardsRimIsASolidGreenBandThatDoesNotBloom`:

- the band just inside the edge is green;
- the face further in is not;
- the board just outside is the same with bloom on or off.

### 2. The hand at a row card's size on the screen

`BoardLayout.HAND_SCALE` goes from 1.3 to 0.85, which shows at about a row card's size on the screen. The hovered card still zooms to `HAND_ZOOM` = 2 row cards. The hand-hover golden picture is updated. `BoardLayoutTest` compared a scaled direction without normalising it, and now normalises it.

### 3. A hovered premium card stops when the pointer leaves, eased

- `VideoWish` says why a card is wished: `hovered`, `effect`, or both (`focused()`).
- `PremiumVideos` under "in focus":
  - plays a hovered card only while it is hovered;
  - plays a card an effect played on for `LINGER` seconds, as before, so a card just played keeps moving a while.
- `SlotTable` eases both fades (smoothstep) and fades out over `FADE_OUT` = 0.5 s, the fade in staying 0.35 s. A video that comes back while fading out fades in from the brightness it shows, through the easing's inverse, so it never jumps.

The faded-out video holds its last picture. Keeping it decoding through the fade would need the provider to tell the slots "fading" apart from "playing", which the 0.5 s of eased fade does not seem to need.

### 4. A precise hover zoom

- **`spring-ui`** becomes critically damped: stiffness 300, damping 35 (ζ ≈ 1.01). Hover lifts and zooms, the hand's spread and reflow and drag follow arrive a little faster and never overshoot. The design system's token table and the motion bundle are updated.
- **The hand is picked by its slots at rest** (`BoardScene.pick`). Each card of the player's hand that is not on a clip or dragged is tested where it would lie with nothing hovered. The card whose slot is under the pointer is the hovered one, so the hover follows the pointer card by card, whatever the zoom and the spread cover. Off the slots, the zoomed card keeps the hover while the pointer is on it, so the player can move up onto it to read it. Everything else is picked where it is drawn, as before.

### 5. The card text in parts

- `app.match.inspect.AbilityText.parse` splits the plain ability text into parts:
  - `Keyword(keyword, rest)`: a paragraph opening with one to three capitalised words and a colon ("Order: …", "Charges: 3");
  - `Keyword(keyword, "")`: such words and a full stop alone ("Formation.");
  - `Plain`;
  - `Pause`, for an empty line.

  It works on any language's plain text ("Приказ: …").
- The inspect view shows a keyword as a gold label beside its text (a framed chip when alone), the ability on a darker plate with a gold edge, and the keywords' and effects' titles in gold beside their explanations. The headings and the flavour sit under thin gold rules, the categories are in italics, and the kind line is bold.
- Goldberry's `Text` has one style, so a keyword in the middle of a sentence ("give it Bleeding equal to…") cannot be styled on its own without breaking the paragraph. Filed as **GB-021** (styled runs in a text) rather than worked around.

### 6. Tavern Card Game's leather and gold

- **`app/theme/tavern.css`**, loaded last through `app.theme.TavernStyle.stylesheets()`, owns the game's look:
  - The theme's variables are set to the palette: gold `#D6B86C`, highlight `#F7D761`, cream text, gold focus and selection.
  - **Buttons** are leather gradients with a gold edge, bold, with a drop shadow. Under the pointer the edge and the ink brighten and a soft gold light rises. `primary` is a gold gradient with dark ink, and `outlined` is a dark translucent plate with a faint gold edge.
  - **Fields** are sunk dark with a gold edge.
  - **Every panel** (menu, inspect, picker, graveyard browser, main menu, builder, collection, the action panel and the result banner) is one leather plate: a top-to-bottom gradient, a 2 px gold border, an inset dark line and an inset faint gold line (a double edge), and a deep shadow. The result banners keep their blue and red under the edge.
- The panels' own backgrounds and borders are removed from `match.css` and `home.css`; those sheets keep layout and text colours. `TavernApp.stylesheets()` is `TavernStyle.stylesheets()`.

## Consequences

- Seen in the real window:
  - an `--autoplay` capture of a match, with the smaller hand, the HUD's panel and buttons in leather and gold;
  - the main menu with a temporary profile.

  Seen offscreen:
  - the inspect view, `InspectViewTest`'s picture with the real face;
  - the builder;
  - marked cards on the board, a GPU render, now a crisp green band without a halo.
- Tests:
  - `SpringTest.theGameSpringIsCriticallyDampedAndNeverOvershoots`; `MotionTokensTest` updated;
  - `BoardSceneTest.theHandIsPickedByItsSlotsAtRestWhateverTheZoomCovers`;
  - the GPU mark test above, and the hand-hover golden updated;
  - `SlotTableTest`: eased fades, the longer fade out, the inverse easing; `VideoWishesTest` updated;
  - `PremiumVideosTest`: a hovered card stops at once, a card with an effect lingers;
  - `AbilityTextTest` (5);
  - `InspectViewTest.theAbilitysKeywordsAreLabelsBesideTheirText`;
  - `TavernStyleTest`: buttons are leather and the primary one gold, in pixels.

  `InspectViewTest` and `HomeScreenTest` now use the game's real stylesheets.
