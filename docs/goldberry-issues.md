# Goldberry issues found by the Gwent clone

Gaps and bugs in [Goldberry](https://github.com/DigitalSmile/goldberry) met while building the game. House rule: the game does **not** work around them. Each one is filed here to be fixed upstream, and the gwent call site stays written against the intended Goldberry API.

Version in use: `dev.goldberry:*:2026.2-SNAPSHOT` from Central snapshots ([ADR 0005](adr/0005-goldberry-dependency-and-media-probe.md)).

| Id | Module | Summary | Needed by | Priority | State |
|---|---|---|---|---|---|
| GB-001 | goldberry-media | `MediaProbe` has no frame rate or frame count | `gwent-tools probe-media` (Spike C) | High | Open |
| GB-002 | goldberry-media | No pixel format for H.264 tracks | `gwent-tools probe-media` | Low | Open |

## GB-001: `MediaProbe` reports no frame rate or frame count

**What's missing.** `Track` / `TrackParams.Video` carry width, height, pixel format, profile, level and bit rate, but no frame rate and no frame count. `FfmpegStructs` maps `AVStream.avg_frame_rate`, `r_frame_rate` and `nb_frames`, and `AVCodecParameters.framerate`, as padding (`paddingLayout(8) // nb_frames`, `// avg_frame_rate`, `// event_flags, r_frame_rate, …`), so nothing can read them.

**Where gwent needs it.** Spike C has to survey the ~400 premium loops (H.264 568×820, expected 60 fps, 20 s). Loop length in frames and the frame rate are the two values outliers are found by. A 30 fps or 59.94 fps file would loop with a hitch at the seam. `probe-media` writes `"frameRate": "<note pointing here>"` until this is fixed.

**Expected API.** Something like:

```java
record Video(int width, int height, Optional<String> pixelFormat, OptionalInt profile, OptionalInt level,
             OptionalLong bitRate, Optional<Rational> frameRate /* avg_frame_rate, else r_frame_rate */) { … }
// and on Track (or Video): OptionalLong frameCount  // AVStream.nb_frames when the container records it
```

`Rational` exists in `media.codec` but requires `num, den > 0`. A frame rate of `0/0` (unknown) should become `Optional.empty()`.

**Repro.** `MediaProbe.probe(Source.of(Path.of("tools/src/test/resources/probe/tiny-h264-aac.mp4")))` → no way to get 60 fps. `ffprobe -show_entries stream=avg_frame_rate,nb_frames` reports `60/1` and `120`.

## GB-002: no pixel format for H.264 tracks

**What's missing.** For an H.264 track in MP4, `TrackParams.Video.pixelFormat()` is empty. `ffprobe` reports `yuv420p`. `Demuxer.params` reads `AVCodecParameters.format`, which FFmpeg only fills by parsing or decoding the stream, and the bundled FFmpeg builds neither an H.264 decoder nor (apparently) the H.264 parser. VP9 reports `yuv420p` correctly.

**Where gwent needs it.** Informational in `probe-media`: the premium sources are transcoded anyway. Low priority. If building the `h264` *parser* (not the decoder) is acceptable for the LGPL/patent policy, it would also give `avformat_find_stream_info` better durations and frame counts for these files. Otherwise, document that `pixelFormat` is empty for codecs the build does not decode.

**Repro.** `tools/src/test/resources/probe/tiny-h264-aac.mp4` (64×96, yuv420p): `pixelFormat()` is `Optional.empty()`.
