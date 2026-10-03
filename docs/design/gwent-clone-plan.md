# Gwent clone (single-player, 3D) — plan

Draft v0.9 · 2026-10-03 · working title TBD · look, motion and sound: `gwent-design-system.md` v0.6

Changes in v0.9: the starter decks are house lists from base set cards (the owner left the choice to the implementation; ADR 0013), not transcriptions of the client's. Changes in v0.8: frame assets come from the dump, starter decks follow the original lists; no open questions left. Changes in v0.7: boards are built by scripts (deferred), the original display font comes from the asset pack. Changes in v0.6: five separately modelled faction boards and per-card VFX are in scope; the JSON links cards to voice lines. Changes in v0.5: game version wording corrected (gwent.one reports 14.9.0), voice lines keyed by line id with a card → lines table. Changes in v0.4, synced with the design system: battlefield board with a faction mood per side, VFX library instead of generic effects, original audio and voice lines in scope from the own audio pack, reference calibration in M0, new milestone for VFX and audio.

## 1. Goal and scope

Desktop single-player card game with the feel of the Witcher 3 mini-game (sit down against a named opponent, win, take a card) and the rules, cards and visuals of the standalone *GWENT: The Witcher Card Game* (rules as of the last content update, 11.10; card power and provision values as in the dump, game version 14.9.0 on gwent.one today). 3D board, assets loaded from a local gwent.one dump.

**In scope:**

- Full match rules of the standalone game.
- Factions: Northern Realms, Skellige, Nilfgaard, Monsters, Scoia'tael, plus Neutral.
- Opponent roster with fixed decks, card rewards and a local collection; a free-play mode with everything unlocked.
- Deck builder, AI with difficulty levels, save/replay.
- Five separately modelled 3D faction boards, event-driven animation, per-card VFX, premium (animated) cards.
- Original audio: effects, music and card voice lines in English and Russian.

**Out of scope (the simplifications):**

- Multiplayer, accounts, currencies, crafting, kegs.
- Syndicate and every card that depends on coins.
- Ranked, Journey, Arena/Draft, seasonal modes, turn timer.
- 3D leader figures. The leader is shown by its ability pennant and avatar frame.
- Full card pool on day one. Cards are scripted incrementally; unscripted cards never appear in decks, rewards or the builder (section 5).

**Assets:** card art, premium video, names, text and audio are CD PROJEKT RED IP. They stay outside the repository and are read from a configurable local path; the repo holds only code and the importer. Treat it as a personal, non-distributed build; check CD PROJEKT RED's fan content guidelines before sharing anything.

## 2. Stack decisions

| Area | Decision |
|---|---|
| Runtime | Java 25+, FFM for all natives, no third-party Java dependencies |
| Window, input | SDL3 |
| Audio | SDL3 audio streams and own mixer; music and voice streamed through the FFmpeg binding, short effects baked to PCM |
| 3D rendering | SDL_GPU (Vulkan on Linux, D3D12, Metal); shaders in HLSL, compiled offline with SDL_shadercross to SPIR-V/DXIL/MSL; graphics and compute pipelines, feature list in the design system section 4 |
| 2D UI | Goldberry: menus, deck builder, HUD, tooltips, dialogs, card text |
| Video (premium cards) | FFmpeg libavformat/libavcodec through hand-written FFM bindings, royalty-free codecs; shared with goldberry-media if that engine is usable by then |
| Localization | English and Russian; card strings from the dump, UI strings in own resource files; the original display font from the asset pack (covers Cyrillic) plus Inter |
| Look, motion, sound | Tokens in data files (`tokens`, `layout`, `motion`, `vfx`, `audio`), hot-reloadable in dev builds |
| Board models | Built by Blender Python scripts (procedural geometry, CC0 textures), reproducible from the repo, exported as glTF 2.0, baked by the asset baker (own glTF reader) into vertex and index buffers, materials, anchors and node animation |
| Math | Own `Vec3`/`Mat4`/`Quat` over primitives, no JOML |
| Textures | Offline baker to a mip-chained container, mapped and uploaded at runtime; no image decoder in the runtime |
| Build | Gradle (Kotlin DSL), multi-module, shader compilation as a Gradle task |
| Packaging | jlink + jpackage, natives per platform; GraalVM native-image optional later |

