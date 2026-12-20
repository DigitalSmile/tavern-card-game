# ADR 0125 — Rows chosen on the board, the coin as the turn button, no command panel

Status: Accepted (2026-10-09). Updated by [ADR 0238](0238-metal-card-art-and-turn-controls.md). The owner asked: "let the user choose the row when playing by mouse, not by buttons in panel. Remove the panel at all. Leave red issues at a bottom, but with bigger font".

## Context

Since ADR 0043 a [HudPanel] at the right of the match held why the last click did nothing (red), the pending question with a button for each row, yes/no or Skip, and the commands: Done, Pass, End turn and the leader ability. ADR 0057 moved the mulligan and the choices of cards off the table to the card picker, ADR 0059 kept only rows, yes/no and Skip on the panel, ADR 0124 took the card's description out of the HUD. The panel's remaining parts all have another way in except rows that are not the card's own placement, yes/no and Skip, and the commands have keys (Enter, Space held, L) but no other mouse way than the leader card.

## Decision

1. **Rows are clicked on the board.** `BoardInput.choose` answers a row question with the row clicked: its free surface or a card lying on it. A placement question (a unit played from outside the hand, the rules pick its side) takes the row of either side; any other row question takes the side's row as `RowRef.code`. `BoardInput.rows` lists the lanes a click would answer with, and `RowMarks` outlines them on a canvas over the scene, under the card numbers: the row's area as the board draws it, a thin band in `target-valid` over a faint wash, the row under the pointer brighter and thicker (`MatchScreen` tracks it on every move: the row under the pointer, or the row of the card under it).
2. **Yes/no is asked on the card picker.** `Picks` puts an `OPTION` question on the picker with no cards, Yes and No (and Skip if it has one) as its buttons; `PickView` leaves out the cards' column when there are none.
3. **The coin is the turn button.** `TurnCoin` says what it does from the status's commands: a click submits Done, End turn or Skip (Skip of a question answered on the table: a target or a row; the picker's questions keep their own Skip), and a press held on it passes, the same hold and ring as Space (ADR 0091). `SignArrangement.onCoin` hit-tests the surface point under the pointer, a third past the coin's rim. Enter does what a click on the coin does. `CoinCaption` writes it on a small plate just right of the coin, where the table is bare (the crowns lie above and below it): the click's command and "Hold to pass", a line each, the edge and ink gold when the pointer is on the coin. The leader ability stays on the leader card (ADR 0046) and L.
4. **No panel.** `MatchHud` no longer builds `#match-actions`; `MatchStatus` loses `question` and `options` (the prompt still says the question), keeps `commands` for the keys and the coin, and adds Skip to them. The texts only the panel used (`OPTION_TARGET`, `ROW_*`) are removed; `COIN_HOLD_TO_PASS` is new; `CHOOSE_MARKED` and the hint mention rows and the coin.
5. **The message stays at the bottom, larger.** Why a click did nothing is `#match-message`: centred at the bottom, just above the hint's line, 24 px bold red on a dark plate. It is plain text and lets the pointer through to the hand under it; the picker covers it.

## Consequences

- A match is played with the mouse alone without a button on the screen: hand cards, rows, targets, the leader card and the coin.
- Tests: `BoardInputTest` (a row question answered on the row or a card on it, a placement row of either side), `TurnCoinTest`, `RowMarksTest` (outlines around the rows, the caption beside the coin), `PicksTest` and `PickViewTest` (yes/no on the picker without cards), `MatchStatusBuilderTest` (Skip of a question on the table is a command; the picker's have none), `SignArrangementTest.theCoinIsClickedOnItsFaceAndItsRimButNotOffIt`, `MatchScreenTest` (the coin's click ends the mulligan, a held press passes and an early release does not, no command panel; the message at the bottom middle above the hint, letting the pointer through; a whole round passed on the coin).
- Seen offscreen with the GPU and the owner's art: "Hold to pass" on a plate right of the coin, clear of the crowns.

[HudPanel]: ../../app/src/main/java/io/github/digitalsmile/tavern/app/board/HudPanel.java
