# ADR 0016: Premium video pipeline: VP9 board stream, AV1 inspect stream, art-aspect crop, per-card alignment

Status: Accepted (M0 Spike C, 2026-10-04). Implements plan section 11 M0 "Spike C" and the design system's "transcoded to two streams". Decision 3 amended by [ADR 0025](0025-premium-full-bake-review.md): the full bake showed that many loops are re-staged scenes that no rectangle fits, so the alignment is a framing hint only, and a premium card's still comes from its video; card-back placeholder art is detected.

## Context

The 1,268 grabbed premium videos are H.264 + AAC MP4 (ADR 0005), which Goldberry's bundled FFmpeg does not decode by policy (royalty-free codecs only). Spike C had to pick the transcode target, normalise the frame size, keep each loop's own length, decode one file into a card face through Goldberry, and check its crop against the static art.

Facts gathered for this ADR:
- **Frame rate.** All 1,268 sources are 60 fps. Frame counts: 761 at 1,200 (20 s), 134 at 1,198, 96 at 1,199, 56 at 1,201, 89 at 1,131 (the newest set, 18.858 s), and a few between 1,150 and 1,204. This came from a one-off `ffprobe` survey for this ADR; `probe-media` still waits for GB-001.
- **Frame sizes and aspects.** 568×820 (0.693), 544×800 (0.680), 548×786 (0.697), 548×800 (0.685). The static art is 992×1424 (0.697), and the card database's card border (`border-gold.png`, 497×713) has the art's aspect: a face is the full art under the border.
- **Framing.** The videos are not crops of the art at a fixed per-size transform. Aligning frames against the art (gradient NCC, below) on 12 cards gave a different scale and offset per card. The video covers 82–107% of the art's width (e.g. 122106: 85% at (60, 112); 202890: 107% at (−44, −8)), and some loops are re-rendered compositions (moved props).

## Decision

1. **Two streams per card**, as the design system planned:

   | Stream | Codec | Size | Audio | Why |
   |---|---|---|---|---|
   | `board` | VP9 (libvpx, CRF 33, good/cpu-used 2) | 270×388 | none | up to ~48 play at once; cheapest decode |
   | `inspect` | AV1 (SVT-AV1, CRF 35, preset 6) | 558×800 | Opus 96 kb/s | one at a time; best quality per byte |

   Both are WebM, `yuv420p`, every source frame kept at 60 fps (`-fps_mode passthrough`), keyframes every 600 frames, metadata stripped.
2. **Crop to the art's aspect (992:1424), centered, then scale (Lanczos).** Video and static art become interchangeable layers of the same face. The card mesh's 1 : 1.51 (design system) is applied to both later, in the same way. 270×388 and 558×800 are within 0.2% of the art's aspect, with even sides for 4:2:0.
3. **Per-card alignment against the static art**, stored in the manifest: the video's frame as a rectangle in art pixels plus a score. The search runs coarse to fine: scale 80–120% of the art's width in steps of 2% and then 0.25%, offsets ±16% of the width, on gradient magnitude. It uses five frames of the board stream (1, 5, 9, 13, 17 s), and the best one counts, because loops may start mid-transition. The renderer can use the rectangle to swap or cross-fade static art and video without a jump (M6). Scores below 0.25 are flagged for a look (`--faces`), not rejected. Clear matches scored 0.28–0.45, heavily animated loops 0.11–0.18 while still matching, and a placeholder card back (122105, a Syndicate card whose art is missing) 0.09.
4. **Encoding uses the system FFmpeg CLI** (libvpx, SVT-AV1, libopus) in the offline tool `tavern-tools premium`. Goldberry's media module is decode-and-play by design: royalty-free codecs, no encoder (its `goldberry-media.md`). So this is not a Goldberry gap worked around; the game itself never runs FFmpeg. Each baked stream is checked through Goldberry: `MediaProbe` checks codec, size, decodability by the bundled FFmpeg, audio presence and duration (±100 ms of the source), and the alignment frames are decoded by Goldberry's `MediaPlayer`.
5. **Tool shape** (`tools.premium`): `encode` (profiles, the FFmpeg command line as data, a process encoder that writes `.part` files and moves them into place), `check` (`StreamCheck`), `frames` (`GoldberryFrames`), `align` (`ArtAligner`), `face` (`CardFace` sheets), `manifest` (`manifest.json`, merged across runs). Resumable: a card whose streams exist and whose manifest entry has no error is skipped; the manifest is rewritten after every card.

## Measurements

**Encoding** (3 cards, one per main size class; SSIM of the inspect stream against the cropped and scaled source, all frames):

| Card | VP9 board | AV1 board | VP9 inspect | AV1 inspect | SSIM VP9 / AV1 |
|---|---|---|---|---|---|
| 112101 | 951 KiB, 20 s | 766 KiB, 7 s | 2,638 KiB, 34 s | 2,112 KiB, 14 s | 0.974 / 0.982 |
| 122106 | 244 KiB, 12 s | 229 KiB, 5 s | 790 KiB, 24 s | 712 KiB, 9 s | 0.983 / 0.989 |
| 202890 | 252 KiB, 14 s | 282 KiB, 5 s | 777 KiB, 27 s | 884 KiB, 11 s | 0.980 / 0.989 |

The sources are about 20 MB each. Frame counts are kept exactly (1,200 or 1,201).

**Decoding through Goldberry** (`MediaPlayer`, planes for GPU upload, silent sink, a 60 Hz loop asking each player for its picture, 10 s after a 2 s warm-up; i7-4790K, 4 cores and 8 threads, software decode):

| Players | Board VP9 CPU | Board AV1 CPU | Dropped VP9 / AV1 |
|---|---|---|---|
| 8 | 99% of a core | 102% | 0 / 14 |
| 16 | 121% | 104% | 0 / 31 |
| 32 | 137–140% | 170% | 3–129 / 62–199 |
| 48 | 152% (3.2% each) | 225% (4.7% each) | 59 / 450 |

Every player decoded 60 pictures a second. The drops (≤1.6%) include the test loop's own scheduling. An inspect AV1 stream costs about 40% of a core; three at once take 119%.

**Bake time:** about 2.4 CPU-minutes per card (both encodes, checks, alignment), roughly 4 hours for all 1,268 cards at 3 jobs on 8 threads.

## Goldberry gaps found (docs/goldberry-issues.md)

- **GB-003:** `MediaPlayer` has no seamless loop; premium cards loop forever (M6 needs it). Fixed (ADR 0026).
- **GB-004:** a paused accurate seek into the last ~2 s of a source **with audio** shows no picture (the silent board stream is unaffected, so the tool reads that one). Fixed (ADR 0026).
- GB-001 (no frame rate or count in `MediaProbe`) was open, so the stream check compared durations, not frame counts. Fixed (ADR 0026): the check now also compares frame rates, and Goldberry confirms the frame counts above.

## Rejected

- **One codec for both streams.** VP9 everywhere costs inspect quality and size; AV1 everywhere costs ~50% more CPU on a full board and drops more frames there.
- **Cropping the videos onto the art's framing** (warping each video to match the static art). It needs a per-card transform in the baker, and where the video covers less than the art (82%) it would leave borders. The alignment rectangle in the manifest gives the renderer the same information without re-encoding.
- **30 fps board streams.** They would halve decode cost, but the sources are 60 fps and a full board already fits in about 1.5 cores. This stays a possible quality-tier option.
- **H.264 through OS decoders** (Goldberry's GStreamer, Media Foundation and VideoToolbox providers). They would avoid the transcode but depend on what each machine has installed, and the plan says the runtime never reads the sources.