**Goldberry with GPU: yes, as the host.** Goldberry owns the window and the 2D layer, the board is an SDL_GPU scene inside its GPU surface. The game needs four things from Goldberry, to be confirmed by the M0 spike:

1. A GPU surface widget exposing the `SDL_GPUDevice` and a per-frame callback with command buffer and target texture.
2. A continuous vsync-driven frame loop while the board is visible (not damage-driven repaint).
3. Alpha compositing of the CPU-rasterized widget layer over the scene (texture upload with dirty rects).
4. Input routing: widgets hit-test first, unhandled pointer events fall through to the scene.

Fallback if the spike fails: the game owns the SDL window and GPU device, and Goldberry renders the UI offscreen into a texture that the game composites. `:render` only takes a device and a target, so it works in both setups.

## 3. Ruleset

All constants live in a `RuleSet` record and are verified against the current client during M0.

| Rule | Value |
|---|---|
| Match | Best of three rounds; a tied round gives both players a round win |
| Board | Melee and Ranged row per side, 9 cards per row |
| Hand | Limit 10; draw 10 at start, draw 3 before rounds 2 and 3 |
| Mulligans | Round 1: 3 for the first player, 2 for the second. Rounds 2–3: 2 each, +1 per card not drawn due to the hand limit |
| Turn order | Coin flip; first player gets the Tactical Advantage stratagem; round winner starts the next round |
| Turn | Any number of Orders and Leader charges, at most one card from hand; ends by playing a card, ending the turn, or passing |
| Deck | 25+ cards, 13+ units, provisions ≤ 150 + leader bonus, bronze ×2, gold ×1, one faction + neutral, one stratagem |
| Card types | Unit, Special, Artifact, Stratagem, Leader ability |

## 4. Architecture

```
:rules   pure Java, headless, deterministic: state, actions, events, effect engine
:cards   generated card data + ability scripts (depends on :rules)
:ai      move generation, evaluation, search (depends on :rules, :cards)
:meta    opponent roster, collection, rewards, profile persistence
:sim     headless AI-vs-AI runner, fuzzing, replay verification
:render  SDL_GPU scene, materials, animation, VFX, video, picking (sees events, not rules)
:audio   SDL3 output, mixer, cue player, voice queue, music streams
:app     Goldberry shell, screens, HUD, presenter (events → timeline), settings
:tools   card-import (dump → card data), asset-baker (images, video, audio, glTF → runtime assets),
         palette-sampler (reference screenshots → color tokens)
```

Data flow for one input:

```
input → Action → Engine.apply(state, action) → [Event...] → Presenter → Timeline → render + audio
                         ↑
              AI (same Action API, runs on a copy of the state)
```

The rules resolve instantly and never wait for animation. The view replays the event list; input is locked while blocking clips run.

### 4.1 Rules core

- `GameState`: mutable, compact (card instances in arrays, int ids), with a cheap `copy()` for AI search and a stable hash for replay checks.
- `Action`: `Mulligan`, `PlayCard(card, row, index)`, `UseOrder`, `UseLeader`, `Choose(options)`, `EndTurn`, `Pass`. Human and AI use the same API.
- `Engine.legalActions(state)` and `Engine.apply(state, action) → List<Event>`.
- **Resolution queue instead of the Java call stack.** Triggers push effects into an explicit queue held in the state. An effect that needs input sets `state.pendingChoice` and returns; the next action must be `Choose`. The state is therefore copyable and serializable at any point, which is what makes save/resume, replay and tree search possible.
- Own seeded PRNG (PCG-class, not `java.util.Random`), so a match is fully defined by seed + decks + action list.
- Events are fine-grained and carry what the view needs: `CardMoved`, `PowerChanged(cause)`, `StatusApplied`, `CardDestroyed`, `CardSpawned`, `ChoiceRequested`, `RoundEnded`, …

### 4.2 Domain vocabulary

Opponent, Collection, Reward · Match, Round, Turn · Zone (Deck, Hand, Row, Graveyard, Banished) · CardDef (static data) and CardInstance (card in a match) · Leader Ability, Stratagem · Action, Choice · Trigger, Effect, Resolution Queue, Status · Event, Timeline, Clip · RuleSet · Determinization.

### 4.3 Key scenario: playing a unit with a targeted Deploy

