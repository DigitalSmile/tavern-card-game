# ADR 0026: A pinned Goldberry snapshot build; GB-001 to GB-004 fixed

Status: Accepted (M0, 2026-10-05). Amends [ADR 0005](0005-goldberry-dependency-and-media-probe.md), decision 1. Its pin updated by [ADR 0047](0047-goldberry-build-7.md). Amended by [ADR 0214](0214-refactoring-phase-4-build-logic.md): the pin is in `gradle/libs.versions.toml`. The snapshot policy was superseded by [ADR 0233](0233-goldberry-2026-3.md).

## Context

Goldberry published build 6 of `2026.2-SNAPSHOT` (`2026.2-20261004.195802-6`, all six modules), which fixes the four gaps in [goldberry-issues.md](../goldberry-issues.md). Updating to it showed a problem with consuming the moving `-SNAPSHOT` version (ADR 0005). The Gradle cache held several builds of `2026.2-SNAPSHOT`, and consecutive builds without `--refresh-dependencies` resolved different ones: once the new API, once the old one, so the same tree compiled one run and failed the next. Which build a run gets depends on when Gradle last read `maven-metadata.xml` and on what the IDE's Gradle sync fetched in between, not on the repository.

What build 6 fixed, checked against each issue's repro and the real files:

| Gap | Check | Result |
|---|---|---|
| GB-001 frame rate and count | `MediaProbe` on the test clips, all 1,268 premium sources, all 2,536 baked streams | `TrackParams.Video.frameRate()` is `60/1` for every source and stream; `Track.frameCount()` matches `ffprobe` (`tiny-h264-aac.mp4`: 120; the premium sources: 761 × 1,200, 134 × 1,198, 96 × 1,199, 89 × 1,131, 56 × 1,201, … as in ADR 0016). WebM records no frame count, so it stays empty there |
| GB-002 H.264 pixel format | `tiny-h264-aac.mp4`, the premium sources | `yuv420p` |
| GB-003 seamless loop | 2 s VP9 clip with `MediaPlayer.builder().looping(true)`, 5.5 s of playback | timestamps keep rising across the seam, 330 pictures shown, 0 late, the state stays `PLAYING` |
| GB-004 paused seek near the end with audio | the 20 s repro clip and a baked inspect stream (AV1 + Opus): seeks to 5,000, 17,000, 18,500, 19,500, 10,000 ms | every picture lands where it was asked for |

## Decision

1. **`goldberryVersion` names one timestamped snapshot build** (`gradle.properties`, now `2026.2-20261004.195802-6`). The root build forces every `dev.goldberry` module to that version, also where the BOM or another module's metadata asks for `2026.2-SNAPSHOT`. So every build resolves the same jars until the line in `gradle.properties` changes. It is still a snapshot of `master` from the Central snapshot repository, as ADR 0005 decided; only the moving pointer is gone.
2. **Updating Goldberry is an explicit change:** take `<timestamp>-<buildNumber>` from `goldberry-media/2026.2-SNAPSHOT/maven-metadata.xml`, set it in `gradle.properties`, and check the issue list against the new build. All modules of a build share one timestamp.
3. **The tools use what was fixed:**
   - `probe-media` reports each video's `frameRate` and `frameCount`, a `frameRates` histogram and the reference rate, and flags a file at another rate (`Deviation.FRAME_RATE`). The "not reported yet" note is gone. `tools.probe.model.FrameRate` keeps the probe model free of Goldberry types.
   - The premium `StreamCheck` fails a baked stream whose frame rate differs from its source's. Frame counts are not compared, because WebM doesn't record them; the duration at the same rate stands in.
   - `GoldberryFrames` may read streams with audio up to their last frame. A test pins this down with a 6 s VP9 + Opus clip (55 KB, synthetic).
   - GB-003's `looping` has no caller yet; the M6 board and inspect view use it for premium cards.

## Rejected

- **Keeping the moving `-SNAPSHOT` and lowering the changing-module cache to 0 s.** Every build would then hit the network and could still change underneath a test run.
- **Moving to the `2026.2` release.** It doesn't have these fixes, and ADR 0005 consumes `master` on purpose while the game and the toolkit grow together.
