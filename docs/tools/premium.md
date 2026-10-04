# Premium baker

Design: [ADR 0016](../adr/0016-premium-video-pipeline.md). Known Goldberry gaps: [goldberry-issues.md](../goldberry-issues.md) (GB-001, GB-003, GB-004).

`gwent-tools premium` turns every grabbed premium video (`dump/premium/<card>.mp4`, H.264 + AAC) into the two streams the game plays:

| File | Codec | Size | Audio |
|---|---|---|---|
| `<card>-board.webm` | VP9 | 270×388 | none |
| `<card>-inspect.webm` | AV1 | 558×800 | Opus 96 kb/s |

Both are cropped to the static art's aspect (992:1424), keep every frame at 60 fps, and are checked with Goldberry's probe. The board stream is then decoded by Goldberry and aligned against the card's static art. Everything is recorded in `manifest.json`.

Needs FFmpeg with `libvpx`, `libsvtav1` and `libopus` (`ffmpeg -encoders | grep -E 'vp9|svtav1|opus'`).

```bash
export JAVA_HOME=~/.jdks/corretto-25.0.4.1
./gradlew -q :tools:installDist
tools/build/install/gwent-tools/bin/gwent-tools premium                            # every card → dump/premium-baked
tools/build/install/gwent-tools/bin/gwent-tools premium --cards 112101 --faces     # one card, with a face sheet
nice -n 19 tools/build/install/gwent-tools/bin/gwent-tools premium --jobs 3        # the full bake in the background (about 4 h)
```

| Option | Default | Meaning |
|---|---|---|
| `--dump <dir>` | `dump` | grabber output root (`index.json`, `premium/`, `art/`, `ui/`) |
| `--out <dir>` | `<dump>/premium-baked` | streams, `manifest.json`, `faces/` |
| `--cards <ids>` | all | comma-separated card ids |
| `--limit <n>` | none | at most n cards |
| `--jobs <n>` | CPU count / 4 | cards baked at once; each FFmpeg uses several threads |
| `--ffmpeg <path>` | `ffmpeg` | FFmpeg executable |
| `--force` | off | bake again even when the streams exist |
| `--no-align` | off | skip the alignment |
| `--faces` | off | write `faces/<card>.png`: the static face next to a face made from the inspect stream at 5 s |

The run is resumable: a card with both streams on disk and an error-free manifest entry is skipped, and the manifest is rewritten after every card. Exit status: `0` when every card baked, `2` when some failed, `64` for bad options, `74` without a grabber index.

## `manifest.json`

```json
{
  "schema": 1,
  "profiles": [{"name": "board", "codec": "vp9", "width": 270, "height": 388, "audio": false}, …],
  "cards": {
    "122106": {
      "artId": 1078,
      "sourceDurationMs": 20000,
      "streams": {
        "board":   {"file": "122106-board.webm",   "bytes": 263058, "codec": "vp9", "width": 270, "height": 388, "durationMs": 20000, "audio": false},
        "inspect": {"file": "122106-inspect.webm", "bytes": 727588, "codec": "av1", "width": 558, "height": 800, "durationMs": 20018, "audio": true}
      },
      "alignment": {"x": 60, "y": 112, "width": 843, "height": 1211, "score": 0.453, "trusted": true}
    }
  }
}
```

`alignment` is the video's whole frame as a rectangle on the static art, in art pixels (992×1424). It may reach past the art's edges when the video shows more. `trusted` is `score ≥ 0.25`. Below that, look at the card with `--faces`: heavily animated loops score low and still match, while a missing or placeholder art scores near 0.1. A failed card has an `error` and is baked again by the next run.
