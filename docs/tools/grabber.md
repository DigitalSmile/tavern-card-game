# Asset grabber and card-import

Design and rationale: [ADR 0002](../adr/0002-asset-grabber.md), [ADR 0003](../adr/0003-card-data-import.md), [ADR 0172](../adr/0172-the-grabber-skips-syndicate-and-coin-cards.md).

The grabber skips the cards the game leaves out (Syndicate and every coin card, the rules of `card-import`) unless `--include-excluded` is given. It takes an explicit HTTP(S) source or mirror. Use the site and routes for the asset collection you have access to.

## Quick start

Set `CARD_SOURCE_URL` to the source root and `CARD_ART_ROOT` to its root-relative art path before running these examples. The path starts with `/` and ends before the size segment.

```bash
export JAVA_HOME=~/.jdks/corretto-25.0.4.1        # any JDK 25

# Everything for every card, then card-import (resumable: rerun after an interruption)
scripts/grab-assets.sh ~/Downloads/data.json dump --base-url "$CARD_SOURCE_URL" --art-root "$CARD_ART_ROOT"

# Without premium videos and voice lines
scripts/grab-assets.sh ~/Downloads/data.json dump --base-url "$CARD_SOURCE_URL" --art-root "$CARD_ART_ROOT" \
  --kinds attributes,art,ui,cardback

# Starter-deck factions first
scripts/grab-assets.sh ~/Downloads/data.json dump --base-url "$CARD_SOURCE_URL" --art-root "$CARD_ART_ROOT" \
  --factions "Northern Realms,Nilfgaard,Neutral"

# See the plan without downloading assets (card pages are still fetched)
scripts/grab-assets.sh ~/Downloads/data.json dump --base-url "$CARD_SOURCE_URL" --art-root "$CARD_ART_ROOT" --dry-run
```

Or call the tools directly after `./gradlew :tools:installDist`:

```bash
tools/build/install/tavern-tools/bin/tavern-tools grab --help
tools/build/install/tavern-tools/bin/tavern-tools card-import --help
```

## `grab` options

| Option | Default | Meaning |
|---|---|---|
| `--data <file>` | `-Dtavern.data`, `$TAVERN_DATA` | the card database dump |
| `--out <dir>` | `./dump` | output root (git-ignored) |
| `--kinds` | all | `attributes,art,premium,audio,ui,cardback`; premium videos and voice lines are on by default |
| `--locales` | `en,ru` | page and voice locales (`en ru de es fr it jp kr mx pl pt cn`) |
| `--art-formats` | `jpg` | `jpg,png` |
| `--premium-formats` | `mp4` | `mp4,webm` (webm is about 4× smaller) |
| `--cards`, `--factions`, `--limit` | none | restrict the selection; factions as spelled in the dump |
| `--include-excluded` | off | also grab the Syndicate and coin cards the game leaves out |
| `--concurrency` | 4 | requests in flight |
| `--delay-ms` | 200 | minimum spacing of request starts |
| `--retries`, `--retry-delay-ms` | 4, 2000 | backoff for 429/5xx/network errors |
| `--timeout-s` | 300 | per request, body included |
| `--force` | off | download again even if present |
| `--dry-run` | off | report the plan, write no outputs |
| `--base-url <url>` | required | HTTP(S) site or mirror root, with an optional path prefix |
| `--art-root <path>` | required when `art` is selected, including the default kinds | Root-relative path preceding the size in `<path>/<size>/<artId>.<format>` |
| `--canonical-url <url>` | none | Optional HTTP(S) origin of absolute links in mirrored pages or stylesheets. The grabber requests those resources on the configured base URL |
| `--user-agent <text>` | `tavern-clone-asset-grabber/0.1 (personal non-distributed build)` | the User-Agent header the requests send |

Exit codes: `0` when nothing failed (404s are not failures), `2` when some downloads failed (rerun to retry them), `64` for usage errors, `74` for I/O errors.

## Output layout

```
dump/
  index.json                   card backs + card → art / premium / voice lines (card → lines table, captions per locale)
  manifest.json                every file: kind, url, path, bytes, sha256, status (ok | missing | failed)
  cards/{cardId}.json          dump record + current site attributes/texts per locale + the index entry
  pages/{locale}/{cardId}.html cached card pages
  art/max/{artId}.{fmt}         largest size only (992×1424); art/high/… etc. only where max is missing
  premium/{cardId}.{fmt}
  cardbacks/{factionSlug}.png  monster, neutral, nilfgaard, northern_realms, scoiatael, skellige (+ syndicate with --include-excluded)
  audio/{locale}/{lineId}.mp3
  ui/css/*.css                 site stylesheets (frame layout reference for the baker)
  ui/img/assets/{size}/…       frame set: borders, banners, provision plates, digits, rarity, trinkets, ability icons
  ui/image/card/{size}/assets/… older frame set variant
  ui/ss/font/gnum.ttf …        site fonts (gnum = digit font)
```

`index.json`, as written for Ciri (abridged):

```json
"cardBacks": { "nilfgaard": "cardbacks/nilfgaard.png", "northern_realms": "cardbacks/northern_realms.png", … },
"cards": { "112101": {
  "artId": 1007, "audioId": 1207,
  "art": { "max": { "jpg": "art/max/1007.jpg" } },
  "premium": { "available": true, "files": { "mp4": "premium/112101.mp4" } },
  "voiceLines": [
    { "lineId": "CIRI_Q111_00536478",
      "captions": { "en": "You've talked enough.", "ru": "Хватит болтать." },
      "files": { "en": "audio/en/CIRI_Q111_00536478.mp3", "ru": "audio/ru/CIRI_Q111_00536478.mp3" } }
  ]
} }
```

Pictures (card art and the CSS frame set) exist in up to four sizes, each the next scaled by ½: art `low` 150×215, `medium` 249×357, `high` 497×713, `max` 992×1424. Only the largest is downloaded; the asset baker derives smaller ones. Where the largest answers 404, the next smaller size is fetched instead (the manifest notes `largest size missing: …`), and a resumed run starts from the size already on disk.

`premium` is left out when its state is unknown (failed downloads, dry run); `available: false` means every requested format answered 404.

Both `index.json` and `manifest.json` merge with earlier runs. A run with fewer kinds, other cards or `--force` updates what it fetched and keeps everything else.

## Measurements from the original source (2026-10-03)

- 2 cards × `art,ui,cardback`, largest sizes only: 2 art files, 951 CSS references reduced to 398 distinct frame assets, of which 386 downloaded (24 MiB; 8 via a smaller size because the largest answers 404) and 12 missing in every size. Before the largest-only rule: 924 files, 28.8 MiB. A second run made no asset requests at all.
- `card-import` on the full dump: 1,191 cards kept, 190 Syndicate dropped, 0.7 s.

- 6 cards with every default kind (art at `medium` then, now `max`): 12 pages, 6 art files, 6 premium videos (11–20 MB each; H.264 568×820, 60 fps, 20 s, AAC), 31 voice lines (one Russian line answers 404 on the site), 6 card backs (1024×1533 PNG), 924 frame assets. 27 s.

## Known gaps

- The measured source provided neither board textures nor VFX textures (M0 "missing assets" list).
- The measured dump was game version 14.4.0 and its live site served 14.9.0. `cards/*.json` records both versions for reconciliation.
