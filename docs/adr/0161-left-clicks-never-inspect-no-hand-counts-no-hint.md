# ADR 0161 — Left clicks never inspect; no hand counts, no controls hint

Status: Accepted (2026-10-10). Amends [ADR 0050](0050-card-inspect-view.md), [ADR 0046](0046-m3-slice-4-the-full-hud.md) and [ADR 0087](0087-keyboard-controls.md). The owner said: "After I right click on card to see details, it does the same for left click"; "Remove hint how many cards players have"; "Remove hint for controls in the bottom".

## Decision

1. **Only the right click shows a card whole.** Since ADR 0050 a left click on a card that could do nothing (the opponent's leader, a row card without an Order), or any left click while the opponent acts, opened the inspect view instead of saying why nothing happened. Players read that as the left click doing the right click's job. `MatchController.click` no longer falls back to `inspect`. Such a click now says why it did nothing, at the bottom, as every other one does (ADR 0125). The right click (`MatchController.inspect`) is unchanged.
2. **No `n/10` hand counts.** `SignLayout` drew each hand's count at the top and the bottom of the right column. The hands show their cards (the far hand its backs), and the counts sat in the avatar's corner. They are gone, with `SignLayout`'s tally and `SignPainter`'s views and seat, which only fed them.
3. **No controls hint.** The line at the bottom left listing the keys and the coin (`MatchHud.HINT`, `INSPECT_HINT`) is removed. The README and the coin's caption still say what the keys and the coin do. Why a click did nothing now stands 24 px above the window's bottom (it was 44 px, above the hint's line).

## Consequences

- Tests: `MatchControllerTest.aLeftClickOnACardThatWouldDoNothingSaysWhyAndOnlyTheRightClickShowsIt`, `MatchScreenTest.afterARightClickALeftClickStillNeverShowsACardWhole` (fails before the fix), `SignLayoutTest` (no `n/10` label; the plaque scales with the height), `MatchScreenTest.whyAClickDidNothingStandsLargeAtTheBottomMiddle` (no hint line).
