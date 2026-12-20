# ADR 0005: Goldberry as a dependency, and the media probe

Status: Accepted (M0, 2026-10-03). Decision 1 amended by [ADR 0026](0026-pinned-goldberry-build.md): one timestamped snapshot build is pinned instead of the moving `-SNAPSHOT`; GB-001 to GB-004 are fixed.

## Context

The plan makes Goldberry, the project owner's UI toolkit, the host of the game: window, 2D layer, theme, and (through `goldberry-media`) video playback with FFmpeg over FFM. Until now no module depended on it, and the plan's "no third-party Java dependencies" rule had never been tested against it.

Spike C needs a survey of the premium videos (codec, size, frame rate, loop length) before deciding on the transcode. The obvious tool, `ffprobe` in a shell loop, would duplicate what Goldberry already has (`MediaProbe`, `MediaCapabilities`) and would not tell what Goldberry itself can play.

Observed in Goldberry `2026.2-SNAPSHOT`:

- The group moved from `io.github.digitalsmile` to `dev.goldberry` on 2026-10-01. The `io.github.digitalsmile:*:2026.1-SNAPSHOT` jars in `~/.m2` are stale and incomplete (`goldberry-common`, `-natives`, `-core` and `-widgets` are missing).
- Snapshots of `master` are on `https://central.sonatype.com/repository/maven-snapshots/`. Releases (`2026.2`) are on Maven Central.
- `goldberry-media` ships FFmpeg as `ffmpeg-<target>` classifier jars. Snapshots carried `linux-x64` and `macos-aarch64`; since build 6 also `linux-aarch64` and `windows-x64`.
- The bundled FFmpeg decodes royalty-free codecs only (VP8/VP9/AV1, Opus, Vorbis, FLAC, MP3, PCM). H.264 and AAC are recognised but not built. **Every premium MP4 (H.264 + AAC) needs a transcode** before the game can play it with the bundled decoders. System decoder providers (GStreamer, …) exist, but the game doesn't rely on them.

## Decision

1. **Goldberry is the one allowed non-JDK dependency family**, consumed as `-SNAPSHOT` builds of `master` (`goldberryVersion` in `gradle.properties`) from the Central snapshot repository, which is restricted to the `dev.goldberry` group and snapshots only. Its transitive `slf4j-api` and `jspecify` come with it. No SLF4J binding is added, so it stays silent.
2. **Gaps are fixed upstream, not worked around.** Anything missing or broken in Goldberry is filed in [docs/goldberry-issues.md](../goldberry-issues.md), and the tavern code stays written against the intended API.
3. **`tavern-tools probe-media`** (package `tools.probe`) surveys a directory of media files with Goldberry's `MediaProbe`:
   - `model`: `MediaFacts`, `VideoFacts`, `AudioFacts`, the sealed `ProbeOutcome` (`Probed` | `Unreadable`), and the `MediaProber` port.
   - `goldberry`: `GoldberryProber`, the only class that touches Goldberry. It maps `MediaInfo`/`Track` and asks `MediaCapabilities.canDecode` whether a track plays as-is.
   - `analysis`: `OutlierFinder` takes the most common video and audio format and the median duration as the reference, and reports `Deviation`s per file (unreadable, no video, video format, no audio, audio format, no duration, duration beyond the tolerance). `Stats` gives min/median/max/sum.
   - `report`: `ProbeReport` writes `dump/probe/premium.json` and prints a summary.
   - Files are probed on a fixed pool of platform threads. FFmpeg calls are blocking native downcalls, so virtual threads would gain nothing.
4. `:tools` runs with `--enable-native-access=ALL-UNNAMED` (launcher and tests).

## Consequences

- Frame rate and frame count were missing from the report until GB-001 was fixed (ADR 0026); the JSON said so explicitly instead of leaving the field out.
- H.264 tracks reported no pixel format (GB-002, fixed).
- Builds need network access to Central snapshots for the first resolution. With the pinned build (ADR 0026) nothing changes underneath until `goldberryVersion` does; before, Gradle re-read the moving snapshot every 24 h.
- The tests probe three tiny synthetic clips (ffmpeg `testsrc2` + sine, 11–22 KB, no CDPR content) checked in under `tools/src/test/resources/probe`, using the real natives.
- Spike C's transcode target (VP9 or AV1 + Opus in WebM) is now a requirement, not an option.
