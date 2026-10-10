# ADR 0159 — A larger result, with Play again and Main menu

Status: Accepted (2026-10-10). Amends [ADR 0046](0046-m3-slice-4-the-full-hud.md) and [ADR 0127](0127-the-owners-ui-kit-on-the-widgets.md). The owner asked: "Make bigger text when victory/loose panel appears. Make it more styled. Add option to repeat game and go to main menu".

## Context

The result banner (ADR 0046; the kit's cloth banners since ADR 0127) said the verdict at 44 px over lines in body text: the summary, a line per round, the rounds won and what the match booked. Its one button was New match. Main menu was only in the pause menu.

## Decision

1. **Larger, and laid out** (`MatchHud.result`):
   - the verdict at 76 px over the gold rule the panels' titles have (the kit's `rule-gold`, a gold line without the art set);
   - the summary at 26 px;
   - the rounds as a table, each row its name and both scores, the round's winning score in bold gold;
   - the rounds won at 32 px in gold;
   - the booked lines at 20 px.
   The banner is at least 760 px wide (860 px in the kit's cloth, its padding wider).
2. **Two ways on**: Play again (the primary button, as New match before: the same kind of match anew) and Main menu (`MatchHud.LEAVE`), which goes back as the pause menu's Main menu does. Main menu shows only where the screen has a menu to go back to: an `--autoplay` run has none. `MatchHud.of` takes the screen's `leave`.
3. **The figures in the text face**: Spectral SC draws old-style figures, so a 0 looks like a ring and a 1 like an I. The rounds' names and the rounds won are set in Spectral, as the scores are.
4. The texts `RESULT_PLAY_AGAIN` ("Play again", «Сыграть ещё») and `RESULT_ROUND_NAME` are new.

## Consequences

- Offscreen GPU pictures of a conceded match at 1920 × 1080, 1600 × 900 and 1280 × 720: the defeat cloth with the large verdict, the table and both buttons, inside the window.
- Tests: `MatchHudTest.theResultIsLargeWithItsRoundsInATableAndTwoWaysOn` (inside the window at 1920 and 1280; the rounds won; the winning scores gold; both buttons act; the verdict's line at least 76 px; no Main menu without a menu). `MatchScreenTest`'s result test presses the same `match-new` button, now labelled Play again.
