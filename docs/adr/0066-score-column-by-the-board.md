# ADR 0066 — The score column stands by the board

Status: Accepted (2026-10-06). The owner's "align round score and coin with board and not table". Replaces ADR 0056's placement of the right column; its signs and their looks are unchanged.

## Context

ADR 0056 placed the right column at the design system's 1080p measurements: each side's medallion and crowns, and the coin. The measurements were kept to the right edge of the view and unprojected onto the table through the camera.

That ties the column to the screen, not the board. Since the camera came closer (ADR 0065), the column stood out on the table, apart from the board, and it moved whenever the window's shape did.

## Decision

1. The column has world positions taken from the board (`BoardLayout`):
   - **x:** `SIGNS_X` = the play surface's half width plus the frame's rail (`FRAME_RAIL`, now shared with `BlockoutMesh`) plus 0.5: just outside the frame's right rail.
   - **Medallions:** at z ±`MEDALLION_Z`, level between each side's two rows (midway between the melee and ranged rows' centres).
   - **Crowns:** at z ±`CROWNS_Z` = 0.62, between the medallion and the coin.
   - **Coin:** at z 0, on the centre line.
2. `SignArrangement.medallionAt`, `crownsAt` and `coinAt` give those positions. `SignArrangement.of` no longer takes the camera or the aspect, and `column` (the unprojection) is gone.
3. The column follows the board's perspective, as the row tiles and the piles already did. The overlay's hand counts, plaques and banners stay on screen positions.

## Consequences

- The scores, the crowns and the coin read as part of the board, beside the rows they count, at any window shape and camera.
- `SignArrangementTest`: the coin on the centre line, clear of the frame's rail; the medallions level between their rows; the crowns between; all on screen at 16:9, 16:10 and 21:9.
- `SignPassGpuTest` probes the coin where `coinAt` puts it. The `signs` golden was rewritten.
- Checked on the GPU: seed 42 autoplay.
