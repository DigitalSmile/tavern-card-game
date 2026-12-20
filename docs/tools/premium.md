# Premium baker

Design: [ADR 0016](../adr/0016-premium-video-pipeline.md), full-bake review [ADR 0025](../adr/0025-premium-full-bake-review.md), posters [ADR 0037](../adr/0037-premium-posters.md). Goldberry gaps met on the way, all fixed: [goldberry-issues.md](../goldberry-issues.md) (GB-001, GB-003, GB-004).

`tavern-tools premium` reads the local grabber output and turns each source MP4 (`dump/premium/<card>.mp4`, H.264 + AAC) into two playback streams. [Grabber output layout](grabber.md#output-layout)

| File | Codec | Size | Audio |
|---|---|---|---|
| `<card>-board.webm` | VP9 | 270×388 | none |
| `<card>-inspect.webm` | AV1 | 558×800 | Opus 96 kb/s |

Both are cropped to the static art's aspect (992:1424), keep every frame at 60 fps, and are checked with Goldberry's probe. Goldberry then decodes the first frame of each stream into its poster, `posters/<card>-board.jpg` and `posters/<card>-inspect.jpg` (JPEG, quality 0.92). The poster is the card's still: the game shows it before the loop starts, while the stream is not decoded yet, and with premium animation off. The board stream is also aligned against the card's static art. Everything is recorded in `manifest.json`.

The bake compares the MP4 and WebM frame periods to within one nanosecond, the precision of WebM’s default frame duration. Goldberry’s platform codec library supplies the game’s decoders.

Encoding needs FFmpeg with `libvpx`, `libsvtav1` and `libopus` (`ffmpeg -encoders | grep -E 'vp9|svtav1|opus'`).

```bash
export JAVA_HOME=~/.jdks/corretto-25.0.4.1
./gradlew -q :tools:installDist
tools/build/install/tavern-tools/bin/tavern-tools premium                            # every card → dump/premium-baked
tools/build/install/tavern-tools/bin/tavern-tools premium --cards 112101 --faces     # one card, with a face sheet
nice -n 19 tools/build/install/tavern-tools/bin/tavern-tools premium --jobs 3        # the full bake in the background (about 4 h)
tools/build/install/tavern-tools/bin/tavern-tools premium --cards 202122 --faces     # a face sheet for a baked card, no re-encode
tools/build/install/tavern-tools/bin/tavern-tools premium --realign --jobs 6         # align every baked card again (about 30 min)
tools/build/install/tavern-tools/bin/tavern-tools premium --jobs 6                   # posters for baked cards without them, no re-encode, alignment kept
```

| Option | Default | Meaning |
|---|---|---|
| `--dump <dir>` | `dump` | grabber output root (`index.json`, `premium/`, `art/`, `ui/`) |
| `--out <dir>` | `<dump>/premium-baked` | streams, `posters/`, `manifest.json`, `faces/` |
| `--cards <ids>` | all | comma-separated card ids |
| `--limit <n>` | none | at most n cards |
| `--jobs <n>` | CPU count / 4 | cards baked at once; each FFmpeg uses several threads |
| `--ffmpeg <path>` | `ffmpeg` | FFmpeg executable |
| `--force` | off | bake again even when the streams exist (posters and alignment too) |
| `--no-align` | off | skip the alignment |
| `--faces` | off | write `faces/<card>.png`: the static face next to a face made from the inspect stream at 5 s; baked cards without a sheet get one, their streams kept |
| `--realign` | off | align baked cards again (and check for placeholder art), keeping their streams; not with `--no-align` |

The run is resumable: a card with both streams and both posters on disk and an error-free manifest entry is skipped, and the manifest is rewritten after every card. A baked card missing a poster gets it without a new encode. It keeps the alignment the manifest records, unless the run forces or realigns. Exit status: `0` when every card baked, `2` when some failed, `64` for bad options, `74` without a grabber index.

## `manifest.json`

```json
{
  "schema": 2,
  "profiles": [{"name": "board", "codec": "vp9", "width": 270, "height": 388, "audio": false}, …],
  "cards": {
    "122106": {
      "artId": 1078,
      "sourceDurationMs": 20000,
      "streams": {
        "board":   {"file": "122106-board.webm",   "bytes": 263058, "codec": "vp9", "width": 270, "height": 388, "durationMs": 20000, "audio": false, "poster": "posters/122106-board.jpg"},
        "inspect": {"file": "122106-inspect.webm", "bytes": 727588, "codec": "av1", "width": 558, "height": 800, "durationMs": 20018, "audio": true,  "poster": "posters/122106-inspect.jpg"}
      },
      "alignment": {"x": 60, "y": 112, "width": 843, "height": 1211, "score": 0.453, "trusted": true}
    }
  }
}
```

`alignment` is the video's whole frame as a rectangle on the static art, in art pixels (992×1424). It may reach past the art's edges when the video shows more. `trusted` is `score ≥ 0.25`, and it only means "below this the rectangle is most likely wrong". Many loops are re-staged scenes (figures moved and re-posed) that no rectangle fits, and they score up to about 0.36, so the renderer never relies on the rectangle for a seamless swap; a premium card's still comes from its video (ADR 0025). Check single cards with `--faces`.

`poster` (schema 2, ADR 0037) is the stream's first frame as Goldberry decodes it, relative to the output directory. It is `null` only in a stream entry written before posters existed.

`"placeholderArt": true` marks a card whose source supplies a faction card back in place of its static art. The historical 14.4.0 dump had 36 such cards. The baker compares the art with `dump/cardbacks/*.png` and skips alignment on a match.

A failed card has an `error` and is baked again by the next run. In the full bake, 2 cards failed because the alignment frames timed out under load; a second run baked them in seconds.

## Full bake (2026-10-04)

1,268 cards, 0 failed after the re-run; board streams 1,262.9 MiB, inspect streams 2,757.7 MiB. Alignment: 1,232 cards with real art, median score 0.365, 1,045 at 0.25 or more; 36 placeholder arts.

## Posters (2026-10-05)

The first run after ADR 0037 added the posters to the full bake: 1,268 cards, 2,536 posters, 0 failed, in 64 s with `--jobs 6`. No stream was re-encoded and no alignment changed. The posters take 125 MiB (board 34 MiB, inspect 92 MiB).

## Coverage of a pool (`premium-coverage`, ADR 0146)

`tavern-tools premium-coverage` compares a card pool with the local grab and bake. Per faction it reports complete bakes, confirmed missing source videos, and outstanding work such as downloads, failed bakes, or missing output files. It also lists cards that use a video poster as their still when the source art is a card back.

```bash
tools/build/install/tavern-tools/bin/tavern-tools premium-coverage --strict          # every scripted card
tools/build/install/tavern-tools/bin/tavern-tools premium-coverage --pool starter    # the five starter decks
```

| Option | Default | Meaning |
|---|---|---|
| `--dump <dir>` | `dump` | grabber output root (`index.json`) |
| `--bake <dir>` | `<dump>/premium-baked` | the bake (`manifest.json`, streams, `posters/`) |
| `--data <file>` | `-Dtavern.data`, `$TAVERN_DATA`, `./data.json` | the card database dump |
| `--pool <name>` | `scripted` | `scripted` (every scripted card) or `starter` (the five starter decks) |
| `--strict` | off | a todo is an error |

Exit status: `0`, `1` for a todo under `--strict`, `64` for bad options, `74` without a grabber index.

The 2026-10-10 run covered 1,191 scripted cards. It baked 1,091, including 30 leader abilities that used a video poster as their still. The source had no video for the other 100, including tokens and cards newer than its premium set. Five deck leaders were among the missing videos. There were no outstanding cards.
