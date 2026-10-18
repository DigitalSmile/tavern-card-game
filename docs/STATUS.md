# Status

Last updated: 2026-10-18 (refactoring phase 1d: the match screen's and the flow's tests split by subject and page over shared bases, three base-set card tests split by colour, 15 card tests parameterized; phase 1 done, ADR 0211; before that refactoring phase 1c: shared test fixtures, `EngineHarness`, the cards `Harness`'s helpers, `PassivePlayer`/`WaitingPlayer`/`AuditedMatch` in host's fixtures, `AgentMatch`, `@GpuTest` and `Pixels`, one logging test, `UiSession`, `FlowScreens`/`MatchScreens` in place of ten test-only constructors, `MatchFixture.finish`, ADR 0210; before that refactoring phase 1b: the hosts' `HostClock` with cancellable timers in place of four generation counters, `ManualClock` and `Eventually` in the test fixtures, every multiplayer timer test on a clock the test moves, waits that ask instead of sleeping, ADR 0209; before that refactoring phase 1a: `M10ExitTest` replaced by `calibrate check`, stale and trivial tests retired, brittle assertions made robust, the tests tagged `slow`/`gpu`/`data` with `slowTest`, `gpuTest`, `-Pgwent.withoutData` and `checkDisabled`, ADR 0208; before that refactoring phase 0: the audit's eight defects fixed (Effect hash tags, the tools' data file lookup, broken Characters' Series logged and listed, the effects' positions once a frame, the pictures as `:app`'s test inputs, the premium faces written atomically, empty lobbies closing themselves, `startingCards` hashed) and the repository's hygiene, ADR 0207; before that the fourth calibration's outsiders: the tuning aims 40 points inside each band (`Bands.offAim`, `edge` in its table, at most 10 rounds), two rungs between the plain search and two turns ahead for chireadan's +250 step, `Ladder.START` 29, and four T4s on stronger decks of their faction (count-tybalt `ng-knights`, patricia-vegelbud `ng-control`, longlocks `mo-vampires`, josta `sk-selfwound`); a fifth run is due, ADR 0206; before that the fourth calibration installed: ADR 0203's six deck moves worked, 48 of 56 Characters in their bands; four T4s on decks of 1411–1487 below theirs at the Ladder's top, whose two new rungs bought about +45–65; four near an edge, moved by the final's drift from the tuning (spread 21); 17 h 22 min; tests on the new Elos, `M12ExitTest`'s scenario 3 from a new seed, ADR 0107; before that 2026-10-12: Goldberry build 14 pinned: GB-034 fixed, no Goldberry issue open, the art panels' frames drawn as the stylesheet asks, ADR 0205; before that the global refactoring plan proposed: defects, tests, stale docs, dead code, build logic, shared code, god classes, codecs and card layout in eight phases, ADR 0204; before that the third calibration's outsiders: six Characters on other decks of their faction, two rungs above the Ladder's top, the tuning still starting at rung 27; the third run took 16 h, its Character games three times dearer since ADR 0171 and its bundle without ADR 0174–0176's speed-ups; a fourth run is due, ADR 0203; before that the third calibration installed: the first under ADR 0171's levers, 44 of 56 Characters in their bands, ten outside at an end of the Ladder on decks it cannot hold (T1s on the strong starters, T4s on weak decks), `M10ExitTest`'s band test disabled naming the twelve, ADR 0107; before that M13 slice 4 split in three; 4a done: multiplayer Cups under `open`: people and the Characters the host adds on the Tournament Controller, a round's Series at once (on match tables with a person, headless between Characters, Characters thinking off the host's thread), byes in knockouts and odd leagues, the table with Score and Cup bonus, spectators and eliminated people watching a Series, protocol 6, ADR 0202; before that M13 slice 3c and slice 3 done: `gwent-host`, the dedicated host: the control channel (`net.control`) and the launcher (`:dedicated`), lobby codes from a public host, scenario 4 on a `gwent-host`, protocol 5, ADR 0201; before that M13 slice 3b: the Series over the network on `MatchTable`s: Bans, hidden picks, Matches over the lobby's connections, two forfeits losing, another Series; Score against a Remote player with `E` and the multiplayer rating; scenario 4 headless; protocol 4, ADR 0200; before that M13 slice 3 split in three; 3a: the lobby and the Deck phase: game setup, lobby codes, entrants with ready states and the owner's start, Lineups checked by the host's Deck validator and kept hidden under the deck timer, protocol 3, ADR 0199; before that M13 slice 2: reconnects within 120 s to the latest View and the open prompt, the turn and mulligan timers with the host's timeout actions (`host.clock`), no-shows forfeiting, protocol 2, ADR 0198; before that M13 planned in five slices and slice 1 built: `:net`, the records of the Intent / View boundary as canonical JSON in length-prefixed frames over TCP or TLS 1.3, `MatchServer` with Remote and Character Seats, `MatchClient` playing any `PlayerOccupant` over the network, spectators, the replay released to both players, the leak test on the wire, ADR 0197; before that the deck's count plates as a caption over a number, so they fit, ADR 0196; before that the deck builder at a reading size: filters, pager, notes and buttons larger, the deck at 20 px, the description 460 px wide, slightly larger cards with name and pips on one line, ADR 0195; before that larger text in the builder's deck and card description, the description kept on the page by a space that gives way, ADR 0194; before that a power filter in the deck builder with captions on every filter and gwent's provision bands; the leader ability, the stratagem and the deck's cards shown whole, ADR 0193; before that the deck builder's card description floating beside the card under the pointer and its details, with its premium video and sound, on a right click, ADR 0192; before that the deck builder's grid by the window's size, up to 10 × 4 at 2560 × 1440, and the premium card under the pointer playing its silent board stream under its frame, ADR 0191; before that the deck library on the main menu and a deck builder laid out as gwent's: the free-play decks as tiles over their cover cards' art with a faction filter, a new deck by faction and leader tiles, the builder's filter bars, copy pips, leader banner, count plates, provisions bar and card strips over their art, ADR 0190; before that the setup pages with bars, crests and carousels: the Random game, free play, the Tournament, the custom Cup and Settings choose on Goldberry's segmented bars, switches, sliders and carousels, the factions by their crests and the decks on banners over their cover cards' art, ADR 0189; before that M12 slice 5b and M12 done: game-flow scenarios 2 and 3 and a whole Modern Cup headless in `M12ExitTest`, the starting allowance `S − 20` checked against the Starter pool and kept, leagues of 4, 6 or 8, the hub's deck check on the open Cup's holdings, ADR 0188; before that M12 slice 5a: the Deck builder's search pass and tech slots: swaps tested in headless Matches against a gauntlet of the same and adjacent Tiers, kept at a margin, a T4's tech slots against the player's known deck, seeded, cached and on background threads, the Run hub waiting for the next opponent's deck, ADR 0187; before that M12 slice 4b: the pages of Stakes and the Pot: the Stakes and the Pot's payment on a two-column setup, the Stake or declining on the Series page, the hub's Pot and deck repair, the payout on the Cup's result, T1 Characters staking their pool, ADR 0186; before that M12 slice 4a: Stakes and the Pot, headless: bands, trade-up, the Characters' staking order, declining at half Score, the escrow, the Pot and its payout, repair and flags, the Characters' rebuilds between Series, the allowance per Series, the Run file's schema 3, ADR 0185; before that M12 slice 3b: the Modern Run's pages: the Mode and `off-faction` on the setup, decks suggested from the Starter pool or the Collection and edited in the deck builder under Modern's rules, the hub's Collection and allowance, Load's Mode, the result banner's Modern rating, ADR 0184; before that M12 slice 3a: Collections in a Modern Run, headless: the Starter pool and Conscripts, Bound and Unbound cards, the Characters' Collections and allowances by Tier, allowance growth, the Characters' Lineups rebuilt, the Run file's schema 2, the coverage guard, ADR 0183; before that M12 slice 2b: the Modern Random game, both decks built, the Modern ladder, Neutral backs, saves in their Mode, ADR 0182; before that M12 slice 2a: the Deck builder's greedy pass, card ratings by archetype, tastes, the Characters' Signature cards and Unbound pools, ADR 0181; before that M12 planned in five slices, slice 1: the Modern deck rules, `off-faction`, the allowance in the provision limit, Devotion on the Home faction, ADR 0180; before that the Characters' Series to watch from the Run hub, played back on the table by `ReplayAgent`, and M11's follow-ups done, ADR 0179; before that the Dossier's results per deck: the Characters' Bans of the player's decks and the Run hub's Dossier and last known deck, ADR 0178; before that the engine's hot spots under the search, about 15% less CPU a game, ADR 0176; before that the calibration's decks played once at 40 games a pair, reused across runs while the cards, decks and code stay the same, ADR 0175; before that custom Cups on the Tournament's setup page, ADR 0177; before that the calibration's games one a task and the dearest first, no hour-long tails, ADR 0174; before that finished Runs in the Record and on the Records tab, `Record.wonCup` for the grand master, ADR 0173; before that the grabber skips Syndicate and coin cards unless `--include-excluded`, ADR 0172; before that weak Characters play badly but never pass at random, when to pass is always the search's, two weaker rungs; a new calibration run is due, ADR 0171; before that M11 slice 5 and M11 done: the Run on Load's Saves tab, `M11ExitTest` met, ADR 0170; before that M11 slice 4: the Tournament's pages, the setup with presets and the Lineup, the Run hub, the Series with its Bans and Matches, Continue after a Match, the Cup result and the Run's end, ADR 0169; before that M11 slice 3: the Run, Cups in sequence from its seed, the player's Series, each Match rated at once and the Score booked when the Run ends, saved in `run.json` after every Match and taken up at the hub or inside a Match, ADR 0168; before that M11 slice 2: Cups with their presets and custom rules, the field drawn and seeded by calibrated Elo, knockout and league, the Tournament Controller playing the other Series in the background, the Cup bonus, ADR 0167; before that M11 planned in five slices and slice 1: the Series in the new `:tournament` module, Conquest with Lineups and Bans, the Characters' Lineups, Bans and decks, a Series between two Characters played headless from its seed, ADR 0166; before that M10 slice 5 and M10 done: the Rating moves against each Character's calibrated Elo, the Random game's deck buttons show each deck's strength, ADR 0165; before that Goldberry build 10 pinned: the owner's cursors shown, a closed hand while a card is dragged, the hovered card's name and ability and the coin's caption on the UI kit's plates, ADR 0164; before that the second calibration installed: all 56 Characters in their Tiers' bands, `M10ExitTest` enabled, M10 slice 4 done, ADR 0107; before that graveyards with cards marked like cards a click acts on, lit and lifted under the pointer, ADR 0163; before that a Character in every match, a stand-in for a plain AI, talking through the match, its words centred, ADR 0162; before that a left click never shows a card whole; the hands' n/10 counts and the controls hint removed, ADR 0161; before that the HUD's blocks on the kit's plates: the round and prompt, the cards played, the log, and the Character's name plate, ADR 0160; before that a larger result banner with its rounds in a table, Play again and Main menu, ADR 0159; before that the Characters speak: seven voices and a greeting each, lines for ten situations in English and Russian, in a bubble beside the avatar, ADR 0158; before that larger avatars: 240, 200 and 156 px by the window's width, ADR 0157; before that larger text in the inspect view, 21 px at 1920 stepping down with the window, scrolled past its room, ADR 0156; before that the hovered card's ability with its keywords in gold and its numbers in white, ADR 0155; before that the special being placed shown at the left of the screen while it is held or its question answered, ADR 0154; before that the mulligan panel keeps its size whichever card it reads, ADR 0153; before that the hovered card's ability in larger type, 2.1% of the window's height and at least 16 px, never shrunk; beside the card where there is no room below, ADR 0152; before that the card picker reads out the card under the pointer in a pane beside the cards: its kind, ability and keywords, ADR 0151; before that the row emblems on tiles at the rows' left ends, the row scores centred on emblem-free tiles at the right, ADR 0150; before that Space ends the turn once a card is played, ADR 0149; before that the first calibration's results installed: 54 of 56 Characters in their bands, the tuned Budgets and `calibration.json` in the roster, the decks' strengths 1215–2008, ADR 0107; before that the tuner's brackets: a Character's rungs stay between the ones found too weak and too strong, `calibrate -From more` goes on with a finished tuning, ADR 0148; before that the calibration's broken games: Deithwen Arbalest's endless reactions to Sigvald fixed, every broken game logged with its seats, seed and cause, ADR 0147; before that expansion slice 5e done: the new cards' premium videos checked, `gwent-tools premium-coverage` reports a pool against the grab and the bake, the scripted pool baked or without a video on gwent.one, todo 0; slice 5 done, ADR 0146; before that every Neutral card's effect entry drafted, Clear Skies and Alzur's Thunder tuned by hand: every scripted card has its effect entry, 1,620 moments at todo 0, guarded by a test, ADR 0145; before that every Nilfgaard card's effect entry drafted, ADR 0144; before that every Northern Realms card's effect entry drafted; Spying, a power set, Doomed given, Cataclysm and a Scenario's Prologue in the reader, ADR 0143; before that every Scoia'tael card's effect entry drafted, the three new factions at todo 0; the play a trigger waits for is not a verb, five Monsters and Skellige drafts redrafted, ADR 0142; before that every Skellige card's effect entry drafted, Skellige at todo 0; Discard and a Move to a deck, hand or graveyard read as card play, ADR 0141; before that the effect drafter, `gwent-tools vfx --draft`: entries drafted from the ability texts by ADR 0070's rule, a motif per verb or hazard; every Monsters card's entry, Monsters at todo 0, ADR 0140; before that expansion slice 5d done: the effect entries of the Monsters, Skellige and Scoia'tael starters, the `starter` pool all five decks at todo 0, ADR 0139; before that the premium videos analysed as an intro and a loop, the playback model deferred, ADR 0138; before that larger avatars, the two sides before a game in blue and red, the match's left column kept to the board's free bands at every window width, ADR 0137; before that expansion slice 5c done: the Characters' avatars on the Random game, beside free play's stepper and in the match's top right corner over the name and title, read by the loading screen, `--character`, ADR 0136; before that the cursors: the board's shapes by what a press does, the owner's pictures read and waiting on GB-033, ADR 0135; before that the loading screen reads everything ahead: backdrops, boards, table objects and the UI kit beside the cards, no turning arc, ADR 0134; before that the menus at the left of the room without a panel, the main menu and New game as words, ADR 0133; before that the game's faces: Spectral SC for display and Spectral for text in place of Inter, the card numbers left in Inter, ADR 0132; before that the menu backdrop finished: the hearths' light apart from the candles', the war camp's sun at rest, a still under reduced motion, ADR 0131; before that the animated menu backdrop on the GPU: the four rooms in turn under the loading screen and the menus, their flames, firelight, embers and motes moving, ADR 0130; before that the menu backdrops prepared with masks of their flames and firelight, `gwent-tools menu`, ADR 0129; before that the loading screen's bar is the toolkit's progress bar in the kit's frame, the menu wider in a larger type, ADR 0128; before that the owner's UI kit on the widgets: buttons, fields, panels, lists and result banners from the art set's sprites, ADR 0127; before that the leader's flare leaves its card readable instead of washing it out, ADR 0126; before that rows chosen by clicking them, the coin as the turn button, no command panel, the message large at the bottom, ADR 0125; before that the hovered card's ability below the card, the HUD's card panel removed, ADR 0124; before that the hovered card's ability lies over its lower half, the HUD panel keeps name, numbers and statuses, ADR 0123; before that a unit picked up by a click opens the row's gap and goes between the cards; a right click or Esc puts a held card back, ADR 0122; before that the table after the first games with art: a thin coin ring, the crowns lying in perspective, row tiles on the rail with emblem and count, the piles on the planks, ADR 0121; before that a projectile under MSAA no longer blacks the scene, and powers above 20 are written on the face from the digit sheet, ADR 0120; before that expansion slice 5b done: the table objects' pictures on the coin, medallions, row tiles and pile diamonds, the crowns as painted sprites, ADR 0119; before that the boards' art read as painted, not as sRGB, so the boards are as bright as the art, and free play's Character stepper on its own row, ADR 0118; before that expansion slice 5a done: the boards' art on the table, each half's ground plate and rail in its faction's pictures from the owner's art set, `render.board.art`, `GroundPass`, `weather.hlsli`, ADR 0117; before that expansion slice 4a done: the 32 Characters of Monsters, Skellige and Scoia'tael with their Signature rules and Flaws, 56 in the roster; the search's units-first, hunger and gamble, the halved hazard, the frozen belief, a Flaw's noise, the WOUND, MOVE and TRIGGER classes, `RowEffectOn`; the Masters and the grand master wait for M11, ADR 0116; before that expansion slice 3e and slice 3 done: Uroboros and Cursed Toad of Monsters, Skellige and Scoia'tael (71 cards and 10 tokens): every card of the five factions and Neutral is scripted; `DAMAGED_BY_CARD`, `UNIT_TRANSFORMED`, `GRAVEYARD_CHANGED`, `UNIT_PLAYED_EARLY`, `hearAgain`; the infusion mask full; `st-symbiosis` (Roots of Brokilon): all 40 Predefined decks, ADR 0115; before that expansion slice 3d: Master Mirror and Price of Power of Monsters, Skellige and Scoia'tael (66 cards and 14 tokens), Rupture, `HEALED`, row-effect hits with `ROW_EFFECT_DAMAGED` and bonuses, summon sources, Doomed created specials banished, ADR 0114; before that expansion slice 3c: Way of the Witcher, Iron Judgment and Merchants of Ofir of Monsters, Skellige and Scoia'tael (86 cards and 5 tokens), `ARMOR_LOST`, boost blocks, the script table's reaction masks as longs, Radeyah's stratagems for five factions, ADR 0113; before that expansion slice 3b: the Crimson Curse and Thronebreaker sets of Monsters, Skellige and Scoia'tael (52 cards and 6 tokens), `BLEEDING_APPLIED`, damage as Bleeding (Sigvald), steps along a row; six archetype decks (`mo-vampires`, `mo-relicts`, `sk-selfwound`, `sk-fury`, `st-elves`, `st-harmony`), the pool at 39, ADR 0112; before that expansion slice 3a: Ambush (face-down cards through the rules, the host's Views, the AI's samples, the screen and the log; Spring as an Order), Veteran, Blood Moon (row effect and weather) and excess-damage reactions; the Traps, the Veterans and Dettlaff scripted, so the three base sets are complete; `st-traps` (Hidden Snares) in the pool (33 decks), ADR 0111; before that expansion slice 2: the Monsters, Skellige and Scoia'tael base sets scripted (189 scripts; the Traps, Veteran and Dettlaff deferred), a unit's own base power, Doomed units' Deathwish fires, discard and row-effect reactions, thirteen archetype decks in the pool (32 decks), ADR 0110; before that the expansion started ahead of M11, planned in five slices, and slice 1: a starter deck for Monsters (Hungry Hollow), Skellige (Raiders of An Craite) and Scoia'tael (Elven Vanguard), 62 scripts with Consume, Thrive, Dominance, Bloodthirst, Berserk and the move reaction, the three in the deck pool and free play, the sim's `starters` set, ADR 0109; before that Goldberry build 9 pinned: GB-019 to GB-031 fixed, the video slots one texture array read by the card shader, the inspect view's keywords as gold runs inside their sentences from the dump's markup, a held key fires once, the close crosses in the corner, 8× anisotropy on the faces, ADR 0108; before that M10 slice 4 in progress, its work in progress committed without results: Budgets that slip and blunder, the calibration's tools in `sim.calibrate` (round-robin, Elo fit, bands, a ladder of rungs down to blunders and up to depth 3, a tuner with checkpoints that starts from the decks' strengths, probes in mirror matches, a deck bench, Budgets written into the Character files), the roster readable from a directory, and the calibration bundle (`:sim:calibrationZip`, with a jlinked Windows runtime) to run the calibration on a more powerful machine; everything measured here was discarded at the owner's word, the decks and Character files are as committed, ADR 0107; before that M10 slice 3: the search's tree follows the match (the host tells a watching agent every action), the game's Characters ponder on a virtual thread while the human thinks, stopped before the human's action; the difficulty under Settings → Gameplay: Story, Normal, Hard scale the iterations and Score's `D`, booked with the match, ADR 0106; before that M10 slice 2b: card classes (removal, engine, boost, protect, draw) read from the ability texts; `answers` as removal kept in hand; seven more Signature rules as filters and two as conducts of the search (Barnabas's worst case, Raymond's safe pass), so every rule is played; Joachim's, Irina's and Albert's Flaws as filters, Zyvik's tilt; the decks' Plans as round weights, ADR 0105; before that M10 slice 2a: beliefs by Tier: the opponent's hidden cards dealt from the Home faction's decks (T1), the archetype the leader and the cards seen point to, without (T2) or with card counting (T3), the Dossier's list (T4) or the real ones (T5); a card seen off the list makes room for the faction's others; Stjepan's, Shakeslock's and Raymond's Flaws as beliefs, ADR 0104; before that M10 planned in five slices, and slice 1: the search: a determinized tree search (a new sample of the hidden cards per iteration, edges keyed by what the actor sees, the Habit prior in game-flow's selection rule, lines valued after the opponent's reply or at the round's end, the most visited action, risk on the spread), Budgets of iterations, noise, prior strength, depth and a time cap, the decks' Habits as leans, every Character on the search with its Tier's Budget, tier 2 in the sim and free play, `--think`; the engine's reactions off the board through bit masks (an iteration 36 → 30 µs); iterations stop buying strength at a fixed depth, depth does not, ADR 0103; before that M9 slice 5 and M9 done: Save and exit keeps the unfinished Random game (seed, decks, actions, the Character) in the profile; Load's Saves tab resumes it once on a host that replays it, or deletes it; the exit criterion checked by `M9ExitTest`, ADR 0102; before that M9 slice 4: the Classic Random game: New game → Random game with the Tier and faction filters, the roll within a Tier of the rating band leaving out the last two opponents, reroll and adjust, a match against the Character with its Dossier, booked into the Record when it ends, Score and the Rating's move on the result, "again" rolling anew, ADR 0101; before that M9 slice 3: Score (game-flow 4.1) and the Record in the profile file (schema 2): Classic and Modern ladders, Classic per faction, a Rating per Mode against placeholder Elos until M10; the Dossiers read from a finished match's replay and recorded under each Character's Memory keys, Renuald reading his; the settings moved from the Java preferences into the Record, imported once; Load's Records tab with Forget per Dossier; profile writes through `ProfileStore.update`, ADR 0100; before that M9 slice 2: the 24 first-release Characters as data in `:roster` (Tier, deck, Values, Signature rules, Flaws, Memory keys, in English and Russian) and the Character Seat on tier 1: Values as the lookahead's weights and pass rules, 16 Signature rules as action filters kept at every decision of the search, three Flaws as masked terms, the rest kept for M10; free play seats any Character with its deck, ADR 0099; before that M9 planned in five slices, and slice 1: the new `:roster` module with game-flow's 16 Predefined decks as data (the two starters and 14 archetype decks, each legal and played on the host), free play offering them by faction, the sim's `roster` deck set, ADR 0098; before that M8 slice 5: the Settings screen with game-flow's three groups side by side: language and animation speed; fullscreen or window (at once), board detail, card faces, animated cards; four volumes and the mute, kept for when there is sound; the command line over the stored values; M8 is done, Save and exit moved to M9, ADR 0097; before that M8 slice 4: the flow along game-flow's screen map in `app.flow`: the main menu New game, Load, Settings, Exit; New game with the Random game, Tournament and Multiplayer shown as still to come and free play as the sandbox; Load empty until M9; the language under Settings; the starter choice, deck list, Play and Collection browser gone; a profile may begin empty, ADR 0096; before that M8 slice 3: replay format 2 stores the ruleset and a concession, version 1 still reads; Concede in the engine (not an action, either player at any time), the host and the pause menu (Resume, Concede asked once more, the settings under a heading); Save and exit waits for M9's saves, ADR 0095; before that M8 slice 2: the match screen plays from its Seat's View: every View ends with a snapshot of the table as its viewer may know it, the AI's turn is worked out off the UI thread through the host's deliberation, `MatchSession` wraps a `MatchHost`, the screen reads only snapshots and no app class names the rules' state; `Intent` → `ClickMeaning`, `match.view.Seat` → `TableSide`, ADR 0094; before that M8 planned in five slices, and slice 1: the headless `:host` module, where `MatchHost` applies a Seat's Intent or rejects it, records the replay and sends each Seat and spectators their View: random aliases instead of instance ids, renewed in a deck, nothing of the other hand or any deck's order, the chooser alone told its options; Characters run on the host's state, players see only Views; `CardCreated` carries its zone; every sim batch runs through the host, also with players from Views, and checks that the Views follow every card; the leak test, ADR 0093; before that the cards made ahead behind a loading screen, faces composed side by side (5× faster), portraits kept, ADR 0092; before that Space held for a second passes, with a ring filling over the hand; the match keeps the keyboard on its scene input, ADR 0091; before that the opponent's hand lies over the frame's far rail instead of under it, ADR 0090; before that the mark a little brighter, `GLOW_MARK` 2.2, ADR 0089; before that a cross in the upper right corner closes the match menu, the browser, the inspect view and the menu pages; GB-023 filed, ADR 0088; before that keyboard controls: Esc closes panels and goes back, opens the match menu; Enter, Space, L, H, G and Shift+G in the match; GB-022 filed, ADR 0087; before that game-flow adopted: every doc follows game-flow v0.5.1, the plan is v1.0 with M8–M14, ADR 0086; before that fix: picking never moves the cards, so a fast mouse on the zoomed hand card no longer pulls it out of its zoom between frames, ADR 0085; before that fix: the hover survives SceneInput's clear at the start of every move, so a hovered hand card stays zoomed while the mouse moves on it (ADR 0083 alone did not fix it in the game), ADR 0084; before that fix: the hovered hand card keeps the hover while the pointer is on it, no more unzooming when the mouse moves on it, ADR 0083; before that Exit in the main menu and the match menu, the hover zoom at half size, the mark thinner again, ADR 0082; before that the game opens fullscreen over a maximized window (F11 toggles, `--windowed` and captures keep 1600 × 900); the mark's band a third as thick with a narrow glow, ADR 0081; before that the mark glows again, softer, on a thicker band (the owner's request), ADR 0080; before that polish after M7, the owner's six requests: the mark a solid green band without a halo, the hand a row card's size on the screen, a hovered premium card stopping when the pointer leaves with an eased fade, a critically damped hover spring and the hand picked by its slots at rest, the card text in parts with gold keyword labels (GB-021 filed for styled runs), leather and gold buttons, fields and panels in `gwent.css`, ADR 0079; before that M7 slice 4: the collection browser (every card to collect, owned counts, faction, type, color, cost, search and owned-only filters) and free play (both decks from the starters, free-play and collection decks, the AI, the seed; free-play decks built from every implemented card), ADR 0078; M7 is done; before that M7 slice 3: the deck builder screen: New deck (leader first) and Edit in the deck list; the grid of the collection with portraits, 18 a page, dimmed cards that say why; type, color, cost and search filters; the deck with name, leader and stratagem steppers, provision meter, unit and card counts, the validation line, cards pressed to take out; Save and Cancel, ADR 0077; before that M7 slice 2: the game opens on the main menu: a first run chooses a starter deck, the menu shows the selected deck and its opponent, Play, the deck list (select, rename, copy, delete, the validation line in words), the languages; the match's menu leads back; an unreadable profile is set aside on request; `--autoplay` still starts a match at once, ADR 0076; before that M7 planned in four slices, and slice 1: the profile model, headless, in the new `:profile` module: the collection, saved decks, the deck draft and the builder's rules (refusals, provision meter, unit count, validation line), filters and orders, the profile file with an unreadable one set aside rather than overwritten, ADR 0075; before that premium defaults, the owner's request: the table plays the cards in focus by default, and a card shown whole always plays its stream, whatever the policy, ADR 0074; before that M6 slice 2: the inspect view plays the inspect stream with its sound under the portrait's frame, the board's videos rest behind panels, the premium border is foil, ADR 0073; every slice of M6's plan is done; before that M6 planned in two slices, and slice 1: premium cards on the board, the board streams decoded by a pool of Goldberry players and converted into 12 mipmapped video slots, the video under the card's frame faded in over its still, the policies off, in focus and all in the menu and `--premium=`, 2/8/12 streams by tier, placeholder art replaced by the video's poster, GB-019 and GB-020 filed, ADR 0072; before that M5 slice 6b: the VFX lab, `--lab`, a card's moment on a test board with scrub, loop, slow motion, budget and hot reload; particles born late are aged, a new epoch clears them, ADR 0071; every slice of M5's plan is done; before that M5 slice 6a: per-card effect entries as data, cues that know their card, cast/deathwish/tick classes, `gwent-tools vfx` coverage report, the starter pool at todo 0, ADR 0070; before that M5 slice 5c: the row effects of 6.4, ground masks, volume layers, snow, rain streaks, cinders, gas, lightning, frost on cards, Dragon's Dream igniting, ADR 0069; before that M5 slice 5b: the statuses of 6.3 on the cards, chains, film, shimmer, edges, eye and anchor discs, a shattering Shield, Bleeding and Vitality ticks, a green dissolve for a second Poison, ADR 0068; before that M5 slice 5a: depth of field behind the picker, the browser and the inspect view, dim only on Low; the leader ability's flare, vignette pulse and chromatic impulse on High, ADR 0067; before that the score column by the board: medallions level with their rows, crowns, the coin on the centre line, just outside the frame, ADR 0066; before that a closer camera fitted to the width, the hand and piles brought in, HUD button rows that wrap, ADR 0065; before that M5 slice 4: ribbons (projectiles, trails), decals (scorch, dust ring), dynamic point lights, shockwave distortion on High, a sourced hit's number at its impact, ADR 0064; before that M5 slice 3: the VFX library as data, flavors, the class effects of design system 6.2 on the presenter's beats, card-surface tracks with dissolve, flash, sweep and jolt, camera shake, ADR 0063; before that Goldberry build 8 pinned: GB-013 to GB-018 fixed, cards receive shadows, sample counts from the device, the match screen tested on the GPU, a `busy()` rounding bug fixed, ADR 0062; before that M5 slice 2: compute particles, emitters as data, and the deploy impact's dust where a played card lands, ADR 0061; before that M5 planned in six slices, and slice 1: the HDR scene, the post chain with a 5-level bloom, the tone curve, vignette and grain, and quality tiers, ADR 0060; before that M4 slice 3: the round's end in the design's order, score compare, result, crowns, sweep, and a choice panel without target buttons, ADR 0059, every item of M4's list done; before that M4 slice 2: the graveyard browser and the history strip, ADR 0058; before that M4 started: the plan in three slices, and slice 1, the card picker for the mulligan and choices of cards off the table, ADR 0057; before that the board's signs as 3D props: score medallions, crowns, the coin, row tiles and pile diamonds lit on the table, their counts in gwent's number font, ADR 0056; before that a bigger hand, and the inspect view's power, armor and Shield in gwent.one's digits and ward, ADR 0055; before that the number sheet reads exactly: flat marks, explicit gradients, gutters, the flickering powers fixed, ADR 0054; before that names over the hovered card, the hover zoom, gwent.one's power and armor digits on the faces, the Shield ward, the portrait thread fixed, ADR 0053; before that the blockout board: light rig, frame, key-light shadows, GB-018 filed, ADR 0052; before that 4× MSAA for the board and GPU golden tests on `OffscreenGpu`, GB-017 filed, ADR 0051; before that the inspect view: a card whole with its description and effects, ADR 0050; before that card artwork beside the simple faces, names on every card, the face cache, ADR 0049; before that English and Russian, switched from the match's new menu, ADR 0048; before that Goldberry build 7 pinned: GB-005 to GB-012 fixed and checked on the device, the game's own scene capture replaced by Goldberry's composited `--capture`, GB-015 and GB-016 filed, ADR 0047; before that M3 slice 4: the full HUD, piles and leaders on the board, the scoreboard and banners on their beats, the result screen, ADR 0046; before that M3 slice 3: drag-to-play and the hand, springs between clips, ADR 0045; before that M3 slice 2: the presenter and the timeline, every action animated, ADR 0044; before that M3 slice 1: a match against the tier 1 AI on the 3D board, ADR 0043; before that M0 palette sampler and the colour tokens as data, ADR 0042; before that M0 cue map draft: the cue catalogue from the rules' enums, the `:audio` module with the cue map, and `gwent-tools cues`, ADR 0041; before that M0 frame atlases: the grabbed frame set baked into four atlases with a layout measured from the pictures, ADR 0040; before that Logback as the applications' SLF4J backend, and `./gradlew run` starting only the game, ADR 0039; before that M0 Spike A, the board as an SDL_GPU scene inside Goldberry: Goldberry is the host, ADR 0038; before that premium posters, every baked stream's first frame as the card's still, ADR 0037; before that rule variants for the weakly sourced client rules D10–D18, ADR 0036, client rules from patch notes, D1–D9, ADR 0035, and the client rules research in rules.md, 18 differences D1–D18, and M2 slice 22: the last 20 in-scope cards, every Neutral, Northern Realms and Nilfgaard card scripted, ADR 0034; before that slice 21, the Master Mirror and Merchants of Ofir sets, ADR 0033). Milestones as in [the plan](design/gwent-clone-plan.md), section 11.

