# Tavern Card Game

> This is an unofficial fan work and is not approved/endorsed by CD PROJEKT RED.
> [CD PROJEKT RED Fan Content Guidelines](https://www.cdprojektred.com/en/fan-content)

A Java 25 desktop card game with named AI opponents, Classic and Modern tournaments with stakes, and hosted multiplayer lobbies. It uses Goldberry 2026.3 for UI and media and Logback for logging. [Game flow](docs/game-flow.md), [Goldberry issues](docs/goldberry-issues.md)

- Plan: [docs/design/tavern-card-game-plan.md](docs/design/tavern-card-game-plan.md)
- Characters and game flow: [docs/game-flow.md](docs/game-flow.md)
- Design system: [docs/design/tavern-design-system.md](docs/design/tavern-design-system.md)
- Progress: [docs/STATUS.md](docs/STATUS.md)
- Decisions: [docs/adr/](docs/adr/)
- Agent handoff and development conventions: [AGENTS.md](AGENTS.md)

The source checkout uses a procedural board, basic card faces, and the default UI. Optional artwork is loaded from a local pack. Keep third-party visuals, audio, and card data out of source control. [Local art packs](docs/design/board-art.md)

## License

The original source code is licensed under the [Apache License 2.0](LICENSE). The bundled Spectral fonts use the [SIL Open Font License](app/src/main/resources/io/github/digitalsmile/tavern/app/theme/font/OFL.txt). External card data, artwork, and audio have their own terms.

## Requirements

- JDK 25 (e.g. Amazon Corretto 25). Point `JAVA_HOME` at it before running Gradle.
- A compatible card dump `data.json` for gameplay and the data-tagged tests. Put it at the repository root or point `TAVERN_DATA` or `-Dtavern.data` at it. [Card data loading](docs/adr/0017-card-data-from-the-dump-at-runtime.md)
- Optional artwork goes in the ignored `assets-local/game` directory or the directory selected by `TAVERN_ART` or `-Dtavern.art`. [Local art packs](docs/design/board-art.md)

## Build and test

```bash
export JAVA_HOME=~/.jdks/corretto-25.0.4.1
./gradlew build            # compiles with -Werror, runs all tests, the import and @Disabled checks
./gradlew test             # the tests without those tagged slow (about five minutes less)
./gradlew slowTest         # only the slow ones; gpuTest only those that draw on the GPU
./gradlew test -Ptavern.withoutData   # on a machine without data.json: leaves out the tests tagged data
```

Tests are tagged `slow`, `gpu` and `data` (ADR 0208). A `@Disabled` test names the ADR it waits for, and STATUS.md's Next names that ADR (`checkDisabled`).

The build logic is in `build-logic`'s convention plugins (`tavern.java-library`, `tavern.application`, `tavern.game-data` and others). `gradle/libs.versions.toml` pins the Goldberry BOM and the other dependency versions ([ADR 0214](docs/adr/0214-refactoring-phase-4-build-logic.md)).

## Modules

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
| `:sim` | the console match, the AI-vs-AI batch runner and the Characters' calibration (below) |
| `:faces` | the frame set's and the premium bake's shared vocabulary for card faces ([ADR 0049](docs/adr/0049-card-artwork-and-the-face-cache.md)) |
| `:render` | the 3D board on SDL_GPU in a Goldberry `canvas3d`: scene, lights, post chain, particles, effects and video slots ([docs/render.md](docs/render.md)) |
| `:audio` | the cue model and the cue map, which the `cues` tool checks; nothing plays sound yet ([ADR 0041](docs/adr/0041-cue-map-draft.md)) |
| `:app` | the Goldberry shell: the menus, deck builder, tournament pages and the match screen ([docs/render.md](docs/render.md)) |
| `:tools` | `tavern-tools`: the asset grabber, card-import report, premium baker, atlases, cue, palette and effect-entry checks ([docs/tools](docs/tools)) |

Hosted multiplayer Runs support pause, save and load during a Cup. After the payout, the owner can start another Cup with the same field and build Lineups from the Run’s Collections ([ADR 0232](docs/adr/0232-m13-slice-4c-pause-save-and-load.md), [ADR 0234](docs/adr/0234-m13-slice-4d-the-next-hosted-cup.md)). The next slice adds the Multiplayer pages and verifies scenarios 4 and 5 with two desktop clients ([ADR 0197](docs/adr/0197-m13-plan-and-slice-1-the-wire.md)).

## Collect the assets

```bash
scripts/grab-assets.sh ~/Downloads/data.json dump \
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

## Play on the board

```bash
./gradlew -q run                                    # fullscreen (F11 toggles): the main menu
./gradlew -q run --args='--windowed --lang=en'      # a 1600 × 900 window, in English for this run
./gradlew -q run --args='--autoplay --speed=2'      # a match of the starter decks that plays itself
```

`./gradlew :app:installDist` installs the `tavern-card-game` launcher. Point `TAVERN_PROFILE` or `-Dtavern.profile` at your existing `profile.json` to keep using its profile and saved runs. [Controls and launch options](docs/render.md#play-a-match)

## Play the console match

```bash
./gradlew -q :sim:run --args='--seed 7'                    # starter decks; you: Northern Realms, opponent: tier 1 Nilfgaard
./gradlew -q :sim:run --args='--seed 7 --ai random'        # a tier 0 (random) opponent
./gradlew -q :sim:run --args='--seed 7 --save m.replay'    # also save the replay
./gradlew -q :sim:run --args='--seed 7 --decks vanilla'    # the vanilla decks
./gradlew -q :sim:run --args='--seed 7 --decks keywords'   # the keyword decks
./gradlew -q :sim:batch --args='10000 1 starter'           # 10,000 random-vs-random matches with the starter decks
./gradlew -q :sim:batch --args='10000 1'                   # 10,000 random-vs-random matches, invariants and replays checked
./gradlew -q :sim:batch --args='10000 1 scripted lookahead lookahead'   # tier 1 vs. tier 1
./gradlew -q :sim:batch --args='1000 1 scripted lookahead random'       # tier 1 (player 0) vs. random
./gradlew -q :sim:batch --args='200 1 roster search lookahead'          # the search (tier 2) vs. tier 1 on the roster's decks
./gradlew -q :sim:batch --args='1000 1 scripted view random'            # player 0 plays from its Views only
./gradlew -q :sim:batch -PbatchJvmArgs='-XX:StartFlightRecording=filename=/tmp/batch.jfr,settings=profile' --args='300 1 starter lookahead lookahead'   # with a JFR profile
```

The Characters' strengths are calibrated with headless round-robins (game-flow 2.5, [ADR 0107](docs/adr/0107-m10-slice-4-calibration.md)). To run them on another machine, make the calibration bundle: the game's jars, an editable copy of the roster, `data.json` and the runners, with a Windows Java runtime when given a Windows JDK of the build's version (its jmods):

```bash
./gradlew -q :sim:calibrationZip -Ptavern.windowsJdk=$HOME/.jdks/windows/jdk25.0.4_8   # sim/build/distributions/tavern-calibration.zip
```

`-Ptavern.windowsJdk` names an unpacked Windows x64 JDK of exactly the build's Java version, whose jmods jlink links the runtime from (today [Corretto 25.0.4.8.1](https://corretto.aws/downloads/resources/25.0.4.8.1/amazon-corretto-25.0.4.8.1-windows-x64-jdk.zip)); without it the bundle has no runtime and needs a JDK 25 where it runs. `./gradlew :sim:calibrationBundle` makes only the folder, `sim/build/calibration/tavern-calibration`. Unpacked, `calibrate.cmd` (Windows) or `calibrate.sh` runs the decks' round-robin, the tuning, and the final Characters' round-robin at the tuned Budgets with the decks played once (a `run/decks.json` put back from an earlier run is reused when it was played on the same cards, decks and code, [ADR 0175](docs/adr/0175-the-decks-played-once.md)), then writes the Budgets into its `roster/character` and `calibration.json` into its `roster`; its `README.md` lists the options. Bring back its `roster` and `run` folders. A full run took 8¼ hours on a Ryzen 7 5800X (2026-10-10). With each game a task and the dearest first ([ADR 0174](docs/adr/0174-calibration-games-one-a-task-dearest-first.md)), the decks played once (ADR 0175) and the engine's hot spots under the search fixed ([ADR 0176](docs/adr/0176-engine-hot-spots-of-the-search.md)), it should take about 4¾ hours, or about 2 with the decks reused.

The steps one by one, from the repository's root:

```bash
./gradlew -q :sim:calibrate --args='decks 40 1 /tmp/decks.json'          # the decks' strengths and card ratings, a neutral Profile on each
./gradlew -q :sim:calibrate --args='check-decks /tmp/decks.json'         # whether that run still stands for these cards, decks and code
./gradlew -q :sim:calibrate --args='bench 16 7 /tmp/decks.json my.json'  # a deck variant against the pool, rated against that run
./gradlew -q :sim:calibrate --args='probe i1500,d3 i1500,d2 64'          # one Budget against another in mirror matches
./gradlew -q :sim:calibrate --args='ladder 16 1 20 25'                   # the Ladder's rungs, each against the one below
./gradlew -q :sim:calibrate --args='tune 12 1 10 /tmp/tune.json /tmp/decks.json'  # the Characters moved along the Ladder into their bands, 40 inside them (checkpointed; `resume`; `more` for more rounds after a finished one)
./gradlew -q :sim:calibrate --args='apply /tmp/tune.json'                # the tuned Budgets written into the Character files
./gradlew -q :sim:calibrate --args='all 40 40 2 /tmp/calibration.json /tmp/tune.json /tmp/decks.json'   # the final Characters' round-robin with those decks, the roster's calibration.json
```

`./gradlew -q :sim:calibrate --args=check` tells whether the installed calibration meets M10's exit criterion: every Character measured at 40 games a pair or more and inside its Tier's band, every deck rated (ADR 0208). A bundle's results are installed together: the returned `roster/character` files and `roster/calibration.json` into `roster/src/main/resources/io/github/digitalsmile/tavern/roster/`. `InstalledCalibrationTest` fails when a Character file's Budget is not the one `calibration.json` measured.

Batches run matches in parallel; arguments are `[matches] [seed] [starter|starters|scripted|vanilla|keywords|standard|utility|progress|infused|leaders|base-set|shupe|faction-base|crimson-curse|way-of-the-witcher|iron-judgment|price-of-power|uroboros|cursed-toad|thronebreaker|mirror-and-ofir|last-cards|roster] [seat of player 0] [seat of player 1]`, seats `random`/`0`, `lookahead`/`1` or `search`/`2` (a Character of that AI tier) or `view` (tier 0 that sees only its Seat's Views and names cards by their aliases). Every match runs on a `MatchHost`, which checks after every step that its Views still follow every card ([ADR 0093](docs/adr/0093-m8-plan-and-slice-1-the-match-host.md)). The console plays the frozen starter decks by default ("Siege Engineers" against "Imperial Formation"); batches default to the scripted demo decks. All decks use scripted cards (leaders and stratagems included: every Neutral, Northern Realms and Nilfgaard card, and the Monsters, Skellige and Scoia'tael base sets, [ADR 0109](docs/adr/0109-expansion-plan-and-slice-1-three-starter-decks.md), [ADR 0110](docs/adr/0110-expansion-slice-2-base-sets-and-archetype-decks.md), [ADR 0111](docs/adr/0111-expansion-slice-3a-ambush-veteran-blood-moon.md): Traps are played face down; their Crimson Curse and Thronebreaker sets, [ADR 0112](docs/adr/0112-expansion-slice-3b-crimson-curse-and-thronebreaker.md), their Way of the Witcher, Iron Judgment and Merchants of Ofir sets, [ADR 0113](docs/adr/0113-expansion-slice-3c-witchers-iron-judgment-ofir.md), their Master Mirror and Price of Power sets, [ADR 0114](docs/adr/0114-expansion-slice-3d-master-mirror-and-price-of-power.md), and their Uroboros and Cursed Toad sets, [ADR 0115](docs/adr/0115-expansion-slice-3e-uroboros-cursed-toad-every-card.md): every card of the dump's five factions and Neutral) with their values from `data.json`. `starters` plays the five factions' starter decks against each other, the pair rotating with the seed. `keywords`, `standard`, `utility`, `progress`, `infused`, `leaders`, `base-set`, `shupe`, `faction-base`, `crimson-curse`, `way-of-the-witcher`, `iron-judgment`, `price-of-power`, `uroboros`, `cursed-toad`, `thronebreaker`, `mirror-and-ofir` and `last-cards` are further pairs built from the newer cards (keyword mechanics; row choices and Create; artifacts, cooldowns, zone plays and Transform; Patience, Counters, evolve and Scenarios; Infused; leader abilities, whose leader ability and stratagem rotate with the match seed; the Neutral base set; singleton decks with Shupe's Day Off; the Northern Realms and Nilfgaard base sets; the Crimson Curse set with the cards that choose where they start; the Griffin and Viper schools of the Way of the Witcher set; the Bandits and Ard Feainn of Iron Judgment; the Chapter of Wizards and the Thanedd coup of Price of Power; the Baccalà fleet and Redanian intelligence of Uroboros; Melitele's faithful and the Toussaint court of Cursed Toad; Lyria's rebels and Hagge's spies of Thronebreaker; singleton decks of the Master Mirror and Merchants of Ofir sets; the last twenty cards). A new script is `card(ID, CardScript.builder()…)` with an `ID` constant named after the card's English name; `ScriptRegistryTest` checks the name against the dump. Commands: `play <hand#> <melee|ranged> [pos]`, `play <hand#>` for specials, `order <melee|ranged> <pos>`, `leader`, `choose <n>`, `end`, `pass`, `help`.
