# Gwent clone

A desktop Gwent with Witcher 3 mini-game progression and the rules and cards of standalone *GWENT: The Witcher Card Game*. It is single-player today; named AI Characters, tournaments with stakes and a hosted multiplayer lobby are planned in [docs/game-flow.md](docs/game-flow.md). Java 25. The non-JDK dependencies are [Goldberry](https://github.com/DigitalSmile/goldberry), the owner's UI and media toolkit, used as `-SNAPSHOT` builds ([ADR 0005](docs/adr/0005-goldberry-dependency-and-media-probe.md)), and Logback as the applications' SLF4J backend ([ADR 0039](docs/adr/0039-logback-and-the-root-run-task.md)). Goldberry gaps are filed in [docs/goldberry-issues.md](docs/goldberry-issues.md), never worked around.

- Plan: [docs/design/gwent-clone-plan.md](docs/design/gwent-clone-plan.md)
- Characters and game flow: [docs/game-flow.md](docs/game-flow.md)
- Design system: [docs/design/gwent-design-system.md](docs/design/gwent-design-system.md)
- Progress: [docs/STATUS.md](docs/STATUS.md)
- Decisions: [docs/adr/](docs/adr/)

> Card art, premium videos, names, texts and audio are CD PROJEKT RED IP. They are never committed; the tools write them to a git-ignored local directory (`./dump` by default). This is a personal, non-distributed build.

## Requirements

- JDK 25 (e.g. Amazon Corretto 25). Point `JAVA_HOME` at it before running Gradle.
- The gwent.one dump `data.json`. The game reads it at runtime ([ADR 0017](docs/adr/0017-card-data-from-the-dump-at-runtime.md)): put it at the repository root (git-ignored), or point `GWENT_DATA` / `-Dgwent.data` at it. Gradle hands it to tests, the console and batches; the card tests fail without it.

## Build and test

```bash
export JAVA_HOME=~/.jdks/corretto-25.0.4.1
./gradlew build            # compiles with -Werror, runs all tests and the import check
```

## Modules

| Module | Contents |
|---|---|
| `:json` | dependency-free JSON reader and writer |
| `:rules` | headless, deterministic rules core: state, actions, events, effect engine, replay ([docs/rules.md](docs/rules.md)) |
| `:cards` | dump reader (`cards.dump`), card pool and string tables built from `data.json` at runtime (`cards.data.CardData`), coverage gate, card scripts by card id (`ScriptRegistry`), the starter decks (`StarterDecks`, [ADR 0013](docs/adr/0013-starter-decks-start-triggers-row-effects.md)) |
| `:profile` | the player's profile (M7, [ADR 0075](docs/adr/0075-m7-plan-and-slice-1-profile-model.md)): the collection (`profile.collection`), saved decks, the deck draft and the deck builder's rules and validation line (`profile.deck`), filters, orders and the catalogue of collectible cards (`profile.browse`), the profile file (`profile.store`, `~/.local/share/gwent/profile.json` or `-Dgwent.profile`); game-flow's Record (`profile.record`, [ADR 0100](docs/adr/0100-m9-slice-3-score-and-the-record.md)): Score, the ladders, a Rating per Mode, the Dossiers and the settings, booked by `Booking` |
| `:roster` | game-flow's deck pool and roster (M9): the 40 Predefined decks of the five factions as JSON resources, each with its leader ability, Plan and Habits (`roster.deck`, [ADR 0098](docs/adr/0098-m9-plan-and-slice-1-the-deck-pool.md)); the 56 Characters of the five factions with their Tier, deck, Values, Signature rules, Flaws and Memory keys, and the Persona each plays by (`roster.character`, [ADR 0099](docs/adr/0099-m9-slice-2-the-characters-and-the-character-seat.md), [ADR 0116](docs/adr/0116-expansion-slice-4a-the-expansion-characters.md)); the Dossiers, read from a finished match's replay (`roster.dossier`, ADR 0100); the decks' Habits as leans the search's prior follows, and each Tier's starting Budget ([ADR 0103](docs/adr/0103-m10-plan-and-slice-1-the-search.md)); the card classes read from the ability texts (`roster.card`, [ADR 0105](docs/adr/0105-m10-slice-2b-card-classes-rules-and-plans.md)) |
| `:ai` | the `Agent` API and AI tiers: 0 random, 1 one-turn lookahead with rule-based pass and mulligan ([ADR 0009](docs/adr/0009-ai-tier-1.md), one sample and search memory per turn: [ADR 0015](docs/adr/0015-turn-plan-search-memory.md)); a Character's Persona on tier 1: Values as weights and pass rules, Signature rules as action filters, Flaws as masked terms (`ai.character`, [ADR 0099](docs/adr/0099-m9-slice-2-the-characters-and-the-character-seat.md)); the search every Character runs: a determinized tree search with the Habit prior, a Budget (iterations, noise, prior strength, depth, time cap) and the Character's Values, rules and masks (`ai.tree`, `ai.habit`, `SearchAgent`, tier 2; [ADR 0103](docs/adr/0103-m10-plan-and-slice-1-the-search.md)); beliefs by Tier: the opponent's unknown cards dealt from the Home faction's decks, the inferred archetype, the Dossier's list or the real ones (`ai.belief`, [ADR 0104](docs/adr/0104-m10-slice-2a-beliefs.md)); card classes for `answers` and the rules that answer engines, protect, boost or draw first, the search's conducts (worst case, safe pass, tilt) and the Plans as round weights (`ai.card`, [ADR 0105](docs/adr/0105-m10-slice-2b-card-classes-rules-and-plans.md)); the expansion Characters' rules, units first, hunger and gamble ([ADR 0116](docs/adr/0116-expansion-slice-4a-the-expansion-characters.md)); a tree kept between decisions and pondering while others are to act (`Recall`, [ADR 0106](docs/adr/0106-m10-slice-3-pondering-and-difficulty.md)) |
| `:host` | the Match Host (M8, [ADR 0093](docs/adr/0093-m8-plan-and-slice-1-the-match-host.md)): `MatchHost` applies a Seat's `Intent` or rejects it and records the replay (`host.match`); the Seats and who sits there, a Character run on the host's state or a player who sees only Views (`host.seat`); the one redaction point, Views with aliases instead of instance ids and nothing of the other hand or any deck's order, each with a snapshot of the table as its viewer may know it ([ADR 0094](docs/adr/0094-m8-slice-2-the-match-screen-on-its-view.md)) (`host.view`) |
| `:sim` | console match driver, AI-vs-AI batch runner on the Match Host (Characters or players from Views), vanilla and scripted demo decks |
| `:faces` | the frame set's shared vocabulary: the atlas manifest, sprite keys, which sprites a face stacks (ADR 0040, [ADR 0049](docs/adr/0049-card-artwork-and-the-face-cache.md)); the premium bake's catalogue (`faces.premium`, [ADR 0072](docs/adr/0072-m6-slice-1-premium-cards-on-the-board.md)) |
| `:render` | the board scene on SDL_GPU, drawn in a Goldberry `canvas3d`: maths, camera, the instanced card mesh, board layout and the blockout frame, the boards' art: each half's ground plate and rail in its faction's or venue's pictures (`render.board.art`, [ADR 0117](docs/adr/0117-expansion-slice-5a-the-boards-art-on-the-table.md)) and the table objects on the signs ([ADR 0119](docs/adr/0119-expansion-slice-5b-the-table-objects-on-the-signs.md)), picking, the face cache (`render.face`, [ADR 0049](docs/adr/0049-card-artwork-and-the-face-cache.md)), the light rig and shadows (`render.light`, [ADR 0052](docs/adr/0052-blockout-board-lighting-and-shadows.md)), the HDR post chain and quality tiers (`render.post`, `render.quality`, [ADR 0060](docs/adr/0060-m5-slice-1-hdr-and-post-chain.md)), GPU particles (`render.particle`, [ADR 0061](docs/adr/0061-m5-slice-2-compute-particles.md)), the VFX library (`render.vfx`, [ADR 0063](docs/adr/0063-m5-slice-3-vfx-library-and-class-effects.md)), depth of field and screen impulses ([ADR 0067](docs/adr/0067-m5-slice-5a-depth-of-field-and-screen-impulses.md)), the statuses on the cards ([ADR 0068](docs/adr/0068-m5-slice-5b-statuses-on-the-cards.md)), the rows' weather (`render.weather`, [ADR 0069](docs/adr/0069-m5-slice-5c-row-effects.md)), per-card effect entries (`render.vfx.card`, [ADR 0070](docs/adr/0070-m5-slice-6a-per-card-effect-entries.md)), the VFX lab ([ADR 0071](docs/adr/0071-m5-slice-6b-vfx-lab.md)) and the premium cards' video slots (`render.video`, [ADR 0072](docs/adr/0072-m6-slice-1-premium-cards-on-the-board.md)), HLSL shaders ([ADR 0038](docs/adr/0038-spike-a-gpu-board-in-goldberry.md), [docs/render.md](docs/render.md)); the colour tokens (`render.token`, [ADR 0042](docs/adr/0042-palette-sampler-and-colour-tokens.md)) |
| `:audio` | sound: for now the cue model and the hand-edited cue map the cue player will read ([ADR 0041](docs/adr/0041-cue-map-draft.md)) |
| `:app` | the Goldberry shell: the screen map of game-flow 7.1 (`app.flow`, [ADR 0096](docs/adr/0096-m8-slice-4-the-flow-and-the-new-main-menu.md)): the main menu New game, Load, Settings, Quit; New game with free play as the sandbox ([ADR 0078](docs/adr/0078-m7-slice-4-collection-and-free-play.md)) and the kinds of game still to come; the deck builder screen for free-play decks (`app.deck`, [ADR 0077](docs/adr/0077-m7-slice-3-deck-builder-screen.md)); the game's look over Goldberry's controls (`app.theme`, [ADR 0079](docs/adr/0079-table-and-menus-polish.md)); a match against the AI on the 3D board, on a Match Host and seen only through the human Seat's View since [ADR 0094](docs/adr/0094-m8-slice-2-the-match-screen-on-its-view.md) (`app.match`: session, projection, click and drag input, the presenter, the HUD and the board's signs, the screen, the menu; [ADR 0043](docs/adr/0043-m3-slice-1-match-on-the-board.md) to [ADR 0046](docs/adr/0046-m3-slice-4-the-full-hud.md)); English and Russian (`app.i18n`, `app.settings`, [ADR 0048](docs/adr/0048-english-and-russian.md)); card faces composed from the art and frame set (`app.card.face`, ADR 0049); premium cards' videos, the decoder pool and the playback policies (`app.premium`, ADR 0072); M0 Spike A's demo board with `--spike` |
| `:tools` | `gwent-tools grab` (asset grabber), `card-import` (report: what the dump holds, keyword histogram, coverage), `probe-media` (video survey through Goldberry), `premium` (bakes the premium videos into the game's streams, [ADR 0016](docs/adr/0016-premium-video-pipeline.md)), `premium-coverage` (how the bake covers a pool of cards, [ADR 0146](docs/adr/0146-expansion-slice-5e-the-new-cards-premium-checked.md)), `atlas` (bakes the frame set into atlases with a measured layout, [ADR 0040](docs/adr/0040-frame-atlases.md)), `cues` (checks the cue map against the game and an audio pack, [ADR 0041](docs/adr/0041-cue-map-draft.md)), `palette` (the palette sampler: measures colour tokens on reference pictures, [ADR 0042](docs/adr/0042-palette-sampler-and-colour-tokens.md)) and `vfx` (the cards' effect entries' coverage report, [ADR 0070](docs/adr/0070-m5-slice-6a-per-card-effect-entries.md); `--draft` drafts the missing entries from the ability texts, [ADR 0140](docs/adr/0140-effect-drafter-and-the-monsters-entries.md)) |

Planned, not yet built ([ADR 0086](docs/adr/0086-game-flow-adopted-milestones-replanned.md)): `:tournament` (Series, Cups, Score), `:net` (transport and lobby) and the `gwent-host` application. `:profile` grows into the Record.

## Collect the assets

```bash
scripts/grab-assets.sh ~/Downloads/data.json dump    # art, premium videos, voice lines, frame set, card backs, attributes; resumable
scripts/grab-assets.sh ~/Downloads/data.json dump --factions "Nilfgaard,Northern Realms,Neutral"
```

See [docs/tools/grabber.md](docs/tools/grabber.md) for options, output layout and what the files contain.

Survey the grabbed premium videos (codecs, sizes, loop lengths, outliers, files that need a transcode):

```bash
./gradlew -q :tools:installDist && tools/build/install/gwent-tools/bin/gwent-tools probe-media
```

See [docs/tools/probe-media.md](docs/tools/probe-media.md).

```bash
tools/build/install/gwent-tools/bin/gwent-tools premium --cards 112101 --faces   # bake one premium card; needs FFmpeg with libvpx, SVT-AV1, libopus
tools/build/install/gwent-tools/bin/gwent-tools premium-coverage --strict         # every scripted card baked, or without a video on gwent.one?
```

See [docs/tools/premium.md](docs/tools/premium.md).

```bash
tools/build/install/gwent-tools/bin/gwent-tools atlas    # frame set → dump/atlas: atlas pages, manifest.json, preview.png
```

See [docs/tools/atlas.md](docs/tools/atlas.md).

```bash
tools/build/install/gwent-tools/bin/gwent-tools cues --data data.json    # cue map vs. the game's cues and dump/audio-pack; voice line coverage
```

See [docs/tools/cues.md](docs/tools/cues.md).

```bash
tools/build/install/gwent-tools/bin/gwent-tools palette --samples dump/reference/samples.json    # colour tokens vs. reference pictures; --write to update
```

See [docs/tools/palette.md](docs/tools/palette.md).

```bash
./gradlew -q :tools:run --args="menu --source $PWD/assets-local/menu --art $PWD/assets-local/game"    # the menus' backdrops and their masks of what moves
```

See [docs/tools/menu.md](docs/tools/menu.md).

```bash
./gradlew -q :tools:run --args="vfx --strict"    # how the cards' effect entries cover the starter decks; budgets
```

See [docs/tools/vfx.md](docs/tools/vfx.md).

## Play on the board

```bash
./gradlew -q run                                              # fullscreen (F11 toggles): the main menu, then a match against the tier 1 AI (ADR 0043, ADR 0076, ADR 0081)
./gradlew -q run --args='--windowed'                          # a 1600 × 900 window instead (captures with --frames/--capture are windowed too)
./gradlew -q run --args='--seed=42 --ai=random --speed=1.5'  # a fixed seed, the random AI, faster animation
./gradlew -q run --args='--autoplay --speed=2'                # a match of the starter decks that plays itself, no menu
./gradlew -q run --args='--autoplay --character=zyvik --think=0.05'  # one that plays itself against a Character and its deck (ADR 0136)
GWENT_PROFILE=/tmp/p.json ./gradlew -q run                    # another profile file for this run (ADR 0075)
./gradlew -q run --args='--lang=ru'                          # in Russian for this run (the menu switches and keeps it)
./gradlew -q run --args='--cards=simple'                     # the simple card faces for this run (artwork by default)
./gradlew -q run --args='--premium=focused'                  # premium videos on the hovered and just-played cards only (ADR 0072)
./gradlew -q run --args='--spike'                             # M0 Spike A's demo board
./gradlew -q run --args='--spike --frames=600 --stress=2000'  # measure: 600 frames with 2,000 more cards
./gradlew -q run --args='--lab --lab-card=122101'          # the VFX lab: a card's effects on a test board (ADR 0071)
```

Keys ([ADR 0087](docs/adr/0087-keyboard-controls.md)): Esc closes the topmost panel or goes back a page, and in a match with nothing open shows the menu; Enter is Done, End turn or Skip (a new match on the result screen); Space held for a second passes, a ring filling meanwhile ([ADR 0091](docs/adr/0091-hold-space-to-pass.md)); the coin does both with the mouse, a click and a held press ([ADR 0125](docs/adr/0125-rows-chosen-on-the-board-and-the-coin-as-the-turn-button.md)); L uses the leader ability; H hides and shows the card picker; G and Shift+G open your graveyard and the opponent's; F11 toggles fullscreen.

The game's text is set in Spectral, its buttons and titles in Spectral SC, from the owner's `assets-local/fonts` (SIL OFL 1.1); the card numbers keep Inter ([ADR 0132](docs/adr/0132-the-games-faces-spectral.md)).

A Character wears the owner's avatar, a ring in its faction's enamel with its Tier as pips: on the Random game beside its rules and Flaws, beside free play's stepper, and in the match's top right corner over its name and title ([ADR 0136](docs/adr/0136-expansion-slice-5c-the-characters-avatars.md)). Free play and the Random game set the two sides apart: yours at the left in blue, the opponent's at the right in red, "VS" between; the match's left column keeps clear of the leaders at every window size ([ADR 0137](docs/adr/0137-larger-avatars-the-two-sides-and-the-left-column.md)).

Over the board the pointer says what a press would do: an open hand on a card that can be played, a closed one while a card is held, a crosshair on a target ([ADR 0135](docs/adr/0135-the-cursors-over-the-board.md)); the owner's drawn cursors in `assets-local/cursors` are read and wait on Goldberry (GB-033).

The game opens on a loading screen that reads ahead everything the menu and its first match show: the cards of free play's first decks, side by side ([ADR 0092](docs/adr/0092-cards-made-ahead-behind-a-loading-screen.md)), the backdrops, the boards, the UI kit and the Characters' avatars ([ADR 0134](docs/adr/0134-the-loading-screen-reads-everything.md)), its progress on a framed gold bar ([ADR 0128](docs/adr/0128-the-loading-bar-and-a-wider-menu.md)), over the owner's painted rooms, which follow one another behind it and every menu page, their candles and hearths flickering and embers rising, drawn on the GPU ([ADR 0130](docs/adr/0130-the-animated-menu-backdrop.md); the hearths breathing apart from the candles, a still when the desktop asks for less movement, [ADR 0131](docs/adr/0131-the-backdrop-finished.md)), then the main menu of game-flow's screen map: New game, Load, Settings and Exit ([ADR 0096](docs/adr/0096-m8-slice-4-the-flow-and-the-new-main-menu.md)), written as words in a column at the left of the room, without a panel ([ADR 0133](docs/adr/0133-the-menu-at-the-left-without-a-panel.md)). New game lists the Random game ([ADR 0101](docs/adr/0101-m9-slice-4-the-classic-random-game.md)): a Classic match against a Character rolled within a Tier of your rating band (or by the Tier and faction filters), your Predefined deck rolled too and adjustable, Reroll and Play; when the match ends it is booked into the Record, the result says the Score and the Rating's move, and New match rolls again. The Tournament and Multiplayer are still to come, and Free play is the sandbox. Load's Saves tab holds the Random game Save and exit kept in the pause menu, to resume once or delete ([ADR 0102](docs/adr/0102-m9-slice-5-saves-and-m9-done.md)), and its Records tab shows the Record: each Mode's ladder with its Rating, Classic per faction, and the Dossiers the Characters keep about you, each with Forget (ADR 0100). The settings live in the Record since then, imported once from the Java preferences. Settings shows game-flow's three groups: the language, the animation speed and the difficulty (Story, Normal, Hard: the Characters' iterations × 0.25, × 1, × 4, and Score's factor; [ADR 0106](docs/adr/0106-m10-slice-3-pondering-and-difficulty.md)); fullscreen or a window, the board's detail, the card faces and the animated cards; and four volumes with a mute, kept for when the game has sound ([ADR 0097](docs/adr/0097-m8-slice-5-settings-and-m8-done.md)). `--speed`, `--quality` and `--msaa` override the stored values for one run. The profile is kept in `~/.local/share/gwent/profile.json` (macOS `~/Library/Application Support/Gwent/`, Windows `%APPDATA%\Gwent\`; `-Dgwent.profile` or `GWENT_PROFILE` for another file, ADR 0075); it holds the free-play decks, and a profile of M7 keeps its starter, collection and decks. Free play (ADR 0078) pits any two decks against each other (game-flow's 40 Predefined decks picked by faction, ADR 0098; free-play decks built from every playable card; a profile's older decks), with the AI and the seed of your choice; the Opponent row's ◀ ▶ steps through the 56 Characters of the roster, and pressing a name or stepping seats that Character with its own deck, playing by its Profile with the search on its Tier's Budget, thinking ahead while you think (ADR 0099, ADR 0103, ADR 0106; `--think=0.05` makes every Character think a twentieth as long for one run); its decks are made in the deck builder (ADR 0077), with every card the deck may take at the left, 18 a page with their portraits, filtered by type, color, cost and a search; pressing one adds it, or says why it cannot go in. The deck at the right has its name, leader and stratagem (◀ ▶), the provision meter, unit and card counts and its validation line; pressing a card takes it out. The match sees only its own Seat's View on a Match Host ([ADR 0094](docs/adr/0094-m8-slice-2-the-match-screen-on-its-view.md)); its Menu is the pause menu: Resume, Concede (asked once more), the settings, a new match, back to the menus and Exit ([ADR 0095](docs/adr/0095-m8-slice-3-replay-format-2-and-concede.md)). A profile that cannot be read is never overwritten: the menu offers to set it aside and start anew. Every action is animated (ADR 0044); clicks wait while a blocking clip plays. Drag a hand card onto a row (or click it, then the row) to play it; marked cards are what a click can act on (mulligan swaps, playable cards, orders, targets). There is no command panel (ADR 0125): a row question is answered by clicking a row, the rows it accepts outlined; the coin is the turn button, a click for Done, End turn or Skip and a press held to pass, its caption beside it; yes/no comes up on the card picker; why a click did nothing shows large and red at the bottom; your leader lies left of your rows and a click on it uses the ability. The board shows row totals, both totals, crowns, the turn coin, hand, deck and graveyard counts, "PASSED" plaques and banners for the coin, turns and rounds, and the match ends on a result banner (ADR 0046). The totals, crowns, coin, row tiles and pile counts are lit 3D props on the table, their numbers in gwent's number font (ADR 0056). The Menu button (top left) switches between English and Russian at once, the cards' names and the whole log included, and keeps the choice in the Record (ADR 0048, ADR 0100). It also switches the cards between their artwork (art and gwent.one's frame set from the asset dump, `./dump` or `GWENT_ASSETS`, names on ribbons, faction backs) and the simple procedural faces, (ADR 0049); artwork faces show the power and armor in gwent.one's digits, a shielded card wears a golden ward, and hovering a card shows its name above it and zooms it (ADR 0053). Hand cards rest at a row card's size on the screen and zoom to about a quarter of the screen's height when hovered (ADR 0082); the hover follows the pointer slot by slot (ADR 0079). Marked cards wear a thin green outline with a narrow glow (ADR 0081). The mulligan, and any choice of cards that are not on the table (a deck, a graveyard, a Create effect's offers), come up on a card picker over the dimmed board: press a card to swap or pick it, Done or Skip below, and "Look at the board" to hide it for a moment (ADR 0057). A round ends as the design times it: the scores compared, the result, the crowns, the board swept (ADR 0059). Click a graveyard to browse it by type; the cards played last are thumbnails at the left edge (ADR 0058). Right-click any card (or click one that has nothing to do) to see it whole: its art with its power and armor now in gwent.one's digits and the Shield's ward, its ability with its keywords as gold labels, keywords, current effects and flavour (ADR 0050, ADR 0055, ADR 0079). Buttons, fields and panels wear Gwent's leather and gold (`gwent.css`, ADR 0079); with the owner's art set they wear its UI kit, the sprites cut in nine: riveted buttons, the gold plate for the command and the chosen option, ornate panels with ruled titles, list entries and the cloth result banners ([ADR 0127](docs/adr/0127-the-owners-ui-kit-on-the-widgets.md)). The scene is drawn in HDR: the glows bloom, through a tone curve and a subtle vignette, and `--quality=low|medium|high` picks the render features (ADR 0060). A card landing on a row kicks up dust, simulated on the GPU (ADR 0061); hits spark and flash, boosts sweep, destroyed cards burn away into embers, spawned cards form out of light, Orders ring out (ADR 0063); hits fly from their source as projectiles and light the board, burned cards leave scorches, summons trail light, and on High banishes send shockwaves (ADR 0064). Behind the picker, a browsed graveyard and the inspect view the board blurs and dims (only dims on Low); a leader's ability flares from its slot, closes in the corners and, on High, splits the picture's colours for a moment (ADR 0067). Statuses show on the cards: Lock's chains, Poison's bubbling film, Veil's violet shimmer, Doomed's purple edge, an eye for Spying and an anchor for Resilience; Shields glint and shatter into gold on a hit, Bleeding drips and Vitality pulses on their ticks (ADR 0068). Row effects show on their rows: frost glazes the ground and rimes the cards under snow, fog hangs grey, rain wets the table in streaks and rings, storms flash, a cataclysm glows red with cinders, and a Dragon's Dream breathes green gas and bursts into flames when it runs out (ADR 0069). Leaders, gold cards and a few specials of the starter decks play effects of their own, specials resolve with a cast, passive abilities tick and Deathwishes play as their cards burn (ADR 0070). The VFX lab (`--lab`) plays one card's moment on a test board with a scrubbable timeline, loop and slow motion, and plays an entry again as soon as its file is saved (ADR 0071). Premium cards play their animated art on the table from the premium bake (`gwent-tools premium`, `dump/premium-baked`), fading in under their frame; the menu's "Animated cards" row plays only the hovered ones while hovered (fading back to the still when the pointer leaves) and the just-played ones for a while (the default), all of them (up to 2, 8 or 12 by tier), or none, and a card whose art is missing shows its video's first frame (ADR 0072). Shown whole, a premium card always plays its larger loop with its sound, and premium borders shimmer like foil (ADR 0073). Needs a GPU (Vulkan, Metal or Direct3D 12). See [docs/render.md](docs/render.md) for the options and for recompiling the shaders.

The game and the tools log through Logback to stderr: the game's and Goldberry's loggers at INFO. `-Dgwent.log.level=DEBUG` raises them (pass it in `JAVA_TOOL_OPTIONS` with Gradle); the configuration is `app/src/main/resources/logback.xml` and `tools/src/main/resources/logback.xml`.

## Play the console match

```bash
./gradlew -q :sim:run --args='--seed 7'                    # starter decks; you: Northern Realms, opponent: tier 1 Nilfgaard
./gradlew -q :sim:run --args='--seed 7 --ai random'        # a tier 0 (random) opponent
./gradlew -q :sim:run --args='--seed 7 --save m.replay'    # also save the replay
./gradlew -q :sim:run --args='--seed 7 --decks vanilla'    # the M1 vanilla decks
./gradlew -q :sim:run --args='--seed 7 --decks keywords'   # the keyword decks (M2 batch 4)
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
./gradlew -q :sim:calibrationZip -Pgwent.windowsJdk=$HOME/.jdks/windows/jdk25.0.4_8   # sim/build/distributions/gwent-calibration.zip
```

`-Pgwent.windowsJdk` names an unpacked Windows x64 JDK of exactly the build's Java version, whose jmods jlink links the runtime from (today [Corretto 25.0.4.8.1](https://corretto.aws/downloads/resources/25.0.4.8.1/amazon-corretto-25.0.4.8.1-windows-x64-jdk.zip)); without it the bundle has no runtime and needs a JDK 25 where it runs. `./gradlew :sim:calibrationBundle` makes only the folder, `sim/build/calibration/gwent-calibration`. Unpacked, `calibrate.cmd` (Windows) or `calibrate.sh` runs the decks' round-robin, the tuning, the final round-robins at the tuned Budgets, then writes the Budgets into its `roster/character` and `calibration.json` into its `roster`; its `README.md` lists the options. Bring back its `roster` and `run` folders.

The steps one by one, from the repository's root:

```bash
./gradlew -q :sim:calibrate --args='decks 20 1 /tmp/decks.json'          # the decks' strengths and card ratings, a neutral Profile on each
./gradlew -q :sim:calibrate --args='bench 16 7 /tmp/decks.json my.json'  # a deck variant against the pool, rated against that run
./gradlew -q :sim:calibrate --args='probe i1500,d3 i1500,d2 64'          # one Budget against another in mirror matches
./gradlew -q :sim:calibrate --args='ladder 16 1 20 25'                   # the Ladder's rungs, each against the one below
./gradlew -q :sim:calibrate --args='tune 12 1 8 /tmp/tune.json /tmp/decks.json'   # the Characters moved along the Ladder into their bands (checkpointed; `resume`)
./gradlew -q :sim:calibrate --args='apply /tmp/tune.json'                # the tuned Budgets written into the Character files
./gradlew -q :sim:calibrate --args='all 40 40 2 /tmp/calibration.json'   # the final round-robins, the roster's calibration.json
```

Batches run matches in parallel; arguments are `[matches] [seed] [starter|starters|scripted|vanilla|keywords|standard|utility|progress|infused|leaders|base-set|shupe|faction-base|crimson-curse|way-of-the-witcher|iron-judgment|price-of-power|uroboros|cursed-toad|thronebreaker|mirror-and-ofir|last-cards|roster] [seat of player 0] [seat of player 1]`, seats `random`/`0`, `lookahead`/`1` or `search`/`2` (a Character of that AI tier) or `view` (tier 0 that sees only its Seat's Views and names cards by their aliases). Every match runs on a `MatchHost`, which checks after every step that its Views still follow every card ([ADR 0093](docs/adr/0093-m8-plan-and-slice-1-the-match-host.md)). The console plays the frozen starter decks by default ("Siege Engineers" against "Imperial Formation"); batches default to the scripted demo decks. All decks use scripted cards (leaders and stratagems included: every Neutral, Northern Realms and Nilfgaard card, and the Monsters, Skellige and Scoia'tael base sets, [ADR 0109](docs/adr/0109-expansion-plan-and-slice-1-three-starter-decks.md), [ADR 0110](docs/adr/0110-expansion-slice-2-base-sets-and-archetype-decks.md), [ADR 0111](docs/adr/0111-expansion-slice-3a-ambush-veteran-blood-moon.md): Traps are played face down; their Crimson Curse and Thronebreaker sets, [ADR 0112](docs/adr/0112-expansion-slice-3b-crimson-curse-and-thronebreaker.md), their Way of the Witcher, Iron Judgment and Merchants of Ofir sets, [ADR 0113](docs/adr/0113-expansion-slice-3c-witchers-iron-judgment-ofir.md), their Master Mirror and Price of Power sets, [ADR 0114](docs/adr/0114-expansion-slice-3d-master-mirror-and-price-of-power.md), and their Uroboros and Cursed Toad sets, [ADR 0115](docs/adr/0115-expansion-slice-3e-uroboros-cursed-toad-every-card.md): every card of the dump's five factions and Neutral) with their values from `data.json`. `starters` plays the five factions' starter decks against each other, the pair rotating with the seed. `keywords`, `standard`, `utility`, `progress`, `infused`, `leaders`, `base-set`, `shupe`, `faction-base`, `crimson-curse`, `way-of-the-witcher`, `iron-judgment`, `price-of-power`, `uroboros`, `cursed-toad`, `thronebreaker`, `mirror-and-ofir` and `last-cards` are further pairs built from the newer cards (keyword mechanics; row choices and Create; artifacts, cooldowns, zone plays and Transform; Patience, Counters, evolve and Scenarios; Infused; leader abilities, whose leader ability and stratagem rotate with the match seed; the Neutral base set; singleton decks with Shupe's Day Off; the Northern Realms and Nilfgaard base sets; the Crimson Curse set with the cards that choose where they start; the Griffin and Viper schools of the Way of the Witcher set; the Bandits and Ard Feainn of Iron Judgment; the Chapter of Wizards and the Thanedd coup of Price of Power; the Baccalà fleet and Redanian intelligence of Uroboros; Melitele's faithful and the Toussaint court of Cursed Toad; Lyria's rebels and Hagge's spies of Thronebreaker; singleton decks of the Master Mirror and Merchants of Ofir sets; the last twenty cards). A new script is `card(ID, CardScript.builder()…)` with an `ID` constant named after the card's English name; `ScriptRegistryTest` checks the name against the dump. Commands: `play <hand#> <melee|ranged> [pos]`, `play <hand#>` for specials, `order <melee|ranged> <pos>`, `leader`, `choose <n>`, `end`, `pass`, `help`.
