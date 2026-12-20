<h1 align="center">Tavern Card Game</h1>

<p align="center">
  <strong>An educational project and a showcase for <a href="docs/render.md">Goldberry</a></strong><br>
  This GWENT-inspired desktop game uses Goldberry for its menus, 3D board and animated cards.<br>
  Five factions · 40 decks · 56 AI opponents
</p>

<p align="center">
  <a href="#quick-start"><img alt="Java 25" src="https://img.shields.io/badge/Java-25-B77936?style=flat-square&amp;labelColor=28221E&amp;logo=openjdk&amp;logoColor=white"></a>
  <a href="gradle/wrapper/gradle-wrapper.properties"><img alt="Gradle 9.6.0" src="https://img.shields.io/badge/Gradle-9.6.0-27665F?style=flat-square&amp;labelColor=28221E&amp;logo=gradle&amp;logoColor=white"></a>
  <a href="docs/render.md"><img alt="Goldberry 2026.3" src="https://img.shields.io/badge/Goldberry-2026.3-8D6226?style=flat-square&amp;labelColor=28221E"></a>
  <a href="LICENSE"><img alt="Source license Apache 2.0" src="https://img.shields.io/badge/License-Apache_2.0-844039?style=flat-square&amp;labelColor=28221E"></a>
</p>

<p align="center">
  <a href="#quick-start">Quick start</a> ·
  <a href="#play-on-the-board">How to play</a> ·
  <a href="#build-and-test">Build &amp; test</a> ·
  <a href="#modules">Modules</a> ·
  <a href="docs/STATUS.md">Roadmap</a>
</p>

[![Round one against Zyvik on the 3D board. Zyvik leads 32 to 30 and both players have five cards in hand.](docs/screenshots/round-one.webp)](docs/screenshots/round-one.webp)

| Main menu | Round two | Match result |
|:---:|:---:|:---:|
| [![New game, Decks, Load and Settings beside the tavern hearth](docs/screenshots/main-menu.webp)](docs/screenshots/main-menu.webp) | [![The turn passes to the player with one card left in hand](docs/screenshots/round-two.webp)](docs/screenshots/round-two.webp) | [![Zyvik wins both rounds. The result screen shows the score for each round.](docs/screenshots/match-result.webp)](docs/screenshots/match-result.webp) |

**These screenshots show optional artwork.** A fresh checkout uses a procedural board, simple card faces and the default interface. You can play without an [art pack](docs/design/board-art.md).

