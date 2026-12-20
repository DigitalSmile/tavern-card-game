# ADR 0025: Premium full bake: placeholder art, re-staged loops, the still comes from the video

Status: Accepted (M0 Spike C follow-up, 2026-10-04). Amends [ADR 0016](0016-premium-video-pipeline.md), decision 3.

## Context

The full bake of ADR 0016 finished: 1,266 of 1,268 cards on the first pass. Its follow-up was to review the low alignment scores with `--faces`. ADR 0016 set the trust threshold (0.25) from 12 sample cards. It read the low scores as "heavily animated loops that still match" plus the occasional placeholder art, and it planned that the renderer would use the alignment rectangle to swap or cross-fade static art and video "without a jump" (M6).

## Results of the bake

- **All 1,268 cards baked, 0 failures.** The first pass failed 2 cards (201613, 202295): their streams were fine, but the alignment frames took longer than the 10 s picture timeout while 3 jobs loaded the machine. Re-running just these two (resumable) baked them in 6 s.
- **Sizes:** board streams 1,262.9 MiB, inspect streams 2,757.7 MiB, 3.9 GiB in total (sources: 23.5 GiB).
- **Alignment scores** (1,232 cards with real art): median 0.365; 1,045 at 0.25 or more, 187 below.

## Findings of the review

Each low scorer was checked as a triptych (art, board frame placed at its rectangle, 50/50 blend) and the suspicious ones as a checkerboard (art and placed frame in alternating 124-px tiles, where a misfit shows as broken edges at the tile seams). Reference sheets of trusted cards were checked the same way.

1. **36 cards have a faction card back as their static art.** the card database has no art for them and the grabber stored the placeholder (122105, 131101, 132103, 200055, 200159–200168, 200170, 201580, 201589, 201595, 201597, 201743, 202115–202119, 202148, 202185–202189, 202303, 202328, 202347, 202373, 202390). 35 of them scored 0.05–0.23. **202303 scored 0.265 and passed as trusted.** The card backs are not byte-identical to `dump/cardbacks/*.png` (re-encoded JPEGs at the art's size), but they stand out as small grey thumbnails: at most 11.1 mean grey levels from the nearest card back, while every real art is at least 19.8 away.
2. **Many premium loops are re-staged scenes, not animated copies of the art.** Figures are moved, re-posed and re-lit, and the camera is different (e.g. 152318, 112203, 202122, 123201, 202929, 152203). No rectangle (uniform scale plus offset) maps such a video onto its art. Among the 24 lowest-scoring real-art cards about half are re-staged; the rest are heavily animated loops that do sit at their rectangle (202616, 132214, 162305, 113209, 112108, …).
3. **The score does not separate the two.** Re-staged loops appear at every score checked up to about 0.36 (0.25–0.28: 201647, 200237, 162209, 203051; 0.29–0.36: 202121, 202929, 152203), while some real matches score 0.13. A higher threshold would only trade one error for the other.
4. **The aligner finds its objective's optimum; the objective is what's limited.** Tried on the 187 low scorers plus 100 trusted cards, with the same frames:

   | Variant | Result |
   |---|---|
   | Offset radius 22% instead of 16% of the width | 14 of 187 improve, by 0.01–0.09; no trusted card moves |
   | Plus the 8 best coarse candidates refined instead of 1 | 63 improve, mostly by about 0.02; 12 trusted cards move 10–60 px for a gain of 0.001–0.03, so the optimum is flat; 3× slower |
   | Exhaustive search at 124 px (scale step 1%, offsets ±24%) | lands where the bake did for most cards |
   | Signed gradients (gx, gy) instead of magnitude | scores fall by half and the placements scatter |

   None of them turns a re-staged loop into a match, so the aligner stays as ADR 0016 built it.

## Decision

1. **Placeholder art is detected and marked.** `tools.premium.art.PlaceholderArt` compares each static art with the grabber's card backs (`dump/cardbacks/*.png`): a 32×46 box-averaged grey thumbnail, mean absolute difference below 15. Such a card gets `"placeholderArt": true` and no alignment in the manifest, and the bake summary lists it. The face sheet is still written.
2. **The alignment is a framing hint, never a seamless-swap guarantee.** `trusted` (score ≥ 0.25) stays in the manifest with a narrower meaning: "below this, the rectangle is most likely wrong". The renderer does not use the rectangle to make the static art and the video line up.
3. **A premium card's still comes from its own video (M6).** The face shown before the loop starts, while the stream is not yet decoded, and on settings that turn premium animation off, is the video's first frame. The loop starts there, so the swap from still to video can never jump, whether or not the loop is re-staged. The 36 placeholder cards need this anyway, because they have no other art. The static art stays the picture of every card without a premium video. The baker gets a poster image per card for this (next step, `STATUS.md`); until then the renderer can decode frame 0 of the inspect stream. (Done in [ADR 0037](0037-premium-posters.md): a poster per stream, each its first frame.)
4. **Tool changes made for the review:**
   - `--faces` writes the missing face sheets of already baked cards. Their streams exist, so nothing is encoded again; before this it needed `--force`, which re-encodes every stream.
   - `--realign` aligns baked cards again and keeps their streams, for when the aligner or the placeholder check changes. It cannot be combined with `--no-align`.

## Rejected

- **Raising the trust threshold.** Re-staged loops reach about 0.36 and real matches go down to 0.13, so any cut-off keeps misfits or drops matches (finding 3).
- **A stronger aligner** (wider search, several candidates, exhaustive search, signed gradients; finding 4). It costs up to 3× the time, and no similarity transform exists for a re-staged loop. A non-rigid warp could fit the moved figures, but the renderer would then need a warp per card, and the still-from-the-video decision makes it unnecessary.
- **Hand-labelling all 187 low scorers.** The labels would only matter if the renderer relied on the rectangle, and after decision 3 it doesn't.
- **Re-grabbing the placeholder arts.** the card database serves the card back for these ids, and the dump has no other source.
- **A longer picture timeout against the 2 transient failures.** The run is resumable and re-baked them in seconds. A longer timeout would only slow down a card that really fails.
