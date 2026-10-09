# ADR 0137 — Larger avatars, the two sides before a game, the match's left column in the board's free bands

Status: Accepted (2026-10-09). Amends [ADR 0136](0136-expansion-slice-5c-the-characters-avatars.md) and the free play and Random game pages of [ADR 0099](0099-m9-slice-2-the-characters-and-the-character-seat.md) and [ADR 0101](0101-m9-slice-4-the-classic-random-game.md). The owner asked, after ADR 0136: "Make avatar much bigger in game and menu. In menu make a better distinguish in opponent vs my. Fix left issues and skip user avatar for now".

## Context

- ADR 0136 showed the ring at 104 px in the match (76 px below 800 px of height), 112 px on the Random game and 64 px on free play.
- Free play stacked the player's deck, the opponent's deck and who plays it in one column, each under a small label, so the player's choices and the opponent's looked alike. The Random game mixed the player's rating and deck with the opponent's filters and Character.
- What ADR 0136 left open:
  - free play's page was taller than the window at 1280 × 720 (ADR 0118's known item; deck rows overran by 4 px);
  - the match's left column overlapped the board at smaller windows. Captures of one match (seed 7, against Zyvik) at 1920 × 1080, 1600 × 900 and 1280 × 720 showed it. At 1280 × 720 the prompt ran over the far leader, and the log over the near leader and its pile. The HUD is placed in fixed pixels, while the camera fits the board to the window's width.
- The player's avatar is left out for now, at the owner's word.
- Goldberry's CSS has `px`, `%`, `em` and `rem` but no viewport units or `calc()`. It does have `@media` on width and height, and `overflow`.

## Decision

### The match

1. **The left column keeps to the board's free bands**, measured as fractions of the window from the captures:
   - the round and the prompt go left of the far leader (x < 11 % of the width);
   - the history strip and the log go between the two leaders (y 24–57 %, x < 15 %).

   `match.css` has three steps by window width, the camera's own measure:

   | Width | Prompt width | History top, thumbnail | Log top, width, height | Ring |
   |---|---|---|---|---|
   | ≥ 1800 (1920 × 1080) | 195 | 262, 46 × 66 | 450, 260, 165 | 168 |
   | 1400–1799 (1600 × 900) | 155 | 218, 40 × 57 | 382, 215, 128 | 140 |
   | < 1400 (1280 × 720) | 120 | 175, 32 × 46 | 312, 175, 98 (13 px type) | 112 |

2. **The log keeps its newest lines.** Its column has a fixed height, its lines at the bottom (`justify-content: flex-end`), the oldest cut off at the top (`overflow: hidden`). Its lines do not shrink, or wrapped lines would print over each other.
3. **The ring is as large as the right column allows**: 168, 140 or 112 px (up from 104 and 76), the name and title right-aligned under it at its width. A larger ring would cover the far deck or the far medallion.

### The menus

4. **The two sides** (`app.panel.Versus`): the player's side at the left in the player's blue, the opponent's at the right in the opponent's red. These are the history strip's rims, each with a tinted ground and a heading ("You"/"Вы", "Opponent"/"Противник"), with a gold "VS" between them. The opponent's side is the wider (it holds more). The rows inside wrap, and these pages are wider (`home-panel-versus`, 92 % of the room up to 1500 px).
   - **Free play**: your deck at the left. At the right: the opponent's deck, then "Played by" (`FREE_AI`, formerly "Opponent"): the tiers, the Character stepper and its note, with the shown Character's avatar (150 px, 104 px below 800 px of height) beside all of them. The seed now stands beside Play, which saves a line.
   - **Random game**: your rating and deck at the left. At the right: the Tier and faction filters ("Tier", "Faction" now that the side says whose), the rolled Character's avatar (220 px, 150 px below 800 px of height) beside its line, Signature rules, Flaws and Reroll. Play is under both sides. `RANDOM_OPPONENT` ("Your opponent") is gone, since the heading says it.

## Consequences

- Free play and the Random game have no overrun at 1920 × 1080, 1600 × 900 or 1280 × 720, in English or Russian. ADR 0118's known item is closed.
- In the match, at all three sizes, nothing of the HUD's left column covers a leader or a pile. A prompt of five or more lines at 1280 × 720 still reaches the history strip's title.
- The player's avatar and the grand master's (Count Monnier, slice 4b) are still to come.
- Tests:
  - `VersusTest`: each side's heading, colours and lines; the player left, "VS", the opponent right.
  - `FlowScreenTest.freePlaysChoicesStandOnTheirSides`: the decks on their sides, the tiers and the stepper on the opponent's, Play on neither, the wider page, no overrun.
  - `FlowScreenTest.theRandomGamesPlayerAndOpponentStandOnTheirSides`: the rating and deck on the player's side; the filters, the Character and Reroll on the opponent's; no overrun.
  - `TextsTest`: "VS" reads the same in Russian.
