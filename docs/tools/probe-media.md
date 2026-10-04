# Media probe

Design: [ADR 0005](../adr/0005-goldberry-dependency-and-media-probe.md). Known Goldberry gaps: [goldberry-issues.md](../goldberry-issues.md).

`gwent-tools probe-media` reads the container headers of every media file in a directory with Goldberry's `MediaProbe` (FFmpeg over FFM, nothing is decoded). It reports:

- video and audio formats with file counts (`h264 568×820 ×412`, `aac 44100 Hz 2 ch ×412`)
- duration and size ranges (min, median, max, total)
- files with a track the bundled FFmpeg can't decode (`needsTranscode`)
- **outliers** against the most common format and the median duration

```bash
export JAVA_HOME=~/.jdks/corretto-25.0.4.1
./gradlew -q :tools:installDist
tools/build/install/gwent-tools/bin/gwent-tools probe-media                     # dump/premium → dump/probe/premium.json
tools/build/install/gwent-tools/bin/gwent-tools probe-media --tolerance-ms 100  # stricter loop length check
tools/build/install/gwent-tools/bin/gwent-tools probe-media --dir dump/audio/en --extensions mp3 --out dump/probe/audio-en.json
```

| Option | Default | Meaning |
|---|---|---|
| `--dir <dir>` | `dump/premium` | directory to probe (not recursive) |
| `--out <file>` | `dump/probe/premium.json` | JSON report |
| `--extensions <list>` | `mp4,webm` | file extensions, case-insensitive |
| `--tolerance-ms <ms>` | `250` | allowed distance from the median duration |
| `--concurrency <n>` | CPU count | files probed at once |

Exit status: `0` when every file was read, `2` when some were unreadable, `64` for bad options, `74` when the directory is missing or FFmpeg can't be loaded.

## Report (`premium.json`)

| Member | Content |
|---|---|
| `reference` | most common `video` format, `frameRate` and `audio` format, `medianDurationMs` |
| `durationMs`, `bytes` | `count`, `min`, `median`, `max`, `sum` |
| `videoFormats`, `frameRates`, `audioFormats` | format (or rate, `60/1`) → file count, most common first |
| `needsTranscode` | files with a track Goldberry's bundled FFmpeg doesn't decode |
| `decoderProviders` | Goldberry decoder providers found besides FFmpeg |
| `findings` | `{file, deviation, detail}`. `deviation` is one of `UNREADABLE`, `NO_VIDEO`, `VIDEO_FORMAT`, `FRAME_RATE`, `NO_AUDIO`, `AUDIO_FORMAT`, `NO_DURATION`, `DURATION` |
| `probed` | every file: `bytes`, `durationMs`, `video` (`codec`, `builtInDecoder`, `width`, `height`, `pixelFormat`, `bitRate`, `durationMs`, `frameRate`, `frameCount`; the count only when the container records it, MP4 does, WebM doesn't), `audio` (`codec`, `builtInDecoder`, `sampleRate`, `channels`, `bitRate`), or `error` |
