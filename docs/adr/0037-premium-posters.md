# ADR 0037 — Premium posters: each stream's first frame as the card's still

Status: Accepted (M0 Spike C follow-up, 2026-10-05). Carries out [ADR 0025](0025-premium-full-bake-review.md), decision 3.

## Context

ADR 0025 decided that a premium card's still comes from its own video, not from the static art. The still is the face shown before the loop starts, while the stream is not decoded yet, and with premium animation off. Many loops are re-staged scenes that no rectangle on the art fits, so only a frame of the video itself can be swapped for the playing loop without a jump. The 36 cards whose grabbed art is a faction card back have no other picture at all. ADR 0025 left the baker a "poster image per card" as the next step. Until then, the renderer would have had to decode frame 0 of the inspect stream itself.

## Decision

1. **One poster per stream, from that stream.** `posters/<card>-board.jpg` (270×388) and `posters/<card>-inspect.jpg` (558×800) are the first frame (t = 0) of the board and inspect streams. Each is decoded by Goldberry (`GoldberryFrames`), the decoder the game plays them with. A board-sized still downscaled from the inspect frame would differ from the VP9 board frame in sharpness and artefacts. Taking each poster from its own stream makes the swap to the loop pixel-identical, up to the JPEG step.
2. **JPEG at quality 0.92** (`tools.premium.poster.Poster`). The static art in the dump is JPEG too. PNG would be about ten times larger (≈1.2 GB for all cards) for differences far below the streams' own compression. Frames with alpha are flattened onto black. The file is written through a `.part` file and moved into place, like the streams.
3. **The manifest names them.** Each stream entry gets `"poster"`, relative to the output directory, and the schema goes from 1 to 2. An entry from before posters has no value there (`null`).
4. **Posters are part of "baked".** A card counts as done only with both streams and both posters on disk. A baked card missing a poster is run again without a new encode. It keeps the alignment the manifest records (`PremiumManifest.alignment`), so adding posters to a finished bake costs two decodes per card, not a realignment. `--force` re-encodes and writes the posters again. `--realign` aligns again, as before.

## Rejected

- **Poster from a later time (like the face sheets' 5 s).** The loop starts at frame 0, so only frame 0 makes the swap seamless.
- **One poster per card, scaled for the board.** It doesn't match the board stream's own first frame (decision 1).
- **Extracting the frame with FFmpeg.** FFmpeg's decoder is not the one the game uses, and its colour conversion and scaling could differ from Goldberry's.
- **WebP or AVIF stills.** ImageIO has no writer for them, and the renderer's image loading is not decided yet (M6). JPEG matches the static art.

## Consequences

- Run on the full bake (2026-10-05): 1,268 cards, 2,536 posters, 0 failed. It took 64 s with `--jobs 6`, because no stream was re-encoded and no card re-aligned (0 alignments or placeholder flags changed). Posters total 125 MiB: board 34 MiB (about 27 KiB each), inspect 92 MiB (about 74 KiB each).
- The 36 placeholder-art cards now have a real still (for example, 202148 Stockpile). The bake summary says "the poster is the still" for them.
- Tests: `PosterTest` (names, JPEG with flattened alpha, no `.part` left). `PremiumBakeTest` checks the posters and their manifest entries, and that a baked card without posters gets them with two frame-0 decodes, no encode and no alignment. `PremiumManifestTest` checks the `poster` field and reading an alignment back.
