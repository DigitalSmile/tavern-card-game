# ADR 0059 — M4 slice 3: the round's end in the design's order, and a leaner choice panel

Status: Accepted (M4, 2026-10-06). The third slice of the M4 plan in [ADR 0057](0057-m4-slice-1-card-picker.md).

## Context

- Design system 7: "Round end: score compare, result banner, crown ignites, board sweep to graveyards (30 ms stagger); 600 + 1500 + 700 + 400 ms; ~3200 ms."
- The presenter (ADR 0044, ADR 0046) played the end of a round as one beat of `slow + epic` (1.8 s). The result banner and the crown lit together at its start, followed by the sweep, each card `fast + move` (530 ms). There was no score compare.
- Design system 9.2, "Leader control: on the leader slot, charge badge below it; ability name on hover, charges, activate". These are covered:
  - the leader lies in its slot and a click uses it (ADR 0046);
  - its charges are in the counter disc on its face (ADR 0046);
  - its name, the ability's, shows in the plate over the hovered card (ADR 0053);
  - it is marked while usable (ADR 0043).

  The pennant and the avatar frame come with the faction boards (M5).
- Seen on the GPU while checking this slice: during a target choice on the board, the action panel listed every option as a button. The target of a Reinforced Ballista gave twelve buttons whose wrapped labels overlap (GB-016). The same cards were marked on the board, and off-table options now have the card picker (ADR 0057).

## Decision

1. **The end of a round is three beats, then the sweep** (`Presenter`):
   - **Score compare**, `slow` (600 ms): `Cue.ScoreCompare(winner)`. The winner's medallion swells 1.35× and glows, then settles (`SideSigns.compare`, `SignArrangement`). On a draw, nothing swells.
   - **Result**, 1.5 s: `Cue.RoundOver`, the banner. It no longer lights the crowns.
   - **Crowns**, 0.7 s: `Cue.Crowns(lit, wins)`. The board's rounds won change here, and `Announcements` lights the crowns of the sides in `lit`.
     - `lit` comes from the rounds won before and after, so a drawn round lights both crowns or neither, as the rule variant decides (`tieGivesBothRoundWin`).
     - `Presenter.beats` takes the scoreboard before the action for this.
   - **The sweep**: each card leaves in `move` (380 ms, the design's 400), 30 ms apart.
   - In all, 0.6 + 1.5 + 0.7 + about 0.4 s: the design's ~3.2 s. Every part is scaled by the speed setting.
2. **The choice panel keeps only what the board and the picker cannot do** (`MatchStatusBuilder.panelled`):
   - row and yes/no questions keep their buttons;
   - a target or a Create offer is not a button any more: it is clicked on the board or pressed on the card picker. Skip stays.
   - The question stays at the panel's top.

## Rejected

- **A camera shift or a dimmed board for the compare.** The compare is on the signs, where the scores are. Camera moves are optional in the design and wait for the reference set.
- **Keeping target buttons as a fallback.** Every target is either marked on the board or shown on the picker. The buttons only repeated them, unreadably once there were many (GB-016).
- **Lighting the crown with the banner.** The design puts it after the banner. The result reads first, and the crown answers it.

## Consequences

- A round ends as the design times it, and the crowns light after the banner.
- A target choice shows the question and, when optional, Skip; the board has the targets.
- Tests:
  - `PresenterTest`: the three beats and the sweep, ~3.2 s; `lit` for a win, a draw that counts for both and one that counts for neither; the board's wins change at the crowns.
  - `AnnouncementsTest`: the compare's 600 ms, the crowns lit by `Crowns`, not by the banner.
  - `SignArrangementTest`: the winner's medallion at its height and settled.
  - `MatchStatusBuilderTest`: target and offer options are not panel buttons; Skip, yes/no and rows are.
- Checked on the GPU: seed 7 autoplay at speed ×2 into round 2, the near side's crown lit and the round's banner. The 3.2 s window itself is pinned by `PresenterTest`.
