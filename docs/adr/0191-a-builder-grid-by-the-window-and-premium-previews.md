# ADR 0191 — The deck builder's grid by the window's size, and the premium card under the pointer

Status: Accepted (2026-10-11). Follows the deck builder of [ADR 0190](0190-the-deck-library-and-a-tavern-deck-builder.md) and the premium cards of [ADR 0072](0072-m6-slice-1-premium-cards-on-the-board.md) and [ADR 0073](0073-m6-slice-2-inspect-stream-and-foil-border.md).

## Context

The owner: "Make the deck builder show more cards on a bigger resolution. Add premium video on focus."

The builder's collection was a fixed page of 6 × 3 cards (`CardGrid.PAGE`). At 2560 × 1440 it left half the panel empty, and since ADR 0190 only the card's size grew with the window. A premium card played its video on the table (ADR 0072) and in the inspect view (ADR 0073), but in the builder it was a still.

## Decision

1. **The grid's columns and rows come from the stylesheet.**
   - `flow.css` sets two length custom properties on `:root`, `--builder-columns` and `--builder-rows`, by `@media` blocks on the window's width and height.
   - The screen reads them through `BuildContext.token` when it builds the builder, and lays the grid out with `DeckEditor.layout` (`CardGrid.layout`, at most 12 × 6).
   - The page shown stays the one that holds the first card shown before, so a resize keeps the place.
   - Goldberry's `@media` has `max-*` only, so the largest window comes first and each block steps down. The card's size steps with the window too: large cards need a window 1872 wide and 1000 high, middle ones 1464 by 872. The columns are counted for the larger card a width may show.

   | Window | Grid |
   |---|---|
   | 2560 × 1440 | 10 × 4 = 40 |
   | 1920 × 1080 | 7 × 3 = 21 |
   | 1680 × 1050 | 7 × 3 |
   | 1600 × 900, 1280 × 720 | 6 × 3 = 18 |

   The portrait cache keeps three of the largest pages.
2. **The premium card under the pointer plays its video.**
   - A grid card's `onPointerEnter` asks `PremiumCards.preview` for its board stream on a player of its own. The player is silent: a deck list should not speak at every card the pointer crosses.
   - The board stream suffices at the grid's size: VP9 at 270 × 388, about 4 % of a core where the inspect stream takes 40 %.
   - Its frame without the art (`CardFaces.portraitOverlay`) is made at the same time. The face becomes the video under the frame once the player plays and the frame is made, as the inspect view's does.
   - `onPointerExit` pauses it, as do Cancel, Save and leaving the screen.
   - Nothing plays when the settings' "Animated cards" is Off, or for a card without a stream.
   - `InspectVideo` takes a volume (0 for the preview). `PremiumVideos` keeps a second one on the board streams, and `TavernApp` hands the game's `PremiumVideos` to `FlowScreen`.

## Consequences

- A large window shows up to twice as many cards a page, and a premium card comes alive under the pointer as in tavern's deck builder.
- The page size is the stylesheet's to tune. A window resized while the builder is open lays out anew at the next build, a press or the pointer's move, not on the resize itself.
- Tests:
  - `DeckEditorTest`: the layout keeps the first card shown.
  - `FlowScreenTest`: 18 cards at 1280 × 720 and 40 at 2560 × 1440, read from the stylesheet. The card under the pointer asks for its video, and nothing does under Off.
  - `DeckBuilderViewTest`: the video plays on the previewed card alone.
  - `InspectVideoTest`: the volume.
  - The real preview was pictured offscreen from the bake, its video under the card's frame.
