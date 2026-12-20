# ADR 0002 — the card database asset grabber

Status: Accepted (M0, 2026-10-03; amended the same day: card backs, video/audio on by default, merge-only index, largest picture size only; on 2026-10-10 the selection narrowed to the cards the game keeps, [ADR 0172](0172-the-grabber-skips-syndicate-and-coin-cards.md))

## Context

The game reads card art, premium videos, voice lines and the card frame set from a local dump (plan section 1, "Assets"). The metadata (`data.json`, the card database API, 1,381 cards, version 14.4.0) holds the keys `id.card`, `id.art` and `id.audio`, but not the files. Observations on the card database (October 2026):

- **Art:** the source puts size and file name after its art root, `<art-root>/{low|medium|high|max}/{artId}.{jpg|png}`. Variants share art IDs (1,381 cards, 1,333 art IDs).
- **Premium:** `/video/card/premium/{cardId}.{mp4|webm}`. Card pages do not say reliably whether a premium exists: leader abilities have one without a download link, tokens include the player script but answer 404.
- **Voice lines:** file names such as `CIRI_Q111_00536478.mp3` cannot be derived from `id.audio`. They appear only on the card page (`/{locale}/card/{cardId}`) as `/audio/card/current/{locale}/{lineId}.mp3`, with captions in the page locale. Line ids are the same in every locale, and variants of a character share lines.
- **Frame set:** card faces are composed in CSS (`card_asset-border`, `-banner`, `-provision`, `-rarity`). The two site stylesheets reference about 950 images: borders, rarity flags, faction banners and provision plates, digit sprites 0–20 in four sizes, trinkets, ability icons, and the `gnum` digit font.
- **Card backs:** not referenced by the CSS, but published at `/image/assets/cardback/default-{faction}.png`. The slug is the dump faction lower-cased with `_` for spaces (`northern_realms`, `monster`, `scoiatael`; Syndicate exists too). They are 1024×1533 PNGs, about 2 MB each.
- **Current data:** pages report game version 14.9.0; the dump is 14.4.0. Pages carry current attributes (`data-power`, …) and texts.
- The measured source's `robots.txt` disallowed `/video/`, `/audio/` and versioned card pages for crawlers. It allowed art, frame assets and current card pages.

## Decision

`tavern-tools grab` (module `:tools`, package `tools.grabber`) collects six kinds. All of them are on by default, premium videos and voice lines included; `--kinds` narrows the set:

| Kind | Source | Output |
|---|---|---|
| `attributes` | card pages per locale | `cards/{cardId}.json`: dump record verbatim plus page attributes and texts per locale |
| `art` | URL built from `artId`, `max` size, smaller sizes only as 404 fallbacks | `art/max/{artId}.{format}` |
| `premium` | URL built from `cardId`, 404 means "no premium" | `premium/{cardId}.{format}` |
| `audio` | links on the card pages | `audio/{locale}/{lineId}.mp3` |
| `ui` | `url(…)` references in the stylesheets linked from a card page | `ui/{url path}` and `ui/css/*.css` |
| `cardback` | URL built from the factions of the selected cards | `cardbacks/{slug}.png`, listed under `cardBacks` in `index.json` |

`index.json` is the card → assets table, including the **card → voice lines table** with captions per locale that the plan's cue map needs (section 8). `manifest.json` lists every file with URL, size, SHA-256 and status (`ok`, `missing`, `failed`).

Mechanics:

- **Polite by default:** 4 parallel requests, request starts spaced ≥200 ms apart globally, retries with exponential backoff only on 429/5xx/network errors, honouring `Retry-After`, an identifying User-Agent, and no request for files already on disk.
- **Resumable and idempotent:** existing files are skipped, pages are cached under `pages/`, downloads go to a temp file and are moved into place atomically, and manifest digests survive resumed runs. `index.json` and `manifest.json` are always merged into the previous ones. A run restricted with `--cards`, `--factions` or `--kinds` keeps other cards' entries, and also keeps the members of a card's entry that its kinds didn't produce. `--force` only re-downloads; it never forgets earlier records.
- **Concurrency:** one virtual thread per task; a fair semaphore bounds requests in flight; a lock-based rate limiter (no `synchronized`, so virtual threads don't pin).
- **Parsing without dependencies:** targeted patterns for the server template (`CardPageParser`) and the CSS (`StylesheetHarvester`). Every field degrades to empty instead of failing. Relative URLs climbing above the site root are clamped as RFC 3986 requires (`java.net.URI` doesn't).
- **Largest picture size only:** art and frame assets come in up to four sizes, each the next scaled by ½ (art: 150×215, 249×357, 497×713, 992×1424). Downscaling `max` reproduces `high` at 42 dB PSNR, and the asset baker builds the small/medium/large uses itself (plan section 8), so only the largest size is fetched. `SizeVariants` groups the CSS references that differ only in the size segment (`low|medium|high|max|uber`). Smaller sizes are fallbacks for a 404, because some files exist only below `max` on the site (ability banners, a few old `uber` frame pieces). A resumed run starts from the size already on disk, so a missing `max` is not asked for again. Art stays JPEG by default: PNG is visually identical (47 dB PSNR), has no alpha, and is 7–55% larger.
- **File modes:** temp files are created by the normal write path, so finished files get the usual umask-based mode. `Files.createTempFile` would make them owner-only (0600), and the atomic move would keep that.
- **Source configuration:** `--base-url` selects the HTTP(S) site or mirror. Art requests require `--art-root`. An optional `--canonical-url` rebases absolute links from the original origin onto the mirror. Tests use synthetic pages and a local `HttpServer`. [Grabber options](../tools/grabber.md#grab-options)

Select asset kinds according to the configured source's rules. For example, `--kinds attributes,art,ui,cardback` omits premium video and voice-line requests. The grabber follows card IDs and their referenced resources.

## Consequences

- A full run is large: premium MP4s are 8–44 MiB each (H.264 in four frame sizes around 560×800, 60 fps in the sample, mostly 20 s loops with an AAC 48 kHz track; survey in docs/STATUS.md), and `max` art is about 1–1.3 MB per picture as JPEG. Largest-only cuts the art download by about 30% and the frame set from 951 references to about 400 files. `--premium-formats webm` (about 4× smaller) limits the video part.
- Voice lines and current attributes depend on the page template; a template change shows up as empty fields and missing voice lines, never as a crash. Tests pin the observed markup.
- 27 of the CSS-referenced frame assets answer 404 on the live site (stale references in the site's CSS); they are recorded as `missing`.
- Board textures and VFX textures are not available from the card database; they stay on the M0 "missing assets" list.
