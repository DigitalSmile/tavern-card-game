# ADR 0146 — Expansion slice 5e: the new cards' premium videos, checked

Status: Accepted (2026-10-10). The last sub-slice of the expansion's slice 5 ([ADR 0109](0109-expansion-plan-and-slice-1-three-starter-decks.md): "the boards, the per-card effect entries, the premium captures of the new cards"), as [ADR 0119](0119-expansion-slice-5b-the-table-objects-on-the-signs.md) split it: 5a the boards' art (ADR 0117), 5b the table objects (ADR 0119), 5c the avatars (ADR 0136), 5d the effect entries (ADR 0139–0145), 5e the premium captures.

## Context

When ADR 0109 planned the expansion, it assumed the premium videos of Monsters, Skellige and Scoia'tael were still to be captured, meaning grabbed and baked. They already were. The full grab of 2026-10-03 took every card of the dump, so 1,268 premium videos of every faction. The full bake of 2026-10-04 ([ADR 0016](0016-premium-video-pipeline.md), [ADR 0025](0025-premium-full-bake-review.md)) baked all of them, and the posters of [ADR 0037](0037-premium-posters.md) came on 2026-10-05. The game's premium path ([ADR 0072](0072-m6-slice-1-premium-cards-on-the-board.md), [ADR 0073](0073-m6-slice-2-inspect-stream-and-foil-border.md)) knows nothing of factions: a card with a stream in the bake plays it.

What was missing is a way to see that: a check of a card pool against the grab and the bake. Nothing told whether a newly scripted card has its video. There was also no way to tell a card the card database has no video for from a card still to bake.

## Decision

1. **`tavern-tools premium-coverage`** (`tools.premium.coverage`) reports how the bake covers a pool, per faction. It reads three things: the grabber's `index.json` (`PremiumIndex`), the bake's manifest as the game reads it (`faces.premium.PremiumCatalog`), and the files on disk. Each card of the pool gets a `PremiumState`:

   | State | Meaning | Todo |
   |---|---|---|
   | `BAKED` | both streams and both posters baked and on disk | no |
   | `NO_VIDEO` | the card database has no premium video: the static art | no |
   | `NOT_GRABBED` | the index does not hold the card | yes |
   | `NOT_BAKED` | grabbed, no bake entry without an error | yes |
   | `INCOMPLETE` | an entry whose stream or poster is not on disk | yes |

   The report also lists the baked cards whose static art is a card back (`placeholderArt`, ADR 0025). Their still comes from the video's poster. `--strict` makes a todo an error (exit status 1).
2. **One pool vocabulary for the reports.** `tools.pool.ToolPool` (`starter`, `scripted`) replaces `VfxConfig.Pool`, and `vfx` and `premium-coverage` both take it. `premium-coverage` defaults to `scripted`, since every card the game puts on the table is scripted. A third pool, "implemented" (scripted or a unit without ability text), was tried and dropped: on this dump it holds the same cards as `scripted`.
3. **No test reads the real bake.** The bake is 4 GB in the git-ignored `dump/`. `CoverageRunTest` runs the report on the real `data.json` against a made-up grab and bake of the starter pool instead. The run on the real bake is recorded below.

## The run (2026-10-10)

`tavern-tools premium-coverage --strict`, bake of 1,268 cards:

| Faction | Cards | Baked | No video | Todo |
|---|---|---|---|---|
| Northern Realms | 176 | 169 | 7 | 0 |
| Nilfgaard | 177 | 170 | 7 | 0 |
| Monsters | 183 | 170 | 13 | 0 |
| Skellige | 181 | 170 | 11 | 0 |
| Scoia'tael | 186 | 168 | 18 | 0 |
| Neutral | 288 | 244 | 44 | 0 |
| **Scripted pool** | **1,191** | **1,091** | **100** | **0** |

- The 100 cards without a video are tokens (the Shupe tokens, curses and blessings, Cow, Rat, Frog, Drone, the Shaping Nature and Red Riders modes) and cards newer than the card database's premium set. Among them are the leaders Overwhelming Hunger, Imposter, Uprising, Mahakam Forge and Blaze of Glory, which lead `mo-deathwish`, `ng-status`, `nr-uprising`, `st-dwarves` and `sk-graveyard`. They show their static art, as ADR 0072 planned.
- 30 leader abilities, six per faction, have a card back as static art. They show their video's first frame as their still.
- `--pool=starter`: all 100 cards of the five starter decks are baked. Five leaders take their still from the video.

## Consequences

- **Every card of the 40 decks that the card database has a video for plays it** on the table, under the focused or all policy, and in the inspect view. Slice 5 of the expansion is done; slice 4b (the Masters) waits for M11's Tournament.
- Checked in the game: autoplay matches against Haddy of Midcopse (Hungry Hollow), Jonas (Raiders of An Craite) and Elihal (Elven Vanguard), `--seed=7 --frames=2400`, captured with `--premium=all` and `--premium=off`. The far half shows its faction's board, and the cards sit under their frames with the foil on premium cards. The two policies cannot be compared frame for frame, because the Character's thinking time makes the runs differ. Every stream had already been decoded by Goldberry for its poster.
- A card scripted later and grabbed without a bake shows up as `not baked` in the report. `tavern-tools premium` bakes only what is missing.
- The premium intro and loop ([ADR 0138](0138-premium-intro-and-loop.md)) still waits for the owner's choice of playback model. It applies to every faction alike.
