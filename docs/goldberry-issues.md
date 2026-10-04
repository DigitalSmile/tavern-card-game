# Goldberry issues found by the Gwent clone

Gaps and bugs in [Goldberry](https://github.com/DigitalSmile/goldberry) met while building the game. House rule: the game does **not** work around them. Each one is filed here to be fixed upstream, and the gwent call site stays written against the intended Goldberry API.

Version in use: `dev.goldberry:*:2026.2-20261004.195802-6` (build 6 of `2026.2-SNAPSHOT`, pinned in `gradle.properties`) from Central snapshots ([ADR 0005](adr/0005-goldberry-dependency-and-media-probe.md), [ADR 0026](adr/0026-pinned-goldberry-build.md)).

| Id | Module | Summary | Needed by | Priority | State |
|---|---|---|---|---|---|
| GB-001 | goldberry-media | `MediaProbe` has no frame rate or frame count | `gwent-tools probe-media` (Spike C) | High | Fixed in `2026.2-20261004.195802-6` |
| GB-002 | goldberry-media | No pixel format for H.264 tracks | `gwent-tools probe-media` | Low | Fixed in `2026.2-20261004.195802-6` |
| GB-003 | goldberry-media | `MediaPlayer` cannot loop a source seamlessly | premium cards on the board (M6) | High | Fixed in `2026.2-20261004.195802-6` |
| GB-004 | goldberry-media | A paused seek into the last ~2 s of a source with an audio track shows no picture | `gwent-tools premium` frame grabs, inspect view scrubbing | Medium | Fixed in `2026.2-20261004.195802-6` |

## GB-001: `MediaProbe` reports no frame rate or frame count

**Fixed** in `2026.2-20261004.195802-6`: `TrackParams.Video.frameRate()` (`Optional<FrameRate>`) and `Track.frameCount()`. Checked: `60/1` and 120 frames for the repro clip, `60/1` for all 1,268 premium sources (frame counts as `ffprobe` reports them) and all 2,536 baked streams; WebM records no frame count. `probe-media` and the premium stream check use both (ADR 0026).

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

**Fixed** in `2026.2-20261004.195802-6`: the repro clip and every premium source report `yuv420p`.

**What's missing.** For an H.264 track in MP4, `TrackParams.Video.pixelFormat()` is empty. `ffprobe` reports `yuv420p`. `Demuxer.params` reads `AVCodecParameters.format`, which FFmpeg only fills by parsing or decoding the stream, and the bundled FFmpeg builds neither an H.264 decoder nor (apparently) the H.264 parser. VP9 reports `yuv420p` correctly.

**Where gwent needs it.** Informational in `probe-media`: the premium sources are transcoded anyway. Low priority. If building the `h264` *parser* (not the decoder) is acceptable for the LGPL/patent policy, it would also give `avformat_find_stream_info` better durations and frame counts for these files. Otherwise, document that `pixelFormat` is empty for codecs the build does not decode.

**Repro.** `tools/src/test/resources/probe/tiny-h264-aac.mp4` (64×96, yuv420p): `pixelFormat()` is `Optional.empty()`.

## GB-003: `MediaPlayer` cannot loop a source seamlessly

**Fixed** in `2026.2-20261004.195802-6`: `MediaPlayer.builder().looping(true)` and `setLooping(boolean)`. Checked with the repro clip: 5.5 s of a 2 s loop, timestamps rising across the seam, 330 pictures shown and none late, the state `PLAYING` throughout after the start. No gwent caller yet (M6).

**What's missing.** There is no loop mode. A source plays to `ENDED`. Restarting with `seek(Duration.ZERO)` on `ENDED` goes through `BUFFERING` and shows a hitch at the seam. Premium card art is a loop by design: 1,200 frames at 60 fps (20 s), or 1,131 for the newest set, made to join back onto frame 0.

**Where gwent needs it.** Every premium card on the board and in the inspect view (M6) plays its baked loop forever: VP9 270×388 on the board, up to ~48 at once, and AV1 + Opus 558×800 in the inspect view ([ADR 0016](adr/0016-premium-video-pipeline.md)).

**Expected API.** `MediaPlayer.setLooping(boolean)` (or a builder option). At the end of the stream the demuxer seeks back to the start ahead of time, and frames and audio continue with timestamps offset by the duration, so the master clock never stops. `VideoStatistics` counts on across the seam, and `status()` stays `PLAYING`. The audio of the inspect stream has to loop with the video.

**Repro.** Any looping clip, e.g. `ffmpeg -f lavfi -i testsrc2=s=64x96:r=60:d=2 -c:v libvpx-vp9 loop.webm`: there is no way to play it twice without a visible stall.

## GB-004: a paused seek near the end of a source with audio shows no picture

**Fixed** in `2026.2-20261004.195802-6`: the repro's five seeks and the same seeks on a baked inspect stream (AV1 + Opus) all land. `GoldberryFramesTest` covers it with a 6 s clip with audio.

**What's wrong.** Pause a player, then `seek(position)` (accurate) into the last ~2 s of a source that has an audio track. `currentPicture()` keeps the picture of the previous position, `bufferedAhead` stays `PT0S` and the state stays `PAUSED`, with no error. The same seeks on the same video without its audio track show the right picture. Seeks earlier in the file work, and a short (1 s) clip is not affected. `highWaterMark(100 ms)` changes nothing.

**Where gwent needs it.** `gwent-tools premium` grabs stills from the baked streams through `MediaPlayer` (alignment against the static art, card-face samples), and the inspect view (M6) will let the player scrub. The tool reads the silent board stream for now, which is the cheaper stream anyway, so it is not blocked.

**Repro.** `ffmpeg -f lavfi -i testsrc2=s=64x96:r=60:d=20 -f lavfi -i sine=f=440:d=20:r=48000 -c:v libvpx-vp9 -crf 50 -b:v 0 -g 600 -c:a libopus -b:a 24k -shortest repro.webm` (186 KB). Open it, `pause()`, then seek to 5,000, 17,000, 18,500, 19,500 and 10,000 ms, waiting 1.5 s each: the pictures are at 5,000, 17,000, **17,000, 17,000**, 10,000 ms. With `-an`, all five land.