1. The player picks an Opponent from the roster and a deck built from the Collection; a Match starts. In Round 1, on the human's Turn, the player spends a charge of the Leader Ability, then drags a CardInstance from the Hand Zone onto the Melee Row. The view submits `PlayCard`.
2. The Engine validates the Action against the RuleSet (row limit, turn ownership), moves the CardInstance between Zones and looks up its CardDef; the Deploy Trigger pushes a damage Effect onto the Resolution Queue.
3. The Effect needs a target, so the Engine records a pending Choice and returns the Events so far. The Presenter turns them into a Timeline; the travel Clip plays, the card's premium loop starts, and legal targets light up.
4. The player answers with `Choose`. The Effect removes the target's Shield Status and damages it to zero; the unit moves to the Graveyard Zone, and its Deathwish Trigger spawns a token that is flagged to go to the Banished Zone when it leaves play.
5. The Resolution Queue is empty, the Turn passes. The AI runs a Determinization of the hidden Zones (human Hand, both Deck orders), searches, plays its Stratagem and passes; the Round continues.
6. The human wins the Match; the Opponent's Reward is added to the Collection.

## 5. Cards and abilities

The card pool is the main cost: most cards have unique text, and the dump contains text, not behavior.

- **Data:** `card-import` reads the JSON meta and produces generated `CardDef` data (id, faction, type, color, rarity, power, armor, provisions, categories, keywords, text, art id, premium id) plus English and Russian strings. Keyword markup in card text is kept for tooltips.
- **Faction filter:** the importer keeps the five factions and Neutral, and drops Syndicate together with any card whose text refers to coins or other excluded content.
- **Scripts:** abilities are Java, one small class or lambda set per card, registered by card id, built from engine primitives: triggers (Deploy, Order, Deathwish, turn start/end, on-damage, …), selectors (row, adjacency, filters), effects (damage, boost, move, destroy, spawn, summon, draw, transform, …), statuses, counters and timers. Java over a data DSL: type-safe, debuggable, no interpreter to build.
- **Coverage gating:** each `CardDef` has an `implemented` flag: script with tests, voice lines mapped, and an effect entry that is `own` or `class` (not `todo`). Decks, rewards and the builder only use implemented cards. A coverage report lists remaining cards by missing primitive.
- **Order of expansion:** by keyword, not by card. Implementing one primitive unlocks every card that needs only implemented primitives. Start with the Nilfgaard and Northern Realms starter decks, card for card, plus the neutrals they use (60–80 cards), then Monsters, Skellige and Scoia'tael. The starter decks are house lists of base set cards (`cards.starter.StarterDecks`, ADR 0013).

## 6. Single-player loop

The Witcher 3 structure with standalone rules.

- **Opponent roster:** a data file. Each Opponent has a name, an avatar (art of a character card from the dump), faction, leader ability, deck list, AI tier with style weights (tempo vs. control, pass tendency), and a Reward.
- **Tiers:** novices, veterans, masters; a tier unlocks after enough wins in the previous one. A tournament (consecutive matches with a locked deck) is a late addition.
- **Collection:** new profile starts with one starter deck of the player's choice (Nilfgaard or Northern Realms until the other factions land). First win against an Opponent gives its unique Reward card; every win also gives a random unowned bronze from that Opponent's faction or Neutral. The deck builder shows owned cards only.
- **Free play:** all implemented cards, any Opponent or faction, chosen difficulty and seed. Also the development and test mode.
- The roster grows with the card pool: an Opponent ships only when its whole deck is implemented.

## 7. AI

| Tier | Method | Purpose |
|---|---|---|
| 0 | Random legal action | Fuzzing and test harness |
| 1 | One-turn lookahead: enumerate action sequences for the turn, score by point swing, engine value, card advantage; rule-based pass and mulligan logic | Novice and veteran opponents, rollout policy |
| 2 | Determinized MCTS over the round with Tier 1 rollouts, 1–2 s budget on a background thread | Master opponents |

- Hidden information is sampled, not read: the AI never sees the real human hand or deck order.
- Branching control: canonicalize equivalent targets (identical cards), restrict row index to positions that matter for adjacency, cap target enumeration.
- `:sim` runs AI-vs-AI batches over the roster decks for win-rate sanity and crash hunting.

## 8. 3D rendering