| Milestone | State |
|---|---|
| M0 — Inventory and spikes | **In progress**: grabber, card-import, dump inventory, media probe done; full grab complete (11,919 files, 0 failed); premium survey done; starter deck lists frozen (house lists, ADR 0013); Spike C done (premium pipeline, ADR 0016; full bake of all 1,268 cards done and reviewed, ADR 0025; posters, ADR 0037); Spike A done (Goldberry is the host: board in a `canvas3d`, instanced cards, widget overlay, fall-through input, ADR 0038); frame atlases baked (ADR 0040); cue map drafted (ADR 0041; no audio pack yet, so every slot is unmapped); `palette-sampler` built and the colour tokens are data (ADR 0042); open: the reference set (needs the owner), then calibrating colours and the camera on it |
| M1 — Rules core | **Done**: exit criterion met (vanilla match in the console, replays to the same hash) |
| M2 — Effect engine and starter pool | **Exit criterion met**: 10,000 tier 1 vs. tier 1 matches without violations (seeds 1 and 2026). Done: effect engine, orders, specials, choices, turn end, Vitality/Bleeding, timers, Veil/Resilience/Spying, Disloyal, Summon, multi-target, reactions, deck plays, leader abilities, stratagems, Poison, Immunity, Seize, Duel, Deathblow, Grace, Exposed, keyword conditions, Create, row choices, artifacts, plays from hand/deck/graveyard, cooldowns and Resupply, Transform, Initiative, start-of-turn/round/game triggers, row effects, deck manipulation, two-step choices, Flanking, Echo, Patience, Counters, evolve, Scenarios, Infused, leader abilities as full cards (command-zone reactions, replacement, blessings), back to the hand, Discard, row-effect durations, turn-ending/destroyed/banished reactions, Shupe's adventures, moves to the opposite row and into the other deck, round-end abilities, start placement, moves inside a deck or hand, repeated Deploys, Spawn reactions, Defender, Replay, deck to graveyard, boost sources, damage reactions, the turn's damage and boost, Create offers, evolving after a won round, play history, cards given to another hand, the rightmost hand card, banked charges, targeted reactions, optional and yes/no questions, remembered cards, fixed power and power that follows armor, Spying and Order histories, statuses off the board; 642 scripts (612 deck cards, blessings and tokens, 14 leaders, 7 curses, 9 stratagems): **every Neutral, Northern Realms and Nilfgaard card is scripted**; both starter decks fully scripted; AI tiers 0 and 1 |
| M3 — 3D vertical slice | **In progress**: slice 1 done (ADR 0043): a full match against tier 1 is playable on the 3D board with the mouse (marks, click to play, choice panel, HUD, card numbers); slice 2 done (ADR 0044): every action animated by the presenter's timeline (draws from the deck, arcs and slams, flips, graveyard flights, numbers on their beats, input locked while blocking); slice 3 done (ADR 0045): drag-to-play with a gap preview, the hand spreading around the hovered card, springs for lifts and reflow; slice 4 done (ADR 0046): decks and graveyards as stacks, the leaders in their slots, row totals, score medallions, crowns, the coin, plaques and banners on the presenter's beats, the opening dealt, the result screen; the exit criterion is met; English and Russian (ADR 0048), card artwork and the face cache (ADR 0049), the inspect view (ADR 0050), 4× MSAA and GPU golden tests (ADR 0051), the blockout board with lights and shadows (ADR 0052), hover names and zoom with gwent.one's digits on the faces (ADR 0053, ADR 0054), a bigger hand and the inspect view's numbers and Shield (ADR 0055), the signs as 3D props (ADR 0056); left: sounds (wait on an audio pack) |
| M4 — Complete match UX | **Done** (ADR 0057–0059), every item of the plan's list: the card picker for the mulligan and card choices, the graveyard browser and the history strip, the round's end in the design's order and a lean choice panel; leader and order activation, the result screen and the inspect view from M3 (ADR 0046, 0050, 0053) |
| M5 — Boards, VFX, audio and post | **In progress**: planned in six slices (ADR 0060); slice 1 done: the scene in HDR, bloom, tone curve, vignette, grain, quality tiers (ADR 0060); slice 2 done: compute particles and the deploy dust (ADR 0061); slice 3 done: the VFX library and the class effects (ADR 0063); slice 4 done: ribbons, decals, lights, distortion (ADR 0064); slice 5 split in three: 5a done, depth of field and the screen impulses (ADR 0067); 5b done, the statuses on the cards (ADR 0068); 5c done, the row effects (ADR 0069): slice 5 is done; slice 6 split in two: 6a done, per-card effect entries and the coverage report, the starter pool has no todo (ADR 0070); 6b done, the VFX lab (ADR 0071): every slice of the plan is done. Left: the boards (wait on the M0 reference set), audio (waits on an audio pack), captures for the entries, the other factions' entries |
| M6 — Premium cards | **Done** (ADR 0072, ADR 0073), every item of the plan's list: the baker's streams (ADR 0016), the decoder pool and the playback policies with their setting, premium on the board under the card's frame with a foil border, the inspect view's stream with sound; left on Goldberry: the slots as one array (GB-019), a public picture mapping (GB-020) |
| M7 — Deck builder and collection | **Done** (ADR 0075–0078), every item of the plan's line: the profile and its file, the main menu, the starter choice and the deck list (ADR 0076), the deck builder with its filters and validation (ADR 0077), the collection browser and free play (ADR 0078) |
| M8 — Engine boundary and the new shell | **Done** (ADR 0093–0097), the exit criterion met: the sim's batches run on `MatchHost` and replay to the same hashes, and the game sees only its Seat's View (`ViewLeakTest`, `ViewsOnlyTest`). Planned in five slices (ADR 0093); slice 1 done: the headless `:host` (MatchHost, Intent, Seat, Character and player occupants, the Redactor with aliases), the sim's batches through it, the leak test of the exit criterion (ADR 0093); slice 2 done: the match screen on its Seat's View, snapshots in every View, the AI's deliberation off the UI thread (ADR 0094); slice 3 done: replay format 2 with the ruleset and a concession, Concede, the pause menu (ADR 0095); slice 4 done: the flow and the new main menu, free play under New game (ADR 0096); slice 5 done: the Settings screen (ADR 0097). Save and exit moved to M9 |
| M9 — Characters and the Classic Random game | **Done** (ADR 0098–0102), the exit criterion met (`M9ExitTest`): `:roster` and the 16 Predefined decks (ADR 0098); the 24 Characters and the Character Seat on tier 1 (ADR 0099); Score, the Record with ladders, Ratings and Dossiers, the settings in it (ADR 0100); the Classic Random game, booked (ADR 0101); Save and exit and Load's resume (ADR 0102). Left for later milestones: Modern's Random game (M12), calibrated Elos (M10), the Signature rules and Flaws that need the search (M10) |
| M10 — The search | **Done** (ADR 0103–0107, ADR 0165), the exit criterion met (`M10ExitTest`): planned in five slices (ADR 0103); slice 1 done: the determinized tree search with the Habit prior, Budgets with depth and a time cap, every Character on it (ADR 0103); slice 2 split in two: 2a done, beliefs by Tier (ADR 0104); 2b done, card classes, the remaining rules and Flaws, Plans (ADR 0105); slice 3 done, pondering and difficulty (ADR 0106); slice 4 done, calibration (ADR 0107, ADR 0147, ADR 0148): the tools and the calibration bundle built, two runs on the owner's machine; the second (2026-10-10) installed with all 56 Characters in their bands; the third (2026-10-11), under ADR 0171's levers, installed with 44 in their bands and the band test disabled; the fourth (2026-10-12), after ADR 0203's deck moves and top rungs, installed with 48 in their bands, the band test still disabled; ADR 0206 aims the tuning inside the bands and moves four T4s, a fifth run due; slice 5 done, the Rating against the calibrated Elos and the decks' strengths in the Random game's picker (ADR 0165) |
| M11 — Classic Tournament | **Done** (ADR 0166–0170), the exit criterion met (`M11ExitTest`): planned in five slices (ADR 0166); slice 1 done: the Series in `:tournament`: Bo1/3/5 Conquest, Lineups, Bans, the Characters' Lineups, Bans and decks, a Series between two Characters played headless (ADR 0166); slice 2 done: Cups (presets with Masters, custom), the field drawn and seeded by calibrated Elo, knockout and league, the Tournament Controller playing the other Series in the background, Series points and the Cup bonus (ADR 0167); slice 3 done: the Run (Cups in sequence, the player's Series, Matches rated at once and the Score booked at the Run's end), its file `run.json` saved after every Match, taken up at the hub or inside a Match (ADR 0168); slice 4 done: the pages: New game → Tournament's setup (presets, the Lineup with the decks' strengths, the seed), the Run hub (rounds side by side or the league table, the next opponent, Save and exit), the Series (Bans, a deck per Match), Continue after a Match, the Cup result, Next Cup and the Run's end (ADR 0169); slice 5 done: the Run on Load's Saves tab with Resume and Delete, the exit test (ADR 0170). The follow-ups are done too: finished Runs in the Record and on the Records tab (ADR 0173), custom Cups (ADR 0177), the Dossier's results per deck for the Bans and the hub (ADR 0178), the Characters' Series to watch (ADR 0179) |
| M12 — Modern | **Done** (ADR 0180–0188), the exit criterion met (`M12ExitTest`, `StartingAllowanceTest`): planned in five slices (ADR 0180); slice 1 done: the Modern deck rules (`off-faction` free, limited, none; the entrant's allowance in the provision limit; Devotion on the Home faction); slice 2 done: 2a the Deck builder's greedy pass, card ratings, tastes, the Characters' Signature cards and Unbound pools (ADR 0181); 2b the Modern Random game (ADR 0182); slice 3 in two: 3a done, Collections in a Modern Run, headless (ADR 0183); 3b done, the pages (ADR 0184): slice 3 is done; slice 4 in two: 4a done, Stakes and the Pot, headless (ADR 0185); 4b done, the pages (ADR 0186): slice 4 is done; slice 5 in two: 5a done, the search pass and tech slots (ADR 0187); 5b done, scenarios 2 and 3, a whole Modern Cup headless, the starting allowance (ADR 0188): slice 5 is done |
| M13 — Multiplayer | **In progress**: planned in five slices (ADR 0197); slice 1 done: `:net`, the wire codec, frames over TCP and TLS, protocol 1, `MatchServer` with Remote Seats, `MatchClient`, spectators, the replay released, the leak test on the wire (ADR 0197); slice 2 done: reconnects within 120 s, the turn and mulligan timers, no-shows (ADR 0198); slice 3 in three: 3a done, the lobby and the Deck phase (ADR 0199); 3b done, the Series over the network, Score with `E`, scenario 4 headless (ADR 0200); 3c done, `gwent-host` and scenario 4 on it (ADR 0201): slice 3 is done; slice 4 in three: 4a done, multiplayer Cups under `open` with Characters, byes and watching (ADR 0202) |
| M14 — Records, replays and expansion | **Started early** (ADR 0109): the expansion in five slices; slice 1 done: starter decks for Monsters, Skellige and Scoia'tael, scripted, in the pool and the sim; slice 2 done: the three base sets and thirteen archetype decks (ADR 0110); slice 3 in sub-slices: 3a done, Ambush, Veteran, Blood Moon, the base sets complete and `st-traps` (ADR 0111); 3b done, Crimson Curse and Thronebreaker, six archetype decks (ADR 0112); 3c done, Way of the Witcher, Iron Judgment, Merchants of Ofir (ADR 0113); 3d done, Master Mirror and Price of Power (ADR 0114); 3e done, Uroboros and Cursed Toad, every card scripted, `st-symbiosis`, the pool's 40 decks (ADR 0115): slice 3 is done; slice 4 in two: 4a done, the 32 Characters (ADR 0116); 4b, the Masters and the grand master, with M11; slice 5 in five, done: 5a the boards' art on the table (ADR 0117, 0118); 5b the table objects on the signs (ADR 0119); 5c the Characters' avatars (ADR 0136); 5d the effect entries (ADR 0139–0145); 5e the new cards' premium videos checked (ADR 0146); slice 4b waits for M11 |

## Done

**Build and conventions** ([ADR 0001](adr/0001-project-structure.md))
- [x] Gradle multi-module build, Kotlin DSL, JDK 25 toolchain, `-Xlint:all -Werror`, JUnit 6
- [x] Modules `:json`, `:rules`, `:cards`, `:sim`, `:tools`; `:ai`; `:render` and `:app` since Spike A (ADR 0038); `:audio` since the cue map (ADR 0041); `:profile` since M7 (ADR 0075); `:host` since M8 (ADR 0093); `:roster` since M9 (ADR 0098); `:net` since M13 (ADR 0197); `:dedicated` (`gwent-host`) since M13 slice 3c (ADR 0201)
- [x] `checkImports` build check (no inline fully qualified names)
- [x] Git repository (branch `main`, 2026-10-03); `.gitignore` keeps the dump, `/data.json` and grabbed assets out, the synthetic `tools` test fixture in

**M0: asset grabber** ([ADR 0002](adr/0002-asset-grabber.md), [usage](tools/grabber.md))
- [x] `gwent-tools grab`: attributes (card pages), art, premium, audio, UI frame set, faction card backs. All on by default
- [x] Card → voice lines table with captions per locale (`index.json`)
- [x] Resumable, rate-limited, retried, atomic writes, SHA-256 manifest
- [x] Live runs: 6 cards with every kind (premium, voice lines, card backs included); resume and forced re-download verified
- [x] Full run (2026-10-03): 1,381 cards, 11,919 files ok, 159 missing (404s), 0 failed, 26 GB: 1,333 art, 1,268 premium, 6,161 voice lines, 388 frame assets, 7 card backs; card-import ran on the result
- [x] Pictures at the largest size only (art `max`, frame set `max`/`uber`), smaller sizes as 404 fallbacks; `--art-sizes` removed
- [x] Index and manifest merge across runs (`--kinds`/`--force` runs no longer drop earlier data); finished files get normal permissions (were 0600)
- [x] `scripts/grab-assets.sh` wrapper (grab + card-import)
- [x] Syndicate and coin cards skipped by default, the same `ExclusionRules` as card-import; `--include-excluded` keeps them ([ADR 0172](adr/0172-the-grabber-skips-syndicate-and-coin-cards.md))

**M0: media probe** ([ADR 0005](adr/0005-goldberry-dependency-and-media-probe.md), [usage](tools/probe-media.md))
- [x] Goldberry consumed as `dev.goldberry:*:2026.2-SNAPSHOT` from Central snapshots; gaps go to [goldberry-issues.md](goldberry-issues.md), never worked around
- [x] Pinned to build `2026.2-20261004.195802-6` ([ADR 0026](adr/0026-pinned-goldberry-build.md)): the moving snapshot resolved different builds run to run; GB-001 to GB-004 fixed and checked
- [x] Build `2026.2-20261006.061841-7` pinned ([ADR 0047](adr/0047-goldberry-build-7.md)): GB-005 to GB-012 fixed, each checked against its repro on the GTX 1660 Ti through `OffscreenGpu`; `FrameCapture`/`PngFile` and the game's and spike's `--capture`/`--capture-frame` removed for Goldberry's composited `--frames=N --capture=`; GB-015 (a session ignores the offscreen GPU) and GB-016 (wrapped text in an absolute `max-width` box overlaps) filed; GB-013/GB-014 still open
- [x] Build `2026.2-20261006.124047-8` pinned ([ADR 0062](adr/0062-goldberry-build-8.md)): GB-013 to GB-018 fixed and checked; no Goldberry issue open. The opening from `initState`; `MatchScreenTest` without the short step; `MatchScreenGpuTest` (a session on the device); `BoardRenderer` asks `maxSamples`; cards receive shadows (`card.frag` with a comparison sampler beside the faces'); `busy()` within the timers' half millisecond (the result screen could stay hidden)
- [x] Build `2026.2-20261008.160943-9` pinned ([ADR 0108](adr/0108-goldberry-build-9.md)): GB-019 to GB-031 fixed; no Goldberry issue open. The video slots one `Texture2DArray` drawn by `PictureRenderer` (`Pictures` gone, three bindings in `card.frag`); `AbilityMarkup` and `rich-text` in the inspect view (`AbilityText` gone); `KeyBindings` with `Repeat.IGNORE`; the close crosses 10 px from the corner; 8× anisotropy on the face and video samplers. GB-024 to GB-030 wait for the UI sprite kit and the boards' art.
- [x] `gwent-tools probe-media`: codecs, sizes, durations, transcode need and outliers (format, loop length) through Goldberry's `MediaProbe`; JSON report and summary
- [x] Finding: Goldberry's bundled FFmpeg decodes royalty-free codecs only, so every premium MP4 (H.264 + AAC) needs a transcode
- [x] Frame rate and frame count (GB-001 fixed): `frameRate`, `frameCount`, `frameRates`, `FRAME_RATE` outliers; all 1,268 premium sources and 2,536 baked streams are 60/1

**M0: Spike C, premium video pipeline** ([ADR 0016](adr/0016-premium-video-pipeline.md), [usage](tools/premium.md))
- [x] Survey: all 1,268 sources 60 fps; 761 loops of 1,200 frames, 89 of 1,131 (newest set), the rest 1,150–1,204; four frame sizes, aspects 0.680–0.697; the static art and gwent.one's border have the art's aspect (0.697)
- [x] Codecs measured: AV1 (SVT) 10–20% smaller than VP9 at higher SSIM (0.982–0.989 vs. 0.974–0.983) and 2.5× faster to encode; VP9 decodes ~30% cheaper in Goldberry (48 board streams: 152% vs. 225% of a core)
- [x] Decided: board stream VP9 270×388 without audio, inspect stream AV1 558×800 with Opus; both cropped to the art's aspect, every frame at 60 fps kept
- [x] Each video's framing differs per card (82–113% of the art's width, own offset): per-card alignment against the static art (gradient NCC, coarse to fine) goes into the manifest
- [x] `gwent-tools premium` (`tools.premium`: `encode`, `check`, `frames`, `align`, `face`, `manifest`): FFmpeg encodes (Goldberry is decode-only by design), Goldberry checks every stream and decodes the alignment frames; resumable, `--faces` writes static-vs-video card faces
- [x] Decoded through Goldberry into card faces: 11 sample cards baked, checked and aligned (`faces/*.png`)
- [x] Goldberry gaps filed: GB-003 (no seamless loop), GB-004 (paused seek near the end of a source with audio shows no picture); both fixed (ADR 0026)
- [x] The stream check also compares the baked stream's frame rate with its source's
- [x] Full bake of all 1,268 cards (2026-10-04): 0 failed (2 alignment timeouts under load, re-run in seconds); board 1,262.9 MiB, inspect 2,757.7 MiB
- [x] Review of the low scores ([ADR 0025](adr/0025-premium-full-bake-review.md)): 36 cards have a card back as art (detected, `placeholderArt` in the manifest, no alignment); many loops are re-staged scenes that no rectangle fits, at scores up to ~0.36, so the alignment is a framing hint and a premium card's still comes from its video; four aligner variants measured, none better
- [x] `--faces` covers baked cards without re-encoding; `--realign` aligns baked cards again
- [x] Poster per stream, its first frame decoded by Goldberry, for the still ([ADR 0037](adr/0037-premium-posters.md)): `posters/<card>-board.jpg` and `-inspect.jpg`, manifest schema 2. Run on the full bake: 2,536 posters, 0 failed, 64 s, 125 MiB; alignments kept

**M0: frame atlases** ([ADR 0040](adr/0040-frame-atlases.md), [usage](tools/atlas.md))
- [x] Inventory: gwent.one's "maximum" frame layers are whole-card pictures (992 × 1424, transparent outside their part), stacked in one order on every card page; the layout is their alpha bounds. Leader banners exist only at high/medium size; `provision_00`/`_20` were never on the site
- [x] `gwent-tools atlas` (`tools.atlas`: `catalog`, `image`, `pack`, `bake`, `manifest`, `preview`): catalogue keyed by the rules' enums with fallback sources; trim to alpha bounds; card-space rectangle per piece; borders cut around their transparent art window (lossless); MaxRects packing onto the smallest power-of-two page; 2 px extruded gutters, alpha bleeding; reproducible pages
- [x] Full run (2026-10-05, 11 s): `frame` 74 sprites on 4096 × 2048, `numbers` 82 on 2048 × 1024, `backs` 6 on 4096 × 4096, `icons` 20 on 512 × 512; 2 missing (`provision.0`, `provision.20`); `preview.png` faces composed from the atlases alone match gwent.one's
- [ ] Normal, roughness and metal maps for the borders: deferred to M3's `card_surface` shader; mips wait on GB-010

**M0: cue map draft** ([ADR 0041](adr/0041-cue-map-draft.md), [usage](tools/cues.md))
- [x] Inventory: no audio pack exists (the only asset pack holds the display font); the grab has voice lines only
- [x] `:audio` module: `audio.cue` (`Bus`, `CueSlot`, `CueMap`, `VoiceCues`) and the hand-edited `cue-map.json` in its resources: 85 cues (73 SFX/UI, 7 music, 5 ambience) with bus, variants and loop, files empty; voice cues come from the grab's card → lines table
- [x] `tools.cues`: the catalogue expanded from the rules' enums (statuses, row effects, factions, rarities, VFX flavors), the map/pack check (absent, unknown, wrong bus, missing files as errors; unmapped, few variants, unused files as the draft's state), voice coverage; `gwent-tools cues`
- [x] Run (2026-10-05): no errors, 85 unmapped; collectible pool 579 cards, 1,386 distinct voice lines (en 3 and ru 38 files missing), 222 cards without a line on gwent.one
- [ ] The audio pack (effects, stingers, music, ambience) and mapping the slots: M3 (core card sounds) and M5 (full cue map)

**M0: palette sampler and colour tokens** ([ADR 0042](adr/0042-palette-sampler-and-colour-tokens.md), [usage](tools/palette.md))
- [x] The colour tokens of design system 1.1 as data: `render.token` (`ColorTokens`, `ColorToken`, `ColorSource`) and `colors.json`, 81 tokens (65 M, 16 E); the file is authoritative from now on
- [x] `gwent-tools palette` (`tools.palette`: `color` sRGB → CIELAB and CIEDE2000, checked against Sharma's pairs; `measure` channel median, mean, spread; `sample` the samples file): per-token report (dE00 against the current value, uneven regions), `--write` (value, M, sample provenance), `--probe` (one region, closest tokens)
- [x] `tools.geom.Rect` shared by the atlas baker and the sampler
- [ ] Calibration run: waits for the reference set

**Goldberry build 14: `text-align` reads left and right, the art panels show their frames** ([ADR 0205](adr/0205-goldberry-build-14.md))
- [x] Pinned `2026.2-20261011.204446-14`; GB-034 fixed and checked against its repro, no Goldberry issue open
- [x] The one break: `TrackParams.Video` gained a component (WebM alpha), so `GoldberryProber`'s record pattern takes one more `_`
- [x] Six menu pages pictured under builds 10 and 14: no overruns, boxes moved 1–2 px (a border takes room), the builder's leader banner shows the `#8A6A32` frame `controls.css` always asked for
- [x] Tests: the whole build on build 14, every GPU golden unchanged
- [ ] A real-run capture of the match HUD (the display was not presenting at the time)

**M13 slice 4a: multiplayer Cups under `open`** ([ADR 0202](adr/0202-m13-slice-4a-multiplayer-cups.md))
- [x] Slice 4 split: 4a Cups under `open`; 4b the `run` rule set (Collections, Stakes, Pot and allowances on the host); 4c pause, save, Load and scenario 5 headless
- [x] `:tournament`: `Entrant.Person(place)` and `Entrant.BYE`, `FieldRule.Gathered`, `Cup.gathered`, `Cup.peoplesPending`; the Tournament Controller records any person's Series and `listen`s; knockouts with byes for the top seeds (at most half, so two never meet), leagues of an odd field resting one a round; a field without Characters counts T1's bonus; the Run file reads people, byes and `gathered`
- [x] `net.lobby`: `GameSetup` with `bracket` and `characters` (`CharacterPick`: by name or by Tier), `GameSetup.cup`, `places()`; `EntrantView.character`; `net.lobby.cup`: `CupView`, `CupEntrant`, `CupSeries`, `CupSeriesStatus`, `CupRow`, `CupResult`
- [x] `CupHost`: the field seeded by Elo (declared ratings, calibrated Elos), the smallest knockout of 4, 8 or 16; a round's Series at once, a person's on a `SeriesHost` over `Contender`s (a person or a Character banning and picking at once), the Characters' headless on the lobby's workers; Score against a Character with its Tier and the rating kept; an abandoned Series to the higher seed; `LobbyServer.cup()`
- [x] `MatchTable.Builder.thinking` (and `MatchServer.Builder.thinking`): Character Seats search off the host's thread
- [x] Watching: `Watch(series)` from a spectator's connection, the Match under way and the Series' next ones; `LobbyClient.watch(joining, listener, watcher)`, `watchSeries`; protocol 6 (`Watch`, `CupState`)
- [x] Tests: `ByesTest` (4), `GatheredCupTest` (3), `RunCodecTest` (a gathered Cup), `CupHostTest` (6, over the network), `MatchServerTest` (thinking elsewhere), `GameSetupTest`, `WireCodecTest`; two racy waits fixed (`SeriesPlayer.awaitOver`, `holdIn`/`release`)
- [ ] 4b: `run`; 4c: pause, save, Load and scenario 5; slice 5: the pages and M13's exit

**M13 slice 3c: `gwent-host`, the dedicated host** ([ADR 0201](adr/0201-m13-slice-3c-gwent-host.md))
- [x] `net.control`: `ControlServer` (games hosted with the control key, owned by the controller's identity, on free ports; `maxGames`; constant-time key check), `ControlClient`; protocol 5 (`HostGame`, `CloseGame`, `Hosted`)
- [x] Lobby codes name a shared host and the bound port (`shared(InetAddress)`)
- [x] `:dedicated`: the `gwent-host` application (`HostOptions`: port, bind, shared, key, TLS, data, max games; `DedicatedHost`; `HostMain`), `./gradlew :dedicated:installDist`
- [x] `:net` test fixtures (`java-test-fixtures`): the cards, players, raw client and scenario 4 (`OpenOneOnOne`, `ScenarioFourChecks`) shared with `:dedicated`
- [x] Tests: `ScenarioFourOnGwentHostTest` (scenario 4 on a `gwent-host`), `ScenarioFourTest` on the shared fixture, `ControlServerTest` (6), `HostOptionsTest` (3)
- [ ] Slice 4: Cups, `run`, Characters as entrants, pause and save; slice 5: the pages and M13's exit

**M13 slice 3b: the Series over the network, Score with `E`, scenario 4 headless** ([ADR 0200](adr/0200-m13-slice-3b-the-series-over-the-network.md))
- [x] `MatchTable`: the match without a socket (Seats, timers, grace, no-shows, spectators, the replay), fed `Peer`s by a server or a lobby; `forfeited()`; `MatchServer` a socket in front of one table
- [x] `SeriesHost`: Bans, hidden picks (a last deck picked for its entrant), each Match on a `MatchTable` over the lobby's connections, the replay to both, `Scored` with `E` and the ratings' move, a forfeited Match lost, two forfeits lose, nobody came is a forfeit each; with a turn timer a Ban or pick made for the entrant after 60 s; `Again` with the same Lineups or a new Deck phase
- [x] `profile.record.RemoteScore`: `E = clamp(2 × (1 − p), 0.2, 1.8)`, `D` and `F` 1; the multiplayer rating declared by the client (`Rating`), moved by the Elo rule
- [x] `net.client.SeatPlay` shared by `MatchClient` and `LobbyClient`; `LobbyClient.Listener` (lobby, Series, Scores, replays) and its `PlayerOccupant`; protocol 4 (`Rating`, `Ban`, `Pick`, `Again`, `SeriesState`, `Scored`)
- [x] Tests: `ScenarioFourTest` (game-flow scenario 4 headless, a drop in Round 2 and the snapshot), `SeriesHostTest` (4), `RemoteScoreTest` (4)
- [x] 3c: `gwent-host` and scenario 4 on it (ADR 0201); booking Score and rating into the Record: slice 5

**M13 slice 3a: the lobby and the Deck phase** ([ADR 0199](adr/0199-m13-slice-3a-the-lobby-and-the-deck-phase.md))
- [x] Slice 3 split: 3a the lobby and the Deck phase; 3b the Series over the network, the multiplayer rating with `E` (from slice 4), scenario 4 headless; 3c `gwent-host`
- [x] `net.lobby`: `GameSetup` (Mode, `open`/`run`, field, `SeriesFormat`, timers, deck timer none/3/5/10 min with 5 the default, `off-faction`), `LobbyCode` (IPv4 and port in Crockford base 32, `XXXXX-XXXXX`), `LobbyPhase`, `LobbyView`, `EntrantView` (names and states, never ids)
- [x] `net.lobby.deck`: `DeckChoice` (Predefined by id, or Built), `LineupCheck` (count, Home factions, Predefined only in Classic, unknown cards, the deck rules), the starter decks as the fallback
- [x] `LobbyServer`: gathering, ready, the owner's start (also from the stands), the Deck phase with the deck timer, hidden Lineups, places kept after the start, `lineups()`; `LobbyClient`
- [x] `HostThread` and `Acceptor` shared with `MatchServer`; protocol 3 (`Ready`, `Start`, `SubmitLineup`, `Lobby`, `LineupChecked`)
- [x] Tests: `GameSetupTest`, `LobbyCodeTest`, `LineupCheckTest` (7), `LobbyServerTest` (11), `WireCodecTest` (the lobby's messages)
- [ ] 3b: the Series over the network, the multiplayer rating and `E`, scenario 4 headless; 3c: `gwent-host`; Cups and `run`: slice 4

**M13 slice 2: reconnects, the timers and no-shows** ([ADR 0198](adr/0198-m13-slice-2-reconnects-timers-and-no-shows.md))
- [x] `host.clock`: `TimerRules` (none; multiplayer: turn off, 60 s or 90 s, mulligan 45 s), `SeatClocks` (one clock over a turn's prompts, anew at the Seat's turn or mulligan or when asked after the other Seat), `Timeout` (keep the hand, a random option, end the turn, a random card, else pass)
- [x] `MatchHost.timeout(seat)` for a prompted player, its picks on their own stream of the View seed; `MatchHost.phase()`; the engine unchanged
- [x] `MatchServer`: timeouts scheduled on the match's thread, `Expired` to the client; a Seat belongs to its identity, a player who leaves has the grace (120 s) to come back to the latest View and the open prompt with its time left, a newer connection replaces an older; a Seat empty 120 s after the start forfeits, none taken voids the match (`NoShowException`); no clients after the match
- [x] Protocol 2: `Asked(prompt, timeLeft)`, `Expired(sequence)`, `Duration` in milliseconds; `MatchClient.deadline()`
- [x] Tests: `TimeoutTest`, `SeatClocksTest`, `TimerRulesTest`, `MatchHostTest` (2), `ReconnectTest` (4), `TimerTest` (3), `NoShowTest` (2), `MatchServerTest` (the grace)
- [ ] Two forfeits lose a Series, the deck-building timer: slice 3

**M13 slice 1: the wire, the Remote Seat and the match client** ([ADR 0197](adr/0197-m13-plan-and-slice-1-the-wire.md))
- [x] M13 planned in five slices: the wire; reconnects, timers and no-shows; the lobby and `gwent-host` with scenario 4 headless; multiplayer Cups and `run` with scenario 5 headless; the pages and M13's exit
- [x] Module `:net` (`net.wire`, `net.transport`, `net.protocol`, `net.server`, `net.client`)
- [x] `WireCodec`: records, sealed interfaces (`@type`), enums, lists, sets, maps, optionals by reflection; canonical (sets and maps in key order), strict, only reachable types; `check` walks a type's graph; `CardDef` as its id, `UUID` as text
- [x] Length-prefixed frames (limits 64 KiB to the host, 8 MiB to a client), `Connection` on two virtual threads, `Transport` plain or TLS 1.3, `TlsContexts` from PKCS#12 stores
- [x] Protocol 1: `Hello`, `Act(sequence, action)`, `Concede`; `Welcome`, `Refused`, `Shown`, `Asked`, `Answered`, `Released`; `Identity` (name and `UUID`), `CardFingerprint`
- [x] `MatchServer`: remote Seats (kept for an identity or first come) and Character Seats, one match thread, spectators from the latest public View, refusals, a Seat freed before the start, a leaving player concedes
- [x] `MatchClient`: any `PlayerOccupant` plays over the network; `submit` for answers given later, `watch` for spectators, the replay
- [x] Tests: `WireCodecTest` (every View and Prompt of 15 real matches round-trips), `WireLeakTest` (a Seat's frames byte for byte the same whatever the other hand), `MatchServerTest` (11), `TlsTest`, `FramesTest`, `IdentityTest`, `CardFingerprintTest`
- [x] Slice 2: reconnect within 120 s with a View snapshot, the turn and mulligan timers, no-shows (ADR 0198)

**The deck's count plates: the caption over the number** ([ADR 0196](adr/0196-the-deck-count-plates-caption-over-number.md))
- [x] Cards, Units and Provisions as small captions over bold numbers on equal plates; `BUILDER_STAT_VALUE`

**The deck builder at a reading size, with slightly larger cards** ([ADR 0195](adr/0195-the-deck-builder-at-a-reading-size.md))
- [x] Filters at 15 px with 14 px captions, search 16, pager 18, notes 17, buttons 18 px and 44 high; the deck at 20 px, the description 460 px wide at 20 px
- [x] Faces 168 × 241 (126 × 181, 96 × 138), name and pips on one line, the column counts kept

**Larger text in the builder's deck and in the card description** ([ADR 0194](adr/0194-larger-text-in-the-deck-and-the-description.md))
- [x] The deck panel at 17 px (strips 42 px high), the description 400 px wide at 17 px, grid names at 14 px
- [x] `Floating` spans between two opposite edges; `app.widget.Give` keeps the description level with its card until the page's edge; `CardTipTest`

**A power filter in the deck builder, and the leader, the stratagem and the deck's cards shown whole** ([ADR 0193](adr/0193-a-power-filter-and-the-leader-shown-whole.md))
- [x] `CardQuery.withPower` (units only); the builder's filters captioned (Type, Color, Provisions, Power), provisions in bands ≤5, 6–7, 8–9, 10+, power All, ≤3, 4–6, 7+
- [x] The leader's banner and the stratagem pressed, a deck card right-clicked: the inspect view over the builder; no "Effects" for a card that is nowhere
- [x] `CardQueryTest`, `FlowScreenTest`

**The deck builder's card description on hover and its details on a right click** ([ADR 0192](adr/0192-the-builders-card-tip-and-details.md))
- [x] `app.widget.Spot` (told where it was painted, hears the secondary button) and `app.widget.Floating` (absolutely placed, its content scenery the pointer goes through)
- [x] `app.deck.CardTip`: name, kind, categories, provisions and power, the ability with gold keywords and their meanings, beside the card at the side with room
- [x] A right click opens the inspect view over the builder with the inspect stream and its sound; Esc or the cross closes it
- [x] `CardTipTest`; `FlowScreenTest`; `ControlProbe.rightClick`

**The deck builder's grid by the window's size, and the premium card under the pointer** ([ADR 0191](adr/0191-a-builder-grid-by-the-window-and-premium-previews.md))
- [x] `--builder-columns` / `--builder-rows` set by `flow.css`'s `@media` blocks, read through `BuildContext.token`; `CardGrid.layout` keeps the first card shown (10 × 4 at 2560 × 1440, 7 × 3 at 1920 × 1080, 6 × 3 below)
- [x] A grid card's pointer enter plays its board stream silently under its frame (`PremiumCards.preview`, a silent `InspectVideo`), pointer exit pauses it; none under "Animated cards: Off"
- [x] `DeckBuilderViewTest`; `DeckEditorTest`, `FlowScreenTest`, `InspectVideoTest` extended

**The deck library on the main menu and a deck builder laid out as gwent's** ([ADR 0190](adr/0190-the-deck-library-and-a-gwent-deck-builder.md))
- [x] Main menu → Decks (`Flow.Decks`): `DeckLibraryView`, the free-play decks as tiles over their cover cards' art with crest, counts and validation, a faction filter, New deck first, Delete under each; Save and Cancel come back to it
- [x] A new deck by faction crest and leader tiles over their art (`NewDeckView`)
- [x] The builder: search and type, color and cost bars with All, copy pips under the cards, larger cards on tall windows; the leader on a banner over its art, cards/units/provisions plates and a provisions bar, the deck's cards as strips over their art
- [x] Free play's deck list replaced by a way to the library; `DeckLibraryViewTest`, `ControlProbe.reveal`; the hub's watch test picks a Series in view

**The setup pages with bars, crests and carousels** ([ADR 0189](adr/0189-setup-pages-with-bars-crests-and-carousels.md))
- [x] `app.control`: `ChoiceBar` (Goldberry's segmented control, a gold plate travelling to the chosen value; each segment keeps its button's id) and `CrestPicker` (the factions' crests in gold rings, the chosen one lit and named), drawn by `controls.css`
- [x] `app.art`: `MenuArt` (the crests cut from the icon atlas, parts of a card's art read, cut and scaled off the UI thread; a deck's cover is its dearest gold unit), `ArtCrop`, `ArtPanel`; `app.deck.DeckCarousel`: a faction's decks one at a time on banners with name, leader ability and strength
- [x] The Random game, free play, the Tournament (the Lineup's places as cards side by side, each side scrolling), the custom Cup, the Series' Stake and Settings (sliders for the volumes, a switch for the mute and for Stakes) rebuilt on them; short words for the `off-faction` and AI bars, the full sentence under them
- [x] `ControlProbe` for the pages' tests; `ChoiceBarTest`, `CrestPickerTest`, `DeckCarouselTest`, `ArtCropTest`, `MenuArtTest`

**The engine's hot spots under the search** ([ADR 0176](adr/0176-engine-hot-spots-of-the-search.md))
- [x] Found (JFR, neutral probe): `listen` walked the hands, decks and graveyards after every event (17.6%), `zoneOf` copied `Zone.values()` (17% of the allocation), `graces` walked the board in matches without a Grace, `checkOrder` wrote a message for every board card that could not act
- [x] `EffectResolver.matchScripts`: by zone the reactions the match's cards hear, and whether one has a Grace, kept in `GameState.definitionsMemo` (shared by copies, cleared by `addInstance` and `setDef`); infusions scanned for only after the reactions they hear; enum arrays kept; `OrderRefusal` without strings
- [x] About 15% less CPU per search game, the same games and results
- [x] Tests: `MatchScriptsTest` (fails without the memo's clearing), `GameStateTest`, `ScriptTableTest`, `OrderRefusalTest`; a 3,000-game fuzzing batch without failures

**The calibration's decks played once** ([ADR 0175](adr/0175-the-decks-played-once.md))
- [x] Found: a run played the deck round-robin twice (20 games a pair before tuning, 40 in the final), 5 of its 8¼ hours; it does not depend on the Characters
- [x] Step 1 plays the decks at 40 games a pair, the final takes them from `run/decks.json` (`all … [tune output | -] [decks output]`, `deck-seed` in `calibration.json`)
- [x] `sim.calibrate.inputs.DeckInputs`: a `decks.json` records the SHA-256 of the dump, the deck pool's files and the game's class files, and the neutral Budget; `check-decks`; the runners reuse a current `run/decks.json` and replay a stale one (kept as `.stale`) with the steps after it
- [x] Tests: `DeckInputsTest`, `DigestsTest`, `CalibrationMainTest.aCalibrationKeepsTheDecksRunsOwnGamesAndSeed`; the runner checked by hand on a current and a stale `decks.json`

**The calibration's games, one a task, the dearest first** ([ADR 0174](adr/0174-calibration-games-one-a-task-dearest-first.md))
- [x] Found: the 2026-10-10 run spent 58 minutes on the last 5% of the final Characters round-robin, and 5–10 minutes on the tail of each large tuning round. The parallel stream played long fixed stretches of one pair on a single thread
- [x] `sim.calibrate.schedule.GameScheduler`: one game a task from a shared counter, the dearest first (`GameCost`: iterations × depth); each `Contestant` carries its cost; results by index, so the tally is unchanged
- [x] Tests: `GameSchedulerTest`, `GameCostTest`, `RoundRobinTest.theThreadsAndTheCostsDoNotChangeTheTally`

**M12 slice 5b: scenarios 2 and 3, a whole Modern Cup, the starting allowance; M12 done** ([ADR 0188](adr/0188-m12-slice-5b-m12-exit.md))
- [x] `M12ExitTest`: scenario 2 (the Starter-pool deck with six Off-faction cards, eight band I payments, Zyvik first, band II, his Signature card, the win, 132, the card fitted), scenario 3 (Irina in the semi-final, the Stake lost, the Conscript, Irina's Cup and five Pot cards, the custom league of six, her Stake of the card she took), a whole High Stakes Cup headless with the search
- [x] The test chooses its Run seed: Zyvik first and Irina next, a field that pays band I; scenario 3 tries candidates until one plays as written
- [x] `StartingAllowanceTest`: the starter decks fit `S − 20`; under `free` it binds and growth buys cards; under `none` the pool runs out first. `S − 20` stands (game-flow 10, open point 2 closed)
- [x] Leagues of 4, 6 or 8 (`CupRules.LEAGUE_FIELDS`, `fits`); the custom Cup's page offers 6
- [x] `RunSession.problems` on the open Cup's holdings (a won card was "not owned")
- [ ] Leagues of 3, 5 and 7 need byes (multiplayer's "3 to 8", M13)

**M12 slice 5a: the Deck builder's search pass and tech slots** ([ADR 0187](adr/0187-m12-slice-5a-the-search-pass-and-tech-slots.md))
- [x] Measured: a headless Match at 20 iterations ~90 ms; a T3 search ~630 Matches, a T4's ~3 000 with its tech slots
- [x] `roster.build.search`: `SearchSettings` (30 Matches, margin 0.10, 20 iterations, a gauntlet of six, 12 tech swaps; `OFF`), `DeckBuilding.candidates`/`techSlots` (T3 20, T4 60 and 3)
- [x] `SwapProposals` (one- and two-card swaps, legal, the least loss first), `Trials` (the same Matches for every deck, scores in Match order), `Gauntlet` (same and adjacent Tiers on their Predefined decks), `StandIn` (a neutral Profile on the player's list), `SearchPass` (kept at the margin, rounds never undoing a swap)
- [x] `DeckSearch`: greedy → search (T3+) → tech slots (T4 knowing the list); seeded from the Run's seed and the request, cached, builds on virtual threads, Matches on low-priority daemons
- [x] A Modern Run: `RunServices.search`, `RunSession`'s search, `ModernSeries`/`ModernLineups` through it, `LineupSource.against` with the Dossier, `RunSession.opponentReady`; the hub's "… is building a deck for the Series…" with Play held back
- [x] Tests: `SwapTest`, `SwapProposalsTest`, `SearchPassTest`, `TrialsTest`, `GauntletTest`, `DeckSearchTest`, `ModernLineupsTest`, `RunSessionTest`
- [x] M12's exit: slice 5b (ADR 0188)

**M12 slice 4b: the pages of Stakes and the Pot** ([ADR 0186](adr/0186-m12-slice-4b-the-stakes-pages.md))
- [x] The setup: Stakes on/off, the Pot band (the preset's), the payout; the Pot's card stepped through (`StakeChoices.options`, `ModernSource.unbound`); two columns, the Cup at the left and the Lineup at the right
- [x] The Series page: the bands, the options, Stake it, Decline: half Score; what is held, or why none (`SeriesStakes`)
- [x] The hub: the Pot, the Lineup's decks with Edit between Series, flagged decks marked and Play held back; the deck builder on the Collection, `RunSession.repair`, the refusal said
- [x] The Cup's result: the payout
- [x] A Character that does not build (T1) stakes out of all its Unbound cards (`ModernSeries.offered`)
- [x] Tests: `TournamentSetupTest`, `TournamentFlowTest`, `ModernSeriesTest`, `TextsTest`
- [ ] The custom Cup's left column overruns by ~70 px with a hand-picked field

**M12 slice 4a: Stakes and the Pot, headless** ([ADR 0185](adr/0185-m12-slice-4a-stakes-and-the-pot.md))
- [x] `tournament.stake`: `Band`, `Stake` (trade-up), `StakeRules` (on, Pot band, `payout`; off: no card at risk), `Escrow` (held, or unstaked: off, no shared band, declined), `Pot`, `Transfer`
- [x] `StakeChoices`: offered from the Lineup's Unbound cards, the bands both cover, the Characters' order (won from this opponent, best, trade-up), their Pot payment (least valued)
- [x] `PotPayout`: 60/30/10 by count (6 → 4/1/1, 8 → 5/2/1, 16 → 10/4/2) or winner takes all, picks in turn, only payers, third place by Cup Score
- [x] `Holdings`: the ledger, `move`, `wonFrom`; the allowance grows per Series as it ends, the Cup's +4 at its end
- [x] `ModernSeries`: the Characters' Lineups rebuilt per Series, their Escrow, settling; the Tournament Controller holds the Holdings (`CupState`)
- [x] `Repair`: a spare card of the same cost, else a Conscript (Bound), else flagged
- [x] `RunSession`: the Pot at `enter`, `stakeOffer`/`stake`/`declineStake`, `F` booked, `flagged`/`repair`, the payout at `finishCup` (`FinishedCup.pot`); the Run file's schema 3
- [x] Tests: `BandTest`, `StakeChoicesTest`, `PotPayoutTest`, `ModernSeriesTest`, `RepairTest`, `HoldingsTest`, `RunSessionTest`, `RunCodecTest`, `RunTest`
- [x] The floor of Conscripts under `none`/`limited`: accepted (holes filled while Conscripts fit; else flagged)
- [x] The pages: slice 4b (ADR 0186)

**M12 slice 3b: the Modern Run's pages** ([ADR 0184](adr/0184-m12-slice-3b-the-modern-runs-pages.md))
- [x] The setup: a new Run's Mode, a Modern Cup's `off-faction`; Modern places on archetypes, the deck suggested from a `ModernSource` (the Starter pool at `S − 20`, later the Collection at the allowance), its provisions or first problem, Enter when all are clear
- [x] "Edit the deck": the deck builder on the source's cards; `profile.deck.DeckBuilder` under `DeckRules` (any faction under `free`/`limited`, `TOO_MANY_OFF_FACTION`, the extra provision, the allowance's limit)
- [x] `RunServices.modernRun`; the hub's Collection and allowance; the Cup result's allowance; Load's "Modern Tournament"
- [x] The result banner names the Mode's Rating (was always "Classic rating", also after Modern Random games)
- [x] Tests: `DeckBuilderTest`, `TournamentSetupTest`, `TournamentFlowTest`, `RandomGameTest`; the flow tests play a drawn Bo1 again
- [ ] The hub's watch buttons fall outside the panel for some Run seeds (a flaky `TournamentFlowTest`; the Run's seed is random)
- [ ] Overruns at 1600 × 900: the builder's leader and stratagem steppers for long names (13 px wide); the custom Cup's deck rows are gone with the two-column setup (ADR 0186)
- [ ] The allowance numbers on the setup (game-flow 7.3 step 3); Stakes, Pot band and `payout` are there since ADR 0186

**M12 slice 3a: Collections in a Modern Run, headless** ([ADR 0183](adr/0183-m12-slice-3a-collections-in-a-modern-run.md))
- [x] `roster.build.StarterPool`: the starter decks' 94 main cards, leader abilities and stratagems free; Conscripts its 4-provision bronzes
- [x] `CharacterDecks.deck(character, archetype, …)` and `ModernDecks.player(archetype, stock, rules)`: building around another deck, a starting deck from the Starter pool
- [x] `PredefinedDeck.withList`, `DeckPool.archetype(leader)`: a built deck keeps its archetype's identity
- [x] `tournament.collection`: `CardCollection` (Bound, Unbound), `AllowanceRules` (4.4), `Holding`, `Holdings` (the Run's world), `DeckCheck`
- [x] `tournament.lineup.ModernLineups` (a `LineupSource`): the Classic Lineup's decks rebuilt from the Collection, fixed for the Cup
- [x] `Run.holdings`, `CurrentCup.offFaction`, `RunSession.enter(rules, offFaction, lineup)` and `problems`; allowances grown at the Cup's end
- [x] The Run file's schema 2: `modern`, `offFaction`, built decks with their lists
- [x] The coverage guard (`Coverage`): 857 cards uncovered; full coverage waits for the T5 backstop (expansion 4b)
- [x] Tests: `StarterPoolTest`, `DeckPoolTest`, `CharacterDecksTest`, `CoverageTest`, `AllowanceRulesTest`, `CardCollectionTest`, `HoldingsTest`, `DeckCheckTest`, `ModernLineupsTest`, `RunTest`, `RunCodecTest`, `RunSessionTest`
- [x] The floor of Conscripts under `none` and `limited` (too few of one faction for a whole deck): accepted in ADR 0185
- [x] The pages: slice 3b (ADR 0184)

**M12 slice 2b: the Modern Random game** ([ADR 0182](adr/0182-m12-slice-2b-the-modern-random-game.md))
- [x] The page's Mode: its Rating and roll band, the archetype note; `Roller` by Mode
- [x] `roster.build.ModernDecks`: the player's deck from the whole pool around an archetype's leader ability, the Character's from its Collection, at `S`, `free`
- [x] `RandomGameBooking` (was `RandomGameBooking`) books in the Mode; Neutral card backs in Modern (`CardLooks.neutralBacks`)
- [x] The Mode in `RandomGameStart`, `RandomGameSetup`, `RandomGameRun`, `SavedGame` and the save's `mode`; Load says Modern
- [x] The belief unchanged: the Home faction's decks and pool, the cards seen
- [x] Tests: `ModernDecksTest`, `RandomGameMatchTest`, `RollerTest`, `ProfileCodecTest`, `CardLooksTest`, `FlowScreenTest`

**M12 slice 2a: the Deck builder's greedy pass** ([ADR 0181](adr/0181-m12-slice-2a-the-greedy-deck-builder.md))
- [x] `roster.build`: `CardStock`, `CardRatings` (the archetype's, else half the mean, else 0), `Taste` (the deck's own cards fully, tags by share), `DeckBuilding` (μ and pool by Tier)
- [x] `GreedyBuilder`: value first, always legal under `DeckRules`, none when the stock cannot make a deck
- [x] `CharacterDecks`: value, deck (T1 its Predefined deck), Signature card, Unbound pool, Collection
- [x] Tests: `GreedyBuilderTest`, `CharacterDecksTest`
- [x] The coverage guard (every ownable card in the Starter pool or a Character's pool): checked since ADR 0183; full coverage waits for the T5 backstop with expansion 4b

**M12 slice 1: the Modern deck rules** ([ADR 0180](adr/0180-m12-plan-and-slice-1-the-modern-deck-rules.md))
- [x] M12 planned in five slices: the deck rules; the greedy Deck builder and the Modern Random game; Collections in the Run; Stakes and the Pot; the search pass, tech slots and the exit
- [x] `rules.deck.OffFaction` and `DeckRules`; `DeckValidator.validate(deck, deckRules)`: `TooManyOffFaction`, the `limited` cost, the allowance plus the leader bonus
- [x] Devotion fails with Neutral and Off-faction cards; "your faction" already reads the Home faction
- [x] `Given.home` and `TestCards.leaderOf`/`inFaction` for other factions' Devotion tests
- [x] Tests: `DeckValidatorTest`, `SkelligeMasterMirrorCardsTest`, the 16 Devotion tests, `DeckTextsTest`

**The Characters' Series to watch** ([ADR 0179](adr/0179-the-characters-series-to-watch.md))
- [x] `host.replay.ReplayAgent`: a Seat answering from a replay, counting the actions it hears; `GwentApp.watchedMatch`
- [x] `app.tournament.WatchedMatch`; the hub's "The other Series, to watch"; `Flow.RunWatch` (`WatchSeriesView`), Watch per Match, nothing booked
- [x] `RunSession.watched()`; `TournamentController.watched()` in the order the Series ended
- [x] Tests: `ReplayAgentTest`, `WatchedMatchTest`, `TournamentControllerTest`, `TournamentFlowTest`, `TextsTest`
- [ ] Replays kept in the Record and opened from the Records tab: M14's replay store

**The Dossier's results per deck** ([ADR 0178](adr/0178-the-dossiers-results-per-deck.md))
- [x] `Dossier.decks`: `DeckRecord` per deck, keyed by its cards in id order, kept under `decklist`; `Dossier.record(MatchRead, keys)`; the file's `decks`
- [x] `CharacterChoices.ban(lineup, records)`: the best share of wins among the decks won with, then wins, then strength; else the strongest
- [x] `tournament.lineup.DossierDecks`: pool decks against the Dossier, the last known deck, the notes; `PlayerSeries.begin` bans by the Dossier; `RunSession.notes`
- [x] The Run hub: the Dossier's Matches, the last deck seen, the Lineup's records
- [x] Tests: `DossierTest`, `BookingTest`, `DossierDecksTest`, `PlayerSeriesTest`, `RunHubViewTest`, `TournamentFlowTest`

**Custom Cups on the setup page** ([ADR 0177](adr/0177-custom-cups-on-the-setup-page.md))
- [x] `tournament.cup.CustomCup`: field, opponents by Tier range and faction, anyone or hand-picked, bracket, Series and Bans (the Lineup follows), kept valid; `Field.candidates`
- [x] `TournamentSetup`: a preset or the custom Cup, kept while a preset is chosen; `ready`
- [x] The page: Custom beside the presets (`app.tournament.CustomCupView`), choices that do not fit disabled, "Only n Characters fit", Enter disabled until ready; the rules line says who fills the field
- [x] Tests: `CustomCupTest`, `TournamentSetupTest`, `TournamentFlowTest.aCustomCupIsSetUpOnThePageAndEntered`, `TextsTest`

**Finished Runs in the Record** ([ADR 0173](adr/0173-finished-runs-in-the-record.md))
- [x] `FinishedRun` and `RunCup` in `profile.record`: the Cups with their standings, the player's place and bonus, a preset by its word; `Record.runs`, `withRun`, `wonCup`
- [x] `Booking.end`: the ladders and the finished Run in one update; `Run.ended(at)`, `RunSession.end(at)`; `CupPreset.word`, `of`, `parse`
- [x] The profile file's `record.runs` (`FinishedRunCodec`), schema still 2
- [x] The Records tab lists them, the latest first, a line per Cup (`app.tournament.FinishedRunsView`)
- [x] Tests: `BookingTest`, `ProfileCodecTest`, `RunTest`, `CupPresetTest`, `RunSessionTest`, `M11ExitTest`, `FlowScreenTest`, `TournamentFlowTest`

**The grabber skips Syndicate and coin cards** ([ADR 0172](adr/0172-the-grabber-skips-syndicate-and-coin-cards.md))
- [x] Found: the game uses no Syndicate card, but a default `grab` still downloaded their art, videos, voice lines, pages and card back
- [x] `Grabber.select` applies `ExclusionRules` first; `--include-excluded` brings them back; the first log line says what is skipped
- [x] Tests: `GrabberTest` (skipped by default, not even by `--cards`, kept with the flag, card backs), `GrabberConfigTest`

**Weak Characters never pass at random** ([ADR 0171](adr/0171-weak-characters-never-pass-at-random.md))
- [x] Found: slip and blunder could pass, so T1–T2 Characters gave rounds away with full hands (otto-bamber, dodger)
- [x] `SearchAgent.weaken`: when to pass is the search's; a slip or a blunder is never a pass
- [x] Two weaker rungs at the bottom of the Ladder (fewer iterations, more noise, blundering)
- [x] Tests: `SearchAgentTest` (`whenToPassIsAlwaysTheSearchs`, `aWeakAgentNeverGivesARoundAwayWhileItsSearchPlaysOn`, the slip's actions)
- [ ] A new calibration run on the owner's machine: a fresh bundle, `calibrate.cmd` without options, the old `run` folder not put back; then install it (the Budgets in place were measured with the old levers)

**M11 slice 5: the Run on Load, and M11 done** ([ADR 0170](adr/0170-m11-slice-5-load-and-m11-done.md))
- [x] Load's Saves tab lists the Run (where it stands, Resume, Delete)
- [x] `M11ExitTest`: a Run of two Classic Cups played, saved and resumed at the hub and inside a Match, ended on the ladder
- [x] Finished Runs in the Record and on the Records tab (ADR 0173)
- [x] Custom Cups on the setup page (ADR 0177)
- [x] The Dossier's results per deck: the Characters' Bans, the hub's Dossier and last known deck (ADR 0178)
- [x] The Characters' Series as watchable replays, while their Cup is open (ADR 0179)

**M11 slice 4: the Tournament's pages** ([ADR 0169](adr/0169-m11-slice-4-the-tournaments-pages.md))
- [x] New game → Tournament open; `Flow.Tournament`, `RunHub`, `RunSeries`, `CupResult`; `FlowController.withRuns`, `run`, `giveUpRun`, `session`
- [x] `app.tournament`: `TournamentSetup` and `TournamentSetupView`, `RunHubView`, `SeriesView`, `CupResultView`, `RunPlay` (the background threads), `TournamentMatch`
- [x] The Match: `GwentApp.tournamentMatch` books it into the Run, Save and exit keeps it; the result offers Continue alone (`MatchScreen.again`)
- [x] Tests: `TournamentFlowTest`, `MatchHudTest`, `TextsTest`, `RunSessionTest`
- [ ] Custom Cups on the setup page; the hub's Dossier and last known deck, and the Characters' Bans by the Dossier's results per deck (slice 5)

**M11 slice 3: the Run** ([ADR 0168](adr/0168-m11-slice-3-the-run.md))
- [x] `Booking.rate` (Rating and Dossier per Match), `RunMatch`, `Ladders.bookRun` and `withRating`, `Standing.plusBonus`
- [x] `tournament.run`: `Run`, `CurrentCup`, `FinishedCup`, `MatchInProgress`, `PlayerSeries`, `MatchPlan`, `RunServices`, `RunSession`
- [x] `tournament.run.store`: `RunCodec` (schema 1), `RunStore`, `FileRunStore` (`run.json` beside the profile)
- [x] Tests: `BookingTest`, `RunTest`, `RunCodecTest`, `RunSessionTest` (two Cups, left at the hub and inside a Match, ended into the ladders)
- [ ] The finished Runs in the Record and on the Records tab; watched Series' replays kept (slice 5)

**M11 slice 2: Cups and the Tournament Controller** ([ADR 0167](adr/0167-m11-slice-2-cups-and-the-tournament-controller.md))
- [x] Measured: a full-strength Bo1 takes 1–11 s on a core (T4s 6–11 s), so the other Series are played for real
- [x] `tournament.cup`: `Entrant`, `TierRange`, `FieldRule`, `BracketKind`, `CupRules`, `CupPreset` (Tavern Cup, High Stakes, Masters), `Field` (drawn by the Cup's seed, seeded by calibrated Elo, the player last)
- [x] `tournament.bracket`: `Fixture`, `SeriesOutcome`, `Bracket`, `Knockout` (standard bracket order), `League` (circle method, the table), `Placing`
- [x] `tournament.score`: `CupBonus`, `SeriesPoints` (game-flow 4.1 per Match from the replays); `tournament.control`: `Cup`, `TournamentController`
- [x] Tests: `FieldTest`, `BracketTest`, `CupBonusTest`, `TournamentControllerTest`

**M11 slice 1: the Series** ([ADR 0166](adr/0166-m11-plan-and-slice-1-the-series.md))
- [x] M11 planned in five slices: the Series; Cups and the Tournament Controller; the Run; the screens; Load's Runs and the exit test
- [x] `:tournament`: `series` (`SeriesFormat` Bo1/Bo3/Bo5 and custom, `Lineup`, `Series` with Bans, Conquest, draws played again, a limit at twice the length), `lineup` (`CharacterLineups`, `CharacterChoices`, `DeckStrengths`), `play` (`SeriesPlayer`, `MatchSeeds`, `PlayedSeries`)
- [x] `CharacterProfile.withDeck`: a Character on another deck of its Lineup
- [x] Tests: `SeriesFormatTest`, `SeriesTest`, `CharacterLineupsTest`, `SeriesPlayerTest`, `RosterTest`
- [ ] The Characters' Ban by the Dossier's record per deck (slice 4); a Series at full effort timed (slice 2)

**M10 slice 5: using the calibration, and M10 done** ([ADR 0165](adr/0165-m10-slice-5-using-the-calibration-and-m10-done.md))
- [x] `Calibration.eloOf` (calibrated, else the Tier's band middle); `MatchReport.opponentElo`; `Booking` moves the Rating against it
- [x] The roll unchanged: by Tier, which `M10ExitTest` keeps inside the calibrated Elo's band
- [x] The Random game's deck buttons with each deck's strength (`Blue Stripes · 1744`) and a line saying what the numbers are
- [x] Tests: `CalibrationTest`, `BookingTest`, `RandomGameViewTest`, `FlowScreenTest`, `TextsTest`

**Goldberry build 10: the owner's cursors, the kit's plates over the board** ([ADR 0164](adr/0164-goldberry-build-10.md))
- [x] Pinned `2026.2-20261010.132757-10`; GB-032 and GB-033 fixed, GB-034 still open (not needed)
- [x] `GwentApp.cursors()` hands Goldberry `assets-local/cursors` (`CursorSet.images()`: nine shapes at four sizes with their hotspots); a drag turns `grab` into `grabbing`
- [x] `app.theme.kit.KitPlate` (a kit sprite cut in nine for a painter, from the shared picture cache) and `BoardPlates`: the hovered card's name on `name-plate`, its ability in `panel-plain-small`, the coin's caption on `plaque-small`; colour plates without the art set
- [x] Tests: `CursorSetTest`, `MatchScreenTest.aDraggedCardClosesTheHandOnceItIsLifted`, `KitPlateTest`, `BoardPlatesTest`

**Graveyards marked and lit like cards** ([ADR 0163](adr/0163-graveyards-marked-and-lit-like-cards.md))
- [x] `BoardScene.markedPiles`/`hoverPile`: the top layer of a graveyard with cards wears the mark rim, lights and lifts under the pointer
- [x] The pointer cursor over a graveyard

**A Character in every match, talking throughout** ([ADR 0162](adr/0162-a-character-in-every-match-talking-throughout.md))
- [x] `StandIn`: a plain AI's face, a Character of its deck's faction picked by the seed
- [x] Ordinary moves and the player's idling spoken about; a new line every 3.5 s at most, shown 6 s
- [x] The bubble's words and the name plate centred; `text-align: right` (unknown to Goldberry) removed

**Left clicks never inspect; no hand counts, no controls hint** ([ADR 0161](adr/0161-left-clicks-never-inspect-no-hand-counts-no-hint.md))
- [x] `MatchController.click` says why it did nothing instead of showing the card; the right click alone inspects
- [x] The `n/10` hand counts and the bottom hint line removed

**The HUD's blocks on the kit's plates** ([ADR 0160](adr/0160-the-huds-blocks-on-the-kits-plates.md))
- [x] `.match-plate` (kit `panel-plain-small`, leather without the art set) under the info, the cards played and the log
- [x] The Character's name and title on the kit's `name-plate`, larger

**A larger result, with Play again and Main menu** ([ADR 0159](adr/0159-a-larger-result-with-play-again-and-main-menu.md))
- [x] The verdict at 76 px over a gold rule, the rounds in a table with the winning scores gold, the rounds won large
- [x] Play again and Main menu (where there is a menu) on the banner

**The Characters speak** ([ADR 0158](adr/0158-the-characters-speak.md))
- [x] `banter.json`: 56 Characters in 7 voices, 3 lines per voice, situation and language (420), a greeting each
- [x] `SpeechCue` (match and round ends, passes, 9-point swings, falling 15 behind), `Banter` (always the ends, the rest now and then after a quiet, no repeats)
- [x] The bubble beside the avatar (`MatchHud.speech`), the kit's tooltip mirrored (`speech` sprite)

**Larger avatars** ([ADR 0157](adr/0157-larger-avatars.md))
- [x] The match's avatar 240/200/156 px (was 168/140/112) in the top right corner

**Larger text in the inspect view** ([ADR 0156](adr/0156-larger-text-in-the-inspect-view.md))
- [x] `#inspect-text` 21 px (ability 22, name 36) at 1920, stepped at 1600 and 1280; the text in a capped scroll view

**Accents in the hovered card's ability** ([ADR 0155](adr/0155-accents-in-the-hovered-cards-ability.md))
- [x] `AbilityBox` lines of accented runs from the dump's markup; `CardTags` draws keywords gold, numbers white, words cream

**The special being placed, at the left** ([ADR 0154](adr/0154-the-special-being-placed-at-the-left.md))
- [x] `MatchController.focusCard`: the special held, or the special whose question is asked
- [x] `FocusView`: its face, name, kind and ability on a plate at the left while it is aimed

**The mulligan panel keeps its size** ([ADR 0153](adr/0153-the-mulligan-panel-keeps-its-size.md))
- [x] The pane's scroll view a fixed height, so the panel does not jump from a short card's text to a long one's

**The hovered card's ability in larger type** ([ADR 0152](adr/0152-the-hovered-cards-ability-in-larger-type.md))
- [x] `CardLabels.abilitySize`: 2.1% of the view's height, at least 16 px, never shrunk to fit; the box 20 ems wide
- [x] `CardLabels.abilityBox`: below the card, else beside it (right, then left), else under it moved up; clear of the hint line

**The mulligan reads out its cards** ([ADR 0151](adr/0151-the-mulligan-reads-out-its-cards.md))
- [x] `PickView`: the cards at the left, a pane at the right reading out one card (name, kind, categories, ability with gold keywords, keywords explained), scrolled past the cards' height; the card read marked
- [x] `HoverWatch` (`app.widget`): tells the screen which card the pointer is on; the pane keeps the last one
- [x] `PickCard.details`, `Inspector.printed(instance, def, lexicon)` for a Create effect's offers

**Row emblems at the left, row scores at the right** ([ADR 0150](adr/0150-row-emblems-left-row-scores-right.md))
- [x] `BoardLayout.rowEmblem`: an emblem tile on the left rail at each row, clear of the leader slots; the score tile at the right shows the count centred
- [x] `row-score-blue/red`: the row tile with its emblem painted out (`scripts/blank-row-tile.py`), `TablePicture.SCORE_NEAR/FAR`

**Space ends the turn once a card is played** ([ADR 0149](adr/0149-space-ends-the-turn-once-a-card-is-played.md))
- [x] With End turn offered (a card played, a charge left), Space down ends the turn at once; before a play, Space held still passes

**The tuner's brackets and more rounds** ([ADR 0148](adr/0148-the-tuners-brackets-and-more-rounds.md))
- [x] `sim.calibrate.Brackets`: per Character the highest rung found too weak and the lowest too strong; `Tuner.next(step, brackets)` stays strictly between, else on the nearer of the two; `Tuner.tune` records every round (and a resumed checkpoint)
- [x] `tune … more` (`CalibrationMain.lastRound`), `-From more` / `--from more` in both runners and the bundle's README
- [x] Tests: `BracketsTest` (otto-bamber's rounds narrowed to rung 7), `TunerTest.aStepStaysWithinTheRungsTheRoundsHaveBracketed`, `CalibrationMainTest`
- [x] The owner's run (2026-10-10, every step anew rather than `-From more`): otto-bamber through rungs 2, 10, 6, 8 to 7; all 56 in their bands after five rounds (ADR 0107)

**The calibration's broken games** ([ADR 0147](adr/0147-the-calibrations-broken-games.md))
- [x] Found: the first calibration left out 43 + 19 + 58 broken games silently; a fuzz of every pair of decks found them all to be `ng-status` against `sk-selfwound`
- [x] Deithwen Arbalest spends its Counter before it hits: Sigvald's Bleeding (a status gained) no longer wakes it for ever; the two other Counter-after-effect reactions (Whisperer, Alzur) cannot set themselves off
- [x] `progress.BrokenGame` and `Progress.broken`: `ConsoleProgress` logs each broken game (seats, seed, the exception and where, or the action cap)
- [x] Checked: 468,000 random games, 3,120 lookahead games, 1,560 games of the neutral Profile's search, 0 broken
- [x] Tests: `NilfgaardProgressCardsTest.deithwenStopsAtItsCounterOnAUnitWhoseDamageIsAStatus`, `RoundRobinTest.aBrokenGameIsLeftOutAndToldWithItsSeatsSeedAndCause`, `ConsoleProgressTest`

**Expansion slice 5e: the new cards' premium videos, checked** ([ADR 0146](adr/0146-expansion-slice-5e-the-new-cards-premium-checked.md))
- [x] Found: the full grab and bake (2026-10-03/04, ADR 0016, 0025, 0037) already hold every faction's videos; the game's premium path is faction-blind
- [x] `gwent-tools premium-coverage` (`tools.premium.coverage`: `PremiumIndex`, `PremiumState`, `CardPremium`, `PremiumCoverage`, `CoverageConfig`, `CoverageRun`): per faction baked, no video, todo; stills from the video; `--strict`
- [x] `tools.pool.ToolPool` (`starter`, `scripted`) shared by `vfx` and `premium-coverage`; `VfxConfig.Pool` gone
- [x] Run: scripted pool 1,191 cards, baked 1,091 (30 stills from the video), no video 100 (tokens, five newer leaders), todo 0; starter pool 100 of 100 baked
- [x] Checked in the game: autoplay against the Monsters, Skellige and Scoia'tael starters with `--premium=all` and `off`
- [ ] Premium intro and loop (ADR 0138): waits for the owner's choice of playback model

**The Neutral entries: every card covered** ([ADR 0145](adr/0145-the-neutral-entries-every-card-covered.md))
- [x] 285 Neutral entries drafted (252 own, 33 class); Clear Skies (clearing light, then the boost) and Alzur's Thunder (lightning) tuned by hand
- [x] Every scripted card: 1,620 moments, own 818, class 802, todo 0; `VfxRunTest.everyScriptedCardHasItsEntryWithinItsBudgets` guards it
- [ ] Captures of the entries (the M0 reference set); own assets where a card earns them

**The Nilfgaard entries** ([ADR 0144](adr/0144-the-nilfgaard-entries.md))
- [x] 159 Nilfgaard entries drafted (100 own, 59 class); Nilfgaard own 110, class 123, todo 0

**The Northern Realms entries** ([ADR 0143](adr/0143-the-northern-realms-entries.md))
- [x] The reader: Spying (`SEIZE`), "set … power" (`TRANSFORM`), "give … Doomed" (`BANISH`), Cataclysm (`DREAM`), "draws"; a Scenario's deploy is its Prologue; Udalryk, Vincent Meis and King Belohun redrafted
- [x] 157 Northern Realms entries drafted (99 own, 58 class); Northern Realms own 109, class 183, todo 0
- [x] Nilfgaard (ADR 0144)
- [x] Neutral (ADR 0145)

**The Scoia'tael entries** ([ADR 0142](adr/0142-the-scoiatael-entries.md))
- [x] The reader: the play a trigger waits for is not a verb; "damages" is; the four Scenario artifacts and Rat Catcheress redrafted
- [x] 166 Scoia'tael entries drafted (106 own, 60 class), each pick read against its card; Scoia'tael own 116, class 134, todo 0
- [ ] Northern Realms (263), Nilfgaard (211) and Neutral (344) moments, with the same drafter

**The Skellige entries** ([ADR 0141](adr/0141-the-skellige-entries.md))
- [x] The reader: Discard and a Move to or from a deck, hand or graveyard read as `DRAW`; a damage's targets end at a comma; Monsters' drafts unchanged
- [x] 161 Skellige entries drafted (103 own, 58 class), each pick read against its card; Skellige own 114, class 125, todo 0

**The effect drafter and the Monsters entries** ([ADR 0140](adr/0140-effect-drafter-and-the-monsters-entries.md))
- [x] `tools.vfx.draft`: `AbilityClauses` (the text's sentences per moment), `MotifReader` (hazard first, else the first verb; volleys), 28 `Motif`s in the class library's colours, `Scale` (bronze, gold with a light, leader with a light and a sweep), `EntryDrafter` (ADR 0070's rule), `DraftWriter` (never over a file, the index kept)
- [x] `gwent-tools vfx --draft --entries <dir> [--faction <list>]`
- [x] 163 Monsters entries drafted (102 own, 61 class); each pick read against its card; Monsters own 114, class 144, todo 0
- [x] Drafted glows at 0.6, after the GPU check showed full ones flooding a card
- [x] Skellige (ADR 0141)
- [x] Scoia'tael (ADR 0142); Northern Realms, Nilfgaard and Neutral after

**Expansion slice 5d: the new starters' effect entries** ([ADR 0139](adr/0139-expansion-slice-5d-the-new-starters-effect-entries.md))
- [x] `gwent-tools vfx`'s `starter` pool is the five starter decks (100 cards, 125 moments); `FIRST_RELEASE` gone
- [x] 60 entries for Hungry Hollow, Raiders of An Craite and Elven Vanguard: three leaders, 24 gold cards' signature moments and five bronze specials own, Rotfiend's Deathwish own, the rest class; own 56, class 69, todo 0, none over budget
- [x] Checked on the GPU at 0.15 s and 0.35 s: Lock's steel jolt for Djenge Frett and Ciaran, a glow for Mourntart, no extra flash over the Deathwish glow
- [ ] Captures: wait for the M0 reference set
- [x] The three factions' other 677 moments (`--pool=scripted`, ADR 0140–0142)

**Larger avatars, the two sides, the left column** ([ADR 0137](adr/0137-larger-avatars-the-two-sides-and-the-left-column.md))
- [x] The match's ring 168/140/112 px by window width (was 104/76), the name and title right-aligned under it
- [x] `app.panel.Versus`: free play and the Random game on two sides, the player's in blue at the left, the opponent's in red at the right, "VS" between; the decks, who plays the opponent, the filters, the Character and Reroll each on their side; avatars 220 px (Random game) and 150 px (free play)
- [x] The match's left column in the board's free bands, three steps by width (`match.css`): the prompt left of the far leader, the history strip (smaller thumbnails) and the log between the leaders, the log's newest lines kept
- [x] Free play fits at 1280 × 720 (ADR 0118's known item closed); no overrun on either page at three sizes in both languages
- [ ] The player's avatar (skipped for now, the owner's word)

**Expansion slice 5c: the Characters' avatars** ([ADR 0136](adr/0136-expansion-slice-5c-the-characters-avatars.md))
- [x] `app.character`: `AvatarSet` (the manifest's `avatars`, by id else by English name and title: Jorulf), `AvatarView` (Goldberry's `ImageView`, the shared loader), `SeatedCharacter`
- [x] The Random game: the rolled Character's avatar beside its lines; free play: the shown Character's beside the stepper (64 px, the page no taller)
- [x] The match HUD: against a Character, its avatar over its name and title at the top right (`#match-opponent`, smaller below 800 px); `MatchController.seated`, set by `GwentApp.newMatch` for every Character's match
- [x] The loading screen reads the roster's 56 avatars (`GameAssets`, kind `avatar`)
- [x] `--character=ID`: a Character as the game's own opponent (the autoplay's with its deck)
- [ ] The player's avatar frame (design system 9.2): the art set has no picture of the player
- [ ] Count Monnier's avatar waits for the grand master (slice 4b, M11)

**The cursors** ([ADR 0135](adr/0135-the-cursors-over-the-board.md))
- [x] `app.cursor.CursorSet` reads `assets-local/cursors` (nine shapes, four sizes, hotspots)
- [x] `BoardCursor`: grab, grabbing, crosshair, pointer, progress over the board from what a press does
- [x] The owner's pictures as the cursors, and a closed hand mid-drag (GB-033 fixed, ADR 0164)

**The loading screen reads everything ahead** ([ADR 0134](adr/0134-the-loading-screen-reads-everything.md))
- [x] No turning arc; "Loading n / m"
- [x] `Preload` of parts; `app.loading.GameAssets`: faces and portraits, every backdrop, the table objects, the first decks' boards, every UI kit picture (into the toolkit's cache)
- [x] The loading screen whenever there is something to read, simple cards too

**The menus at the left, without a panel** ([ADR 0133](adr/0133-the-menu-at-the-left-without-a-panel.md))
- [x] Every menu page a column at the window's left over a darkening gradient; the ornate panel gone (the deck builder keeps its panels)
- [x] The main menu and New game as words (`menu-item`): Spectral SC, gold and a step aside under the pointer
- [x] Every page fits at 1280 × 720 and 1600 × 900; the short window's title size applies

**The game's faces** ([ADR 0132](adr/0132-the-games-faces-spectral.md))
- [x] `assets-local/fonts/spectral` among `:app`'s resources; `app.theme.font.GameFace` names the five faces to the font book (`GwentApp.fonts()`, offscreen tests)
- [x] Spectral SC for buttons, titles and headers; Spectral for text, names and labels, italic flavour; lines at 1.25
- [x] The card numbers stay in Inter; the hovered card's name plate and ability on their own canvas (`CardTags`, `#match-tags`)

**The menu backdrop finished** ([ADR 0131](adr/0131-the-backdrop-finished.md))
- [x] The masks' blue: the big fires' share of the light (hearths, campfires, braziers), breathing slower and deeper than candles
- [x] `tools.menu.StillAreas`: the war camp's sun no longer sways, flickers or sheds embers
- [x] Reduced motion: a still of the first room, no embers or motes
- [ ] The moonlit windows (the mask's alpha is premultiplied away)

**The animated menu backdrop** ([ADR 0130](adr/0130-the-animated-menu-backdrop.md))
- [x] `render.menu.MenuBackdrop` and `menu_backdrop.frag`: the rooms in turn (24 s, a 3.5 s fade, a slow zoom), flames swaying and glowing, firelight flickering, embers rising from the fires, motes on Medium and High, a haze and a vignette
- [x] Under the loading screen and every menu page (`app.backdrop.Backdrops`); one clock across screens; freed during a match
- [x] Reduced motion (ADR 0131)

**The menu backdrops prepared** ([ADR 0129](adr/0129-the-menu-backdrops-prepared.md), [usage](tools/menu.md))
- [x] `gwent-tools menu`: the four downloads into `assets-local/game/menu` under their keys, a mask each (red flames, green firelight) and `backdrops.json`; `render.menu.BackdropManifest` reads them

**The loading bar and a wider menu** ([ADR 0128](adr/0128-the-loading-bar-and-a-wider-menu.md))
- [x] The loading screen's bar is Goldberry's `Progress` (kit: `progress-frame`, `progress-fill-gold`), the count under it as text
- [x] The flow's panel and the pause menu wider, in a larger type; a window under 800 px tall keeps the tighter one

**The owner's UI kit on the widgets** ([ADR 0127](adr/0127-the-owners-ui-kit-on-the-widgets.md))
- [x] `app.theme.kit`: `UiKit` reads the art set's `ui` sprites (density, nine-slice insets) and expands `kit.css`'s placeholders into `border-image`s; `GwentStyle` adds it last when the kit is there
- [x] Buttons (plain, primary, outlined, chosen, close), fields, the ornate panels with ruled titles, list entries, the inspect view's ability plate, the match message and the cloth result banners
- [x] The plates painted over the board (name, ability, coin caption) on the kit's sprites (GB-032 fixed, ADR 0164)

**The leader's flare leaves its card readable** ([ADR 0126](adr/0126-the-leaders-flare-leaves-its-card-readable.md))
- [x] LEADER's flash, glow and light on the card itself toned down: a rim flash, the art readable (was a glowing slab for a second)

**Rows chosen on the board, the coin as the turn button, no command panel** ([ADR 0125](adr/0125-rows-chosen-on-the-board-and-the-coin-as-the-turn-button.md))
- [x] A row question answered by clicking the row or a card on it (`BoardInput.rows`), the rows it accepts outlined (`RowMarks`)
- [x] Yes/no on the card picker without cards
- [x] The coin: a click is Done, End turn or Skip (as Enter), a press held passes (as Space); its caption beside it (`TurnCoin`, `CoinCaption`)
- [x] The command panel removed; why a click did nothing large and red at the bottom middle

**The hovered card's ability below it, no card panel** ([ADR 0124](adr/0124-the-ability-below-the-hovered-card-and-no-card-panel.md), superseding [ADR 0123](adr/0123-the-hovered-cards-ability-on-the-card.md))
- [x] `CardLabels.abilityBox`: the ability in a box under the hovered card, at least 12 px, kept on the screen (sizes and placement since ADR 0152)
- [x] The HUD's card panel removed with `MatchStatus.hovered`, `describe` and its texts

**Placing a card between cards, and putting it back** ([ADR 0122](adr/0122-placing-a-card-between-cards-and-putting-it-back.md))
- [x] A unit picked up by a click opens the row's gap under the pointer, and the click plays it into that gap
- [x] A right click or Esc puts back a card held by a click or a drag; the drag's release then plays nothing

**The table after the first games with art** ([ADR 0121](adr/0121-the-table-after-the-first-games-with-art.md))
- [x] The coin's turn ring as thin and bright as a card's band
- [x] The crown pictures lie on the table, seen in perspective
- [x] Row tiles on the rail (no card covers them), larger, the count below the sword or bow
- [x] The piles on the side strips (`PILE_X` 4.40, the player's at z 2.8)
- [x] The neutral card back for Modern mode (M12, ADR 0182)

**Fixes: projectiles under MSAA, powers above 20** ([ADR 0120](adr/0120-projectiles-under-msaa-and-powers-above-twenty.md))
- [x] `ribbon.frag` holds `across` to 0..1: a pixel shaded outside the strip under MSAA made `pow` of a negative NaN, which the bloom spread into black squares; `card.frag` and `decal.frag` square instead of `pow(x, 2)`
- [x] Powers 21 to 999 written on the face from the digit sheet (`DigitSheet.uniforms`, `Marking.WRITTEN`), and on the portrait in the number font: no disc label

**Expansion slice 5b: the table objects on the signs** ([ADR 0119](adr/0119-expansion-slice-5b-the-table-objects-on-the-signs.md))
- [x] Slice 5 re-split: 5c the avatars, 5d the per-card effect entries, 5e the premium captures
- [x] `TablePicture` (eleven pictures, a layer each), `BoardArtManifest.table()`, `BoardArtProvider.table()` decoded once at 512²
- [x] `SignMesh` u and v and picture faces (the coin's bottom mirrored), `SignShape.SPRITE`; `SignProp` layers; `SignArrangement.of(…, pictures)`: the coin's faces, the medallions, the tiles by row and side, the diamonds, screen-aligned crown sprites
- [x] `sign.frag` reads the picture array (sprites cut out on alpha, glow kept); `SignPass` uploads it once the provider has it; sprites cast no shadow
- [ ] Known: the neutral `card-back` is unused (the dump's faction backs stay); a count covers its tile's emblem

**Fixes after the first run with board art** ([ADR 0118](adr/0118-board-art-read-as-painted-and-the-stepper-row.md))
- [x] The plates and frame materials `B8G8R8A8_UNORM`: the scene is display-referred, so an sRGB read showed each board at about the square of its painted value
- [x] Free play's Character stepper on a row of its own: long names overran the tiers' row; `FlowScreenTest` steps the whole roster in both languages
- [x] Known: at 1280 × 720 free play's page was taller than its panel; fixed by the two sides ([ADR 0137](adr/0137-larger-avatars-the-two-sides-and-the-left-column.md))

**Expansion slice 5a: the boards' art on the table** ([ADR 0117](adr/0117-expansion-slice-5a-the-boards-art-on-the-table.md))
- [x] Slice 5 split: 5a the ground plates and rails; 5b the table objects and avatars; 5c the per-card effect entries of the three factions; 5d the premium captures
- [x] `render.board.art`: `BoardKey` (five factions, five venues), `BoardArtManifest` (`assets-local/game/manifest.json`, `-Dgwent.art`/`GWENT_ART`), `GroundMapping`, `BoardPicture(s)`, `BoardArtProvider`, `BoardArtLoader` (decoded off the UI thread, four kept), `TableBoards`
- [x] `RailMesh` (the rails cut at the centre line, a frame per vertex, u and v in world units); `GroundPass` (sRGB pictures and normal maps, GPU mips, 16× anisotropy, four boards resident); `ground` and `rail` shaders; the weather shared through `weather.hlsli` (the blockout's goldens unchanged)
- [x] In the game: `MatchBoards` (each deck's faction near or far, no faction at the Tavern table), `MatchController.boards()`, `MatchScreen` prefetches each match's table; the blockout until both halves are up or without art
- [x] The pictures read as stored, not as sRGB (ADR 0118): the boards show as painted, no longer about the square of it
- [ ] Known: the plates' values span 0.21 (Nilfgaard) to 0.76 (Scoia'tael, Tournament hall) under the one rig (per-board rigs and LUTs later); no block compression; the joint at the centre line; boards not preloaded by the loading screen

**Expansion slice 4a: the 32 Characters of Monsters, Skellige and Scoia'tael** ([ADR 0116](adr/0116-expansion-slice-4a-the-expansion-characters.md))
- [x] Slice 4 split: 4a the Characters; 4b the Masters and the grand master with M11's Tournament
- [x] 32 Character files (Tiers, decks, Values, Signature rules, Flaws, Memory keys, Russian texts): 56 in the roster, T1 10, T2 18, T3 18, T4 10; free play's stepper and the Random game's faction filter offer them
- [x] Search: `Conduct` units first (Seherim), hunger (Vetala), gamble (Patrick Hazelnutt); `Mask.HAZARD_HALVED`; `BeliefFlaw.FROZEN`; a Flaw's noise factor (`CharacterProfile.thinking()`)
- [x] 31 new filters (`RowEffectOn` and 30 more records, `NeverPassBehind` both a Signature and a Flaw rule), card classes WOUND, MOVE and TRIGGER; Salma's margin and Cecil's pass point read from the Dossier
- [x] Every Signature rule played; 15 of the 32 Flaws played, 17 follow from the Character's own rule, Values or deck
- [x] Calibration: the bundle measures 56 Characters (1,540 pairs); all 56 calibrated into their bands on 2026-10-10 (ADR 0107)
- [ ] Known: the readings listed in ADR 0116; the Russian names are unverified transliterations

**Expansion slice 3e: Uroboros and Cursed Toad, every card scripted** ([ADR 0115](adr/0115-expansion-slice-3e-uroboros-cursed-toad-every-card.md))
- [x] Six set classes (71 cards), the last 10 tokens: every card of the five factions and Neutral is scripted (the coverage gate asserts it)
- [x] Engine: `DAMAGED_BY_CARD`, `UNIT_TRANSFORMED`, `GRAVEYARD_CHANGED`, `UNIT_PLAYED_EARLY`, `hearAgain`, `playFromGraveyard(target, player)`; golden hash unchanged
- [x] `st-symbiosis` (Roots of Brokilon, Nature's Gift, 26 · 17 · 161/165): the pool holds all 40 Predefined decks
- [x] Interpretations: rules.md items 511–577
- [ ] Known: the per-card infusion mask is full (the next infusion widens it to `long`, a new golden hash); the gaps listed in ADR 0115

**Expansion slice 3d: Master Mirror and Price of Power** ([ADR 0114](adr/0114-expansion-slice-3d-master-mirror-and-price-of-power.md))
- [x] Six set classes (66 cards), 14 tokens; none deferred
- [x] Engine: `rowEffectBonus`, `Status.RUPTURE` (inspect text, cue), `Reaction.HEALED`, `Effect.RowEffectHit` with `ROW_EFFECT_DAMAGED` and `triggerRowEffect`, `summonedFrom`; fix: a Doomed created special is banished; golden hash unchanged
- [x] Interpretations: rules.md items 447–510
- [ ] Known: two forms of "Choose one" (Red Riders plays a token special, Shaping Nature runs inline); Eredin's bonus unknown to the AI's row-effect estimate; Cataclysm hits unreported; `LoadingScreenTest` timing-sensitive under load
- [x] Slice 3e: Uroboros, Cursed Toad, the last tokens, `st-symbiosis` (ADR 0115)

**Expansion slice 3c: Way of the Witcher, Iron Judgment, Merchants of Ofir** ([ADR 0113](adr/0113-expansion-slice-3c-witchers-iron-judgment-ofir.md))
- [x] Slice 3's remaining sets in three batches: 3c (this), 3d Master Mirror and Price of Power, 3e Uroboros, Cursed Toad and `st-symbiosis`
- [x] Nine set classes (86 cards), tokens Rat, Crow, the Gigascorpion Decoctions, Saber-Tooth Tiger: Stealth; none deferred; Radeyah's stratagems for five factions
- [x] Engine: `Reaction.ARMOR_LOST`, `CardScript.blocksBoosts`, `long` reaction masks in `ScriptTable`; golden hash unchanged
- [x] Interpretations: rules.md items 376–446
- [ ] Known gap: Hybrid's "a unit was destroyed this turn" is kept by scripts (no engine record per turn)
- [x] Slice 3d: Master Mirror and Price of Power (ADR 0114)

**Expansion slice 3b: Crimson Curse and Thronebreaker, six archetype decks** ([ADR 0112](adr/0112-expansion-slice-3b-crimson-curse-and-thronebreaker.md))
- [x] `MonstersCrimsonCurseCards` (14), `MonstersThronebreakerCards` (2), `SkelligeCrimsonCurseCards` (14), `SkelligeThronebreakerCards` (2), `ScoiataelCrimsonCurseCards` (13), `ScoiataelThronebreakerCards` (3), the six leaders, six tokens; none deferred
- [x] Engine: `Reaction.BLEEDING_APPLIED`, `CardScript.bleedsInstead()`, `Effect.MoveInRow` (`UNIT_MOVED` needs another row or side); golden hash unchanged
- [x] Decks: `mo-vampires`, `mo-relicts`, `sk-selfwound`, `sk-fury`, `st-elves`, `st-harmony`; the pool has 39 decks (only `st-symbiosis` missing)
- [x] Interpretations: rules.md items 333–375
- [x] Slice 3c: Way of the Witcher, Iron Judgment, Merchants of Ofir (ADR 0113); the rest in 3d and 3e

**Expansion slice 3a: Ambush, Veteran, Blood Moon; the base sets complete** ([ADR 0111](adr/0111-expansion-slice-3a-ambush-veteran-blood-moon.md))
- [x] Slice 3 planned in sub-slices: 3a the deferred base set cards; 3b Thronebreaker and Crimson Curse with six archetype leaders; 3c… the later sets
- [x] Engine: `GameState.faceDown` (in the hash: golden `e1c5b1353a3eeec5`), `CardScript.ambush()`, `Availability.SPRING`, `Flip`/`ctx.flip`, events `FacedDown` and `CardFlipped`, reactions `CARD_FLIPPED` and `EXCESS_DAMAGE`, `RowEffect.BLOOD_MOON`
- [x] Host: the Tracker and Redactor hide face-down cards from the other player, `Snapshot.Seen.faceDown`; AI: the Determinizer deals face-down identities among the opponent's hidden Ambush cards
- [x] App and render: face-down cards show their backs, the log's face-down lines, `Weather.BLOOD_MOON` with its ground in `board.frag`; the cue map's Blood Moon cues
- [x] `MonstersBloodMoonCards` (Dettlaff), `SkelligeVeteranCards` (4), `ScoiataelAmbushCards` (9): every base set card of the five factions is scripted; White Frost fixed for a unit gone before its reaction
- [x] `st-traps` (Hidden Snares, Precision Strike, 27 · 19 · 156/164); the pool has 33 decks
- [x] Interpretations: rules.md items 320–332
- [x] Slice 3b: Thronebreaker and Crimson Curse, `mo-vampires`, `mo-relicts`, `sk-selfwound`, `sk-fury`, `st-elves`, `st-harmony` (ADR 0112)

**Expansion slice 2: the base sets and thirteen archetype decks** ([ADR 0110](adr/0110-expansion-slice-2-base-sets-and-archetype-decks.md))
- [x] `MonstersBaseSetCards` (49), `MonstersLeaderCards`, `SkelligeBaseSetCards` (47), `SkelligeLeaderCards`, `SkelligeTokenCards`, `ScoiataelBaseSetCards` (42), `ScoiataelLeaderCards`, the tokens; the keyword helpers grown (Predator, Might, Drain, Clash, Symbiosis, Harmony)
- [x] Engine: `GameState.basePower` with `ChangeBasePower`/`increaseBasePower` (in the hash: golden `0d231cbdd6e7afe5`), a Deathwish's neighbours (`Fire.memo`, `neighboursAtDeath`), `ROW_EFFECT_APPLIED`, `CARD_DISCARDED`, `createInGraveyard`, the leader's `GAME_START`, `Infusions.THRIVE`; rule change: a Doomed unit's Deathwish fires
- [x] 13 archetype decks: `mo-thrive`, `mo-swarm`, `mo-wildhunt`, `mo-deathwish`, `mo-carapace`, `sk-warriors`, `sk-pirates`, `sk-alchemy`, `sk-rain`, `sk-graveyard`, `st-dwarves`, `st-handbuff`, `st-movement`; the pool has 32 decks
- [x] Interpretations: rules.md items 290–319
- [x] Deferred: Dettlaff (Blood Moon), Veteran (An Craite Greatsword, King Bran, Eist, Draig Bon-Dhu), Ambush (the Traps, Iorveth, Iorveth's Gambit, Eldain, Elven Scout): slice 3a (ADR 0111); the eight decks whose leaders or units are in later sets: `st-traps` in 3a, the others in 3b and later
- [x] Slice 3 started: 3a (ADR 0111)

**Expansion slice 1: starter decks for Monsters, Skellige and Scoia'tael** ([ADR 0109](adr/0109-expansion-plan-and-slice-1-three-starter-decks.md))
- [x] The expansion planned in five slices: the starters; the base sets and the archetype decks; the expansion sets by keyword; the 33 Characters and the Masters; the boards and effects
- [x] `cards.script.monsters.MonstersStarterCards` (21) and `MonstersKeywords` (Thrive, Consume, Dominance), the Harpy token; `cards.script.skellige.SkelligeStarterCards` (20) and `SkelligeKeywords` (damaged, Bloodthirst, Berserk); `cards.script.scoiatael.ScoiataelStarterCards` (20) and `ScoiataelTokenCards` (Elven Deadeye)
- [x] Engine: `triggerDeathwish`, `Reaction.UNIT_MOVED`, `DamageRandom` ignoring armor with `splitDamageIgnoringArmor` and `splitDamageOnRow`, the zone a unit was played from (`playedFrom`, in the hash: golden `fa21a8a82d9d08c5`)
- [x] `StarterDecks.MONSTERS`, `SKELLIGE`, `SCOIATAEL`: Hungry Hollow (Carapace, 136/165), Raiders of An Craite (Reckless Flurry, 135/166), Elven Vanguard (Guerilla Tactics, 128/165); `mo-starter`, `sk-starter`, `st-starter` in the pool; free play offers five factions
- [x] `DeckSet.STARTERS` (`--decks starters`): the five starters pairwise, rotating with the seed
- [x] Interpretations: rules.md items 268–289
- [x] Tests: the three `…StarterCardsTest`, `MonstersKeywordsTest`, `SkelligeKeywordsTest`, `ScoiataelTokenCardsTest`, `TriggerDeathwishTest`, `MoveReactionTest`, `PlayedFromAndSplitDamageTest`, `StarterDecksTest`, `ScriptRegistryTest`, `DeckPoolTest`, `DecksPlayTest`, `BatchRunnerTest`
- [x] Slice 2: the rest of the base sets and the archetype decks (ADR 0110)

**M10 slice 4: calibration** ([ADR 0107](adr/0107-m10-slice-4-calibration.md))
- [x] `Budget.slip` and `Budget.blunder` (a random action, the action valued least); Character files read both; `CharacterProfile.withBudget`
- [x] `sim.calibrate`: `RoundRobin`, `Tally`, `EloFit`, `Bands`, `Ladder` (rungs with their Elo), `Tuner` (moves by the rungs' Elo, starts by Tier), `Checkpoint` and `tune … resume`, `BudgetSpec`, `NeutralProfile`, `Probe`, `BudgetFiles`; commands `tune`, `measure`, `decks`, `all`, `probe`, `ladder`, `apply`
- [x] `roster.calibration.Calibration` (reads `calibration.json`) and `M10ExitTest` (fails until the file exists)
- [x] Measured: the deck spread (1232–1751); the old tuning held by the floor, not the ceiling; the ladder chain for rungs 0–20 (about 1,400 Elo below the plain search); depth 3 +122 over depth 2 at the top, 4,000 iterations +48, the round's end +62
- [x] Tests: `BudgetTest`, `SearchAgentTest`, `CharacterFileTest`, `BandsTest`, `EloFitTest`, `RoundRobinTest`, `BudgetSpecTest`, `CheckpointTest`, `ProbeTest`, `TunerTest`, `BudgetFilesTest`, `CalibrationTest`
- [ ] Deck lists rebalanced to about 1400–1600 (a first attempt stopped before changing a list)
- [ ] The ladder: rungs 20–24 measured, depth 3 at the top, the measured Elos in `Ladder`
- [x] The first calibration (2026-10-09, owner's machine, 16 cores, 8 h 15 min): decks 1215–2008; 54 of 56 Characters in their bands; 120 broken games left out (ADR 0147); the run kept in `docs/calibration/2026-10-09`
- [x] Installed: the 56 tuned Budgets and `calibration.json` in the roster's resources; `M10ExitTest`'s decks half runs and passes
- [x] The second calibration (2026-10-10, 8 h 16 min, 0 broken games): all 56 Characters in their bands (otto-bamber T2 1283, vetala T3 1451), six Budgets changed; decks as before (1215–2008); kept in `docs/calibration/2026-10-10`
- [x] Installed: the six changed Character files and `calibration.json`; `M10ExitTest.everyCharacterSitsInItsTiersBand` enabled and passing; `InstalledCalibrationTest` (each Character measured at the Budget its file holds); ADR 0107 accepted
- [x] The third calibration (2026-10-11, 10 h 5 min, 0 broken games), the first under ADR 0171's levers: 44 of 56 in their bands; at the weakest rung jonas, liam-de-coronata, bernard-tulle, dodger (T1) and otto-bamber (T2) above, at the strongest hjort, raymond-maarloeve, count-tybalt, longlocks, chireadan (T4) below; finneas (T2) and cedric (T3) at an edge; decks as before; kept in `docs/calibration/2026-10-11`
- [x] Installed: 46 Character files and `calibration.json`; `everyCharacterSitsInItsTiersBand` disabled naming the twelve; zyvik's 1213 and raymond-maarloeve's 1545 in the tests; `M12ExitTest`'s scenario 3 walks 40 seeds
- [x] The ten at the Ladder's ends (ADR 0203): six Characters on other decks of their faction, two rungs above the top (rung 27 still the tuning's start); the third run's 16 h explained (ADR 0171's searched decisions; its bundle before ADR 0174–0176)
- [x] The fourth calibration (2026-10-12, 17 h 22 min, 0 broken games): 48 of 56 in their bands. Five of ADR 0203's six moved Characters are in (raymond-maarloeve 1777, hjort 1755, bernard-tulle 935, dodger 983, chireadan 1700), and otto-bamber is at 1303. At the strongest rung longlocks, count-tybalt, josta and patricia-vegelbud (T4) are below their band; the two new rungs bought about +45–65. Near an edge: liam-de-coronata (T1), zyvik and fergus-graem (T2), from the final's drift from the tuning (spread 21). Decks 1175–2019, played once at 40 a pair; kept in `docs/calibration/2026-10-12`
- [x] Installed: 53 Character files and `calibration.json`; `everyCharacterSitsInItsTiersBand` disabled naming the eight; zyvik's 1314 and Blue Stripes' 1751 in the tests; `M12ExitTest`'s `SCENARIO_3_FROM` 13,858,155; `StartingAllowanceTest` and `CardCollectionTest` follow the new card ratings
- [x] The eight outsiders (ADR 0206): the tuning aims 40 inside each band (`Bands.MARGIN`, `offAim`; `Brackets` and the stop by the aim; the table's `edge`; at most 10 rounds); two rungs slip two turns ahead between rungs 24 and 25 (32 rungs, `Ladder.START` 29); count-tybalt `ng-knights`, patricia-vegelbud `ng-control` (her rule names Tactical Decision), longlocks `mo-vampires`, josta `sk-selfwound`; game-flow v0.5.3
- [ ] The fifth run (Next)

**M10 slice 3: pondering and difficulty** ([ADR 0106](adr/0106-m10-slice-3-pondering-and-difficulty.md))
- [x] `ai.tree.Recall` (none, tree, ponder); `TreeSearch.Tree`, `search(…, tree)`, `advance`, `ponder`
- [x] `Agent.watches/observed/ponder`; `SearchAgent` keeps and steps its tree, ponders up to 4 Budgets
- [x] `MatchHost`: watching agents hear every action; `pondering()` while a player is to act (`Pondering`)
- [x] `MatchSession`: pondering on a virtual thread while the human is prompted, stopped before their action; the game's Characters ponder
- [x] `Difficulty.iterations()` and words; `Settings.difficulty` in the Record and under Settings → Gameplay; the match's effort and Score's `D`
- [x] Tests: `RecallTest`, `SearchAgentTest`, `MatchHostTest`, `MatchSessionTest`, `FlowScreenTest`, `RecordSettingsStoreTest`, `RandomGameTest`, `ScoreTest`
- [ ] The calibration counts neither recall nor pondering (slice 4 calibrates at Normal without them)

**M10 slice 2b: card classes, the remaining rules, and Plans** ([ADR 0105](adr/0105-m10-slice-2b-card-classes-rules-and-plans.md))
- [x] `ai.card`: `CardClass`, `CardClasses`; `roster.card.CardClassifier` from the English ability texts
- [x] `Weights.answer` and `Values.answers` (removal kept in hand); `RoundPlan` and `Plan.roundPlan()` in the `Evaluator`
- [x] Signature rules: `AnswerEngines`, `LockFirstEngine`, `BoostGraceFirst`, `ProtectFirst`, `DrawFirst`, `KeepAnswer`, `Riposte`; `SignatureRule.knowing(classes)`
- [x] `ai.tree.Conduct`: worst case (Barnabas), safe pass (Raymond), tilt (Zyvik); `TreeSearch.pick`, a node's worst value and rounds won
- [x] Flaw rules: `ProtectLowest`, `WaitForTarget`, `Grudge` (the Dossier's `engine-list`); `Flaw.rule` and `tilt`
- [x] `Persona` and `SearchAgent.Settings` with classes, plan and conduct; `CharacterProfile.persona(known, classes)`
- [x] Tests: `ClassRuleTest`, `ConductTest`, `EvaluatorTest`, `ValuesTest`, `SearchAgentTest`, `CardClassifierTest`, `RosterTest`, `CharactersPlayTest`
- [ ] Dossier keys the search does not read yet (`pass-point`, `bleed-rate`, `row-preference`, `mulligan-pattern`); Barnabas's Modern Flaw (M12)

**M10 slice 2a: beliefs** ([ADR 0104](adr/0104-m10-slice-2a-beliefs.md))
- [x] `ai.belief`: `Archetype`, `Knowledge`, `Source`, `Belief` (faction, archetype by leader and cards seen, remembered list, exact; counting; off-list share), `Dealer`, `BeliefFlaw` (no counting, paranoid, consistent)
- [x] `Determinizer.sample(…, dealer)`: the opponent's hidden cards dealt from the belief at their own power; `TreeSearch`, `SearchAgent.Settings` and `Persona` carry a belief, exact by default
- [x] `:roster`: `StrengthTier.source()`/`counting()`, `Flaw.belief`, `DeckPool.knowledge`/`archetype`, `CharacterProfile.belief` (the Dossier's list for those who remember lists); Stjepan, Shakeslock and Raymond's Flaws
- [x] Tests: `BeliefTest`, `DealerTest`, `DeterminizerTest`, `RosterTest`, `CharacterFileTest`
- [ ] Known-but-hidden cards (returned to the hand, revealed) for the belief; Barnabas's Modern Flaw (M12)

**M10 slice 1: the search** ([ADR 0103](adr/0103-m10-plan-and-slice-1-the-search.md))
- [x] M10 planned in five slices: the search; beliefs and the remaining Profile; thinking in the game (pondering, difficulty); calibration; using the calibration
- [x] `ai.tree`: `TreeSearch` (a sample per iteration, `ActionKey` edges with availability counts, game-flow's selection rule with the Habit prior, a horizon after `depth` opponent turns or at the round's end, `Playout`, `σ` noise, the most visited root action, `risk` on the spread), `Budget(iterations, noise, prior, depth, timeCap)`
- [x] `ai.habit`: `Habit`, `Lean`, `Move`, `CardTest`, `Prior` (`H(a)` in `0..1`)
- [x] `SearchAgent` and `Tier.SEARCH` (tier 2); `Contender.SEARCH`; free play's third AI button
- [x] `Persona` with the deck's prior and a Budget: the search with the Values, masks, rules and risk; tier 1 without one
- [x] `:roster`: the 16 decks' Habits as leans (`HabitFile`), `StrengthTier.budget()`, `CharacterProfile.budget` (a file's `budget` over the Tier's), the game's agent with effort and clock
- [x] `app`: `Opponent.OfCharacter.effort` and `thinking`, the time cap by the system clock, `--think=<factor>`
- [x] Engine: `ScriptTable.reactsIn`/`heardIn` and an `EnumSet` of infusion zones; the batches unchanged
- [x] Measured: 4,000 iterations no better than 800 at depth 1; depth 2 +124 Elo at 800; the search 118–75–7 against tier 1 over 200 roster matches
- [x] Tests: `PriorTest`, `CardTestTest`, `BudgetTest`, `ActionKeyTest`, `TreeSearchTest`, `SearchAgentTest`, `PersonaTest`, `TierTest`, `ScriptTableTest`, `HabitFileTest`, `DeckFileTest`, `DeckPoolTest`, `CharacterFileTest`, `CharactersPlayTest`, `ContenderTest`, `MatchConfigTest`, `GameOptionsTest`
- [ ] Tree reuse between decisions of a turn, pondering (slice 3)

**M9 slice 5: saves, and M9 done** ([ADR 0102](adr/0102-m9-slice-5-saves-and-m9-done.md))
- [x] `MatchHost.Builder.resume`: a saved match's actions played after the opening, nobody asked; `MatchSession` resumes and opens on its table
- [x] `profile.save.SavedGame` and the file's `save` (`SaveCodec`), one at a time; a conceded match is never saved
- [x] Save and exit in the pause menu (`MatchMenu.Actions.save`, `MatchScreen.save`); `RandomGamePlay` keeps the roll being played
- [x] Load's Saves tab: Resume (once, checked against the roster and the rules; back to Load) and Delete; a save that no longer goes on is dropped with its reason
- [x] M9's exit criterion: `M9ExitTest` (24 Characters booked, Dossiers kept, a match saved halfway resumed at its hash and booked)
- [x] Tests: `MatchHostTest`, `ProfileCodecTest`, `SaveAndExitTest`, `FlowScreenTest`, `M9ExitTest`
- [x] Runs' saves (M11, ADR 0168); a replay played back on the table (`ReplayAgent`, ADR 0179)
- [ ] The replay viewer on the Records tab (M14)

**M9 slice 4: the Classic Random game** ([ADR 0101](adr/0101-m9-slice-4-the-classic-random-game.md))
- [x] `profile.random`: `RandomFilters`, `Roll`, `Roller` (a Tier of the band or the Tier filter, the faction filter, the last two opponents out, fallbacks); `Record.recent`
- [x] `app.random`: `RandomGameSetup`, `RandomGameView` (Classic, rating, filters, the opponent with its rules and Flaws, the deck by faction and name, Reroll, Play), `RandomGameStart`, `RandomGameRun` (again rolls anew), `RandomGameBooking`
- [x] New game → Random game; `MatchStart.random`; the Character seated with its Dossier (`Opponent.of(character, dossier)`); leaving goes back to the page the match started from
- [x] `MatchController.onEnd`: booked once at the end; `MatchResult.notes` under the result's rounds
- [x] Tests: `RollerTest`, `ProfileCodecTest`, `RandomGameTest`, `MatchControllerTest`, `MatchScreenTest`, `FlowScreenTest`, `RandomGameMatchTest`; the page looked at offscreen in both languages at both sizes
- [x] Modern's Random game (M12, ADR 0182)
- [x] The Rating against calibrated Elos (M10, ADR 0165)

**M9 slice 3: Score and the Record** ([ADR 0100](adr/0100-m9-slice-3-score-and-the-record.md))
- [x] `profile.record`: `Record`, `Ladders`, `Standing`, `Rating` (900, K 32, bands), `Score` (game-flow 4.1), `Result`, `Difficulty`, `Mode`, `MatchReport`, `Booking`
- [x] `Profile.record`; the profile file at schema 2 (`RecordCodec`), schema 1 read with an empty Record; `ProfileStore.update` (read, change, keep), used by `FlowController`
- [x] `roster.dossier`: `MatchReader` (a finished match's replay read from one side), `Observation`, `MatchRead`, `Dossier` (tallies by Memory key), `Tally`, `DossierCodec`; `MemoryKey` moved here
- [x] `StrengthTier`: Score's `T`, the Elo bands, `placeholderElo`, `ofRating`; `CharacterProfile.persona(dossier)`: Renuald's threshold from `max-burst`
- [x] Settings in the Record: `SettingsCodec`, `RecordSettingsStore` (import once from the Java preferences, never write an unreadable profile, `--autoplay` keeps nothing)
- [x] Load's Records tab: ladders with Rating and band, Classic per faction, Dossiers with Forget; the Memory keys' words in English and Russian
- [x] Tests: `DossierTest`, `MatchReaderTest`, `RosterTest`, `ScoreTest`, `RatingTest`, `BookingTest`, `ProfileCodecTest`, `FileProfileStoreTest`, `RecordSettingsStoreTest`, `SettingsStoreTest`, `FlowControllerTest`, `FlowScreenTest`, `TextsTest`; a real run imported the settings into a throwaway profile
- [ ] Booking a match: slice 4's Random game; `answer-kept` and `trap-triggers` (M10, M14); the global Dossier reset with the Gameplay settings; calibrated Elos (M10)

**M9 slice 2: the Characters and the Character Seat** ([ADR 0099](adr/0099-m9-slice-2-the-characters-and-the-character-seat.md))
- [x] `ai.eval.Weights`: `tempo`, `hazard`, `hold` (defaults keep tier 1); `Evaluator` reads them
- [x] `ai.policy.ActionFilter` (never empty; `then`, `all`); `LookaheadAgent.Settings.filter`, kept by the agent and by `TurnSearch` at every own decision; `ai.agent.AgentFactory` (`Tier` is one)
- [x] `ai.character`: `Values` (→ `Weights`, `PassPolicy`), `Mask`, `Persona`; `ai.character.rule`: 14 `SignatureRule` records
- [x] `roster.character`: `CharacterProfile`, `Signature`, `Flaw`, `Localized`, `StrengthTier`, `Origin`, `MemoryKey`, `CharacterFile`, `Roster`; the 24 files and `roster.json`, English and Russian
- [x] On tier 1: 16 of 25 Signature rules, 3 Flaws as masks (Aldert `cards`, Thirteen `engine`, Tobias `hazard`); the rest kept as text for M10
- [x] Free play: the Opponent row's ◀ Character ▶ stepper seats a Character with its deck, a line says who; `app.match.Opponent` in `MatchConfig` and `MatchStart`; `DeckChoice.poolId`
- [x] A strength probe (16 matches each against tier 1, paired with a neutral Persona): Characters 43 %, neutral 46 %; the deck decides most of it; Tiers wait for M10's calibration
- [x] Tests: `SignatureRuleTest`, `ValuesTest`, `PersonaTest`, `ActionFilterTest`, `EvaluatorTest`, `TurnSearchTest`, `LookaheadAgentTest`, `RosterTest`, `CharacterFileTest`, `CharactersPlayTest` (48 hosted matches, no rule broken), `FlowScreenTest`, `FlowControllerTest`, `MatchConfigTest`, `MatchSessionTest`
- [x] The nine Signature rules and the Flaws tier 1 could not express: played since ADR 0104 and ADR 0105
- [ ] Free play's wrapped deck rows overrun by ~10 px at 1280 × 720 (since ADR 0098)

**M9 slice 1: the deck pool** ([ADR 0098](adr/0098-m9-plan-and-slice-1-the-deck-pool.md))
- [x] M9 planned in five slices: the deck pool; the Characters and the Character Seat; Score and the Record; the Classic Random game; saves
- [x] `:roster`, `roster.deck`: `PredefinedDeck`, `Plan`, `DeckFile`, `DeckPool` (index and one JSON file per deck, read once)
- [x] The 16 decks: the starters (their frozen lists) and 14 archetype decks along game-flow's leader abilities, Plans and Habits, named in English and Russian
- [x] Free play offers the pool by faction, then a player's decks; `DeckChoice.Origin.PREDEFINED`
- [x] `:sim` deck set `roster` (the pair rotates with the seed): 2,000 random and 200 lookahead matches without failure
- [x] Tests: `DeckPoolTest` (game-flow's table, every deck legal, names against the dump), `DeckFileTest`, `DecksPlayTest` (128 matches on the host), `FlowControllerTest`, `FlowScreenTest`, `TextsTest`

**M8 slice 5: the Settings screen, and M8 done** ([ADR 0097](adr/0097-m8-slice-5-settings-and-m8-done.md))
- [x] `app.settings`: `AnimationSpeed`, `DisplayMode`, `AudioBus`, `AudioLevels`; `Settings` with speed, display, quality tier and audio; `PreferencesStore` keeps them all
- [x] `SettingsView`: Gameplay (language, speed), Video (display at once, board detail, card faces, animated cards), Audio (four volumes, mute; no sound yet), side by side on a wider panel
- [x] `GameOptions`: `--speed`, `--quality`, `--msaa` over the stored values (`speed(settings)`, `quality(settings)`); the stored display mode applied at start, F11 kept in step
- [x] M8's exit criterion checked (ADR 0097); Save and exit moved to M9 (the plan says so)
- [x] Tests: `SettingValuesTest`, `SettingsStoreTest`, `GameOptionsTest`, `FlowScreenTest`; the page looked at in both languages at 1600 × 900 and 1280 × 720
- [ ] The pause menu's Settings entry opening this page (with the Record, M9); difficulty, think-time cap, Dossier reset and the other Gameplay items with their milestones

**M8 slice 4: the flow and the new main menu** ([ADR 0096](adr/0096-m8-slice-4-the-flow-and-the-new-main-menu.md))
- [x] `app.flow`: `Flow` (the screen map, `Flow.up` for Esc and the cross), `FlowController`, `FlowScreen`; `home` moved with its history
- [x] Main menu: New game, Load, Settings, Exit; New game: Random game, Tournament, Multiplayer "not yet", Free play; Load: Saves and Records empty; Settings: the language
- [x] Free play as before (decks, AI, seed, its decks and the builder); leaving a match goes back to it
- [x] Gone: the starter choice, the deck list, Play, the Collection browser, `DeckKind`, 24 texts and their CSS
- [x] `Profile.empty()`, an optional starter (the file omits it); a first run writes nothing until a deck is kept; an M7 profile keeps everything and free play offers its decks
- [x] Preloading: free play's first two decks
- [x] Tests: `FlowControllerTest`, `FlowScreenTest`, `ProfileTest`, `ProfileCodecTest`, `PreloadPlanTest`; a real run of the menu with a throwaway profile, New game and Load looked at offscreen

**M8 slice 3: replay format 2, Concede and the pause menu** ([ADR 0095](adr/0095-m8-slice-3-replay-format-2-and-concede.md))
- [x] `Engine.concede(state, player)`: the match over at once, the other player wins, the round wins kept; `Conceded` event; not an `Action`
- [x] `Replay` with the ruleset and a concession; `ReplayRecorder.concede`; `ReplayRunner(engine, catalog)` under the replay's own rules
- [x] `gwent-replay 2`: a `rules` line (17 numbers by name and the variants) and a `concede <player>` line; version 1 reads as the standard rules
- [x] `MatchHost.concede(seat)` from any Seat; `MatchSession.concede()`, `MatchController.concede()`
- [x] The pause menu: Resume, Concede asked once more ("It counts as a defeat"), the settings under a heading; the log says who conceded (English, Russian)
- [ ] Save and exit: with the Record and Load (M9)
- [x] Tests: `ConcedeTest`, `ReplayFormatTest`, `MatchHostTest`, `MatchMenuTest`, `MatchControllerTest`, `MatchSessionTest`, `MatchScreenTest`

**M8 slice 2: the match screen plays from its Seat's View** ([ADR 0094](adr/0094-m8-slice-2-the-match-screen-on-its-view.md))
- [x] `host.view.Snapshot` in every `View`: phase, round, turn, result, both players' piles and numbers, every card the viewer may know of by alias (hidden ones only placed), row effects, the open `Question`; reading methods as `GameState`'s; `Snapshot.of(state, viewer)` for tests
- [x] The redactor serves only the viewers someone takes Views for (a player's Seat, a watcher)
- [x] `MatchHost.deliberation()` and `decide(...)`: a Character's search on any thread, a stale answer rejected
- [x] `MatchSession` over a `MatchHost`: the human a player at the first Seat with the host's prompt, the AI a Character, the stand-in a Character, view aliases from `SecureRandom`; `snapshot()`, `answer(revision, action)`; `state()` gone
- [x] Projection, status, board input, picker, browser, inspect view, log, history strip and presenter read the snapshot; the presenter's exits from the events; the faces made ahead from the human's own deck and what they see
- [x] Renames: `ClickMeaning`, `TableSide` (not `Side`: `render.sign.Side` sits next to it)
- [x] Tests: `ViewsOnlyTest` (no app class names the rules' state), `SnapshotTest`, `MatchHostTest` (deliberation, a snapshot per Seat), `MatchSessionTest` (the human sees only their Seat), the leak test over snapshots; the projection tests on states set up by hand
- [x] A real `--autoplay` run, captured: the match as before

**M8 slice 1: the Match Host, Seats, Intents and Views** ([ADR 0093](adr/0093-m8-plan-and-slice-1-the-match-host.md))
- [x] M8 planned in five slices: the host; the match screen on its View; replay format 2, Concede and the pause menu; the Flow controller and the new main menu; the Settings screen
- [x] `:host`, `host.seat`: `Seat`, sealed `Occupant` (`CharacterOccupant(Agent)` run by the host, `PlayerOccupant` that sees Views and answers a `Prompt` now or later), `RandomPlayer` (`RandomAgent.pick`)
- [x] `host.match`: `Intent(Seat, Action)` in aliases, `Verdict` (`Applied`, `Rejected`), `MatchHost` (builder: seats, watchers per `Viewer`, view seed, `Audit`, `verifyViews`; `submit`, `step`, `run`, replay), one thread
- [x] `host.view`: `View`, `Fact` (`Happened`, `Identified`), `Viewer`; `Redactor`, the one redaction point (exhaustive over `Event`), `Aliases` (random, renewed when a card goes into a deck or its deck is shuffled), `Tracker` (place, holder, card, revealed, from the events; `verify` against the state)
- [x] Hidden from the other viewers: drawn, created and transformed card ids, numbers, statuses and triggers of hidden cards, deck positions, choice options they cannot see, Create offers
- [x] `CardCreated` carries its zone (hand, deck, banished); the console's narrator reads it
- [x] `:sim`: every batch match on a `MatchHost` with invariants as its audit and `verifyViews`; `Contender` (`random`, `lookahead`, `view`); the same summary as before through the host (3,000 lookahead vs. random, seed 2026); all 21 deck sets with a View-played Seat, 1,000 matches each, no failures
- [x] Tests: `ViewLeakTest` (M8's exit test: a Seat's and a spectator's Views are the same whatever the other Seat hides; it fails if drawn cards are shown), `MatchHostTest`, `RedactorTest`, `AliasesTest`, `ContenderTest`, `BatchRunnerTest` (players from Views), `RandomAgentTest`
- [x] A View snapshot for a screen's start (slice 2, ADR 0094); a reconnect's since M13 slice 2 (ADR 0198)

**The cards made ahead, behind a loading screen** ([ADR 0092](adr/0092-cards-made-ahead-behind-a-loading-screen.md))
- [x] Measured: 40 ms a face (17 decode, 11 scale), all on one thread; `FaceComposer` stateless, parallel output byte-identical
- [x] `FaceCache`: a pool of cores − 1 workers; `load` futures (a face made once); the latest 128 portraits kept (`loadPortrait`)
- [x] `app.loading`: `PreloadPlan` (sheets, backs, the menu's decks or both starters, the collection's portraits), `Preload`, `LoadingScreen` (a turning gold arc, a bar, the count; a 20 s limit)
- [x] Real run: 46 faces and 40 portraits in 1.6 s (about 5 s one by one before)
- [ ] A disk cache of the scaled art; the atlas off the UI thread

**Hold Space to pass** ([ADR 0091](adr/0091-hold-space-to-pass.md))
- [x] `SceneInput` focusable, Space down and up in its capture phase (`ScenePointer.key`, `focusWithin`); `MatchScreen` keeps the focus on its root
- [x] `app.match.hold.PassHold` (1 s), `PassRing` (a gold arc filling over a dark disc); Space no longer an accelerator
- [x] Tests: `PassHoldTest`; `MatchScreenTest` (a tap does not pass, half a second let go does not, a second over a focused button does)

**The opponent's hand over the rail** ([ADR 0090](adr/0090-the-opponents-hand-over-the-rail.md))
- [x] `BoardLayout.FRAME_RAIL_TOP`, `OPPONENT_HAND_Y` (over the rail), `OPPONENT_HAND_Z` −2.80 so it stays in view
- [x] `BoardLayoutTest`: a full opponent hand lies over the rail and on the screen (fails without the fix); a GPU capture checked

**A brighter mark** ([ADR 0089](adr/0089-a-brighter-mark.md))
- [x] `card.frag`: `GLOW_MARK` 1.6 → 2.2 (1.2 past the bloom's threshold); GPU test asks the glow to show and stay narrow

**A cross closes a panel** ([ADR 0088](adr/0088-close-crosses-on-panels.md))
- [x] `app.panel.CloseCross` (`×`, `panel-close` in `gwent.css`): the match menu, the graveyard browser and the inspect view (replacing their Close buttons), the deck list, a new deck's leader choice, free play and the collection (as Back)
- [x] Not on the picker, the result, the builder (Cancel loses changes) or the main menu
- [x] The match's widget tests run on the game's own cascade (`GwentStyle.stylesheets()`)
- [x] GB-023 filed: absolute children placed against the content box, not the padding box
- [x] Tests: `MatchScreenTest` (each cross in its panel's upper right corner, closing it), `HomeScreenTest`

**Keyboard controls** ([ADR 0087](adr/0087-keyboard-controls.md))
- [x] `app.keys`: `Control` (Esc, Enter, Space, L, H, G, Shift+G), `KeyHandler`, `KeyBindings` (one binding per key and window, the screens' handlers newest first)
- [x] Match: Esc closes the menu, the inspect view, the browser, puts back a picked-up card, else opens the menu; Enter Done/End turn/new match; Space pass; L leader; H picker; G/Shift+G graveyards; the hint lists them (en, ru)
- [x] Menus: Esc goes back a page or out of renaming; not out of the builder or the main menu
- [x] GB-022 filed: accelerators fire on auto-repeat
- [x] Tests: `KeyBindingsTest`, `MatchScreenTest` (two through `session.key`), `HomeScreenTest`

**Game flow adopted, milestones replanned** ([ADR 0086](adr/0086-game-flow-adopted-milestones-replanned.md))
- [x] game-flow.md analysed against the code: the inventory, the naming clashes, five problems in the doc
- [x] Plan v1.0 (scope with multiplayer, modules `:host`/`:roster`/`:tournament`/`:net`, M8–M14), design system v0.7, game-flow v0.5.1 (Masters after four factions, the Rating, scenario 3, Free play), README, rules.md's planned rule changes

**Picking never moves the cards** ([ADR 0085](adr/0085-picking-never-moves-the-cards.md))
- [x] Found: `pick` stepped the springs while the hover was cleared for the move (ADR 0084); with several mouse moves a frame most of the time went towards the unzoomed card
- [x] `BoardScene.live(now, step)`: the frame's `instances()` and `anchors()` step, `pick` only reads
- [x] `MatchScreenTest.aZoomedHandCardStaysStillWhileAFastPointerMovesOnIt` (8 moves a frame, fails without the fix) and `BoardSceneTest.pickingBetweenFramesLeavesTheCardsWhereTheyAre`; the ADR 0084 test draws its frames through the scene

**The hover survives the clear at the start of every move** ([ADR 0084](adr/0084-hover-survives-the-capture-phase-clear.md))
- [x] Found through the whole screen: `SceneInput`'s capture phase calls `left()` before `moved()`, so `pick` ran with nothing hovered
- [x] `BoardScene.pick(…, kept)`; `MatchScreen` and `BoardView` keep the card hovered before the clear
- [x] `MatchScreenTest.aHoveredHandCardStaysZoomedWhileThePointerMovesOnIt` through the router (fails without the fix at step 19)

**The hovered card keeps the hover** ([ADR 0083](adr/0083-the-hovered-card-keeps-the-hover.md))
- [x] `BoardScene.pick`: the hovered hand card first, as drawn or by its own slot; then the hand's slots; then what is drawn
- [x] Test reproducing the hand-off at the zoomed card's edge (fails without the fix)

**Exit, a smaller zoom, a thinner mark** ([ADR 0082](adr/0082-exit-smaller-zoom-thinner-mark.md))
- [x] Exit: `GwentApp.exit()` closes the window (`host.window().close()`); `HomeScreen.EXIT` under the languages, `MatchMenu.EXIT` beside Main menu; `MENU_EXIT` in English and Russian
- [x] `HAND_ZOOM` 2.0 → 1.0 (about 23% of the screen's height), `HAND_ZOOM_RISE` 0.55 → 0.3, `HAND_SPREAD` 0.5 → 0.25; hand-hover golden updated
- [x] `MARK_BAND` 0.012, `MARK_SOFT` 0.007
- [x] Tests: Exit in both menus, the zoom's screen size; a capture of the main menu with Exit

**Fullscreen, and a thin mark** ([ADR 0081](adr/0081-fullscreen-and-a-thin-mark.md))
- [x] `GwentApp`: fullscreen in `start` where the platform can, `maximized()` beneath it, F11 toggles, the changes logged; `GameOptions.windowed` (`--windowed`, or the launcher's `--frames=`/`--capture=`/`--size=`)
- [x] `card.frag`: `MARK_BAND` 0.018, `MARK_SOFT` 0.01 (a third of ADR 0080's); GPU test of a thin band with a narrow glow
- [x] Checked: a plain run goes fullscreen (log), a capture stays 1600 × 900

**The mark's glow back, softer** ([ADR 0080](adr/0080-mark-glow-back-softer.md))
- [x] `card.frag`: band 0.055 + 0.03 soft, `MARK_GREEN` × 1.6 (was × 3.0 before ADR 0079), ±18% breath
- [x] GPU test: a green band, a plain face inside, a soft spill on the board (25 levels)

**Polish of the table and the menus** ([ADR 0079](adr/0079-table-and-menus-polish.md))
- [x] The mark: a solid band 0.04 card heights deep, green under the bloom's knee, a gentle breath (superseded by ADR 0080: the glow back, softer, on a thicker band)
- [x] The hand: `HAND_SCALE` 1.3 → 0.85, a row card's size on the screen (design system); hand-hover golden updated
- [x] Premium: `VideoWish` hovered/effect; under "in focus" a hovered card plays only while hovered, an effect lingers 4 s; `SlotTable` eased fades, 0.5 s fade out, resumed through the inverse easing
- [x] Hover: `spring-ui` critically damped (300/35); `BoardScene.pick` takes the hand by its slots at rest, the zoomed card keeps the hover above them
- [x] Card text: `AbilityText` (keyword, plain, pause parts, any language); the inspect view's keyword labels, ability plate, gold terms, rules; GB-021 filed (styled runs in a `Text`)
- [x] `app.theme.GwentStyle` and `gwent.css`: the theme's variables in gold, leather buttons with gold edges, a gold primary, sunk fields, one leather panel with a double gold edge for every panel; panels' looks removed from `match.css` and `home.css`
- [x] Tests: spring, scene picking, GPU mark, slot table, wishes, premium policy, `AbilityTextTest` 5, inspect keywords, `GwentStyleTest`; captures of a match and the main menu

**M7 slice 4: the collection browser and free play** ([ADR 0078](adr/0078-m7-slice-4-collection-and-free-play.md))
- [x] `profile.browse.Catalogue` and `CollectionCard`: every collectible unit, special and artifact, owned copies, by faction then cost
- [x] `app.deck.CardGrid` (the filters and pages of a grid, shared by the builder and the browser), `CollectionBrowser`, `CollectionView` (faction, type, color, cost, search, owned only; 18 a page; "×2"/"Not owned")
- [x] `DeckKind` (collection, free play) through `DeckEditor` and `HomeController` (`builder`, `decks`, `create`, `edit`, `delete`, `keep` per kind; free play may lose its last deck); `freePlayChoices` with `DeckChoice.Origin`
- [x] Free play page: your deck and the opponent's (labelled by origin), the AI tier, a digits-only seed, Play; the free-play decks with New, Edit, Delete; `MatchStart.tier`/`seed`, the seed for the first match only
- [x] Card names on one line with an ellipsis in the grids
- [x] Tests: `CatalogueTest` 2, `CollectionBrowserTest` 2, `HomeControllerTest` +1, `HomeScreenTest` +2; offscreen renders with the real faces

**M7 slice 3: the deck builder screen** ([ADR 0077](adr/0077-m7-slice-3-deck-builder-screen.md))
- [x] The deck list's New deck (a page of every faction's leaders) and Edit; `HomeController.create`, `edit`, `keep`; `Page.NewDeck`, `Page.Building`
- [x] `app.deck.DeckEditor`: the draft, the query and page (18 a page), the search as typed, the last `Rejection`, leader and stratagem stepping, `saved`, `changed`
- [x] `app.deck.DeckBuilderView`: the grid (portraits with printed numbers, copies and cost, dimmed when refused, the refusal in words), type/color/cost filters and search, pages; the deck (name, leader, stratagem, provisions, units, cards, validation line, lines pressed to take out), Save, Cancel; `REFUSAL_*` and `BUILDER_*` texts in English and Russian
- [x] Portraits asked per card shown, kept in a 72-portrait LRU; `InspectView.Portrait` public; `DeckBuilder.rules()`
- [x] Tests: `DeckEditorTest` 4, `HomeControllerTest` +1, `HomeScreenTest` +3 (offscreen: a new deck built, an edit cancelled and saved, a dimmed card's first press); an offscreen render with the real faces

**M7 slice 2: the main menu and the deck list** ([ADR 0076](adr/0076-m7-slice-2-main-menu-and-deck-list.md))
- [x] The game opens on `app.home.HomeScreen` (not with `--autoplay` or `--lab`); the profile from `FileProfileStore.user()`, its path logged
- [x] `HomeController`: `open` (`Page` = `Unreadable`/`Starter`/`Main`/`Decks`/`Playing`), `begin`, `decks` (`DeckRow`s opened in the builder), select, rename, copy, delete (never the last), `play` (`MatchDecks`: the selected deck against the first starter deck of another faction), save problems kept and shown
- [x] Pages: the starter choice, the main menu (deck, opponent, Play, Decks, languages), the deck list (rename in a `TextInput`, validation line, cards left out), the unreadable profile set aside; `home.css`
- [x] `app.deck.DeckTexts`: the validation line in words, English and Russian; new `Msg`s for the menu, the list and the violations
- [x] `MatchSession.of` (any two decks); `MatchScreen.leave`, `MatchMenu.LEAVE` ("Main menu")
- [x] Tests: `HomeControllerTest` 6, `HomeScreenTest` 4 (offscreen, typing included), `DeckTextsTest` 3, `MatchMenuTest` 2, `MatchSessionTest` +1; captures of the starter page and the main menu with a temporary profile

**M7 slice 1: the profile model** ([ADR 0075](adr/0075-m7-plan-and-slice-1-profile-model.md))
- [x] M7 planned in four slices: the model (this), the main menu and deck list, the deck builder screen, the collection browser and free play
- [x] New module `:profile` (on `:cards`, no Goldberry)
- [x] `profile.collection.CardCollection` (copies by id, `EVERYTHING` for free play); `profile.Profile` (starter faction, collection, decks, free-play decks; `starting(starter)`)
- [x] `profile.deck`: `SavedDeck`, `SavedDecks` (order and selection), `DeckDraft` (canonical order, so the same cards make the same list), `DeckBuilder` (leader first, `Edit` = `Done`/`Refused`, seven `Refusal`s, 40 cards at most, no overspending, `open` with dropped cards, `summary` = `DeckSummary` with the validator's violations, `shelf` of `ShelfCard`s)
- [x] Leaders and stratagems are not collected; Tactical Advantage is in the dump's `NonOwnable` set and still the default stratagem
- [x] `profile.browse`: `CardQuery` (factions, types, colors, provisions, text over name and categories, owned only), `CardOrder` (canonical, by cost, by name)
- [x] `profile.store`: `ProfileStore` (`Loaded` = `Missing`/`Found`/`Unreadable`, in memory), `FileProfileStore` (atomic writes; an unreadable profile is never overwritten, `setAside`), `ProfileCodec` (schema 1), `ProfileLocation` (`-Dgwent.profile`, `GWENT_PROFILE`, XDG/macOS/Windows data directories)
- [x] Tests: 62 in `:profile`; with the dump, both starter decks open whole and legal from their own collection

**Premium defaults** ([ADR 0074](adr/0074-premium-defaults-focus-and-always-inspect.md))
- [x] `Settings.DEFAULT.premium` is in focus; the inspect view plays its stream whatever the policy (Off included)
- [x] Tests: `PremiumVideosTest.aCardShownWholeAsksForItsStreamWhateverThePolicy`, `MatchScreenTest` (in focus by default, All picked and kept)

**M6 slice 2: the inspect stream and the foil border** ([ADR 0073](adr/0073-m6-slice-2-inspect-stream-and-foil-border.md))
- [x] `FaceRequest.PortraitOverlay`, `CardFaces.portraitOverlay`: the portrait without its art
- [x] `app.premium.InspectVideo` (one looping player with sound, "playing" said once); `PremiumCards.inspect`/`endInspect`, off with the policy
- [x] `InspectView.Moving`: a `VideoView` under the overlay portrait once the stream plays, the still before; the board's videos rest while a panel covers it
- [x] The foil border in `card.frag` (`premium.w`), toned down after the first capture
- [x] Tests (ADR 0073); checked on the GPU (board captures, the inspect view through a scratch harness)

**M6 slice 1: premium cards on the board** ([ADR 0072](adr/0072-m6-slice-1-premium-cards-on-the-board.md))
- [x] M6 planned in two slices: the board (this), the inspect view with sound and the foil border
- [x] `faces.premium`: `PremiumCatalog`, `PremiumCard`, `PremiumStream`, the game's reader of the bake's manifest; a round trip against `gwent-tools premium`'s writer
- [x] `render.video`: `VideoSlots` (12 mipmapped slots, Goldberry's `VideoLayer` converts the planes), `SlotTable` (sticky slots, 0.35 s fades), `VideoWishes`, `VideoWish`, `VideoProvider`; `render.card.CardPremium` on the look; `CardInstance` 144 bytes; `card.vert`/`card.frag` sample the slot under the overlay; `Quality.videos` 2/8/12
- [x] `app.premium`: `PremiumAssets`, `VideoKey`, `StreamPool` + `VideoDecoder`/`PlayerDecoder` (looping, silent, planes), `PremiumVideos` (off, in focus with a 4 s linger, all; focused, playing, nearest), `PremiumPolicy`, `PremiumCards`, `Pictures` (GB-020)
- [x] Faces: `FaceKey.Kind.OVERLAY`, `FaceRequest.Overlay` (the frame without the art); a placeholder art gives way to the video's poster; `CardLooks.premium`
- [x] `Settings.premium` (all by default; in focus since ADR 0074), the menu's "Animated cards" row, `--premium=off|focused|all`; the videos stop when the screen goes
- [x] Tests and GPU checks (ADR 0072); measured: 12 streams about 0.6 of a core at High
- [x] The inspect view's stream with sound, the foil border: slice 2 (ADR 0073)
- [x] The slots as one array (GB-019 fixed, ADR 0108)

**M5 slice 6b: the VFX lab** ([ADR 0071](adr/0071-m5-slice-6b-vfx-lab.md))
- [x] `app.lab`: `LabPlayer` (virtual clock, rate, pause, loop, scrub), `LabSubject`, `LabBoard`, `LabEntries` (bundled or a watched directory, reread on save, errors keep the last good entries), `LabScreen` + `lab.css`; `--lab`, `--lab-card`, `--lab-entries`
- [x] `Particle.age` and `aged` (CPU steps as `particle_sim`), `ParticlePass` ages late bursts and `clear()`s; `BoardScene.epoch`; `Budget.time`
- [x] Tests (`LabPlayerTest`, `LabSubjectTest`, `LabEntriesTest`, `LabScreenTest`, `GameOptionsTest`, `EmitterTest`, `BoardSceneMotionTest`, `BudgetTest`); checked on the GPU (the lab on the Bloody Baron)
- [ ] The reference video beside the board (waits on the M0 reference set); keyboard shortcuts

**M5 slice 6a: per-card effect entries** ([ADR 0070](adr/0070-m5-slice-6a-per-card-effect-entries.md))
- [x] `render.vfx.card`: `CardEntry`, `CardMoment`, `MomentEntry`, `Coverage`, `LayerKind`, `EntryCodec` (every layer kind, unknown members refused), `CardEffects` (bundled with `index.txt`, `read(dir)`), `Budget`
- [x] `VfxCue.card`, `SceneCard.card`; classes `CAST`, `DEATHWISH`, `TICK`; presenter names the card in Order, leader, cast and tick cues, a Deathwish plays with its destroy; scene plays cues and landings through the entries
- [x] `gwent-tools vfx` (`tools.vfx`: `CardMoments`, `VfxCoverage`, `VfxRun`), docs/tools/vfx.md
- [x] 40 entries for the starter pool: 23 own, 32 class, 0 todo (M5's exit criterion for the starter pool)
- [x] Tests (`EntryCodecTest`, `CardEffectsTest`, `BudgetTest`, `BoardSceneMotionTest`, `CardMomentsTest`, `VfxCoverageTest`, `VfxRunTest`, `PresenterTest`, `MatchProjectionTest`, `MarkingTest`); checked on the GPU (seed 42 autoplay at High)
- [ ] Captures for every own entry (waits on the M0 reference set); the other 819 scripted moments: written since (ADR 0139–0145)

**M5 slice 5c: the row effects** ([ADR 0069](adr/0069-m5-slice-5c-row-effects.md))
- [x] `render.weather`: `Weather` (frost, fog, rain, storm, cataclysm with the Blood Moon look, Dragon's Dream), `WeatherPreset`, `Weathers` (fades, bursts, lights and lightning, strikes, frost, ground and volumes), `RowVolume`
- [x] `board.frag` ground masks: ice, damp, wet with rain rings, scorched veins, green tinge; `RowEffectPass` + `row_effect.vert/frag` volume layers; `CardSurface.frost` and the rime in `card.frag`
- [x] Particles stretch along their motion (`Emitter.stretch`, 80-byte `Particle`): rain streaks
- [x] App: `Scoreboard.weather`, `RowWeather`, `Cue.Sky`/`Cue.Strike` on the row effects' beats, `MatchScreen` sets the scene's weather and strikes
- [x] Tests (`WeatherTest`, `WeathersTest`, `EmitterTest`, `CardInstanceTest`, `BoardSceneMotionTest`, `MatchProjectionTest`, `PresenterTest`, `BoardRendererGpuTest` with the `weather` golden); checked on the GPU (seed 42 autoplay at High, fog)
- [ ] Loop sounds (audio pack); soft particles when an effect needs them

**M5 slice 5b: the statuses on the cards** ([ADR 0068](adr/0068-m5-slice-5b-statuses-on-the-cards.md))
- [x] `CardStatus` (Shield, Lock, Poison, Veil, Doomed, Spying, Resilience); `CardMarks.statuses`, packed as `armor + 1000 × bits`; `Marking.statuses`
- [x] `status.hlsli` in `card.frag`: Lock's chains with their shadow, Spying's eye and Resilience's anchor on status discs, Poison's bubbling film, Veil's shimmer, Doomed's edge, the Shield's fresnel
- [x] Effect classes `SHIELD`, `SHIELD_BREAK`, `LOCK`, `POISON`, `BLEEDING`, `VITALITY`, `VEIL`; `Bursts.droplets`, coloured `shards`; `DESTROY` in its flavor's light
- [x] Presenter: status cues, Vitality/Bleeding ticks in a `fast` beat (purges none), `poisonDeaths` (poisoned and destroyed with power left) dissolve green
- [x] Tests (`CardMarksTest`, `MarkingTest`, `EffectLibraryTest`, `PresenterTest`, `BoardRendererGpuTest` with the `statuses` golden); checked on the GPU (seed 42 autoplay at High)
- [ ] Lock greying the trigger mark; the other marks in the inspect portrait (deferred, ADR 0068)

**M5 slice 5a: depth of field and screen impulses** ([ADR 0067](adr/0067-m5-slice-5a-depth-of-field-and-screen-impulses.md))
- [x] Slice 5 split: 5a depth of field and screen impulses, 5b statuses (ADR 0068), 5c row effects (ADR 0069)
- [x] `FocusFade` (0.3 s in, 0.22 s out, from wherever it is); `BoardScene.focus`; `MatchScreen` covers the board under the picker, the browser and the inspect view, labels left out, lighter scrims
- [x] `dof_blur.frag` in `PostChain`: two rounds of a separable 9-tap Gaussian at half size; `post_final` blends to it and dims (0.45); Low dims only; `Quality.depthOfField`
- [x] `Layer.Impulse` (`ImpulseKind` vignette, chromatic), `Impulses`, `ScreenImpulse`; `post_final`'s vignette pulse and chromatic split; `Quality.chromatic` (High)
- [x] `EffectClass.LEADER`: flash, glow, flare light, sparks ring, motes, vignette and chromatic impulses; gold landings split the colours a little; presenter `CardFacts`, a leader's Order is its ability with a 1 s hold
- [x] Tests (`FocusFadeTest`, `ImpulsesTest`, `PostParametersTest`, `QualityTest`, `EffectLibraryTest`, `PresenterTest`, `MatchScreenTest`, `BoardRendererGpuTest`); checked on the GPU (seed 42, the mulligan)

**The score column by the board** ([ADR 0066](adr/0066-score-column-by-the-board.md))
- [x] `BoardLayout.SIGNS_X`/`MEDALLION_Z`/`CROWNS_Z`/`FRAME_RAIL`; `SignArrangement.medallionAt`/`crownsAt`/`coinAt` in world space; `of` without camera and aspect; the screen unprojection gone
- [x] Tests (`SignArrangementTest`, `SignPassGpuTest`), `signs` golden rewritten; checked on the GPU (seed 42)

**A closer camera and wrapping buttons** ([ADR 0065](adr/0065-closer-camera-and-wrapping-buttons.md))
- [x] Camera 9.0 from (0, 0, 0.75): rows 19–81% of a 16:9 width (were 23–77%); hand z 3.0, opponent hand −2.9, piles x 4.3, hand width 7.75
- [x] `Camera.fitAspect`/`fovY(aspect)`/`moved`: narrower screens keep 16:9's width; `BoardLayout.FIT_ASPECT`
- [x] `.match-buttons` and `.pick-buttons` wrap: the Russian leader command no longer overruns its row
- [x] Goldens rewritten; tests (`CameraTest`, `BoardLayoutTest`, `BoardRendererGpuTest`); checked on the GPU (seed 42, Russian)

**M5 slice 4: ribbons, decals, dynamic lights and distortion** ([ADR 0064](adr/0064-m5-slice-4-ribbons-decals-lights-distortion.md))
- [x] `Layer.Light`, `Ribbon` (projectile, trail), `Decal` (scorch, dust ring), `Ripple`; `Anchor` (target, source); `VfxCue.source`
- [x] `PointLights` (8, brightest), `Ribbons` + `RibbonStrip`, `Decals` (32), `Ripples` (4), resolved through the scene's `Positions` (poses, clips, ghosts)
- [x] Library: sourced damage (windup on the source, 250 ms projectile, impact at 0.37 s with a light), deploy dust ring and gold shockwave, destroy scorch and ember light, banish shockwave, summon/resurrect trails, SEIZE, lights on boosts, heals, spawns, Orders, transforms; budgets of 6.5 kept
- [x] Presenter: sources on the board, seize, numbers at the impact (`Beat.reveal`)
- [x] GPU: point lights in `Rig` and `shade` (Medium/High), `DecalPass` + `decal.vert/frag` (`noise.hlsli`), `RibbonPass` + `ribbon.vert/frag`, `distort.frag` in `PostChain` (High); `Quality.lights`/`distortion`
- [x] Tests (`PointLightsTest`, `RibbonsTest`, `DecalsTest`, `DistortionTest`, `EffectLibraryTest`, `QualityTest`, `PresenterTest`, `BoardSceneMotionTest`, `BoardRendererGpuTest`); checked on the GPU at High (seed 42)

**M5 slice 3: the VFX library and the class effects** ([ADR 0063](adr/0063-m5-slice-3-vfx-library-and-class-effects.md))
- [x] `render.vfx`: `Effect` (class, flavor, layers), `Layer` (`Burst`, `Track`, `Shake`), `SurfaceKind` (flash, glow, dissolve, materialize, sweep, jolt), `Flavor` (the eight of 6.1), `EffectClass` (14 of 6.2), `EffectLibrary`, `VfxCue`, `SurfaceTracks`, `CardSurface`, `CameraShake`; `Bursts` the emitter catalogue
- [x] `Presenter.effects`: cues per event in the source's flavor (`Flavors.of(Faction)`), none for a round's sweep; `Beat.effects`, `Keyframe.effects`; `MatchScreen.show` plays them
- [x] `BoardScene.play` (bursts over the card where it is when due, tracks per key on cards and ghosts, shakes), `view()` shaken for drawing only, `dissolve(key)`; the deploy through the library
- [x] `CardInstance` 128 bytes; `card.frag` dissolve with a glowing edge (`dissolve.hlsli`), flash rim, glow, sweep; `card_shadow.frag` leaves the burned part out of the shadow
- [x] Labels of a burning card left out
- [x] Tests (`EffectLibraryTest`, `SurfaceTracksTest`, `CameraShakeTest`, `BoardSceneMotionTest`, `CardInstanceTest`, `PresenterTest`, `FlavorsTest`, `CardLabelsTest`, `BoardRendererGpuTest`); checked on the GPU (seed 42 autoplay)

**M5 slice 2: compute particles** ([ADR 0061](adr/0061-m5-slice-2-compute-particles.md))
- [x] `render.particle`: `Emitter` (shape POINT/RING/DISC/FRAME, ranges, jitter, gravity, drag, growth, HDR colour, opacity; seeded bursts with a tier's share), `Range`, `Particle` (64 bytes), `Emission`, `ParticleField` (ring of slots, upload runs, capped steps, quiet once all died), `Bursts.deployDust`
- [x] `render.gpu.ParticlePass`: one storage buffer, uploads of due bursts, `particle_sim.comp` (age, gravity, drag, bounce, death), `particle.vert`/`particle.frag` (camera-facing quads, premultiplied over, depth-tested); skipped when quiet
- [x] `:render:compileShaders` compiles `.comp.hlsl`; `ComputeShaders`; `Shaders` declares vertex storage buffers
- [x] `BoardScene.emit`/`due`; a card played from a hand onto a row asks for dust at its landing (gold 80, bronze 48)
- [x] `Quality.particles` (8,192; 2,048 on Low with a quarter of each burst)
- [x] Tests (`EmitterTest`, `ParticleFieldTest`, `BoardSceneMotionTest`, `ParticlePassGpuTest`, `QualityTest`, `ShaderManifestTest`); checked on the GPU (seed 42 autoplay)

**M5 slice 1: the HDR scene, the post chain and quality tiers** ([ADR 0060](adr/0060-m5-slice-1-hdr-and-post-chain.md))
- [x] M5 planned in six slices: HDR and post; compute particles; the VFX library and class effects; ribbons, decals, lights, distortion; depth of field, statuses, row effects; the VFX lab and per-card entries (boards and audio when their inputs exist)
- [x] `render.gpu.PostChain`: the scene in `R16G16B16A16_FLOAT` (MSAA resolved into it), `bloom_down` ×5 (13 taps, per-tap threshold with a soft knee, Karis weights), `bloom_up` (tent, additive), `post_final` (bloom, max-channel tone curve, vignette, grain); `post.vert` full-screen triangle
- [x] `render.post`: `PostParameters` (settings, the curve in Java, the shaders' uniforms), `BloomChain` (level sizes)
- [x] The lit shaders unclamped; glows in HDR: mark ×3, Shield ×1.4, signs ×2
- [x] `render.quality`: `Tier`, `Quality` (samples, shadow map, bloom; Low/Medium/High); `--quality=`, `--msaa=` over it; `GameOptions.quality` → `MatchScreen` → `BoardRenderer`
- [x] Goldens rewritten; tests (`QualityTest`, `PostParametersTest`, `BloomChainTest`, `GameOptionsTest`, `BoardRendererGpuTest`); checked on the GPU (seed 42, Medium and Low)

**M4 slice 3: the round's end and the choice panel** ([ADR 0059](adr/0059-m4-slice-3-round-end-and-choice-panel.md))
- [x] `Presenter`: a round's end is the score compare (`slow`, `Cue.ScoreCompare`), the result banner (1.5 s, `Cue.RoundOver`) and the crowns (0.7 s, `Cue.Crowns` with the sides whose wins went up), then the sweep in `move` 30 ms apart: ~3.2 s; `beats` takes the scoreboard before
- [x] The winner's medallion swells and glows during the compare (`Moment.compare`, `SideSigns.compare`); crowns light at `Crowns`, not with the banner
- [x] `MatchStatusBuilder.panelled`: targets and Create offers are not panel buttons (board or picker); rows, yes/no and Skip are
- [x] Leader control checked against design system 9.2: slot, click, charges disc, name plate on hover, mark (ADR 0043, 0046, 0053); pennant and avatar frame wait for the faction boards (M5)
- [x] Tests (`PresenterTest`, `AnnouncementsTest`, `SignArrangementTest`, `MatchStatusBuilderTest`); checked on the GPU (seed 7, speed ×2, round 2)

**M4 slice 2: the graveyard browser and the history strip** ([ADR 0058](adr/0058-m4-slice-2-graveyard-browser-and-history.md))
- [x] `BoardLayout.pileAt`; a click on either graveyard (no card under the pointer) opens it
- [x] `app.match.browse`: `Browser`, `Browse`, `CardFilter` (all, units, specials, artifacts, with counts); `BrowseView`: rows of six that scroll, the filter on outlined, Close; a press inspects (graveyard cards may be inspected now)
- [x] `app.match.history`: `PlayHistory` (units and specials played by either side, as printed), `Played`, `HistoryCard`; `HistoryView`: the newest eight at the left edge, rimmed by side, a press inspects; the log moved down
- [x] Faces for the picker, browser and strip asked for together and let go when not shown; the strip's `:hover` rim
- [x] Tests (`BrowserTest`, `PlayHistoryTest`, `BrowseViewTest`, `MatchControllerTest`, `MatchScreenTest`, `BoardLayoutTest`); checked on the GPU (seed 7 autoplay)

**M4 slice 1: the card picker** ([ADR 0057](adr/0057-m4-slice-1-card-picker.md))
- [x] M4 planned in three slices: the card picker; the graveyard browser and the history strip; round transitions and the leader control
- [x] `app.match.pick`: `Picks` (the viewer's mulligan; a choice whose options are Create offers or targets off the table: in a deck, a graveyard, the opponent's hand), `Pick`, `PickCard`; `MatchController.pick()`, `MatchSession.catalog()`, `Engine.catalog()`, `Inspector.stats/printed`
- [x] `PickView`: a scrim over the dimmed board, the cards in rows of five as `Pressable` artwork portraits with their numbers and names, Done/Skip, "Look at the board" and "Back to the choice"; disabled while busy or when a card cannot be picked
- [x] The screen raises it when the board is still, keeps it through the swaps, leaves out the duplicate action panel, layers it under the menu; faces asked for per pick and let go after
- [x] English and Russian texts; tests (`PicksTest`, `PickViewTest`, `MatchScreenTest`); checked on the GPU (seed 7 mulligan)

**The board's signs as 3D props** ([ADR 0056](adr/0056-board-signs-as-3d-props.md))
- [x] `render.sign`: `TableSigns` (per side total, crowns, crown lighting; the coin's turn and turning; row totals; pile counts), `SignArrangement` (the right column at the design's 1080p places kept to the right edge and unprojected onto the table every frame; medallions, crowns, the coin with its toss and glow ring, row tiles, pile diamonds; counts flat and upright), `SignMesh` (convex prisms with paint slots), `SignPalette` from the tokens
- [x] `render.gpu.SignPass`: one instanced draw per shape, cast into the shadow map, lit and shadowed with glow (`sign.vert`/`sign.frag`); counts by `label.vert`/`label.frag` from the face array, depth-tested, blended; `BoardRenderer.signs(...)`
- [x] `DigitSheet`: 0–9 in gwent's `gnum.ttf` from the dump (Inter SemiBold without it) on one face layer, boxes from the digits' ink; `FaceKey.scoreDigits`, `FaceRequest.ScoreDigits`, `FaceAssets.numberFont`
- [x] The table 7 wide each side, the shadow box to ±6.8; goldens rewritten, `signs` golden new
- [x] `SignModel` from the scoreboard, tally and moment; the overlay keeps the hand counts, plaques and banners only (`Sign` is `Plate` and `Label`)
- [x] Checked on the GPU: seed 7 autoplay mid-round and at the match's end

**A bigger hand, the inspect view's numbers and Shield** ([ADR 0055](adr/0055-bigger-hand-and-inspect-numbers.md))
- [x] Owner's feedback (2026-10-06): bigger hand cards; power and shield in the card view
- [x] `BoardLayout.HAND_SCALE` 1.3: hand cards 1.3× a row card, a short hand side by side, a full hand overlapping a little within 8.4 units and ending before the deck; `PILE_X` its own number; `HAND_ZOOM` an absolute size (2 row cards)
- [x] `FaceRequest.Portrait` with `PortraitMarks`: the portrait composed with the power and armor now in gwent.one's digits and layer order, the power tinted by `DigitTint` (the shader's luminance tint); `CardFaces.portrait(cardId, marks, onUi)`; re-asked when the numbers change while the view is open
- [x] `CardDetails.Stats.shielded`; the inspect view's golden ward and warm wash (`LabelInks.shield`); discs only for numbers past 20 or without a portrait
- [x] Tests in `:render` and `:app`, the `hand-hover` golden rewritten; checked on the GPU (seed 7 autoplay, a full hand)

**The number sheet reads exactly** ([ADR 0054](adr/0054-number-sheet-reads-exactly.md))
- [x] Owner's report (2026-10-06): power numbers flickering on some cards. Cause: interpolated packed marks (a power of 5 read column ~5 past the 5-column grid), a mip level taken in a branch, cells without gutters
- [x] Flat (`nointerpolation`) per-card varyings, rounded marks, `cellOf` without `fmod` on fractions; gradients taken before any branch, `SampleGrad`, capped to the gutter
- [x] The shield icon on a third layer; digit grids laid out for the widest gutter (4 × 6, 8 × 6 px); `NumberSheet` stride and gutter
- [x] GPU test of boundary numbers on a sheet where only the right cell is blue: fails on the old shaders, passes now

**Hover names and zoom, card marks** ([ADR 0053](adr/0053-hover-names-zoom-and-card-marks.md))
- [x] Owner's feedback (2026-10-06): the portrait's thread error; names off the cards, shown on hover; power and shield decorations in artwork mode; a closer look at cards
- [x] Portraits composed on the face cache's worker, handed on through `Goldberry.ui()`; the composer has no fonts; faces have no text and no language; the simple style composes nothing
- [x] `CardLabels.nameTag`: the hovered card's name in a plate above it
- [x] Hover zoom: the hand card 2×, facing the camera, raised and whole on the screen; row and leader cards 1.3×; pitch and scale on springs
- [x] `CardMarks` (power and tone, armor, shield) in every look, set from the shown views (`Marking`); `NumberSheet`: gwent.one's power digits, armor digits and shield icon as two layers of the face array, drawn and tinted by the card shader; the overlay paints only what the faces do not
- [x] The Shield status: a golden ward on the face, in both styles

**The blockout board: lights and shadows** ([ADR 0052](adr/0052-blockout-board-lighting-and-shadows.md))
- [x] `render.light`: `LightRig` (design system 2.3: warm key at −35°/55°, hemisphere fill, cool rim; `blockout()`), `ShadowFrustum` (orthographic along the key light around the board's box); `Mat4.orthographic`
- [x] `lighting.hlsli` (`shade`, shared by card, surface and frame) and `shadow.hlsli` (3 × 3 PCF on a comparison sampler); shader includes hashed by `compileShaders` and `ShaderManifestTest`
- [x] Shadow pass: frame and cards into a 2048² sampled depth map (depth-only pipelines); the surface and the frame receive; cards cast only (GB-018 filed: one sampler for all of a shader's textures)
- [x] `render.board.BlockoutMesh`: the table slab and four rails, `prop.vert`/`prop.frag`; goldens rewritten for the lit board
- [x] The inspect hint on its own line (GB-016 drew it over the wrapped prompt)

**MSAA and GPU golden tests** ([ADR 0051](adr/0051-msaa-and-gpu-golden-tests.md))
- [x] `BoardRenderer` at 4 samples by default: its own multisampled colour and depth targets (made in `resize`), resolved into the canvas; `canvasDepth()` (none when multisampled); pipelines at the sample count; `--msaa=1|2|4|8`
- [x] `BoardRendererGpuTest` on Goldberry's `OffscreenGpu`: golden pictures at 4 and 1 samples (`Golden`, tolerant, `-Pgwent.golden.update`), MSAA's in-between shades, a composed face drawn over its card; skipped without a device
- [x] GB-017 filed: no query for supported sample counts

**The inspect view** ([ADR 0050](adr/0050-card-inspect-view.md))
- [x] Owner's request (2026-10-06): the full card with its description and effects when clicking it (pulled forward from M4)
- [x] A right click on any visible card (its release: Goldberry clicks the primary button only), or a left click on one that would do nothing, shows it whole; the hidden hand stays hidden
- [x] `cards.strings.KeywordGlossary` per locale (markup classes matched to tooltip lines); `CardData.glossary`; `CardNames` carries the full strings and the glossary
- [x] `app.match.inspect`: `CardDetails`, `Inspector` (kind, categories, place, stats, ability, keywords, effects: statuses, Vitality/Bleeding, timer, boost/damage, armor, charges, cooldown, counter; flavour); `MatchController.inspect/inspection/closeInspection`
- [x] `InspectView`: the artwork portrait at 512 × 736 composed off the UI thread (`CardFaces.portrait`), live power and armor on its badges, the texts in the current language, Close

**Card artwork and the face cache** ([ADR 0049](adr/0049-card-artwork-and-the-face-cache.md))
- [x] Owner's request (2026-10-06): keep the simple faces beside the cards' artwork, selectable from the menu; card names on the cards
- [x] `:faces` module: the atlas manifest model, `Rect`, `FrameKeys`, `FaceSample` moved out of `:tools` (shared by the baker and the game)
- [x] `render.face`: `FaceImage` (256 × 368, premultiplied BGRA, 9 CPU mips), `FaceLayers` (LRU, never this frame), `FaceTextures` (one 96-layer array, trilinear, ≤ 6 uploads a frame), `FaceProvider`; `CardLook` face and back keys; `CardInstance` 96 bytes with the layers; `card.frag` lays the composed face over the procedural one
- [x] `app.card.face`: `CardStyle`, `FaceKey`, `FaceRequest`, `FaceAssets` (`-Dgwent.assets`, `GWENT_ASSETS`, `./dump`), `FrameAtlas` (pages scaled once, soft), `FaceComposer` (Goldberry painter: art, frame sprites without the changing digits, name ribbon; simple: the name on the banner; faction backs), `NameLayout`, `FaceCache` (one virtual thread, prefetch)
- [x] Hidden cards and decks show their side's faction back; `Settings.cards` (ARTWORK by default), the menu's Cards row, `--cards=simple|artwork`; the counter disc moved above the name
- [x] Checked on the GPU in both styles (Russian names on simple faces); the real grab's Ciri and Stockpile composed in `FaceComposerTest`
- [ ] Digits in 3D (power, armor on the faces): later, with the MSDF digits of the design system

**English and Russian** ([ADR 0048](adr/0048-english-and-russian.md))
- [x] Owner's request (2026-10-06): a ru/en toggle
- [x] `app.i18n`: `Language`, `Msg` (every HUD, log, banner and result text), `Texts` (`texts_en`/`texts_ru.properties`, `String.format` patterns with numbered arguments, every key required), `Phrase` (key plus numbers, strings, card ids, nested phrases), `Lexicon` (texts and `CardNames`, which moved here and reads the language's string table with an English fallback per card)
- [x] The log and the last message are phrases, said in the current language each time the status is built: a switch re-reads the whole log; `CardView.Known.statuses` are `Status`es, named per language
- [x] `app.settings`: `Settings`, `SettingsStore` (`inMemory`, `overriding`), `PreferencesStore` (the user's Java preferences); `--lang=en|ru` for one run
- [x] `app.match.menu.MatchMenu`: the Menu button in the top left corner, the settings panel on a scrim (languages named in themselves, New match, Close); the switch is immediate
- [x] Checked on the GPU (`--lang=ru --autoplay` capture) and offscreen (`MatchScreenTest`: the menu switches, keeps the choice, the log follows)

**M3 slice 4: the full HUD** ([ADR 0046](adr/0046-m3-slice-4-the-full-hud.md))
- [x] `render`: `BoardScene.piles` (`PileStack`: layers per two cards, at most 12, never picked; cards come from and go to the top); `BoardLayout.leader`, `pileLayer`/`pileTop`, `rowTotal`
- [x] `app.match.view`: the leaders as scene cards in their slots; `Scoreboard` (round, turn `Seat`, per side rounds won, passed, deck and graveyard `PileView`s) in every `Table`; `Tally` (row totals and hands from the views); charges and cooldown in `CardView.Known`
- [x] `app.match.present`: `Cue`s (coin, turn, pass, round over, round start) on their beats, the coin toss and Orders with beats of their own; a `Scoreboard` per keyframe (piles counting down as cards travel), the state's at the end; the opening (`MatchController.opening`) presented: coin, round 1, the deal
- [x] `app.match.overlay`: `SignLayout` (right column at the design system's 1080p places, scaled with the height; row totals and pile counts pinned through the camera; plaques; banners), `SignPainter` on a second canvas, `Announcements`/`Moment`/`Banner` (fades, stamp, coin turn, crown ignite, speed setting), `OverlayInks` from the tokens
- [x] Leader: a click on it uses the ability, marked when legal; charges or cooldown in a counter disc on any card
- [x] `MatchHud`/`match.css`: widgets moved clear of the column and piles (log at the left edge, card info and actions at the right; `SideStatus` gone); the result screen (`MatchResult`: verdict, summary, every round's scores, rounds won) on a scrim, after the last action is shown
- [x] Soak: `--autoplay --seed=4 --speed=2`, 150 s, no error; GB-013 and GB-014 filed

**M3 slice 3: drag-to-play and the hand** ([ADR 0045](adr/0045-m3-slice-3-drag-and-the-hand.md))
- [x] `render.anim.Spring` (`spring-ui` from `motion.json`, sub-stepped); every card follows its target on a spring between clips, reset where a tween ends
- [x] The hand spreads around the hovered card; `BoardScene.drag/drop` (a card floating over the pointer, its lane closing up) and `gap` (a slot opening where it would land)
- [x] The gesture: `ScenePointer.pressed/dragged/released` through Goldberry's implicit capture; 6 px threshold; drop on a row plays at the nearest legal slot, a special on the board, elsewhere puts back; the click ending a drag ignored
- [x] `MatchController.pickUp/putBack/dropIndex/holdingSpecial`; tested with real drags through the pointer router offscreen

**M3 slice 2: the presenter and the timeline** ([ADR 0044](adr/0044-m3-slice-2-presenter-and-timeline.md))
- [x] `render.motion`: `MotionTokens` (`motion.json`, design system 1.3, the speed setting) and `Easing` (cubic in/out/in-out, back-out 1.3, slam)
- [x] `render.anim`: `CardPose` (position, pitch, scale: flips turn through the angle), `Tween` (to a live target, with an arc); `BoardLayout.cardPose` and the four `Pile`s beside the hands
- [x] `BoardScene.cards(cards, Motion)`: travel, play arc and slam, entrances from piles, pop-ins, ghosts to piles (never picked); the scene's clock; `animating`/`settledAt`
- [x] `app.match.present.Presenter`: events → beats (design system 7 timings in tokens) → keyframes (per card: the beat its place changes, the beat its numbers change); origins and destinations from the events and the state after
- [x] `MatchScreen` plays every action: keyframes on `Host.after`, input locked until the blocking time, HUD and marks when it ends, the AI's answer waits; `--speed`, `--ai-pace` now 0 by default
- [x] Soak: `--autoplay --speed=2`, seeds 1–3, whole matches, no error

**M3 slice 1: the match on the board** ([ADR 0043](adr/0043-m3-slice-1-match-on-the-board.md))
- [x] M3 planned in slices: 1 the match on the board, 2 presenter and timeline, 3 drag and the hand, 4 the full HUD, then the face cache, lighting and sounds as Goldberry and an audio pack allow
- [x] `app.match`: `MatchSession` (engine, state, agent, replay; the AI's search on a copy with a revision check; a stand-in for `--autoplay`), `MatchController` (the screen without a window)
- [x] `app.match.view.MatchProjection` (state → scene cards from the human's seat; the opponent's hand hidden), `app.card.CardLooks` (faction tints from the colour tokens)
- [x] `app.match.input.BoardInput`: clicks → mulligan, pick up, play at the nearest legal slot, special, order, target; marks for what a click can act on
- [x] `:render`: the mark rim (`CardInstance.mark`, card shader recompiled), `BoardScene.marked/surface/anchors`, `BoardLayout.laneAt/insertionIndex`
- [x] `app.match.hud`: `MatchStatus(Builder)` (prompt, scores, rounds, counts, commands, choice panel for every option kind, hovered card, log, result), `EventLines` (seat-aware log)
- [x] `app.match.screen`: `MatchScreen` (canvas3d, `CardLabels` power/armor numbers in token colours over the cards, `MatchHud`, `SceneInput`), `AiRunner` (virtual thread, paced, answer on the UI thread)
- [x] `GwentApp` is the main class: `./gradlew run` plays; `--seed`, `--ai`, `--ai-pace`, `--autoplay`, `--spike` (`--capture` is Goldberry's since ADR 0047)
- [x] Checked on the GPU (`--autoplay` captures) and in an offscreen session (`MatchScreenTest`: a turn played by clicks and buttons)

**Logging and the root `run`** ([ADR 0039](adr/0039-logback-and-the-root-run-task.md))
- [x] Logback 1.6.5 is the SLF4J backend of `:app` and `:tools` (runtime only), with one `logback.xml` each: stderr, INFO for the game and Goldberry, WARN for the rest, `-Dgwent.log.level` to raise; tests at WARN. Goldberry's log was dropped before (SLF4J's no-op logger)
- [x] Spike A logs its report through SLF4J
- [x] Fixed "the app is not closing": the root `run` (and the IDE's "gwent [run]") also started `:sim:run`, whose console waits on stdin after the window closes. Now `./gradlew run` starts only `:app`; `:sim:run` and `:tools:run` run when named by path

**M0: Spike A, the board inside Goldberry** ([ADR 0038](adr/0038-spike-a-gpu-board-in-goldberry.md), [usage](render.md))
- [x] Decided: **Goldberry is the host**; the offscreen-UI fallback is not needed. All four needs of plan section 2 are met by `goldberry-gpu` as published: `canvas3d` with a `Canvas3dRenderer` (device, frame, target), `continuous` drawing, the composited present with widgets over the GPU layer, and input routing
- [x] `:render`: `Vec3`/`Mat4`/`Ray`, `Camera` (63° pitch, 38° field of view), `CardMesh` (rounded thin box, 336 vertices), `CardInstance` (80 bytes per card), `BoardLayout` (rows, hand, opponent's hand), `BoardScene`, `Picker` (ray against the drawn matrices), `BoardRenderer` (play surface plus one instanced draw for all cards), `FrameCapture`
- [x] Shaders in HLSL, compiled offline by DXC and SPIRV-Cross (`:render:compileShaders`) and committed with their sources' SHA-256; `ShaderManifestTest` catches a stale compile
- [x] `:app`: `BoardView` (canvas plus overlay), `SceneInput` (the fall-through: an ancestor of canvas and overlay; capture clears hover, bubble sets it), `HudPanel` (opaque overlay region), the starter decks as a demo board, `SpikeA` with a report, `--stress=N` and `--capture=<png>`
- [x] Fall-through tested in a Goldberry offscreen session: buttons keep their clicks, text lets moves and clicks through, a panel keeps them and clears a stale hover
- [x] Measured (GTX 1660 Ti, Vulkan, 1600×900): 29 cards 0.67 ms CPU per frame; 5,029 cards 1.12 ms; composited window paint 3.7 ms vs. 9.4 ms read back; `goldberry.gpu=off` degrades to Goldberry's notice
- [x] Goldberry gaps for M3–M5 filed: GB-005 texture arrays, GB-006 float formats, GB-007 multisampling, GB-008 compute and additive blending, GB-009 sampled depth and depth-only passes, GB-010 mip levels, GB-011 no offscreen GPU render or window capture for an application, GB-012 natives error message

**M0: card data** ([ADR 0003](adr/0003-card-data-import.md))
- [x] `gwent-tools card-import`: faction/coin filter, enum mapping, keywords, string tables, keyword histogram
- [x] `:cards` `CardPool` (implements `rules.deck.CardCatalog`), coverage gate, `StringTable`, `CoverageReport`

**Card data from `data.json` at runtime** ([ADR 0017](adr/0017-card-data-from-the-dump-at-runtime.md))
- [x] Owner's request (2026-10-04): no hardcoded card values. Scripts are `card(ID, builder)`; faction, type, color, stats, categories, keywords, tokens and names come from the dump
- [x] `cards.data.CardData` (pool + en/ru strings, loaded once, about 1.5 s), `DataFile` (`-Dgwent.data`, `GWENT_DATA`, `./data.json`; Gradle passes the repository's copy to tests and runs), `MissingCardDataException`; `DeckSet` loads it before any real-card deck, so a missing dump fails with that message
- [x] Dump reader and mapping moved from `:tools` to `cards.dump`; `CardPool.from(Dump, …)`; `StringTable.from(Dump, …)`; nothing reads `cards.json` any more
- [x] Removed: `ReferenceTags`, `scripts/reference-tags.py`, `ScriptRegistry.reference*`/`label`, the stats in all 325 scripts
- [x] New id guard: every card constant's name equals the dump's English name (letters only, accents removed), every class holds its own faction, every constant has a script; all 325 matched
- [x] card-import is a report on the same pool (`cards.json` schema 2 with `implemented`, plus the coverage report)
- [x] Synthetic six-card dump as a `:cards` test fixture (`FixtureDump`), shared with `:tools`
- [x] Same matches: scripted random 10,000 (seed 1) 5,549 / 4,205 / 246, starter random 5,091 / 4,605 / 304, starter tier 1 mirror 1,000 548 / 433 / 19, keywords and utility unchanged; standard decks changed (Create offers now in card-id order): 5,766 / 3,893 / 341 → 5,716 / 3,924 / 360, 0 failures

**M1: rules core** ([ADR 0004](adr/0004-rules-core.md), [rules](rules.md))
- [x] `RuleSet`, PCG32, compact mutable `GameState` with `copy()` and FNV-1a hash
- [x] Actions/events, coin flip, mulligan with blacklist, turns, pass, rounds, scoring, match end
- [x] Deck validator, invariant checker, replay format and runner, golden replay
- [x] `:sim`: random agent (tier 0), batch runner (10,000 matches clean), console driver (`./gradlew :sim:run`)

**M2: effect engine** ([ADR 0006](adr/0006-effect-engine.md), [rules](rules.md#effects-m2))
- [x] Depth-first resolution queue, `Effect` primitives (damage, boost, armor, set power/reset, destroy, banish, move, statuses, spawn, draw), `EffectResolver`
- [x] Triggers: Deploy, Order, Deathwish; statuses Shield, Lock, Doomed, Zeal (bit mask per instance)
- [x] Choices as (source, step) data: pending choice copies, hashes and replays; other-player Deathwish choices hand the turn back
- [x] Turn flow: orders (once / charges / cooldown, row conditions, Zeal), `PlaySpecial`, `EndTurn`, auto end of turn
- [x] `CardScript` builder, `ScriptRegistry` (engine scripts and coverage gate), 38 scripted cards: 20 Neutral, 12 Northern Realms, 6 Nilfgaard, each with a behaviour test
- [x] `:sim`: scripted demo decks (`DeckSet`), console commands `order`/`choose`/`end`/`play <special>`, statuses on the board, `./gradlew :sim:batch`
- [x] Exit-criterion run: 10,000 random-vs-random scripted matches, 0 failures (seed 1, about 5 s)
- [x] Rules test fixtures shared through `java-test-fixtures`

**M2: second slice** ([ADR 0007](adr/0007-turn-end-counters-and-placement.md))
- [x] Turn end through the queue (`endingTurn`), resumable after a choice; passing runs it too
- [x] Vitality/Bleeding (one signed counter), `Timer n`, "at the end of your turn" abilities; Lock pauses timers and abilities
- [x] Statuses Veil, Resilience, Spying; `Purify`, `Heal`; Disloyal placement; `Summon` with a `SUMMONED` trigger; `chooseUpTo` multi-target choices
- [x] 26 more scripts (64 total: 38 Neutral, 16 Northern Realms, 10 Nilfgaard), each tested; demo decks rebuilt around the new mechanics
- [x] 10,000-match batches with seeds 1 and 2026: 0 failures

**M2: third slice** ([ADR 0008](adr/0008-command-zone-reactions-and-deck-plays.md))
- [x] Decision recorded: card values from the dump (14.4.0)
- [x] Leaders and stratagems as instances in `Zone.COMMAND`; `UseLeader`; the coin flip winner's stratagem starts on the melee row (Tactical Advantage)
- [x] "Whenever …" reactions (unit/special played, order used, boosted, status gained, Shield lost, card drawn); `ctx.random` on the match PRNG
- [x] Plays from the deck with a placement choice; shuffle into the deck
- [x] `ReferenceTags` (dump categories and keywords) and `ScriptRegistry.referenceMismatches`: 0 mismatches against the 14.4.0 pool for all 91 scripts (caught Immortal Cavalry's power)
- [x] 27 more scripts: Shieldwall, Inspired Zeal, Imprisonment; Tactical Advantage, Crystal Skull, Ceremonial Dagger, Engineering Solution, Collar; Johnny, Sarah, Peasant Militia, Tridam Infantry, Falibor, Lyrian Cavalry, Kaedweni Cavalry, Immortals, Onager, Ildiko, Dun Banner, Thirsty Dame, Seditious Aristocrats, Cahir; Royal Decree, Marching Orders, Alzur's Double-Cross, Knighthood, Recruit
- [x] Console: `leader`, row choices for deck plays, leader and charges in the board header; demo decks with real leaders and Tactical Advantage
- [x] 10,000-match batches with seeds 1 and 2026: 0 failures

**M2: AI tier 1** ([ADR 0009](adr/0009-ai-tier-1.md))
- [x] Module `:ai`; `Agent` and `RandomAgent` moved there from `:sim`; `Tier` (0 random, 1 lookahead)
- [x] `Determinizer`: hidden cards are sampled, not read (own deck order, opponent hand ∪ deck dealt again, match PRNG replaced; `GameState.setRng`)
- [x] `TurnSearch`: whole-turn lines (orders, card, choices, `EndTurn`), opponent choices as min nodes, transpositions by state hash, budget of 1,500 actions; best play-on and best pass line kept apart
- [x] `Branching`: identical hand cards once, three row positions, card plays first
- [x] `Evaluator`/`Weights`: score difference, card advantage, engine value (armor, Shield, Vitality/Bleeding, charges), round wins, match result
- [x] `PassPolicy` and `MulliganPolicy`: rule-based, thresholds in records
- [x] `BatchRunner`: any two tiers, matches in parallel and still reproducible; console opponent is tier 1 (`--ai random` for tier 0)
- [x] Exit-criterion runs: 10,000 tier 1 vs. tier 1 matches with seeds 1 and 2026, 0 failures (2 minutes each on 8 cores)

**M2: fourth slice, keyword mechanics** ([ADR 0010](adr/0010-keyword-mechanics.md))
- [x] Statuses Poison (second Poison destroys) and Immunity (no choice option); `Seize`, `Duel`, `GainCharges` (`ChargesChanged`); `Banish` from the graveyard
- [x] Deathblow credited by `Damage`/`Destroy`/`Duel` with a `Kill` (victim, row, neighbours, excess damage); Grace thresholds with per-card marks (board data, hashed); Exposed on losing the last armor
- [x] `GameState.fromStartingDeck`; keyword conditions in `cards.script.common.Conditions`: Crew (Odrin included), Adrenaline, Bonded, Barricade, Conspiracy, Devotion, Assimilate
- [x] 50 scripts (18 Neutral, 17 Northern Realms, 15 Nilfgaard), each tested; 141 in total
- [x] `scripts/reference-tags.py` regenerates `ReferenceTags`; a test checks every reference definition against `dump/card-data/cards.json` when present: 0 mismatches for all 141
- [x] `DeckSet.KEYWORDS` (`KeywordDecks`): two legal decks of the new cards for the console and the batches
- [x] Batches on the keyword decks, all with 0 failures: random vs. random 10,000 × 2 (seeds 1, 2026); tier 1 mirror 10,000 (seed 1, 6 minutes); tier 1 vs. random 1,000 per seat
- [x] Regression: the scripted decks give the same results as before the slice (tier 1 mirror 6,096 / 3,605 / 299 draws; random 5,549 / 4,205 / 246), so the engine changes left the 91 earlier scripts' behaviour alone

**M2: fifth slice, Create, row choices, standard cards** ([ADR 0011](adr/0011-create-row-choices-and-standard-cards.md))
- [x] `CardCatalog.creatable()` (pool: collectible units and specials; reference catalog: scripted non-tokens; `ReferenceTags.TOKENS` generated)
- [x] `ChoiceKind` on `PendingChoice` (targets, rows, card ids); `Effect.Create` with 3 distinct offers from the match PRNG (`CreateRequested`); `PlayCreated` plays a new instance like a deck card (`CardCreated`)
- [x] Script row choices: `ctx.chooseRow`, `RowRef` codes, `RowChoiceRequested`; console names rows and offers
- [x] 10 Create cards (Uma's Curse, Aguara: True Form, Triss: Telekinesis, Gascon: Iron Falcon, Imperial Diplomacy, Bribery, Zoria and Dazhbog Runestones, Braathens, Artorius Vigo) and 63 standard cards with tokens (24 Neutral, 25 Northern Realms, 14 Nilfgaard), each tested; 214 scripts, all matching the 14.4.0 pool
- [x] `DeckSet.STANDARD` (`StandardDecks`); batches with 0 failures: random 10,000 × 2, tier 1 mirror 10,000 (Northern Realms 60%), tier 1 vs. random 996 and 968 of 1,000; regression batches on the scripted and keyword decks unchanged

**M2: sixth slice, artifacts, zone plays, cooldowns, Transform** ([ADR 0012](adr/0012-artifacts-zone-plays-cooldowns-transform.md))
- [x] Scripted artifacts are playable onto rows (no power, no score); `ARTIFACT_PLAYED` reaction; `ScriptedCard.artifact`
- [x] `PlayFromZone` (`ctx.playFromHand`, `ctx.playFromGraveyard`), `ChangeCooldown` (`ctx.reduceCooldown`, `CooldownChanged`) and `Abilities.resupply`, `CreateInto` (hand/deck), `ctx.chooseCard`, `Transform` (`CardTransformed`), the turn's order-used flag (Initiative)
- [x] 70 scripts (33 Neutral, 21 Northern Realms, 16 Nilfgaard), each tested; 284 in total, all matching the 14.4.0 pool; `scripts/reference-tags.py` now reads only `public` card constants
- [x] `DeckSet.UTILITY` (`UtilityDecks`); batches with 0 failures: random 10,000 × 2, tier 1 mirror 10,000 (11 minutes: about 67 ms per match, the slowest deck set), tier 1 vs. random 996 and 969 of 1,000; scripted and keyword regressions unchanged (the standard decks' Create offers draw from the larger pool now)

**M0: starter decks** ([ADR 0013](adr/0013-starter-decks-start-triggers-row-effects.md))
- [x] Decided (owner delegated, 2026-10-03): house lists of base set cards, since the client's lists weren't available
- [x] `cards.starter.StarterDecks`: Northern Realms "Siege Engineers" (Stockpile, 142/166 provisions) and Nilfgaard "Imperial Formation" (Imperial Formation, 139/166); 25 cards, 22 units, 8 golds each, Tactical Advantage
- [x] Legal with the reference stats and against the real 14.4.0 pool (every card implemented, collectible, from `BaseSet`/`Unmillable`)
- [x] Balanced in the tier 1 mirror from 75% to 57% for Northern Realms (one Reinforced Ballista instead of two, Nilfgaardian Knight and Leo Bonhart for Nilfgaard; the experiments are in the ADR)
- [x] `DeckSet.STARTER` (`--decks starter`); the console plays the starter decks by default

**M2: seventh slice, start triggers, row effects, deck manipulation, two-step choices** ([ADR 0013](adr/0013-starter-decks-start-triggers-row-effects.md))
- [x] Triggers `TURN_START`, `ROUND_START` (any zone, before the draws), `GAME_START` (before the shuffle), `TOP_OF_DECK`; turn start = cooldown ticks (`CooldownTicked`) → row effects → turn-start abilities; auto-pass moved into the engine's settle step
- [x] Row effects (`rules.roweffect.RowEffect`): Frost, Fog, Rain, Storm, Cataclysm, Dragon's Dream; per row and side with a duration, hashed, cleared at round end; the AI evaluation counts their expected damage
- [x] Deck manipulation: `PutInDeck` (top/bottom), `CreateInto` at top/bottom, Banish from hand and deck, `Reveal`
- [x] Two-step choices (`ctx.choose(step, memo)`, `PendingChoice.memo`) and continuations (`CardScript.step`, `ctx.then`)
- [x] Flanking, "Charges: 0", hand/deck/graveyard reactions (`wheneverIn`), Summon from any zone at a position, Spawn with power and statuses, Create and play with statuses, `Swap`, `TriggerTurnEnd`, `SetTimer`, split damage, `COOLDOWN_REDUCED`, Doomed off the board (Echo)
- [x] 41 scripts (15 Neutral, 11 Northern Realms, 15 Nilfgaard, incl. leaders Stockpile and Imperial Formation), each tested; 325 in total, 0 mismatches against the 14.4.0 pool
- [x] Batches with 0 failures: starter decks random 10,000 × 2 (seeds 1, 2026), tier 1 vs. random 1,000 per seat (992 and 978 wins), tier 1 mirror 2,000 (seed 1, 232 s); regressions: scripted random 10,000 gives the earlier numbers exactly (5,549 / 4,205 / 246), keyword, standard and utility random 10,000 with 0 failures

**M2: engine and search performance** ([ADR 0014](adr/0014-engine-and-search-performance.md))
- [x] JFR profile of the starter tier 1 mirror: `graces` after every effect 41%, `HashMap` script lookups 22%, state hash 12%
- [x] `rules.script.ScriptTable`: dense array by card id (open addressing for wide id spans), cached `Optional`s, trigger and reaction bit masks; `CardScripts.byCardId()`
- [x] Allocation-free board loops (`graces`, `listen`, turn start/end, `Evaluator.engine`); one key per search node
- [x] `GameState.searchKey()` (`WordHash64`, not stable, never stored) for transpositions; `Hash64` sealed interface with bulk puts; per-instance data hashed array by array (golden hash updated, same match)
- [x] `-PbatchJvmArgs` on `:sim:batch` for JFR and other JVM flags
- [x] Same matches, faster: starter tier 1 mirror 1,000 in 116.5 s → 59.0 s (543 / 435 / 22 at every step); scripted tier 1 mirror 10,000 162.4 s → 107.0 s (6,097 / 3,604 / 299 both); scripted random 10,000 still 5,549 / 4,205 / 246

**M2: tier 1 turn plan** ([ADR 0015](adr/0015-turn-plan-search-memory.md))
- [x] One hidden-information sample per turn (`LookaheadAgent.Settings.turnPlan`, default on); `TurnSearch.Memory` keeps the turn's positions and reuses only completely searched ones
- [x] 76% of follow-up decisions answered without a node; search nodes −15%; starter mirror 59.0 s → 52.3 s, scripted mirror 10,000 107.0 s → 92.0 s
- [x] Strength unchanged: head to head against per-decision sampling 7,767 / 7,801 / 432 over 16,000 matches (starter and scripted, both seats); tier 1 vs. random 994 and 978 of 1,000 (starter)

**M2: slice 8, Patience, Counters, evolve, Scenarios** ([ADR 0018](adr/0018-patience-counters-evolve-scenarios.md))
- [x] Scope decided (owner delegated): Patience, Counter, evolve, Scenarios; Infused goes to slice 9; Summoning Circle, Torres and Temple of Melitele deferred
- [x] Per-card counter (`GameState.counter`, hashed, kept off the board, reset by Transform), `ChangeCounter`/`CounterChanged`
- [x] Patience (`CardScript.patience`, turn end while a charge is left, `PatienceTriggered`, reaction `PATIENCE_TRIGGERED`); reaction `GRACE_TRIGGERED`; `ResetOrder`; `CreateRandom`
- [x] `Scenarios.scenario` (Prologue, two chapters, destroyed after the last; dump check that every Scenario has two chapters), `Abilities.evolve`/`evolveWithDevotion`
- [x] 25 scripts (16 Northern Realms, 6 Nilfgaard, 3 Neutral), each tested; 350 in total; every card constant matches its dump name
- [x] `DeckSet.PROGRESS` (`ProgressDecks`); console shows `Counter n`
- [x] Batches with 0 failures: progress random 10,000 × 2 (seeds 1, 2026: 6,053 / 3,659 / 288 and 6,017 / 3,692 / 291), tier 1 vs. random 1,000 per seat (1,000 and 851 wins), tier 1 mirror 1,000 (880 / 102 / 18)
- [x] Regressions: scripted random 5,549 / 4,205 / 246, starter random 5,091 / 4,605 / 304, starter tier 1 mirror 548 / 433 / 19, keywords and utility unchanged; standard 5,716 / 3,924 / 360 → 5,805 / 3,869 / 326 (Create offers from a larger pool)
- [x] Golden replay hash updated (the counter joined the hash; same match)

**M2: slice 9, Infused** ([ADR 0019](adr/0019-infused.md))
- [x] Infused abilities as numbered scripts (`CardScripts.infusions()`, `cards.script.infusion.Infusions`, a mask per card) and added categories (interned, `GameState.hasCategory`; every instance category check in the scripts uses it)
- [x] Effects `Infuse`, `AddCategory`, `FireInfusion`, `ReactInfusion`; `Spawn` with a category; infused reactions (board, hand, deck), turn end, Deathwish, played/summoned; Lock disables, Purify removes (`InfusionRemoved`), leaving the board, shuffling and Transform lose them
- [x] Reactions `PLAYER_PASSED` (chosen and automatic passes) and `DECK_CHANGED`; `ctx.script(id)` for "really has Flanking/an Order/Patience" (keywords also mark cards that only mention them; slice 8's Patience and Viraxas checks switched)
- [x] 14 scripts (4 Neutral, 2 Northern Realms, 8 Nilfgaard), each tested; 364 in total; deferred: Bronwen the Bold and Ale of the Ancestors (boost sources), Renfri (leader replacement)
- [x] `DeckSet.INFUSED` (`InfusedDecks`); console shows `Infused +Category`
- [x] Batches with 0 failures: infused random 10,000 × 2 (seeds 1, 2026: 6,212 / 3,563 / 225 and 6,150 / 3,611 / 239), tier 1 vs. random 1,000 per seat (998 and 904 wins), tier 1 mirror 1,000 (653 / 325 / 22)
- [x] Regressions: scripted, starter (random and tier 1 mirror), keywords and utility unchanged; standard 5,747 / 3,910 / 343 and progress 6,024 / 3,694 / 282 (tier 1 mirror 871 / 115 / 14) changed because Create and Alzur draw from a larger pool
- [x] Golden replay hash updated (infusions and added categories joined the hash; same match)

**M2: slice 10, leader abilities** ([ADR 0020](adr/0020-leader-abilities.md))
- [x] Scope decided (owner delegated): the nine unscripted faction leader abilities, Renfri with her curses and blessings, the cards around the leader ability, the Merchants of Ofir stratagems
- [x] Leader abilities as full cards: command-zone reactions (`wheneverIn(Zone.COMMAND, …)`); Transform replaces one with fresh charges; `GainCharges`, `ResetOrder`, `ChangeCooldown` (`ctx.increaseCooldown`) and Infuse work on it; its infusions act at turn end and right after its Order
- [x] `GameState.leaderUses` / `leaderUsedThisTurn` (hashed); `DrawCard` (`ctx.drawCard`, "a card of your choice"); armor on hand and deck cards; `ctx.leader()`; `cards.script.common.Leaders`
- [x] Blessings as infusions 11–17 (`Infusions.blessing`); a played blessing card blesses its controller's leader ability
- [x] 36 scripts (20 Neutral, 6 Northern Realms, 10 Nilfgaard), each tested; 400 in total; every card constant matches its dump name
- [x] `DeckSet.LEADERS` (`LeaderDecks`): leader abilities and stratagems rotate with the match seed (`BatchRunner` takes a deck per seed); console shows a leader ability's Cooldown and blessing
- [x] Batches with 0 failures: leaders random 10,000 × 2 (seeds 1, 2026: 5,132 / 4,620 / 248 and 5,245 / 4,523 / 232), tier 1 vs. random 1,000 per seat (980 and 973 wins), tier 1 mirror 1,000 (445 / 537 / 18)
- [x] Regressions: scripted, starter, keywords, utility and infused random unchanged, starter tier 1 mirror 548 / 433 / 19; standard 5,747 / 3,910 / 343 → 5,756 / 3,903 / 341 and progress 6,024 / 3,694 / 282 → 6,022 / 3,698 / 280 (Create offers from a larger pool)
- [x] Golden replay hash updated (the leader uses joined the hash; same match)

**M2: slice 11, the Neutral base set** ([ADR 0021](adr/0021-neutral-base-set.md))
- [x] Scope decided (owner delegated): the base set's unscripted Neutral golds, specials and artifacts, plus Scepter of Storms; Summoning Circle, the Shupe cards and Elder Bear deferred
- [x] `ReturnToHand` (`ctx.returnToHand`), `Discard` (`ctx.discard`), `ChangeRowEffectTurns` (`ctx.changeRowEffect`, `RowEffectChanged`), `ctx.summonFor`; reactions `TURN_ENDED` (internal `TurnEnding`, event logs unchanged), `UNIT_DESTROYED`, `UNIT_BANISHED` (`CardBanished`); Transform of graveyard cards
- [x] `Abilities.lineage`, `Conditions.lostLastRound`
- [x] 33 scripts (`NeutralBaseSetCards`), each tested; 433 in total; every card constant matches its dump name
- [x] Found by the tier 1 batch: Masterful Sihil returning to the hand without cost let a player replay it forever once the opponent passed (10 matches > 10 minutes, actions cap). Sihil now returns only after playing a bronze card (10 matches: 4 s)
- [x] `DeckSet.BASE_SET` (`BaseSetDecks`, `--decks base-set`)
- [x] Batches with 0 failures: base set random 10,000 × 2 (seeds 1, 2026: 4,464 / 5,263 / 273 and 4,419 / 5,309 / 272), tier 1 vs. random 1,000 per seat (954 and 973 wins), tier 1 mirror 1,000 (385 / 598 / 17)
- [x] Regressions: scripted, starter, keywords, standard, utility, infused and leaders random unchanged, starter tier 1 mirror 548 / 433 / 19; progress 6,022 / 3,698 / 280 → 6,034 / 3,685 / 281 (Create offers from a larger pool)

**M2: slice 12, Shupe's Day Off** ([ADR 0022](adr/0022-shupe.md))
- [x] Scope decided (owner delegated): Shupe's Day Off, the three adventure specials and their 15 Shupe units; nothing else, as ADR 0021 planned
- [x] Package `cards.script.neutral.shupe`: `ShupeCards` (public constants for the four named cards, package-private ones for the units that share their adventure's name) and the enum `Adventure`, checked against the dump's `related` lists
- [x] `EffectContext.random(options, count)` (distinct random picks), `Conditions.noDuplicates`; the rest from existing primitives (`chooseCard` + `createAndPlay`, `createRandom` with a memo, a self-repeating continuation for "split 13 damage")
- [x] 19 scripts, each tested; 452 in total
- [x] `DeckSet.SHUPE` (`ShupeDecks`, `--decks shupe`): two singleton decks with Shupe's Day Off
- [x] Batches with 0 failures: shupe random 10,000 × 2 (seeds 1, 2026: 5,084 / 4,653 / 263 and 5,109 / 4,655 / 236), tier 1 vs. random 1,000 per seat (974 and 944 wins), tier 1 mirror 1,000 (593 / 382 / 25)
- [x] Regressions: scripted, starter, keywords, standard, utility, progress, infused, leaders and base set random unchanged, starter tier 1 mirror 548 / 433 / 19 (Shupe's Day Off joined the Create pool without changing any of these numbers)

**M2: slice 13, the Northern Realms and Nilfgaard base sets** ([ADR 0023](adr/0023-faction-base-sets.md))
- [x] Scope decided (owner delegated): the factions' unscripted base set cards with The Guardian and Ace up the Sleeve, plus Alba Spearman; Combat Engineer (charges off the board) and Jan Calveit (start placement) deferred
- [x] `MoveAcross` (`ctx.moveAcross`, "the opposite row"), `MoveToDeck` (`ctx.moveToDeck`, the card changes owner, `GameState.setOwner`), `Heal` by an amount, `LoseArmor`, trigger `ROUND_END` (`roundEnd`); `Targets.topUnits`, `Targets.randomRow`
- [x] Fixed: Shupe: Mage moved its unit to the other row of its own side; "the opposite row" is the row across the board (ADR 0022 corrected)
- [x] 28 scripts (`NorthernRealmsBaseSetCards` 10, `NilfgaardBaseSetCards` 18), each tested; 480 in total; every card constant matches its dump name
- [x] `DeckSet.FACTION_BASE` (`FactionBaseSetDecks`, `--decks faction-base`)
- [x] Batches with 0 failures: faction-base random 10,000 × 2 (seeds 1, 2026: 5,296 / 4,412 / 292 and 5,306 / 4,391 / 303), tier 1 vs. random 1,000 per seat (986 and 945 wins), tier 1 mirror 1,000 (422 / 543 / 35)
- [x] Regressions: scripted, starter, keywords, utility, infused, leaders and base set random unchanged, starter tier 1 mirror 548 / 433 / 19; standard 5,756 / 3,903 / 341 → 5,731 / 3,913 / 356 and progress 6,034 / 3,685 / 281 → 6,022 / 3,688 / 290 (Create offers from a larger pool); shupe 5,084 / 4,653 / 263 → 5,092 / 4,645 / 263 and its tier 1 mirror 593 / 382 / 25 → 539 / 443 / 18 (the Shupe: Mage fix)

**M2: slice 14, the Crimson Curse set and start placement** ([ADR 0024](adr/0024-crimson-curse-and-start-placement.md))
- [x] Scope decided (owner delegated): the Crimson Curse set's unscripted cards and the cards that choose where they start (Jan Calveit, Ring of Favor, Sunset Wanderers); Cintrian Envoy waits for optional choices
- [x] Trigger `START_PLACEMENT` (after the shuffle, before the coin flip), `MoveInDeck`, `MoveInHand`, `SortDeck` (`DeckSorted`), reaction `TURN_STARTED`, `ctx.repeatDeploy`, a deck card sees its own `DECK_CHANGED`, `Abilities.grace`
- [x] 19 scripts (`NeutralCrimsonCurseCards` 10, `NilfgaardCrimsonCurseCards` 5, `NorthernRealmsCrimsonCurseCards` 2, Sunset Wanderers, Jan Calveit), each tested; 499 in total
- [x] Alzur's Thunder test no longer depends on which random unit is spawned
- [x] `DeckSet.CRIMSON_CURSE` (`CrimsonCurseDecks`, `--decks crimson-curse`)
- [x] Batches with 0 failures: crimson-curse random 10,000 × 2 (seeds 1, 2026: 5,130 / 4,557 / 313 and 5,110 / 4,606 / 284), tier 1 vs. random 1,000 per seat (993 and 972 wins), tier 1 mirror 1,000 (540 / 437 / 23)
- [x] Regressions: scripted, starter, keywords, utility, infused, leaders, base set and faction-base random unchanged, starter tier 1 mirror 548 / 433 / 19; standard 5,731 / 3,913 / 356 → 5,726 / 3,919 / 355, progress 6,022 / 3,688 / 290 → 6,018 / 3,688 / 294 and shupe 5,092 / 4,645 / 263 → 5,083 / 4,658 / 259 (their random picks come from the collectible pool, which grew)

**M2: slice 22, the last in-scope cards** ([ADR 0034](adr/0034-last-in-scope-cards.md))
- [x] Scope decided (owner delegated): all 18 remaining collectible cards and 2 tokens, each in its set's class
- [x] Engine: banked charges, reaction `TARGETED`, optional questions (`PendingChoice.DECLINE`) and yes/no questions (`ChoiceKind.OPTION`, `Ask`), `ShuffleDeck`, remembered cards (`Remember`, `Forget`), `CardScript.fixedPower` and `powerIsArmor`, `SendToGraveyard`, graveyard to hand, Summons onto either side, `spiedBy` and `ordersThisTurn` histories, `ctx.offers()` and Creates into either hand, statuses off the board (a Locked unit runs no Deploy), fizzling steps of transformed cards; `LastCardsMechanicsTest`; console shows the new questions
- [x] Traveling Priestess moved from her counter to banked charges
- [x] 20 scripts, each tested (`NeutralLastCardsTest`, `NorthernRealmsLastCardsTest`, `NilfgaardLastCardsTest`); 642 in total; coverage 243 / 168 / 168
- [x] `DeckSet.LAST_CARDS` (`LastCardsDecks`, `--decks last-cards`)
- [x] Batches with 0 failures: last-cards random 10,000 × 2 (seeds 1, 2026: 4,609 / 5,183 / 208 and 4,630 / 5,121 / 249), tier 1 vs. random 1,000 per seat (977 and 982 wins), tier 1 mirror 1,000 (656 / 328 / 16); starter tier 1 mirror 10,000 (seed 2026) without failures
- [x] Regressions: scripted, starter, keywords, utility, infused, leaders, base set and iron-judgment random unchanged; eleven sets moved (more creatable cards; without the new scripts they reproduce the old numbers); starter tier 1 mirror 548 / 433 / 19 → 549 / 432 / 19 (the Order history joined the search key; see ADR 0034)
- [x] Golden replay hash `92c69990d3de1ae5` (same match); `fa21a8a82d9d08c5` since the unit's origin zone joined the hash (ADR 0109); `0d231cbdd6e7afe5` since each card's base power did (ADR 0110)
- [x] rules.md items 245–264

**M2: slice 21, the Master Mirror and Merchants of Ofir sets** ([ADR 0033](adr/0033-master-mirror-and-merchants-of-ofir.md))
- [x] Scope decided (owner delegated): both sets' unscripted cards with Duny and Desert Treasure
- [x] Engine: `GameState.rightmostPlay` (noted for every play from the hand); test in `PlayHistoryTest`
- [x] 13 scripts (`NeutralMasterMirrorCards` 3, `NeutralMerchantsOfOfirCards` 6, `NorthernRealmsMasterMirrorCards` 2, `NilfgaardMasterMirrorCards` 2), each tested; 622 in total
- [x] `DeckSet.MIRROR_AND_OFIR` (`MirrorAndOfirDecks`, `--decks mirror-and-ofir`): singleton decks, so Radeyah works
- [x] Batches with 0 failures: mirror-and-ofir random 10,000 × 2 (seeds 1, 2026: 5,430 / 4,334 / 236 and 5,362 / 4,417 / 221), tier 1 vs. random 1,000 per seat (996 and 905 wins), tier 1 mirror 1,000 (850 / 135 / 15)
- [x] Regressions: all other sets unchanged but progress, shupe, way-of-the-witcher, price-of-power and thronebreaker (more creatable cards; without the new scripts they reproduce the old numbers), starter tier 1 mirror 548 / 433 / 19; see ADR 0033
- [x] Golden replay hash `2be2d5a9cad35165` (the rightmost play is hashed; same match)
- [x] rules.md items 234–244

**M2: slice 20, the Thronebreaker set** ([ADR 0032](adr/0032-thronebreaker.md))
- [x] Scope decided (owner delegated): all 9 unscripted cards of the set
- [x] Engine: play history (`GameState.plays`, `timesPlayed`, `playsThisRound`, recorded for every play), `MoveToHand` with `ctx.moveToHand`; `PlayHistoryTest`
- [x] 9 scripts (`NeutralThronebreakerCards` 6, `NilfgaardThronebreakerCards` 2, `NorthernRealmsThronebreakerCards` 1), each tested; 609 in total
- [x] `DeckSet.THRONEBREAKER` (`ThronebreakerDecks`, `--decks thronebreaker`) with the set's leader abilities
- [x] Batches with 0 failures: thronebreaker random 10,000 × 2 (seeds 1, 2026: 5,685 / 4,089 / 226 and 5,737 / 4,049 / 214), tier 1 vs. random 1,000 per seat (988 and 882 wins), tier 1 mirror 1,000 (863 / 131 / 6)
- [x] Regressions: all other sets unchanged but progress, shupe, way-of-the-witcher, price-of-power and cursed-toad (more creatable cards; without the new scripts they reproduce the old numbers), starter tier 1 mirror 548 / 433 / 19; see ADR 0032
- [x] Golden replay hash `1f1a787c4a1933d8` (the play history is hashed; same match)
- [x] rules.md items 225–233

**M2: slice 19, the Cursed Toad set** ([ADR 0031](adr/0031-cursed-toad.md))
- [x] Scope decided (owner delegated): the set's unscripted cards and their tokens, plus Sigismund Dijkstra; Mysterious Puzzle Box (several remembered hand cards), Prophet (Lock in the hand) and Torres var Emreis: Founder (Spying in the deck, "up to 3") wait with their tokens
- [x] Engine: `PowerChanged.source`, reactions `BOOSTED_BY_OTHER` and `UNIT_DAMAGED`, `GameState.damageThisTurn`/`boostThisTurn` (cleared each turn), `GameState.createOffers` with `SetCreateOffers`, `ScriptTable.heard` (skips listener scans nobody hears); `BoostSourceAndTurnTotalsTest`
- [x] Cards: `Conditions.wonLastRound`, `Abilities.evolveAfterWin`, `Conditions.noCardOfTenProvisions`, `Sources.legendary`, infusion `BOLD_ECHO`
- [x] 26 scripts (`NeutralCursedToadCards` 11, `NorthernRealmsCursedToadCards` 10, `NilfgaardCursedToadCards` 4, Sigismund Dijkstra), each tested; 600 in total
- [x] `DeckSet.CURSED_TOAD` (`CursedToadDecks`, `--decks cursed-toad`)
- [x] Batches with 0 failures: cursed-toad random 10,000 × 2 (seeds 1, 2026: 5,218 / 4,468 / 314 and 5,294 / 4,399 / 307), tier 1 vs. random 1,000 per seat (991 and 954 wins), tier 1 mirror 1,000 (386 / 593 / 21)
- [x] Regressions: scripted, starter, keywords, utility, infused, leaders, base set, crimson-curse and iron-judgment random unchanged, starter tier 1 mirror 548 / 433 / 19; standard, progress, shupe, faction-base, way-of-the-witcher, price-of-power and uroboros moved (more creatable cards; without the new scripts they reproduce the old numbers), see ADR 0031
- [x] Golden replay hash `0bff2f1b67594f59` (the new state is hashed; same match)
- [x] rules.md items 201–224

**M2: slice 18, the Uroboros set** ([ADR 0030](adr/0030-uroboros.md))
- [x] Scope decided (owner delegated): the set's unscripted cards and the Drone they create; Henry var Attre (Creates into the opponent's hand), Sigismund Dijkstra (boost sources) and King Demavend III (three Banished cards) wait
- [x] No engine change; `cards.script.monsters.MonstersTokenCards` for Monsters tokens that scripted factions create (Drone)
- [x] 17 scripts (`NilfgaardUroborosCards` 9, `NorthernRealmsUroborosCards` 7, Drone), each tested; 574 in total
- [x] `DeckSet.UROBOROS` (`UroborosDecks`, `--decks uroboros`)
- [x] Batches with 0 failures: uroboros random 10,000 × 2 (seeds 1, 2026: 4,809 / 4,966 / 225 and 4,721 / 5,027 / 252), tier 1 vs. random 1,000 per seat (974 and 991 wins), tier 1 mirror 1,000 (358 / 620 / 22)
- [x] Regressions: scripted, starter, keywords, utility, infused, leaders, base set and iron-judgment random unchanged, starter tier 1 mirror 548 / 433 / 19; standard, progress, shupe, faction-base, crimson-curse, way-of-the-witcher and price-of-power moved (more creatable cards), see ADR 0030
- [x] rules.md items 185–200

**M2: slice 17, the Price of Power set** ([ADR 0029](adr/0029-price-of-power.md))
- [x] Scope decided (owner delegated): the set's unscripted cards and Elder Bear; Artaud Terranova and Tissaia de Vries (game history) and Vilgefortz: Renegade (a card into the opponent's graveyard) wait
- [x] `Discard` takes deck cards too, `ctx.moveToGraveyard`; engine test in `BaseSetMechanicsTest`
- [x] 18 scripts (`NeutralPriceOfPowerCards` 6 with Elder Bear, `NilfgaardPriceOfPowerCards` 9, `NorthernRealmsPriceOfPowerCards` 3), each tested; 557 in total
- [x] `DeckSet.PRICE_OF_POWER` (`PriceOfPowerDecks`, `--decks price-of-power`); the first Northern Realms list (14 units) was rebuilt around 17
- [x] Batches with 0 failures: price-of-power random 10,000 × 2 (seeds 1, 2026: 4,961 / 4,772 / 267 and 4,919 / 4,819 / 262), tier 1 vs. random 1,000 per seat (978 and 989 wins), tier 1 mirror 1,000 (182 / 799 / 19)
- [x] The Nilfgaard lean in the tier 1 mirror checked by ablation: no single new card explains it (ADR 0029)
- [x] Regressions: scripted, starter, keywords, utility, infused, leaders, base set and iron-judgment random unchanged, starter tier 1 mirror 548 / 433 / 19; standard, progress, shupe, faction-base, crimson-curse and way-of-the-witcher moved (more creatable cards), see ADR 0029
- [x] rules.md items 168–184

**M2: slice 16, the Iron Judgment set** ([ADR 0028](adr/0028-iron-judgment.md))
- [x] Scope decided (owner delegated): the set's unscripted cards; Knickers (no mechanic in the text), Olgierd: Immortal and Living Armor (continuous power rules) wait
- [x] `Status.DEFENDER` (the opponent can't pick the other cards on its row), `DefenderTest`; `Targets.bondedUnit`, `Abilities.replay`
- [x] 21 scripts (`NeutralIronJudgmentCards` 12, `NilfgaardIronJudgmentCards` 6, `NorthernRealmsIronJudgmentCards` 3), each tested; 539 in total
- [x] `DeckSet.IRON_JUDGMENT` (`IronJudgmentDecks`, `--decks iron-judgment`)
- [x] Batches with 0 failures: iron-judgment random 10,000 × 2 (seeds 1, 2026: 4,767 / 4,999 / 234 and 4,846 / 4,892 / 262), tier 1 vs. random 1,000 per seat (991 and 993 wins), tier 1 mirror 1,000 (633 / 335 / 32)
- [x] Regressions: scripted, starter, keywords, utility, infused, leaders, base set and faction-base random unchanged, starter tier 1 mirror 548 / 433 / 19; standard, progress, shupe, crimson-curse and way-of-the-witcher moved (more creatable cards), see ADR 0028
- [x] rules.md items 151–167

**M2: slice 15, the Way of the Witcher set** ([ADR 0027](adr/0027-way-of-the-witcher.md))
- [x] Scope decided (owner delegated): the set's unscripted cards; Maxii van Dekkar waits for optional choices, Vypper for moves into and Summons from the opponent's graveyard
- [x] Reaction `UNIT_SPAWNED` (Spawn effects, not "Spawn and play"; the new card sees its own Spawn), `SpawnReactionTest`
- [x] 19 scripts (`NeutralWayOfTheWitcherCards` 5, `NilfgaardWayOfTheWitcherCards` 8, `NorthernRealmsWayOfTheWitcherCards` 6), each tested; 518 in total
- [x] `DeckSet.WAY_OF_THE_WITCHER` (`WayOfTheWitcherDecks`, `--decks way-of-the-witcher`)
- [x] Batches with 0 failures: way-of-the-witcher random 10,000 × 2 (seeds 1, 2026: 5,235 / 4,499 / 266 and 5,197 / 4,503 / 300), tier 1 vs. random 1,000 per seat (988 and 971 wins), tier 1 mirror 1,000 (570 / 405 / 25)
- [x] Regressions: scripted, starter, keywords, utility, infused, leaders and base set random unchanged, starter tier 1 mirror 548 / 433 / 19; standard, progress, shupe, faction-base and crimson-curse moved (more creatable cards), see ADR 0027
- [x] rules.md: stale "current limits" fixed (Grace Orders and row-effect durations are done), items 137–150

**Rules: client research** ([rules.md](rules.md#client-research-sweep-of-2026-10-05), 2026-10-05)
- [x] Research sweep (patch notes 9.3–11.10, gwent.one 14.x tooltips, glossary, Steam) analysed against the engine and the 264 open items
- [x] rules.md: what was settled and already matches, 18 differences (D1–D18) by evidence level, what is still unknown; "Sweep:" notes on 79 items (new items 265–267 included)
- [x] Engine changes D1–D9 (official evidence), [ADR 0035](adr/0035-client-rules-from-patch-notes.md):
  - Timers before every other turn-end effect, and a Summoned unit gets its turn end;
  - Patience grows when the Order was not used this turn; Leticia's growth applies at the end of the turn;
  - `Order (Grace n)` opens once its Grace triggered and stays open (`CardScript.Builder.graceOrder`);
  - no cooldown reduction for Locked cards;
  - Doomed cards leaving the board for a hand, deck or graveyard are banished;
  - `createAndPlay` (and a `then` after it) waits behind the queue;
  - Vandergrift's Blade waits when the played unit is gone; Ciri returns from the board at the end of a lost round.
- [x] Tests: `ClientRulesMechanicsTest` (6), Ciri, Leticia, Vandergrift's Blade; Grace-Order card tests updated; every batch 0 failures (moved numbers in the ADR)
- [x] `RuleSet` switches for D10–D18 ([ADR 0036](adr/0036-rule-variants.md)): `RuleVariant` (passed-player turns, no pass after an action, reactions after the whole ability, Shupe's 3 of 5, random ties, Bleeding/Vitality as statuses, halves rounded up, Locked round-end abilities, Immunity in the deck), all off in `RuleSet.STANDARD`; batch argument 6 and console `--variants`
- [x] Tests: `RuleVariantMechanicsTest` (5), `RuleVariantCardsTest` (3), Shupe and `RuleSet` tests; every deck set 10,000 random matches with all variants on, 0 failures; tier 1 batches with all variants, 0 failures; standard numbers unchanged
- [ ] Check D10–D18 and the "not found" items in the client; make each confirmed variant the rule

## Tests

3,956 tests, all green (`./gradlew build`, `test` and `slowTest`; the parameterized batch test counts each deck set): json 22 · rules 405 · cards 1,332 · profile 117 · roster 213 · ai 219 · host 66 · sim 142 · tools 279 · faces 12 · render 416 · tournament 108 · app 523 · audio 9 · net 89 · dedicated 4

## Findings from the dump and site

- gwent.one's `robots.txt` disallows `/video/` and `/audio/`. Per the owner's decision both are grabbed by default; `--kinds` leaves them out.
- Premium videos (`probe-media` on all 1,268 files, 2026-10-03; report `dump/probe/premium.json`): all H.264 + AAC 48 kHz stereo, 0.8–44 MiB (median 18.6 MiB, 23.5 GiB in total), all 60 fps (Goldberry's probe since GB-001's fix). **Four frame sizes, by card generation**: 568×820 (616, nearly all base and early sets 112–201xxx), 544×800 (540, mostly 202–203xxx), 548×786 (99) and 548×800 (13, 202xxx). Loop length: 1,081 within ±250 ms of 20 s; the newest set (203xxx) mostly loops at **18.858 s** (89 files, 1,131 frames); 3 long loops (22.4, 25, 26 s). The smallest file (203159, 839 KiB) is complete, just a simple animation. The transcode must normalise the size and keep each file's own loop length. Frame rate for every file waits for Goldberry GB-001.
- Card backs: `/image/assets/cardback/default-{faction}.png`, 1024×1533 PNG.
- The dump is 14.4.0, the site serves 14.9.0. **Decided 2026-10-03 (owner): card stats and texts come from the dump (14.4.0).** The 14.9.0 attributes the grabber stores in `cards/*.json` are reference only.
- No card in the dump is vanilla (every card has ability text), so real decks need M2 scripts.
- Coin mechanics occur only on Syndicate cards, so the faction filter alone removes them.
- Keyword histogram (cards per keyword, in-scope factions): deploy 540, order 334, spawn 225, melee 128, ranged 115, doomed 103, zeal 100, summon 70, cooldown 65, armor 62, charge 57, deathwish 43.
- Goldberry's FFmpeg decodes VP8/VP9/AV1, Opus, Vorbis, FLAC, MP3, PCM only: premium H.264/AAC must be transcoded (done: VP9 board + AV1/Opus inspect, ADR 0016).
- Premium decode cost in Goldberry (software, i7-4790K): a board stream (VP9 270×388) takes about 3–4% of a core with 32–48 playing; an inspect stream (AV1 558×800) about 40%. A full board fits in about 1.5 cores.
- Premium framing: the videos are not fixed crops of the static art. Each card has its own scale and offset, and many loops are re-staged scenes (figures moved, re-posed, re-lit) that no rectangle fits; the alignment score doesn't tell them apart (ADR 0025). 36 premium cards have a faction card back as their grabbed art (gwent.one has none), 122105 among them.
- Scripted demo batch: Northern Realms wins about 55–59% against Nilfgaard with random agents (depending on the deck build), and 61–62% in the tier 1 mirror (10,000 matches, seeds 1 and 2026; draws about 3%). Tier 1 doesn't remove the lean, so it is the decks. On the symmetric vanilla decks the tier 1 mirror is about even.
- Tier 1 vs. random (1,000 matches per seat): 989 wins as player 0, 944 as player 1 (scripted decks); 995 and 970 (keyword decks).
- Keyword decks: Northern Realms wins 57–58% with random agents but only 36% in the tier 1 mirror (Nilfgaard 62%, draws 3%). Seize, Poison and Assimilate reward deliberate play more than the Northern Realms deck's Crew and Barricade engines; deck strength, not a rules bug. A tier 1 search on these decks costs about twice as much as on the scripted ones (more Zeal orders and choices per turn).
- Reference check: all 141 scripted cards' stats, categories and keywords match the 14.4.0 pool (`ScriptRegistryTest`, runs when the dump is present).
- An evaluation that values unused order charges at 2 points makes the AI hoard them; the order-heavy Northern Realms deck then lost 70% of mirror matches. 0.5 per charge fixed it (ADR 0009).
- Starter decks: Northern Realms wins 51% with random agents (seeds 1 and 2026: 5,091 / 4,605 / 304 and 5,086 / 4,653 / 261) and 57% in the tier 1 mirror (1,140 / 807 / 53 draws). The first lists gave Northern Realms 75% in the mirror: its Reinforced Ballista pair and Foltest's Pride ping every turn, which Nilfgaard couldn't answer.
- Tier 1 on the starter decks: the mirror took 116 ms per match before ADR 0014, 59 ms after it and 52 ms with the turn plan (ADR 0015). What's left in the profile: the `graces` scan (~11%), state copies (~12%), the search key (~7%), reaction scans. 24% of first-of-turn searches hit the 1,500-action budget; those turns cause most of the remaining follow-up work.
- Batch reference numbers since ADR 0015 (seed 1): starter tier 1 mirror 1,000: 549 / 432 / 19 (since ADR 0034, the Order history in the search key; 548 / 433 / 19 before); scripted tier 1 mirror 10,000: 6,094 / 3,604 / 302 (since ADR 0034; 6,095 / 3,603 / 302 before). Random batches are unaffected.
- Random batch reference numbers since ADR 0020 (10,000, seed 1): scripted 5,549 / 4,205 / 246, starter 5,095 / 4,600 / 305 (checked at HEAD for ADR 0103; 5,091 / 4,605 / 304 was stale), keywords 5,816 / 3,957 / 227, standard 5,688 / 3,966 / 346 (since ADR 0034), utility 5,389 / 4,313 / 298, progress 6,016 / 3,695 / 289 (since ADR 0034), infused 6,212 / 3,563 / 225, leaders 5,132 / 4,620 / 248, base set 4,464 / 5,263 / 273 (since ADR 0021), shupe 5,083 / 4,660 / 257 (since ADR 0034), faction-base 5,327 / 4,372 / 301 (since ADR 0034), crimson-curse 5,114 / 4,579 / 307 (since ADR 0034), way-of-the-witcher 5,289 / 4,438 / 273 (since ADR 0034), iron-judgment 4,767 / 4,999 / 234 (since ADR 0028), price-of-power 4,984 / 4,739 / 277 (since ADR 0034), uroboros 4,687 / 5,075 / 238 (since ADR 0034), cursed-toad 5,249 / 4,442 / 309 (since ADR 0034), thronebreaker 5,686 / 4,081 / 233 (since ADR 0034), mirror-and-ofir 5,356 / 4,405 / 239 (since ADR 0034), last-cards 4,609 / 5,183 / 208 (since ADR 0034).
- Crimson Curse decks: Northern Realms "Blood and Wine" wins 51% with random agents and 54% in the tier 1 mirror (540 / 437 / 23).
- Way of the Witcher decks: Northern Realms "Griffin School" wins 52% with random agents and 58% in the tier 1 mirror (570 / 405 / 25).
- Iron Judgment decks: Northern Realms "Iron Falcons" wins 48% with random agents but 63% in the tier 1 mirror (633 / 335 / 32).
- Price of Power decks: Northern Realms "Chapter of Wizards" wins 50% with random agents but only 18% in the tier 1 mirror (182 / 799 / 19); no single new Nilfgaard card explains it (ADR 0029).
- Uroboros decks: Nilfgaard "Fleet of Baccalà" wins 50% with random agents and 62% in the tier 1 mirror (358 / 620 / 22).
- Cursed Toad decks: Northern Realms "Melitele's Faithful" wins 52% with random agents but Nilfgaard "Toussaint Court" 59% in the tier 1 mirror (386 / 593 / 21).
- Thronebreaker decks: Northern Realms "Lyria's Rebels" wins 57% with random agents and 86% in the tier 1 mirror (863 / 131 / 6): Royal Inspiration and Reynard Odo boost every turn. Deck strength, not a rules bug.
- Last-cards decks: Nilfgaard "Torres's Conclave" wins 52% with random agents, but Northern Realms "Last Stand" 66% in the tier 1 mirror (656 / 328 / 16).
- Master Mirror and Merchants of Ofir decks: Northern Realms "Kerack Harbour" wins 54% with random agents and 85% in the tier 1 mirror (850 / 135 / 15): King Belohun lifts its fourteen cheap bronzes to 6 power.
- Faction base set decks: Northern Realms "Kaedwen Court" wins 53% with random agents but 42% in the tier 1 mirror (422 / 543 / 35); draws are 3.5% of the mirror.
- Shupe decks: Northern Realms "Shupe's Travels" wins 51% with random agents and 54% in the tier 1 mirror (539 / 443 / 18, since the Shupe: Mage fix; 593 / 382 / 25 before).
- Base set decks: Nilfgaard's "Dragons and Constructs" wins 53% with random agents and 60% in the tier 1 mirror (385 / 598 / 17): Lineage 4 makes its Dragons big, and the Constructs grow with each other.
- Leader decks: with the leader abilities rotating, Northern Realms "Royal Court" wins 51–52% with random agents and 45% in the tier 1 mirror (445 / 537 / 18): close to even, unlike the progress decks.
- Progress decks: Northern Realms wins 60% with random agents but 88% in the tier 1 mirror (880 / 102 / 18). The Patience mages, Hubert and Siege reward patient play, which tier 1 does; Nilfgaard's Operatives feed the opponent until seized. Deck strength, not a rules bug; the demo decks are for fuzzing, not balance.
- The scripted tier 1 mirror at seed 1 has been 6,097 / 3,604 / 299 since slice 7. The 6,096 / 3,605 recorded at slice 4 predates slice 7's evaluation changes; the unchanged slice 7 commit gives 6,097 too.
- Board textures and VFX textures are not available on gwent.one.
- Picture sizes are exact ½ steps (art 150×215 → 992×1424); JPEG and PNG are visually identical. Only the largest is grabbed.
- Of ~400 distinct frame assets, 8 exist only below the largest size and 12 answer 404 in every size (stale CSS references).

## Next

0. **The global refactoring** ([ADR 0204](adr/0204-global-refactoring-plan.md), accepted): eight phases, each its own ADR and commit. Phase 0 (defects D1–D8 and hygiene) is done ([ADR 0207](adr/0207-refactoring-phase-0-defects-and-hygiene.md)). Phase 1 is split in four ([ADR 0208](adr/0208-refactoring-phase-1a-retired-tests-and-tags.md)): 1a, retired and rewritten tests and the tags, is done; 1b, deterministic timing ([ADR 0209](adr/0209-refactoring-phase-1b-deterministic-timing.md)), is done; 1c, shared test fixtures ([ADR 0210](adr/0210-refactoring-phase-1c-shared-test-fixtures.md)), is done; 1d, the giant test classes split ([ADR 0211](adr/0211-refactoring-phase-1d-the-giant-test-classes-split.md)), is done: phase 1 is done. Next is phase 2, the stale documentation. `M12ExitTest`'s stub field waits for phase 5's `HeadlessMatch`. Eight open questions for the owner (`docs/run`/`docs/roster`, the Spike A cluster, obsolete tools, `Catalogue`, `MatchServer`/`MatchClient`, `:audio`, LFS pilots, `Msg` split).
1. **The fifth calibration run** (owner, [ADR 0206](adr/0206-the-fourth-calibrations-outsiders.md)): the tuning aims 40 points inside each band, two new rungs between the plain search and two turns ahead, and four T4s on stronger decks (count-tybalt `ng-knights`, patricia-vegelbud `ng-control`, longlocks `mo-vampires`, josta `sk-selfwound`). A fresh bundle of this commit, a new unzip, `calibrate.cmd` with no options, the 2026-10-12 `run` folder not put back (its `decks.json` would be replayed anyway: the code changed); about 16–18 hours. Then install, run `./gradlew -q :sim:calibrate --args=check` (ADR 0208), and move `M12ExitTest`'s `SCENARIO_3_FROM` if scenario 3 stops playing first.
2. M7 is done (ADR 0075–0078). The owner's [game-flow.md](game-flow.md) v0.5 replans everything after it: [ADR 0086](adr/0086-game-flow-adopted-milestones-replanned.md) replaces the plan's M8–M10 with M8 engine boundary and new shell, M9 Characters and the Classic Random game, M10 the search, M11 Classic Tournament, M12 Modern, M13 multiplayer, M14 Records, replays and expansion. The plan (v1.0), the design system (v0.7), game-flow (v0.5.1), the README and rules.md follow it; the four questions it asked went unanswered, so its defaults apply (Free play kept as a sandbox, Masters after four factions, an Elo Rating per Mode, scenario 3 fixed). M8 is planned in five slices ([ADR 0093](adr/0093-m8-plan-and-slice-1-the-match-host.md)); slice 1, the headless `:host` with the sim running through it and the leak test, is done; slice 2, the match screen on its Seat's View ([ADR 0094](adr/0094-m8-slice-2-the-match-screen-on-its-view.md)), is done; slice 3, replay format 2, Concede and the pause menu ([ADR 0095](adr/0095-m8-slice-3-replay-format-2-and-concede.md)), is done (Save and exit waits for M9's saves); slice 4, the flow and the new main menu ([ADR 0096](adr/0096-m8-slice-4-the-flow-and-the-new-main-menu.md)), is done; slice 5, the Settings screen ([ADR 0097](adr/0097-m8-slice-5-settings-and-m8-done.md)), is done, and with it M8: its exit criterion is met. M9 is planned in five slices ([ADR 0098](adr/0098-m9-plan-and-slice-1-the-deck-pool.md)); slice 1, `:roster` and the 16 Predefined decks, is done; slice 2, the 24 Characters and the Character Seat on tier 1 ([ADR 0099](adr/0099-m9-slice-2-the-characters-and-the-character-seat.md)), is done; slice 3, Score and the Record ([ADR 0100](adr/0100-m9-slice-3-score-and-the-record.md)), is done; slice 4, the Classic Random game ([ADR 0101](adr/0101-m9-slice-4-the-classic-random-game.md)), is done; slice 5, saves ([ADR 0102](adr/0102-m9-slice-5-saves-and-m9-done.md)), is done, and with it M9: its exit criterion is met. M10 is planned in five slices ([ADR 0103](adr/0103-m10-plan-and-slice-1-the-search.md)); slice 1, the search with the Habit prior and Budgets, every Character on it, is done. Slice 2 is split in two: 2a, beliefs by Tier ([ADR 0104](adr/0104-m10-slice-2a-beliefs.md)), is done. 2b, card classes, the remaining rules and Flaws and the Plans ([ADR 0105](adr/0105-m10-slice-2b-card-classes-rules-and-plans.md)), is done: every Signature rule is played, and ten Flaws (thirteen follow from their rules, Values or decks). Slice 3, pondering and difficulty ([ADR 0106](adr/0106-m10-slice-3-pondering-and-difficulty.md)), is done. Slice 4, calibration ([ADR 0107](adr/0107-m10-slice-4-calibration.md)), is done: the tools, the slip and blunder Budgets and the calibration bundle are built, and the owner runs the calibration and any deck rebalancing on another machine with `sim/build/distributions/gwent-calibration.zip`. The first run (2026-10-09) left otto-bamber and vetala outside their bands and 120 games broken by Deithwen Arbalest's endless reactions to Sigvald, fixed ([ADR 0147](adr/0147-the-calibrations-broken-games.md)); the tuner's brackets keep a Character's rungs between those found too weak and too strong ([ADR 0148](adr/0148-the-tuners-brackets-and-more-rounds.md)). The second run (2026-10-10) is installed: all 56 Characters in their bands, no game broken, `M10ExitTest` enabled: M10's exit criterion is met. The decks spread 1215–2008 (`st-symbiosis` the strongest); rebalancing them is the owner's choice with `bench`. Slice 5 ([ADR 0165](adr/0165-m10-slice-5-using-the-calibration-and-m10-done.md)) is done: the Rating moves against the calibrated Elos and the Random game's picker shows the decks' strengths. M10 is done. M11 is planned in five slices ([ADR 0166](adr/0166-m11-plan-and-slice-1-the-series.md)); slice 1, the Series in `:tournament`, is done; slice 2, Cups and the Tournament Controller ([ADR 0167](adr/0167-m11-slice-2-cups-and-the-tournament-controller.md)), is done; slice 3, the Run ([ADR 0168](adr/0168-m11-slice-3-the-run.md)), is done; slice 4, the Tournament's pages ([ADR 0169](adr/0169-m11-slice-4-the-tournaments-pages.md)), is done; slice 5, the Run on Load and the exit test ([ADR 0170](adr/0170-m11-slice-5-load-and-m11-done.md)), is done, and with it M11. Of M11's follow-ups, finished Runs in the Record and on the Records tab ([ADR 0173](adr/0173-finished-runs-in-the-record.md)) custom Cups on the setup page ([ADR 0177](adr/0177-custom-cups-on-the-setup-page.md)) the Dossier's results per deck ([ADR 0178](adr/0178-the-dossiers-results-per-deck.md)) and the Characters' Series to watch ([ADR 0179](adr/0179-the-characters-series-to-watch.md)) are done: M11's follow-ups are done. M12 (Modern) is planned in five slices ([ADR 0180](adr/0180-m12-plan-and-slice-1-the-modern-deck-rules.md)); slice 1, the Modern deck rules, is done; slice 2 is split in two: 2a, the Deck builder's greedy pass and the Characters' pools ([ADR 0181](adr/0181-m12-slice-2a-the-greedy-deck-builder.md)), and 2b, the Modern Random game ([ADR 0182](adr/0182-m12-slice-2b-the-modern-random-game.md)), are done. Slice 3 is split in two: 3a, Collections in a Modern Run, headless ([ADR 0183](adr/0183-m12-slice-3a-collections-in-a-modern-run.md)), is done. 3b, the Modern Run's pages ([ADR 0184](adr/0184-m12-slice-3b-the-modern-runs-pages.md)), is done: slice 3 is done. Slice 4 is split in two: 4a, Stakes and the Pot, headless ([ADR 0185](adr/0185-m12-slice-4a-stakes-and-the-pot.md)), is done. 4b, their pages ([ADR 0186](adr/0186-m12-slice-4b-the-stakes-pages.md)), is done: slice 4 is done. Slice 5 is split in two: 5a, the Deck builder's search pass and tech slots, in the background and seeded ([ADR 0187](adr/0187-m12-slice-5a-the-search-pass-and-tech-slots.md)), is done. 5b, game-flow scenarios 2 and 3 and a whole Modern Cup headless (`M12ExitTest`), and the starting allowance checked against the Starter pool ([ADR 0188](adr/0188-m12-slice-5b-m12-exit.md)), is done, and with it M12: its exit criterion is met. M13 (Multiplayer) is planned in five slices ([ADR 0197](adr/0197-m13-plan-and-slice-1-the-wire.md)); slice 1, `:net` with the wire codec, frames over TCP and TLS, `MatchServer` with Remote Seats and `MatchClient`, is done; slice 2, reconnects within 120 s to the latest View, the turn and mulligan timers with the host's timeout actions and no-shows ([ADR 0198](adr/0198-m13-slice-2-reconnects-timers-and-no-shows.md)), is done. Slice 3 is split in three: 3a, the lobby and the Deck phase ([ADR 0199](adr/0199-m13-slice-3a-the-lobby-and-the-deck-phase.md)), is done; 3b, the Series over the network on `MatchTable`s, Score with `E` and the multiplayer rating, scenario 4 headless ([ADR 0200](adr/0200-m13-slice-3b-the-series-over-the-network.md)), is done. 3c, the dedicated `gwent-host` with its control channel and scenario 4 on it ([ADR 0201](adr/0201-m13-slice-3c-gwent-host.md)), is done: slice 3 is done. Slice 4 is split in three: 4a, multiplayer Cups under `open` with Characters as entrants, a round's Series in parallel, byes and watching ([ADR 0202](adr/0202-m13-slice-4a-multiplayer-cups.md)), is done. Next: 4b, the `run` rule set: Collections from the Starter pool and the Characters' starting Collections, Stakes in escrow, the Pot and allowances on the host, the Characters' decks from the Deck builder; then 4c, pause and save on the host, Load reopening the lobby, game-flow scenario 5 headless. Then slice 5, the Multiplayer pages and M13's exit.
4. M2: done with the in-scope pool: every Neutral, Northern Realms and Nilfgaard card is scripted. Next for the cards: verify the interpretations against the client (item 9), then the other factions (Monsters, Skellige, Scoia'tael) when the plan takes them up.
5. M3 (ADR 0043): slices 1–4 are done (ADR 0043–0046) and the exit criterion is met; English and Russian (ADR 0048), the face cache with card artwork beside the simple faces (ADR 0049), the inspect view (ADR 0050), 4× MSAA and the GPU golden tests (ADR 0051), the blockout board with the light rig and shadows (ADR 0052), the hover zoom and gwent.one's digits on the faces (ADR 0053, ADR 0054), a bigger hand with the inspect view's numbers and Shield (ADR 0055) and the board's signs as 3D props (ADR 0056) are done. Cards receiving shadows, GPU tests of the screen and the HUD's wrapped text are done since Goldberry build 8 (ADR 0062). Left in M3: core card sounds, blocked on an audio pack.
6. M5 (ADR 0060): slice 1 (the HDR scene, bloom, tone curve, vignette, grain, quality tiers) and slice 2 (compute particles, the deploy dust, ADR 0061) are done. Slices 3 (the VFX library and the class effects, ADR 0063) and 4 (ribbons, decals, lights, distortion, ADR 0064) are done too; consume waits on an engine event. Slice 5 is split in three: 5a, depth of field behind the panels and the leader ability's flare, vignette pulse and chromatic impulse, is done (ADR 0067). 5b, the statuses of 6.3 on the cards (ADR 0068), and 5c, the row effects of 6.4 (ADR 0069), are done too. Slice 6 is split in two: 6a, the per-card effect entries and `gwent-tools vfx` (ADR 0070), is done, and the starter pool has no todo. 6b, the VFX lab, is done too (ADR 0071): every slice of M5's plan is done. What M5 still needs waits on inputs: the faction boards (their ground and rails drawn since ADR 0117; per-board rigs, props and LUTs not yet) and fitting the camera on the M0 reference set (item 7), the full cue map, music and ambience on an audio pack, and the entries' captures on the reference set. Every scripted card's effect entry is written (ADR 0139–0145, `gwent-tools vfx --pool=scripted --strict` at todo 0); their captures wait on the reference set.
7. M0: frame atlases (ADR 0040), the cue map draft (ADR 0041) and the palette sampler with the colour tokens as data (ADR 0042) are done. What M0 still needs is the reference set (60 fps captures and 1080p screenshots of the original, made by the owner); then a samples file, `gwent-tools palette --write`, and fitting the board camera and layout to the same pictures. Spike A (ADR 0038) and Spike C are done; Spike B is covered by the effect engine tests. The board's GPU features are available since Goldberry build 7 (ADR 0047); the reference captures can use Goldberry's composited `--frames=N --capture=`.
8. Premium intro and loop ([ADR 0138](adr/0138-premium-intro-and-loop.md), proposed): the recordings are an intro (art → scene, 0.3–1.5 s) and then about 20 s of a looping scene with random particles; looping the whole file jumps by a median of 15 frames of motion every ~20 s and replays the intro. The owner deferred the choice of playback model on 2026-10-09 (A: intro once then loop, needs a loop range from Goldberry, not filed until A is chosen; B: loop only, buildable now). Then: the baker's `tools.premium.loop` (seam search, 0.5 s cross-fade, manifest schema 3) and a rebake.
9. Rules: resolve the 577 "to verify against the client" items in [rules.md](rules.md). The client research of 2026-10-05 ([rules.md](rules.md#client-research-sweep-of-2026-10-05)) settled about 25 of them and found 18 differences; D1–D9 (official evidence) are done (ADR 0035); D10–D18 are rule variants (ADR 0036). Next: check the variants and the "not found" items in the client, then make the confirmed variants the rule.