> This is an unofficial fan work and is not approved/endorsed by CD PROJEKT RED.
> [CD PROJEKT RED Fan Content Guidelines](https://www.cdprojektred.com/en/fan-content)

## Quick start

Set `JAVA_HOME` to a **JDK 25** installation. The desktop game needs a GPU with Vulkan, Metal or Direct3D 12. From the repository root, run these commands in order. On Windows, use `.\gradlew.bat` in place of `./gradlew`.

```bash
./gradlew prepareCardData
./gradlew run
```

Choose **New game → Random game** to meet your first opponent, or **Free play** to pick both decks. To watch the starter decks play each other, run `./gradlew run --args='--autoplay --speed=2'`.

On macOS, Gradle adds `-XstartOnFirstThread` to the game's JVM. In IntelliJ IDEA, run the `:app:run` Gradle task to use the same settings. If you run `TavernApp` directly, add the flag to the application configuration's **VM options**.

### Card data

`prepareCardData` downloads the English and Russian card lists from [gwent.one](https://api.gwent.one/), combines them by card ID and checks them against the game's scripts. It uses [balance version 14.4.0](docs/adr/0237-prepare-card-data.md) and writes `data.json` at the repository root. The task skips artwork, video and audio.

- **Already have a dump?** Place it at the root or set `TAVERN_DATA` to its absolute file path. The task checks an existing file without changing it or contacting the API. To fetch a fresh copy, move the old file aside first.
- **Playing offline?** Once the dependencies and data are local, use `./gradlew --offline run`. Launching the game or running tests never downloads card data.
- **Using an installed launcher?** Set `TAVERN_DATA` or pass `-Dtavern.data=<file>` to the JVM. [Data lookup order](docs/adr/0017-card-data-from-the-dump-at-runtime.md)

## Play on the board

| Mode | What to expect |
|---|---|
| **Classic** | Choose a fixed deck and play for score. Each faction has its own score ladder. |
| **Modern** | Build a deck across factions. In a tournament, stake cards and carry your collection into the next Cup. |
| **Free play** | Try a matchup with your choice of decks, opponent and seed. Your rating stays put. |

Drag a card onto a row to play it. Right-click to inspect it, press **L** to use your leader, and hold **Space** for a second to pass. **F11** toggles fullscreen and **Esc** opens the match menu. [All controls and launch options](docs/render.md#play-a-match)

During a local single-player match, choose **Menu → Let AI finish** to have the AI play both sides from the current position.

```bash
./gradlew -q run --args='--windowed --lang=en'       # 1600 × 900, in English for this session
./gradlew -q run --args='--autoplay --character=zyvik --speed=2'
./gradlew :app:installDist                          # install the tavern-card-game launcher
```

To keep an existing profile and saved runs, point `TAVERN_PROFILE` or `-Dtavern.profile` at your `profile.json`.

## Play the console match

A console match starts with Siege Engineers against Imperial Formation. Use `help` for the command list.

```bash
./gradlew -q :sim:run --args='--seed 7'
./gradlew -q :sim:run --args='--seed 7 --decks vanilla'   # works without card data
```

<details>
<summary>Opponent settings, replay files and AI benchmarks</summary>

```bash
./gradlew -q :sim:run --args='--seed 7 --ai random'        # a tier 0 (random) opponent
./gradlew -q :sim:run --args='--seed 7 --save m.replay'    # also save the replay
./gradlew -q :sim:run --args='--seed 7 --decks keywords'   # the keyword decks
./gradlew -q :sim:batch --args='10000 1 starter'           # 10,000 random-vs-random matches with the starter decks
./gradlew -q :sim:batch --args='10000 1'                   # 10,000 random-vs-random matches, invariants and replays checked
./gradlew -q :sim:batch --args='10000 1 scripted lookahead lookahead'   # tier 1 vs. tier 1
./gradlew -q :sim:batch --args='1000 1 scripted lookahead random'       # tier 1 (player 0) vs. random
./gradlew -q :sim:batch --args='200 1 roster search lookahead'          # the search (tier 2) vs. tier 1 on the roster's decks
./gradlew -q :sim:batch --args='1000 1 scripted view random'            # player 0 plays from its Views only
./gradlew -q :sim:batch -PbatchJvmArgs='-XX:StartFlightRecording=filename=/tmp/batch.jfr,settings=profile' --args='300 1 starter lookahead lookahead'   # with a JFR profile
```

During a match, use `play <hand#> <melee|ranged> [pos]` for units and `play <hand#>` for specials. Other commands include `order <melee|ranged> <pos>`, `leader`, `choose <n>`, `end`, `pass` and `help`.

**Batch format** — `[matches] [seed] [deck set] [seat 0] [seat 1]`

Batches run matches in parallel with `scripted` decks by default. Choose `random` (`0`), `lookahead` (`1`), `search` (`2`) or `view` for each seat. The last option plays a random agent using only its seat's view and card aliases. The [match host](docs/adr/0093-m8-plan-and-slice-1-the-match-host.md) checks both views after every step.

| Deck set | What it exercises |
|---|---|
| `starter`, `starters` | Siege Engineers vs. Imperial Formation, or a pair of the five starters selected by seed |
| `roster`, `scripted`, `vanilla` | Roster decks, scripted demo decks or a data-free match |
| `keywords`, `standard`, `utility` | Keywords, row choices, Create, artifacts, cooldowns, zone plays and Transform |
| `progress`, `infused`, `leaders` | Patience, counters, evolving cards, scenarios, infusion and rotating leaders and stratagems |
| `base-set`, `shupe`, `faction-base` | Neutral cards, singleton decks and the Northern Realms and Nilfgaard base sets |
| `crimson-curse`, `way-of-the-witcher`, `iron-judgment` | Starting zones, Griffin and Viper schools, Bandits and Ard Feainn |
| `price-of-power`, `uroboros`, `cursed-toad` | Chapter of Wizards, the Thanedd coup, the Baccalà fleet, Redanian intelligence, Melitele and Toussaint |
| `thronebreaker`, `mirror-and-ofir`, `last-cards` | Lyria and Hagge, singleton decks from Master Mirror and Merchants of Ofir, and the final twenty cards |

The [five factions and Neutral](docs/adr/0115-expansion-slice-3e-uroboros-cursed-toad-every-card.md) use scripted cards with stats from `data.json`. For a new script, use `card(ID, CardScript.builder()…)` and name `ID` after the English card name. `ScriptRegistryTest` checks it against the dump.

</details>

## Build and test

```bash
./gradlew build                      # compile, test and run repository checks
./gradlew test                       # skip slow tests
./gradlew slowTest                   # run only slow tests
./gradlew gpuTest                    # run only GPU tests
./gradlew test -Ptavern.withoutData  # skip tests that require data.json
```

The build uses `-Werror` and checks import style. A disabled test must cite an ADR listed under [Next](docs/STATUS.md#next). [Test tags](docs/adr/0208-refactoring-phase-1a-retired-tests-and-tags.md)

The Gradle convention plugins live in [build-logic](build-logic). The [version catalog](gradle/libs.versions.toml) pins Goldberry for UI and media, Logback for logging and the other dependencies. [Build conventions](docs/adr/0214-refactoring-phase-4-build-logic.md)

<details>
<summary>Calibrate AI opponents</summary>

[Calibration](docs/adr/0107-m10-slice-4-calibration.md) uses headless round-robin tournaments to rate decks and measure opponent strength. It tunes each opponent’s search settings, then checks whether their rating falls within the target range for their tier.

```bash
./gradlew -q :sim:calibrate --args=check  # check the installed ratings and difficulty tiers
./gradlew -q :sim:calibrationZip          # package a full calibration run
```

To run a full calibration, unpack `sim/build/distributions/tavern-calibration.zip` on a machine with JDK 25 and follow the bundled README. Keep the updated `roster/character` files and `roster/calibration.json` together. You can [reuse deck results](docs/adr/0175-the-decks-played-once.md) when the card data, decks and code are unchanged.

</details>

## Modules

The match host owns the game state. Each player or AI receives a view of the board that hides the other hand. [Game flow](docs/game-flow.md) · [Rules](docs/rules.md) · [Renderer](docs/render.md)

<details>
<summary>Explore all 16 Gradle modules</summary>

| Module | Contents |
|---|---|
| `:json` | dependency-free JSON reader and writer, and the record codec the wire and the Run file share ([ADR 0229](docs/adr/0229-refactoring-phase-7-the-record-codec-protocol-7-and-the-run-file.md)) |
| `:rules` | the headless, deterministic rules core: state, actions, events, the effect engine, replays and the deck rules ([docs/rules.md](docs/rules.md)) |
| `:cards` | the card pool built from the external card dump at runtime, and every card's script ([ADR 0017](docs/adr/0017-card-data-from-the-dump-at-runtime.md)) |
| `:profile` | the player's profile: collection, decks, settings and the Record of Score, ladders, Dossiers and finished Runs ([ADR 0075](docs/adr/0075-m7-plan-and-slice-1-profile-model.md)) |
| `:roster` | the 40 Predefined decks, the 56 Characters, their Dossiers and the Deck builder (AI) ([ADR 0098](docs/adr/0098-m9-plan-and-slice-1-the-deck-pool.md)) |
| `:ai` | the agents: random, one-turn lookahead, and the Characters' determinized tree search with its Persona, beliefs and Budget ([ADR 0103](docs/adr/0103-m10-plan-and-slice-1-the-search.md)) |
| `:host` | the Match Host behind the Intent / View boundary: Seats, redacted Views, replays and timers ([ADR 0093](docs/adr/0093-m8-plan-and-slice-1-the-match-host.md)) |
| `:net` | multiplayer: the wire format, the match server and client, lobbies, Series and Cups over the network, hosted Runs that carry Holdings across Cups, and the dedicated host's control channel ([ADR 0197](docs/adr/0197-m13-plan-and-slice-1-the-wire.md), [ADR 0234](docs/adr/0234-m13-slice-4d-the-next-hosted-cup.md)) |
| `:dedicated` | `tavern-host`, the dedicated multiplayer host (`./gradlew :dedicated:installDist`; options in `HostOptions`, `--saves=<dir>` to keep paused games, [ADR 0201](docs/adr/0201-m13-slice-3c-tavern-host.md), [ADR 0232](docs/adr/0232-m13-slice-4c-pause-save-and-load.md)) |
| `:tournament` | the Series, Cups, Runs, Modern Collections and Stakes, and the Tournament Controller that plays the Characters' Series ([ADR 0166](docs/adr/0166-m11-plan-and-slice-1-the-series.md)) |
| `:sim` | the console match, the AI-vs-AI batch runner and the Characters' calibration |
| `:faces` | the frame set's and the premium bake's shared vocabulary for card faces ([ADR 0049](docs/adr/0049-card-artwork-and-the-face-cache.md)) |
| `:render` | the 3D board on SDL_GPU in a Goldberry `canvas3d`: scene, lights, post chain, particles, effects and video slots ([docs/render.md](docs/render.md)) |
| `:audio` | the cue model and the cue map, which the `cues` tool checks; nothing plays sound yet ([ADR 0041](docs/adr/0041-cue-map-draft.md)) |
| `:app` | the Goldberry shell: the menus, deck builder, tournament pages and the match screen ([docs/render.md](docs/render.md)) |
| `:tools` | `prepareCardData` and `tavern-tools` for the asset grabber, card-import report, premium baker, atlases, cue, palette and effect-entry checks ([docs/tools](docs/tools)) |

</details>

**Hosted multiplayer** supports [pausing, saving and loading](docs/adr/0232-m13-slice-4c-pause-save-and-load.md) during a Cup. After the payout, the owner can [start another Cup](docs/adr/0234-m13-slice-4d-the-next-hosted-cup.md) with the same field and collections. The [desktop lobby and two-client scenarios](docs/adr/0197-m13-plan-and-slice-1-the-wire.md) are still in development.

## Optional artwork and media

Place a local pack in `assets-local/game` or set `TAVERN_ART` or `-Dtavern.art` to its directory. [Local art packs](docs/design/board-art.md)

Keep art packs, downloaded media and card data out of source control. The asset grabber uses the same `data.json` as the game and requires a separate origin and art path.

<details>
<summary>Collect assets, bake premium cards and check effects</summary>

```bash
scripts/grab-assets.sh data.json dump \
  --base-url "$CARD_SOURCE_URL" --art-root "$CARD_ART_ROOT"
```

Supply the origin of a compatible card site and its absolute card-art path. [Asset grabber options](docs/tools/grabber.md)

```bash
./gradlew -q :tools:installDist
tools/build/install/tavern-tools/bin/tavern-tools premium --cards 112101 --faces   # bake one premium card; needs FFmpeg with libvpx, SVT-AV1, libopus
tools/build/install/tavern-tools/bin/tavern-tools premium-coverage --strict         # every scripted card baked, or without a video on the card database?
```

See [docs/tools/premium.md](docs/tools/premium.md).

```bash
tools/build/install/tavern-tools/bin/tavern-tools atlas    # frame set → dump/atlas: atlas pages, manifest.json, preview.png
```

See [docs/tools/atlas.md](docs/tools/atlas.md).

```bash
tools/build/install/tavern-tools/bin/tavern-tools cues --data data.json    # cue map vs. the game's cues and dump/audio-pack; voice line coverage
```

See [docs/tools/cues.md](docs/tools/cues.md).

```bash
tools/build/install/tavern-tools/bin/tavern-tools palette --samples dump/reference/samples.json    # colour tokens vs. reference pictures; --write to update
```

See [docs/tools/palette.md](docs/tools/palette.md).

```bash
./gradlew -q :tools:run --args="menu --source $PWD/assets-local/menu --art $PWD/assets-local/game"    # prepare a local pack's menu backdrops
```

See [docs/tools/menu.md](docs/tools/menu.md).

```bash
./gradlew -q :tools:run --args="vfx --strict"    # how the cards' effect entries cover the starter decks; budgets
```

See [docs/tools/vfx.md](docs/tools/vfx.md).

</details>

## Project guide

[Roadmap](docs/STATUS.md) · [Project plan](docs/design/tavern-card-game-plan.md) · [Design system](docs/design/tavern-design-system.md) · [Decisions](docs/adr/) · [Development guide](AGENTS.md)

## License

The original source code is licensed under the [Apache License 2.0](LICENSE). The bundled Spectral fonts use the [SIL Open Font License](app/src/main/resources/io/github/digitalsmile/tavern/app/theme/font/OFL.txt). External card data, artwork, and audio have their own terms.