- **Scene:** five modelled faction boards, each authored as a half-board usable on either side; a match joins the player's and the opponent's half at the center line. All boards share one play surface, so rules, camera and HUD never depend on the board. Camera pitched about 63° with a 38° field of view, fitted to the measured 1080p layout of the original. Hand in a camera-space layer, opponent hand as card backs, leader slots on the left, 3D coin, crowns and score medallions on the right, deck and graveyard stacks.
- **Frame:** shadow depth → scene in HDR (board, props, cards) → decals → particles and transparents → distortion → bloom → depth of field → grade, tonemap, vignette → Goldberry layer → swapchain. Particles simulate in compute pipelines.
- **VFX:** an effect is data: emitters, ribbons, decals, lights, distortion, card-surface parameter tracks, camera shake, sound cue. Every card can carry its own effect entry that extends a class effect; the class effect is the fallback. A dev screen (VFX lab) plays one entry with scrub, loop, hot reload and the reference video beside it.
- **Quality tiers:** Low, Medium, High switch individual features; Low must run on integrated GPUs.
- **Cards:** one rounded thin-box mesh, instanced. Each visible card owns a layer in a card-face texture array; a 2D compose pass rebuilds a layer only when the card's visible state changes (art + frame + power/armor/provision badges with MSDF digits + status icons). The scene shader then samples one texture and adds lighting, gold-card gloss, hover glow and the back face. About 64 layers cover the board, the hand and choice popups.
- **Frame set:** the pictures are raw art, so the face is composed from the frame assets in the dump: borders, power and provision plates per faction, armor shield, counter coin, rarity flags, type and status icons, card backs. The baker packs them into atlases and derives normal and roughness maps for the borders; the layout lives in data.
- **Picture sizes:** the baker maps the dump's sizes to uses instead of downscaling at runtime: small for deck-builder grids and stacks, medium for the board face cache, large for the inspect view.
- **Premium cards:** the art layer of a face is replaced by a looping video frame.
  - Decoder pool with a cap on concurrent streams; a setting selects the policy: off, hovered/inspected/just-played only, or all visible up to the cap.
  - Frames are uploaded as Y/U/V planes and converted in the face compose pass; an animating card recomposes its layer once per video frame. Static art is always loaded first and stays as the fallback.
  - Source is MP4, mapped from card id by the JSON. The baker always transcodes through the system `ffmpeg` CLI into two AV1 or VP9 streams per card: board resolution (cheap software decode) and inspect resolution. The source codec matters only to the baker, never to the runtime.
  - Video is view-only and never touches rules or replays.
- **Inspect view:** full-resolution art or premium loop with text and tooltips, drawn by Goldberry around a GPU card.
- **Picking:** CPU ray vs. card boxes; there are too few objects to need an id buffer.
- **Animation:** tween/spring system on a virtual clock (deterministic tests, fast-forward). Durations and easings are motion tokens; the clip list is the design system section 7.
- **Text:** only digits in 3D; all other text goes through Goldberry.
- **Audio:** buses Music, Ambience, SFX, UI, Voice. The cue player runs on the same timeline as the clips. A hand-edited cue map assigns audio pack files to cue ids and is validated by the baker; voice files are keyed by line id and locale, with the card → lines table taken from the JSON (several lines per card, shared between variants of a character).

## 9. Screens (Goldberry)

Main menu · profile (new game, starter deck choice) · opponent roster · deck list · deck builder (filters, provision meter, validation) · collection browser · free-play setup (decks, difficulty, seed) · in-match HUD (mulligan, choice popup, graveyard browser, pass/end turn, history log, tooltips) · round and match result with reward reveal · settings (language, premium policy, audio) · replay viewer.

## 10. Testing

- Per-card script tests in a given/when/then form on `GameState`.
- Fuzzing through `:sim` with invariants: row ≤ 9, hand ≤ 10, a card in exactly one zone, queue empty at turn end.
- Golden replays: seed + actions → final state hash, run on every build.
- Presenter and animation tests on the virtual clock; offscreen render checks with tolerance (GPU output is not byte-exact across drivers).

## 11. Milestones

