# ADR 0090 — The opponent's hand lies over the frame's rail

Status: Accepted (2026-10-07). The owner's report: "Opponents cards are rendered below part of the board".

## Context

The opponent's hand lay face down on the table at z −2.90 (`OPPONENT_HAND_Z`), its cards one card height deep: z −3.40 to −2.40. The blockout frame's far rail (ADR 0052) stands from z −2.77 to −2.55, 0.09 high. The hand lay under it. A capture shows the rail covering the backs' lower half, with only a strip of them showing on its near side.

## Decision

- `BoardLayout.FRAME_RAIL_TOP` (0.09) names the rails' height. `BlockoutMesh` builds the rails with it.
- The opponent's hand lies at `OPPONENT_HAND_Y` = `FRAME_RAIL_TOP` + `REST_Y`: over the rail, which runs under its cards. Later cards still lie a `STACK_STEP` higher each.
- `OPPONENT_HAND_Z` −2.90 → −2.80. Raised, the hand's far edge went 0.3% past the top of a 16:9 screen. 0.1 nearer it stays in view, still over the rail. The opponent's piles keep beside it, as before.

## Consequences

- `BoardLayoutTest.theOpponentsHandLiesOverTheFramesRailsAndStaysOnTheScreen`: every card of a full opponent hand lies over the rail it crosses (its lowest corner above the rail's top) and stays on the screen. It also checks the far rail does run under the hand, so it keeps testing the case. It fails without the change. The existing on-screen tests hold for 16:9 and 21:9.
- A GPU capture of a match shows the backs whole over the rail.
