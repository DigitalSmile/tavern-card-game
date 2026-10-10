# ADR 0138 — Premium videos are an intro and a loop: what the recordings hold and how to play them

Status: Proposed (2026-10-09). An analysis; the playback model (decision 3) waits for the owner, who deferred it on 2026-10-09 in favour of expansion slice 5d. The owner asked: "Premium cards loop — they are all built on the same pattern: intro and then part that can be looped. Analyze or find in web how this works on premium cards." Amends nothing yet. Once a model is chosen it amends ADR 0016 (one stream per profile, the whole file looped), ADR 0025 decision 3 (the still is the video's first frame) and ADR 0072 (the decoder loops the whole stream).

## Context

### What the original game does (web)

- CD PROJEKT RED described the premium cards at PAX East 2017: each one has **two animations, an intro and a loop** ([MMOBomb](https://www.mmobomb.com/news/geralts-glitchy-horse-animated-cards-will-make-gwent)).
- They are not videos in the client. Each is a small real-time 3D scene in Unity. It starts as a bas-relief model built from the 2D illustration, then gets a skeleton, keyframed animation and particle VFX ([playgwent.com, "Gwent cards — how they come to life"](https://www.playgwent.com/en/news/6591/gwent-cards-how-they-come-to-life), [PC Gamer](https://www.pcgamer.com/it-all-started-with-a-gif-of-a-cat-how-gwent-went-from-minigame-to-gorgeous-standalone-ccg/), [Steam discussion](https://steamcommunity.com/app/1284410/discussions/0/2246679252945769767/)). Framing was hard because natural movement leaves the frame, which is why many loops are re-staged scenes (ADR 0025).
- gwent.one's MP4s are the site owner's screen recordings of those scenes, with the frame, rarity and strength removed ([gwent.one/about](https://gwent.one/en/about)). No public source gives the intro's length or the loop's points.

### What the 1,268 recordings hold (measured here)

A scratch probe decoded every `dump/premium/*.mp4` at 30 fps as 36 × 52 grey frames. It compared frames by mean absolute difference and gave each jump in "frames of motion": the difference divided by the video's median frame-to-frame difference. A value of 1 is as large as an ordinary step between two frames.

1. **Each file is a recording about 20 s long, not one loop.** 261 of 400 sampled files are exactly 20.000 s, nearly all the rest 18.9–20.1 s, and a few 22–25 s. The scene keeps running past its own loop length, so a file holds the intro, then the loop clip several times over.
2. **The loop does not repeat frame for frame.** The skeleton loops (some self-similarity matrices show diagonals at a period of about 7 s, e.g. 112101), but the particles, sparks, snow and fire are emitted at random. No two passes match exactly, so a seam can only be made good, never perfect.
3. **The intro is the transition from the card's art into the live scene.** Frame 0 of an intro is often the static art itself (132214, 112103). Over about 0.3–1.5 s it then cuts or bursts into the re-staged 3D scene (132214: the art's pose, then an ice burst; 112103: the art, then a cut to another camera; 112102: a fade up from black, then a fire burst). This is the bridge between ADR 0025's "re-staged" loops and their art.
4. **How often there is an intro.** A frame was counted as intro while it was far from the steady state, the per-pixel median of 5 s to the end. That gives 713 files with no intro, 329 with one up to 1.5 s and 226 longer (capped at 5 s). The longer ones are partly the detector's error: a fire ring that keeps growing after the burst also counts. Six files start near black (luma under half the steady state's): 112102, 202193, 202267, 202833, 202849, 203111. Their poster (ADR 0037, frame 0) is a dark picture.
5. **What looping the whole file costs today** (`PlayerDecoder`, `InspectVideo`: `setLooping(true)` over the whole stream). Every ~20 s the last frame jumps back to frame 0 and the intro plays again. The jump is 15.4 frames of motion at the median, 42.5 at p90 and 96 at p99; 1,153 of 1,268 cards jump by more than 5.
6. **What a chosen seam costs.** The probe searched pairs (a, b) with a after the intro, b − a ≥ 3 s and the five frames before b matching the five before a, with a slight preference for longer loops. Before any cross-fade the jump is 3.9 frames of motion at the median, 10.6 at p90 and 21 at p99. Loops are 10 s long at the median (p10 6.7 s, p90 16 s).
7. **A 0.5 s cross-fade closes the seam.** On 112102 (a = 6.43 s, b = 16.20 s), the loop's last 0.5 s was blended into the 0.5 s before a, so its last frame leads into frame a. The jump fell from 15 frames of motion (whole file) to 1.8, about the size of one ordinary frame step. The frames around the seam read as continuous. This needs a ≥ intro end + 0.5 s.

### What Goldberry offers (build 2026.2-20261008)

`MediaPlayer` has `setLooping(boolean)` (the whole source, seamless since GB-003) and `seek(Duration[, SeekMode])`. It has no loop range (loop from a point back to a point) and no queued next source (gapless switch from one file to another). Seeking back to the loop start just before the end, from the game's side, would be a workaround (house rule, [goldberry-issues.md](../goldberry-issues.md)).

## Decision

1. **The baker finds each card's intro end and loop seam** (a new `tools.premium.loop` package, with unit tests on synthetic frame sequences). It works on the board stream's frames, as the aligner does. It records `introEndMs`, `loopStartMs`, `loopEndMs` and the seam's jump in the manifest (schema 3). It flags seams above a threshold for a look, as the aligner flags low scores (`--faces`).
2. **The baker cross-fades the seam** (0.5 s, FFmpeg `xfade` on the video and `acrossfade` on the inspect stream's sound), so the loop clip loops with no visible jump.
3. **Playback model: open, for the owner to choose.**
   - **A. Intro once, then the loop, in one file (recommended).** Bake `[0, a)` + the cross-faded `[a, b)` into one stream. The player loops from `loopStart` to the end. This is the original game's behaviour: the art turns into the scene when a card is played or inspected, then it keeps moving. It needs Goldberry to loop a range (to be filed once A is chosen: `MediaPlayer.setLoop(Duration from)` or `loopRange(from, to)`; the number GB-034 first meant for it went to another issue on 2026-10-10). Until then the stream is played as B (see 3B), with the loop clip as a second file.
   - **B. The loop only.** Bake the cross-faded `[a, b)` alone, looped by today's player. The intro is dropped and the existing 0.35 s fade from still to video (ADR 0072) is the transition. It needs no Goldberry change and is about half today's bytes. It loses the art-to-scene moment.
   - **C. Two files, intro then loop.** Play the intro once, then open the loop file. Without a gapless switch the slot shows a hold or a gap at the switch, unless a second decoder preloads the loop, which doubles the pool's cost while an intro plays. Not recommended.
4. **The still.** Under A, the poster stays frame 0: for intro cards the intro begins on the art, so the still-to-video handoff matches by construction, which is better than ADR 0025's reasoning alone. The six cards that start near black instead take their first frame at the steady state's brightness, or the static art where it is not a placeholder. Under B, the poster is frame a, the loop's first frame.

## Consequences

- The seam every ~20 s (median jump 15 frames of motion) and the replayed intro go away. The loop is shorter (10 s median), so a card cycles more often, but with no visible seam.
- A full rebake of 1,268 cards (about 2 h for both profiles, ADR 0025). The manifest moves to schema 3, and `PremiumAssets` reads it.
- About 11% of cards (144) keep a best seam above 10 frames of motion before the cross-fade: slow camera drift or non-repeating effects. The cross-fade hides most of that. The flagged ones get a look, and if a card still shows its seam, a longer cross-fade (1 s) is set for it alone.
- A needs a loop range from Goldberry (not filed yet). B can be built today.

## Alternatives considered

- **Keep looping the whole file.** That is today's jump and the intro every 20 s (finding 5).
- **Detect the seam at runtime.** That would decode frames twice per card in the game and still need a loop range. The baker already has every frame offline.
- **Ping-pong (play the loop forward, then backward).** That needs no seam, but particles and fire run backward visibly.