**M0 — Inventory and spikes.**
Inventory the dump: JSON fields and id mapping to art and premium files, English and Russian strings, picture sizes, presence of frames/badges/icons/card back, premium codec/resolution/loop length (`ffprobe`), audio pack structure (effects, music, voice lines per card and locale). List what is missing (board textures, card back, VFX textures). Build the reference set of the original (60 fps captures, 1080p screenshots) and `palette-sampler`; calibrate color tokens and fit the camera to the measured layout. Build `card-import` with the faction filter and a keyword histogram to size the scripting work. Spike A: SDL_GPU scene inside Goldberry with instanced cards, widget overlay and input fall-through. Spike B: resolution queue with five representative cards (vanilla, targeted Deploy, Order with charges, Deathwish spawn, play-from-deck). Spike C: transcode and decode one premium file into a card face; check its crop against the static art. Verify `RuleSet`.
*Exit:* Goldberry host vs. offscreen fallback decided, frame atlases baked, premium pipeline confirmed, starter deck lists frozen (house lists, ADR 0013), color and layout tokens calibrated, cue map drafted.

**M1 — Rules core.**
State, zones, match/round/turn flow, mulligan, pass, scoring, vanilla units, replay format, console driver.
*Exit:* a full match of vanilla cards plays in the console and replays to the same hash.

**M2 — Effect engine and starter pool.**
Triggers, selectors, effects, statuses, choices; leader abilities and stratagems; 60–80 scripted cards; AI Tier 0 and 1; `:sim`.
*Exit:* 10,000 AI-vs-AI matches without invariant violations.

**M3 — 3D vertical slice.**
Blockout board, glTF baking and scene loading, lighting and shadows, card mesh, `card_surface` and face cache, hand and rows, drag-to-play, presenter and timeline, picking, core card sounds, minimal HUD.
*Exit:* a full match against Tier 1 is playable on the 3D board.

**M4 — Complete match UX.**
Mulligan screen, target and card choices, graveyard browser, leader and order activation, round transitions, result screen, inspect view, history log.

**M5 — Boards, VFX, audio and post.**
Northern Realms and Nilfgaard boards; VFX library (effect classes, flavors, statuses, row effects) and VFX lab; per-card effects for the starter pool; compute particles, decals, distortion, bloom, depth of field, quality tiers; full cue map, music, ambience, voice lines.
*Exit:* every clip and cue of the design system sections 7 and 8 exists, and no card of the starter pool has a `todo` effect entry.

**M6 — Premium cards.**
Baker video pipeline, decoder pool, playback policies, premium in board and inspect view.

**M7 — Deck builder and collection.**
Browser, filters, validation, profile and deck persistence, free play.

**M8 — Opponents and rewards.**
Roster data, tiers, reward rules and reveal, first set of Nilfgaard and Northern Realms opponents.
*Exit:* a new profile can play through the first tier and build a deck from won cards.

**M9 — AI Tier 2.**
Determinization, MCTS, style weights per opponent, tuning through `:sim`.

**M10 — Expansion and polish (continuous).**
Monsters, Skellige and Scoia'tael with their boards, card pool by keyword with per-card effects, more opponents, tournament, settings, save/resume, replay viewer, packaging for Linux, Windows, macOS.

## 12. Risks

| Risk | Mitigation |
|---|---|
| Card pool volume | Coverage gating, keyword-first expansion, playable game from 60–80 cards |
| Rules fidelity (trigger ordering, edge cases, no official spec) | Original client as reference, discrepancy log, per-card tests |
| Goldberry GPU path maturity | M0 spike, offscreen-UI fallback |
| Script-built boards fall short of the original's hand-made dressing | Blockout first; judge the first board against captures before committing to five; bought or CC0 kits as fallback |
| Many premium cards decoding at once | Decoder cap, board-resolution streams, playback policy setting, static fallback |
| Premium source codec unknown | Runtime never reads the source; the baker transcodes everything, codec checked with `ffprobe` in M0 |
| AI strength under hidden information and wide branching | Tier 1 ships first; Tier 2 only gates master opponents |
| Art production volume: five modelled boards and several hundred card effects, on top of the card scripts | Shared play surface and half-board authoring, blockout first, two boards before the rest; effects extend class effects, VFX lab, coverage report with `own` / `class` / `todo` |
| Fidelity to the original judged by eye | Reference set, measured layout, palette sampling, ±2 frame timing checks |
| Audio pack files have no mapping to cues | Hand-edited cue map; the baker reports unmapped slots and unused files |
| Texture memory | Face cache at medium size, large pictures only in inspect view; BC7 baking if needed |

## 13. Open questions

None at the moment. The Nilfgaard and Northern Realms starter decks are frozen (ADR 0013); Monsters, Skellige and Scoia'tael get theirs, built by the same rules, when those factions land (M10).
