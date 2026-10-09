# Gwent clone — design system

Draft v0.7 · 2026-10-07 · companion to `gwent-clone-plan.md` v1.0 and `game-flow.md` v0.5.1

Changes in v0.7: the screens follow game-flow's screen map (9.3), the match menu is the pause menu (9.2), Settings use game-flow's groups Audio, Video and Gameplay (10), and a won card replaces the old reward (3.1, 7, 8.2).

## 0. Fidelity target and method

Target: the standalone client in look, motion and sound (last content update 11.10; gwent.one reports game version 14.9.0 today).

- **Reference set.** 60 fps captures and 1920×1080 screenshots of the original for every screen in section 9 that the original has and every clip in section 7.
- **Measured values (M).** Two sources. (1) The 1080p constants and image crops of a public automation bot for the PC client (`vadash/gwent-daily-demo`, client of 2019–2020): PC layout rectangles and UI gold. (2) Five Google Play screenshots of the mobile build (Russian locale, 2208×1242 and 1136×640): colors, card anatomy, camera and the element inventory. Mobile frames the board closer than PC, so the PC rectangles stay the layout target and the mobile numbers are a cross-check.
- **Estimated values (E).** Everything else is a starting point from observation. Colors are corrected with `palette-sampler` on reference screenshots, durations by counting frames, card layout by overlaying a reference card.
- **Everything is a token.** Values live in data files (`tokens`, `layout`, `motion`, `vfx`, `audio`), hot-reloadable in a dev build. Shaders and clips take parameters, no literals in code.
- **Audio.** The cue slots of section 8 map onto the own audio pack (voices, music, effects). Like the art, the pack is CD PROJEKT RED IP and stays outside the repo.

## 1. Tokens

### 1.1 Color

Tokens are sRGB hex; shaders convert to linear. The game reads them from `render/src/main/resources/io/github/digitalsmile/gwent/render/token/colors.json` (ADR 0042), which is authoritative; `gwent-tools palette` measures and updates it. Emissive strength is a separate HDR multiplier (`glow-*`, 2–8×). Src: M measured (pixel-sampled), E estimated.

| Group | Token | Value | Src | Use |
|---|---|---|---|---|
| Core | `ink-900` / `800` | `#0A0807` `#0F0E0D` | M | Screen and banner backgrounds, scrims |
| Core | `ink-700` / `600` | `#1F1C18` `#2B2722` | E | Raised surfaces |
| Core | `wood-900` / `700` / `600` | `#18110D` `#271A13` `#322219` | M | Menu and deck-builder panels |
| Core | `field` | `#000000` | M | Input fields |
| Text | `text-100` | `#FFFFFF` | M | Labels, coin label, hand count |
| Text | `text-200` / `300` / `500` | `#E0E0E0` `#C7C7C7` `#646464` | M | Titles on dark, secondary, disabled |
| Gold (UI) | `gold-200` | `#F4DB7E` | M | Leading score at full glow |
| Gold (UI) | `gold-300` / `400` | `#D8C078` `#CDB36B` | M | Leading score, top of display-type gradient, highlights |
| Gold (UI) | `gold-500` | `#AF965A` | M | Bottom of display-type gradient, accents |
| Gold (UI) | `gold-700` / `900` | `#907030` `#625433` | M | Crowns, hairlines, shadows |
| Card frame | `frame-gold-hi` / `body` / `shade` | `#D89C2C` `#C29134` `#754719` | M | Gold border at full size; warmer and more saturated than UI gold |
| Card frame | `frame-gold-board` | `#AD9558` | M | Gold border at board size |
| Card frame | `frame-bronze-board` | `#4A4540` | M | Bronze border at board size reads as dark grey-brown |
| Card frame | `frame-bronze` | `#9A6B43` | E | Bronze border at full size |
| Card frame | `plate-trim` | `#DCC672` | M | Trim of the power and provision plates |
| Card frame | `digit` / `digit-shade` | `#FBF8D7` `#C4BCA5` | M | Power digits at base value (light to body) |
| Card frame | `digit-provision` | `#FDCF79` | M | Provision digits |
| Card frame | `armor` / `armor-trim` | `#F0DDBD` `#D3B46B` | M | Armor shield and its rim |
| Card frame | `counter` / `counter-shade` | `#C4A85B` `#977540` | M | Charge and timer coin |
| Semantic | `boost` | `#85FE82` | M | Power above base (sampled `#85FE82`–`#91FD91`) |
| Semantic | `damage` | `#F71412` | M | Power below base |
| Semantic | `select` | `#3EB9CF` | M | Outline of the selected or resolving card |
| Semantic | `turn-active` | `#8DE3A0` | M | Glow ring of the coin on the player's turn |
| Semantic | `side-player` / `side-opponent` | `#0E5D94` `#870603` | M | Score ribbons, coin sides, result banner |
| Semantic | `leader-badge` / `leader-digit` | `#690C07` `#FBCA94` | M | Leader ability pennant (Monsters sample) and its charge digit |
| Semantic | `leader-charge-on` / `off` | `#801909` `#4B120A` | M | Leader charge indicator (PC) |
| Semantic | `score-trailing` | `#DDE7E0` | M | Trailing total score, cool white |
| Semantic | `hint` | `#0CF2A9` | M | Input hints (PC) |
| Semantic | `order-ready` | `#F7C948` | E | Order available |
| Semantic | `target-valid` | `#FFE9A8` | E | Outline on legal targets |
| Semantic | `intent-harm` / `help` / `neutral` | `#F71412` `#85FE82` `#CDB36B` | E | Targeting arrow |
| Panel | `frame-teal` / `frame-teal-shade` | `#5E9079` `#34423C` | M | Painted frame of list entries and selected tiles |
| Panel | `icon-brass` | `#956D47` | M | Small UI icons (search) |
| Faction | `northern-realms` | `#354A66` | M | Plates, pennant, deck icon |
| Faction | `nilfgaard` | `#403D38` | M | Charcoal, always paired with gold |
| Faction | `monsters` | `#882214` (plate `#58170D`) | M | |
| Faction | `skellige` | `#4B3662` | M | |
| Faction | `scoiatael` | `#738A25` (shade `#4C5C19`) | M | |
| Faction | `neutral` | `#5F3D23` (plate `#362916`) | M | |
| Rarity | `legendary` | `#FD7210` | M | Corner flag |
| Rarity | `epic` | `#974D9E` | M | Corner flag (few pixels sampled) |
| Rarity | `rare` / `common` | `#3F8FE0` `#B8B8B8` | E | Corner flag |
| Status | `status-icon` | `#1C79AB` | M | Glyph of the round status icon on a dark disc |
| Status | `poison` `bleeding` `lock` `shield` `vitality` `veil` | `#7BC043` `#B3122B` `#8C8C8C` `#F3D36B` `#57C785` `#B58CFF` | E | VFX tints |
| Result | `banner` / `banner-shade` | `#212E51` `#162543` | M | Victory banner cloth |
| Result | `banner-trim` / `trim-shade` | `#D6B86C` `#927234` | M | Banner edging |
| Result | `banner-type` | `#F2F4F6` → `#D9D9DB` | M | Silver letters |
| Result | `crown` / `crown-shade` / `gem` | `#F7D761` `#D0A54E` `#49BEF7` | M | Crown emblem |

Three things the samples show: faction colors are dark and muted, not saturated primaries; UI gold is pale, while the card frame gold is warm and orange; display type carries a vertical gradient from `gold-300` to `gold-500`.

### 1.2 Typography

| Role | Family | Size at 1080p | Notes |
|---|---|---|---|
| Display (banners, screen titles, buttons, headers) | Spectral SC Bold (700), SemiBold (600) for small headers: lowercase as small capitals. Covers Cyrillic (ADR 0132) | 56 / 40 | `assets-local/fonts/spectral`, SIL OFL 1.1, shipped among `:app`'s resources (`app.theme.font.GameFace`). Filled with the `gold-300` → `gold-500` gradient or `text-100` |
| Title (card and deck names, menu labels) | Spectral SemiBold (600), keeping its case | 28 / 22 | |
| Body (ability text, lists) | Spectral Medium (500), lines at 1.25 | 17/24, 15/20 | In place of Inter since ADR 0132 |
| Flavour, categories | Spectral Medium Italic (500) | 15/20 | |
| Caption | Spectral Medium (500) | 13/16 | |
| Card digits | gwent.one's digit sheets on the faces (ADR 0053); the board's and portraits' number labels in Inter | 0.11–0.15 card heights | Unchanged by ADR 0132: an MSDF set from Spectral SC Bold (`0–9 + −` are all there) is not baked |

Card name and ability text are never on the card. They appear in the info panel (section 9), as in the original.

### 1.3 Motion

| Token | Value | Use |
|---|---|---|
| `dur-instant` | 80 ms | Hover response, button press |
| `dur-fast` | 150 ms | Highlights, fades |
| `dur-base` | 250 ms | Flips, pops, row reflow |
| `dur-move` | 380 ms | Card travel |
| `dur-slow` | 600 ms | Dissolve, round score compare |
| `dur-epic` | 1000–1500 ms | Leader ability, round banner |
| `stagger` | 70 ms | Dealing, multi-target effects |
| `ease-arrive` | cubic out | Things coming to rest |
| `ease-leave` | cubic in | Things departing |
| `ease-move` | cubic in-out | Travel |
| `ease-pop` | back out, overshoot 1.3 | Number punch, badge appear |
| `ease-slam` | quart in on the last 25% of travel | Landing on the board |
| `spring-ui` | stiffness 300, damping 35 (critically damped: no overshoot; ADR 0079) | Hover lift and zoom, hand reflow, drag follow |

A global speed setting (×1, ×1.5, ×2) scales every clip duration, not hover or drag.

### 1.4 Units and geometry

- 1 world unit (wu) = card width. Axes: x right, y up, z toward the player, origin at board center.
- Card: 1.000 × 1.51 × 0.012 wu (aspect measured on a full-size card, 477 × 720 px), corner radius 0.045, edge bevel 0.006.
- Reference frame 1920×1080; the HUD scales with height; minimum 1280×720.

## 2. Scene

### 2.1 Camera

Perspective, pitched about 63° down. Starting values from the mobile match screenshot: vertical FOV 38°, 12 wu from the board center. Evidence: slot pitch of 142, 148 and 158 px on three consecutive rows (about 5.5% growth per row) and an on-screen card aspect of 1.30, 1.39 and 1.42 against the true 1.51. The PC client frames the board wider, so the camera keeps this pitch and is fitted to the PC rectangles below. Mouse parallax ±0.1 wu with `spring-ui`. Optional camera shift toward the active side on turn change (the original has this as a setting).

### 2.2 Layout

Reference rectangles at 1920×1080 as x, y, w×h, from the PC client. `layout` tokens store these screen rectangles; world positions are unprojected onto the play surface through the fitted camera at load time.

| Element | Rectangle | Src |
|---|---|---|
| Player half of the board | 272, 515, 1446×396 | M |
| Player Melee row | 384, 509, 1103×182 | M |
| Player Ranged row | 528, 714, 969×186 | M |
| Player hand strip | 387, 903, 1141×177 | M |
| Player leader area | 28, 696, 134×152; charge badge 33, 902, 51×51 | M |
| Turn coin | Right edge, center ≈ 1850, 540 | M |
| Round crowns | 1837, 613 (player) and 1838, 421 (opponent), 22×31 each | M |
| Total score | 1821, 671, 75×54 (player) and 1821, 352, 75×54 (opponent) | M |
| Opponent side | Mirrored above the center line (y ≈ 505), smaller by perspective | E |
| Showcase | Left third of the screen | E |

Elements confirmed by the mobile screenshots (same arrangement, positions differ slightly):

| Element | Look and place |
|---|---|
| Row tiles | A stone tile with the row icon (sword, bow) at the right end of each of the four rows |
| Graveyard | Left of the hand (player) and top left of the board (opponent); top card visible, count in a diamond |
| Deck | Right of the hand (player) and top right (opponent); card backs stacked, count in a diamond |
| Hand count | `n/10` at the top and bottom of the right column |
| Total score | Display digits on a ribbon in the side color; the leading score is gold with glow, the trailing one cool white |
| Turn coin | Carved wooden coin with the label; `turn-active` glow ring on the player's turn, the other face on the opponent's |
| Crowns | One above and one below the coin, grey until won |
| Leader ability | Pennant in the faction color with the ability icon and the charge digit, left column; player avatar frame in the corner |
| Leader figure | The original stands a 3D leader figure at the left of each half; not in scope here |

Cross-check from the mobile build, scaled to 1080p: row centers at y ≈ 380 (opponent Melee), 578 (player Melee), 784 (player Ranged); cards of 123×161, 129×179 and 137×196 px on those rows. The PC rectangles put the player rows at 600 and 807.

Hand: a camera-space layer along the bottom edge. Resting cards show their top 177 px (M); fan radius 14 wu, max spread 28° (E). Hover: 42% of screen height, upright, fully visible. Opponent hand: backs along the top edge, about half visible.

### 2.3 Lighting

- Key: directional, warm (`#FFD9A8`), azimuth −35°, elevation 55°, shadow-casting.
- Fill: hemisphere ambient, sky `#5B6B80` × 0.35, ground `#2A2018` × 0.2.
- Rim: cool back light `#8FB4FF` × 0.6, catches card edges and metal borders.
- Up to 8 dynamic point lights for torches, impacts, fire and lightning.
- Environment: one prefiltered 128² cubemap per board for metal and foil reflections.
- These are the defaults of the blockout board; each faction board brings its own rig.

### 2.4 Faction boards

Five separately modelled boards, one per faction. Each is authored as a half-board that works on either side (turned 180°); a match shows the player's faction near and the opponent's far, joined at the center line. All boards share one play surface (row planes, slots and anchors from `layout`), so rules, camera and HUD never depend on the board.

- **Package:** glTF scene (meshes, materials, node animation), anchor nodes (rows, tiles, deck, graveyard, leader pennant, coin), light rig, environment cubemap, grade LUT, ambient emitters, ambience loop.
- **Budget per half:** up to 150k triangles, 12 materials, 2K texture sets (4K ground on High), 4 animated props (vertex-shader wind, node animation, flipbook fire).
- **Dressing level, from the screenshots:** dense props around a clear play surface and strong local lights. The three boards shown are a snow-dusted stone courtyard with a forge and barrels, a forest graveyard with statues and a lantern, and a timber deck with barrels and candles.
- **Authoring:** boards are built by Blender Python scripts (procedural geometry, CC0 textures) and exported as glTF, so each board is reproducible and reviewable as code. Deferred until after the vertical slice.
- **Order:** a blockout board for the vertical slice, then Northern Realms and Nilfgaard, then the other three.

| Faction | Light and grade | Setting | Ambient motion |
|---|---|---|---|
| Northern Realms | Cold blue dawn | Siege camp on a muddy field, timber and banners | Drifting smoke, cloth |
| Nilfgaard | Low golden sun, deep blacks | Black stone and dark soil, standards | Dust motes in light shafts |
| Monsters | Red-brown dusk | Swamp floor, roots, bone totems | Fog wisps, fireflies |
| Skellige | Overcast teal-violet | Snow, rock, ship timber | Snow flurries, wind gusts |
| Scoia'tael | Green forest shade | Moss, ruins, leaf litter | Falling leaves, light shafts |

The settings are my assignment per faction, to be corrected against captures of each original board.

## 3. Card

### 3.1 Anatomy

Measured on the screenshots. Normalized card coordinates, u right, v down.

**Board size** (rows): the art carries almost everything.

| Layer | Placement | Content |
|---|---|---|
| Art | Full bleed | Static picture or premium video frame |
| Border | Thin, worn edges | `frame-gold-board` or `frame-bronze-board` |
| Power | Top left, center ≈ (0.14, 0.11), height ≈ 0.15 | Display digits straight on the art over a soft dark corner; no plate |
| Armor | Top right, center ≈ (0.85, 0.11), width ≈ 0.22 | Cream shield with a dark digit, hidden at 0 |
| Counter | Bottom, center ≈ (0.46, 0.91), diameter ≈ 0.26 of the width | Gold ring coin with charges, cooldown or timer |
| Status | Bottom left, center ≈ (0.22, 0.93), diameter ≈ 0.20 | Dark disc with a `status-icon` glyph; several stack to the right |

**Full size** (inspect, deck builder, won card):

| Layer | Placement | Content |
|---|---|---|
| Frame | Ornate, worn | `frame-gold-*` or `frame-bronze` |
| Power plate | Diamond at the top left, u −0.01–0.32, v 0.02–0.20 | Plate in the faction color with `plate-trim`; digit center (0.16, 0.11), height ≈ 0.11. Cards without power show their type icon here |
| Rarity | Small corner flag behind the plate, top left | Rarity color |
| Provision plate | Bottom right, u 0.80–0.98, v 0.82–0.98 | Plate in the faction color with `digit-provision`; bread-and-bottle mark above it, v 0.70–0.82 |

**Hand size:** as board size while resting; full size on hover (E).

### 3.2 States

| State | Treatment |
|---|---|
| Idle in hand | Slight idle sway, 0.5° at 0.2 Hz, phase per card |
| Hover in hand | Lift, upright, scale to 42% screen height, neighbors spread 0.35 wu, tilt toward cursor up to 6° with specular sweep, info panel opens |
| Unplayable | Desaturate 60%, darken 30% |
| Dragging | Follows pointer with `spring-ui`, tilt from velocity up to 12°, soft shadow grows with height, valid rows glow |
| Hover on board | Lift 0.08 wu, info panel opens |
| Selected / resolving | `select` outline, card raised and enlarged above its row |
| Legal target | `target-valid` outline pulsing at 1.2 Hz, others darken 35% |
| Order ready | Trigger mark glows `order-ready`, slow pulse |
| Boosted / damaged | Digits in `boost` / `damage` |
| Locked, poisoned, shielded, etc. | Status icon plus a surface effect (section 6.3) |
| Premium | Video art, foil response on the border |
| Face down | Faction card back |

### 3.3 Numbers

Base value in `digit`, above base in `boost`, below in `damage`. On change: digit punch to 1.35× with `ease-pop` over 220 ms, and a floating delta (`+3`, `−3`) rising 0.4 wu and fading over 700 ms. Deltas always carry the sign so the change reads without color.

## 4. Render features

| Feature | SDL_GPU mechanism | Used for | Tier |
|---|---|---|---|
| HDR pipeline | RGBA16F targets, final tonemap | Everything | All |
| Anti-aliasing | MSAA 4× with resolve | Card and prop edges | Medium/High; FXAA on Low |
| Shadows | Depth pass 2048² (High 4096²), PCF | Cards, props | Medium/High; blob shadows on Low |
| PBR-lite shading | GGX with normal, roughness, metal maps | Board, borders, coin, crowns, props | All |
| Environment reflections | Prefiltered cubemap | Metal, foil | Medium/High |
| Static mesh scenes | glTF baked to vertex and index buffers, node animation, vertex-shader wind | Faction boards | All |
| Instancing | Per-instance buffers | Cards, particles, props | All |
| Texture arrays | 2D array textures | Card faces, flipbooks | All |
| Anisotropic filtering 8× + mips | Sampler state | Faces at grazing angle | All |
| Video textures | Y/U/V plane upload, conversion in compose | Premium cards | All (policy setting) |
| MSDF | Distance-field sampling | Digits, icons | All |
| GPU particles | Compute pipeline updating particle buffers | Rain, snow, embers, dust, leaves | Medium/High; CPU with lower counts on Low |
| Soft particles | Depth texture read | Fog, smoke, dust | Medium/High |
| Ribbons and trails | Dynamic vertex buffers | Projectiles, summon trails, arrow | All |
| Decals | Projected quads on the board | Scorch, frost, blood, wetness | All |
| Distortion | Scene color copy + offset map | Heat, frost shimmer, shield, shockwave | High |
| Dynamic lights | Forward, up to 8 | Impacts, fire, lightning, torches | Medium/High |
| Stencil | Card-shaped masks | Dissolve portals, outlines | All |
| Bloom | 5-level down/up chain | Glows, embers, magic | Medium/High |
| Color grading | 32³ LUT per board, blended across the center line | Faction boards | All |
| Depth of field | Half-res blur with layer mask | Mulligan, inspect, choice popups | Medium/High; dim only on Low |
| Vignette, grain | Final pass | Always, subtle | All |
| Chromatic aberration | Final pass, impulse-driven | Heavy impacts, leader ability | High |

Frame order: shadow depth → scene (board, props, cards) → decals → transparent and particles → distortion → bloom → DoF → grade, tonemap, vignette → Goldberry layer → swapchain.

## 5. Shader catalogue

| Shader | Role | Key parameters |
|---|---|---|
| `card_face_compose` | Builds a face layer from art or video, frame, badges, digits, icons | Layout table, card state |
| `card_surface` | Lit card: face albedo + frame normal/roughness/metal map, foil, edge and back | See below |
| `card_glow` | Rounded-rect SDF halo behind a card | Color, width, pulse |
| `board_pbr`, `prop_pbr` | Ground and props, with wetness, snow and frost blend masks per row | Mood, row effect masks |
| `shadow_depth` | Shadow pass, honors dissolve cutout | |
| `particle_sim` (compute), `particle_draw` | Simulation and soft, lit or additive billboards | Emitter data |
| `ribbon` | Trails and the targeting arrow, scrolling texture | Color, width curve, scroll |
| `decal` | Board-projected marks with lifetime fade | |
| `row_effect` | Row volume: layered noise, tint, light | Effect preset |
| `distort` | Refraction offsets | Strength map |
| `bloom_down`, `bloom_up`, `dof`, `post_final` | Post chain | Mood LUT, impulses |

`card_surface` per-instance parameters: transform, face layer, frame type, flags (gold, premium, face down), tint, `dissolve` 0–1 with edge color, `flash` color and amount, `frost` 0–1, `desaturate` 0–1, `foil-phase`, hover tilt, outline color and intensity.

Surface behaviors:

- **Gold foil:** view-dependent sweep across gold borders, strongest on hover tilt and on landing.
- **Dissolve:** noise threshold with a glowing edge; edge color sets the flavor (ember orange for destroy, white for banish, green for consume). Reversed for spawn.
- **Hit flash:** additive `damage` rim for 80 ms, plus a 0.03 wu shake over 160 ms.
- **Frost, chains, poison film:** overlays driven by statuses (section 6.3).

## 6. VFX library

An effect is data: a composition of emitters, ribbons, decals, lights, distortion, card-surface parameter tracks, camera shake and a sound cue. Every card can carry its own effect (6.5); the classes and flavors below are the building blocks and the fallback.

### 6.1 Flavors

Physical (steel, arrows, siege) · Fire · Frost · Lightning · Arcane · Poison · Blood · Nature. Each flavor defines palette, particle sprites, trail texture, impact decal, light color and sound set.

Faction defaults: Northern Realms physical/siege, Nilfgaard arcane-gold/poison, Monsters blood, Skellige frost/blood, Scoia'tael nature/arrows.

### 6.2 Effect classes

| Class | Layers |
|---|---|
| Deploy impact | Dust ring, ground decal, shake scaled by color (bronze 0.01 wu, gold 0.025 wu), foil sweep |
| Damage | Windup glow on source → projectile or slash ribbon by flavor → impact flash, sparks, light pulse, hit flash, floating delta |
| Boost | Rising motes, upward sweep on the card, soft green light, floating delta |
| Heal | As boost, white-green, slower |
| Armor gain / break | Steel shimmer over the badge / shards and a metallic burst |
| Destroy | Ember dissolve from the edges, ash drifting toward the graveyard, scorch decal |
| Banish | White dissolve with distortion, no trail |
| Spawn / Create | Reverse dissolve from light, flash, short light pulse |
| Summon | Flight from the deck with a trail, landing as deploy impact (lighter) |
| Resurrect | Ghost-green trail from the graveyard, reverse dissolve |
| Move | Slide with dust along the path |
| Seize | Ribbon pull across the center line, board light flicker |
| Consume | Target stretches into the consumer, green dissolve |
| Transform | Flip with a flash at edge-on |
| Order activation | Pulse ring from the trigger mark |
| Leader ability | Flare from the leader slot, vignette pulse, chromatic impulse, stinger |
| Draw / mulligan | Paper-slide trail, soft glint |

Multi-target effects stagger by `stagger`; area effects sweep in row order.

### 6.3 Statuses

| Status | Surface effect |
|---|---|
| Shield | Thin golden barrier with fresnel, flashes and shatters on hit |
| Lock | Chains snap across the card, trigger mark greys out |
| Poison | Green film with slow bubbles; second poison triggers the destroy class in poison flavor |
| Bleeding | Red droplets on each tick |
| Vitality | Green pulse on each tick |
| Veil | Violet edge shimmer |
| Doomed | Faint purple edge |
| Spying | Eye mark on the banner |
| Resilience | Anchor mark, card stays during the round sweep |

### 6.4 Row effects

One template (ground blend mask, volume layers, particles, light, loop sound) with presets:

| Preset | Look |
|---|---|
| Frost | Ice creeping over the ground mask, cold mist, snow particles, frost on cards |
| Fog | Layered soft volume, low contrast, muffled loop |
| Rain | Streak particles, ripple normals, wet ground |
| Storm | Rain plus lightning flashes with a dynamic light |
| Blood Moon | Red light volume, moon glow |
| Dragon's Dream | Green gas, ignition burst when triggered |

### 6.5 Per-card effects

- **Definition:** `vfx/cards/<cardId>`, one entry per ability moment (deploy, order, deathwish, passive tick, leader). An entry extends a class effect and overrides or adds layers; it may bring own assets (flipbook, mesh, trail strip, decal, sound cue).
- **Reference:** each entry is matched against a capture of the original card being played; the entry stores the capture id.
- **Budgets:** blocking time up to 1.2 s for bronze, 2.0 s for gold, 3.0 s for leaders; up to 2,000 live particles per effect on High; at most one distortion layer and two dynamic lights.
- **Coverage:** an entry is `own`, `class` (the class effect is the right answer, e.g. plain units) or `todo`. A card is done when its script, voice mapping and effect are all settled; the coverage report lists `todo` per faction.
- **VFX lab:** a dev screen that plays one entry on a test board with timeline scrub, loop, slow motion, hot reload and the reference video side by side.
- **Order:** leaders and gold cards of Nilfgaard and Northern Realms, then their bronzes, then faction by faction.

## 7. Motion choreography

Blocking time is how long input stays locked. Everything runs on the virtual clock.

| Event | Clip | Timing | Blocking |
|---|---|---|---|
| Match start | Coin toss, landing, first-player banner | 900 + 300 + 400 ms | 1600 ms |
| Deal hand | Deck → hand, flip face up on the way | `dur-move` each, `stagger` | ~1000 ms |
| Mulligan open | Board dims 60% and blurs, hand moves to center | 300 ms | 300 ms |
| Mulligan swap | Card out to deck, new card in | 250 + 300 ms | 550 ms |
| Hover hand | Lift and spread | `spring-ui` | — |
| Play (human) | Release → arc 0.6 wu high to the slot, scale to board size, `ease-slam` landing, deploy impact | `dur-move` + 400 ms impact tail | 380 ms |
| Play (AI) | Flip out of the opponent hand, showcase hold, travel, landing | 250 + 700 + 380 ms | 1330 ms |
| Showcase | Panel slides in, holds while effects resolve, slides out | 200 ms in, 200 ms out | With its effects |
| Damage | Windup, travel, impact, number punch | 120 + 220–300 + 80 ms | ~450 ms |
| Boost | Sweep, number punch | 300 ms | 300 ms |
| Destroy | Pause at zero, dissolve, ash to graveyard, row reflow | 150 + 550 + 400 ms | 700 ms |
| Spawn | Reverse dissolve and flash | 400 ms | 400 ms |
| Summon | Deck → slot with trail | 450 ms | 450 ms |
| Move | Slide between rows | 350 ms | 350 ms |
| Order | Pulse ring, then its effect | 250 ms | 250 ms |
| Leader ability | Flare, vignette, stinger, then its effect | 1000–1200 ms | 1000 ms |
| Turn change | Coin flip, turn banner (in 200, hold 500, out 200), optional camera shift to the active side | 400 + 900 ms | 400 ms |
| Pass | "Passed" plaque stamps on that side | 300 ms | 300 ms |
| Round end | Score compare, result banner, crown ignites, board sweep to graveyards (30 ms stagger) | 600 + 1500 + 700 + 400 ms | ~3200 ms |
| Match end | Result screen reveal; after a Series that moves a card (a Stake, or a Pot pick), its flip with rarity light | 2000 + 900 ms | Until dismissed |
| Inspect | Zoom to inspect size, DoF on | 220 ms | — |

## 8. Audio

Source: the own audio pack. A hand-edited cue map assigns pack files to the cue ids below; the baker validates it (every slot has at least one file, unused files are listed). Voice files are named by line id, not card id: a card has several lines (1–7 on gwent.one) and variants of a character share them, so the cue map takes the card → lines table from the JSON, which links each card to its lines.

### 8.1 Buses and levels

`Master → Music, Ambience, SFX, UI, Voice`. Music at −20 LUFS integrated, SFX peaks at −6 dBFS, UI at −12 dBFS. Music ducks 6 dB (200 ms attack, 600 ms release) under stingers and voice. SFX pan follows board x, clamped to ±0.6. Music and voice stream through the FFmpeg binding; short effects are baked to PCM by the asset baker.

### 8.2 Cue map

| Trigger | Cue | Character | Variants |
|---|---|---|---|
| Hover card | `card.hover` | Soft paper tick | 4 |
| Pick up / drag | `card.pickup` | Card lifted off felt | 3 |
| Draw, mulligan | `card.draw` | Paper slide | 4 |
| Land on board | `card.land.bronze`, `card.land.gold` | Heavy thud; gold adds a metallic ring | 3 each |
| Card flip | `card.flip` | Quick whoosh | 2 |
| Damage | `hit.<flavor>` | Per flavor: steel, arrow, fire, frost, lightning, arcane, poison, blood | 3 each |
| Boost / heal | `boost`, `heal` | Rising shimmer | 2 |
| Armor gain / break | `armor.up`, `armor.break` | Plate clank / shatter | 2 |
| Destroy / banish | `destroy`, `banish` | Burn crackle / airy implosion | 3 |
| Spawn / summon | `spawn`, `summon` | Swell and pop / whoosh | 2 |
| Status applied | `status.<name>` | Chains, bubbling, drip, barrier | 1–2 each |
| Row effect | `row.<preset>.start`, `.loop` | Start hit plus looping bed | 1 |
| Order / leader | `order`, `leader.<faction>` | Click-pulse / faction stinger | 1 |
| Coin, turn, pass | `coin.toss`, `turn.yours`, `turn.theirs`, `pass` | Metal spin, horn-like cue, stamp | 1 |
| Round and match result | `round.win/lose/draw`, `match.win/lose` | Stingers | 1 |
| Reward | `reward.<rarity>` | Reveal of a won card (Stake or Pot), scaled by rarity | 1 |
| UI | `ui.click`, `ui.back`, `ui.tab`, `ui.error`, `deck.add`, `deck.remove` | Short wooden and metallic ticks | 1–2 |
| Card voice line | `voice.<lineId>.<locale>` | On deploy, one of the card's lines, no immediate repeat | 1–7 per card |
| Music | `music.menu`, `music.<faction>`, `music.final-round` | Battle theme follows the opponent's faction; final round raises intensity | — |
| Ambience | `amb.<board>` | Wind, crowd, forest, surf per board | Loop |

Rules: variants play round-robin with ±3% pitch; identical cues within 40 ms merge into one at +2 dB; voice lines never overlap, the newer one waits or is dropped; a subtitle option shows voice text.

## 9. HUD and screens (Goldberry theme)

### 9.1 Theme

One game theme file maps `--gw-*` tokens from section 1 onto Goldberry's alias tokens; no widget is styled with raw values. Dark only.

- **Surfaces:** dark wood panels (`wood-*`) with carved edges; list entries and selected tiles carry a painted `frame-teal` border over a dark picture strip; input fields are `field` black with `icon-brass` icons; labels in white display type. Scrim `ink-900` at 60%.
- **Buttons:** primary = dark plate with gold edge and uppercase display label; hover brightens the edge and plays `ui.click` on press; disabled uses `text-500`. Height 44, compact 36.
- **Focus:** 2 px `gold-300` ring, never animated in.
- **Lists and grids:** card thumbnails use the small picture size with border and provision badge; owned count as pips.
- **Tooltips:** keyword tooltips chain to the right of the info panel, max three.

### 9.2 Match HUD at 1920×1080

| Element | Place | Src | Spec |
|---|---|---|---|
| Info panel | Right side, 380 px wide, left of the score column | E | Card name (title), category line (caption, uppercase), ability text (body) with keywords in `gold-300`, keyword tooltips |
| History strip | Left edge, above the player leader | E | Last 8 played cards as small thumbnails, hover inspects |
| Leader control | On the leader slot, charge badge below it | M | Ability name on hover, charges, activate |
| "Passed" banner | Top center, 882, 52, 157×43 for the opponent; mirrored at the bottom for the player | M | Display type, `text-100` |
| Result | Title at the top center on PC (856, 52, 210×57); full banner over the board | M | Cloth banner in the side color with `banner-trim`, crown emblem above, silver `banner-type` letters, ember burst behind |
| Mulligan | Cards in 575, 186, 1225×709; finish button 755, 1000, 219×40 | M | Board dimmed and blurred |
| Choice popup | Cards in 390, 220, 1120×640; title at the top center | M | Up to 10 cards at hand scale, confirm/skip |
| Input hint | Bottom right, around 1716, 997 | M | Mouse and key prompts in `hint` |
| Graveyard and deck browser | Overlay grid | E | Filter by type |
| Menu | Top right | E | The pause menu: Resume, Settings, Save and exit (single-player), Concede |

Scores, crowns, deck counts and the coin with its label are 3D objects in the scene, not widgets.

### 9.3 Screens

The screen map is `game-flow.md` 7.1.

- **Main menu:** New game (Tournament, Random game, Multiplayer, Free play), Load, Settings, Quit.
- **Game setup:** Mode, Cup preset or custom, Modern rules, seed; the Random game's filters; the host's options for multiplayer.
- **Deck:** in Classic a faction and a Predefined deck per Lineup slot, with the deck's strength rating; in Modern the deck builder (card grid left, deck list right, provision meter against the Provision allowance, unit count, validation line, flagged cards).
- **Run hub:** the Bracket or league table, the next opponent (portrait, faction color strip, Tier, Dossier, last known deck), the Collection and deck builder, the Stake choice, Save and exit.
- **Series:** the Stake, both cards shown before the coin toss; the Ban of one deck from the opposing Lineup; each Match's result.
- **Cup result:** standings, Pot payout with picks in order, Cup bonus; next Cup or end of Run.
- **Random game roll:** the opponent (portrait, faction color strip, Tier) and the rolled deck, reroll and adjust.
- **Lobby:** code or address, every entrant (person or Character) with a ready state.
- **Load:** Saves and Records tabs.
- **Dossier:** what one Character has recorded about the player, with reset.
- **Settings** (section 10).
- **Replay viewer:** the Match view with pause and step.
- **Free play:** any two decks, the AI and the seed.

### 9.4 English and Russian

- Russian strings run 20–30% longer: every label has a width budget with wrap or shrink-to-fit down to 85%, never truncation of ability text.
- Display type is uppercase in both languages; card names keep their case.
- Keyword terms come from the dump's localized strings so they match the original wording.
- Voice locale follows the text locale unless overridden in settings.

## 10. Settings

Three groups, as in `game-flow.md` 7.2. Stored in the Record and reachable from the main menu and the pause menu.

- **Audio:** master, music, effects and voice volume (effects drives the SFX, UI and Ambience buses of 8.1); mute when the window loses focus; subtitles for voice lines; voice locale.
- **Video:** display mode, resolution, v-sync or frame cap, render scale, anti-aliasing, board and card detail (the quality tiers below), card faces (artwork or simple), premium playback policy.
- **Gameplay:** language, difficulty, animation speed, AI think-time cap, confirm before pass, automatic end of turn, tooltip detail, show the opponent's deck after a Match, Dossier reset; the comfort options below.

**Quality tiers:** Low (FXAA, blob shadows, CPU particles, no distortion/bloom/DoF, premium hover-only), Medium (MSAA, shadows, GPU particles, bloom, DoF), High (4096² shadows, distortion, chromatic impulses, full premium policy). Each feature is also an individual toggle.

**Comfort:** animation speed, reduced camera shake, reduced flashes, signed deltas always on, optional shape marks next to boost/damage digits, subtitles for voice lines.

## 11. Asset manifest

| Kind | Items | Source |
|---|---|---|
| Card art | Three picture sizes per card | Dump |
| Premium video | MP4 per card, transcoded to two streams | Dump, baker |
| Frame atlas | Borders (bronze, gold), banners ×6, badges, rarity marks, card backs ×6 | Dump; normal/roughness/metal maps derived by the baker |
| Icon atlas | Trigger marks, statuses, keywords, card types | Dump |
| Digits (MSDF) | `0–9 + −` | Own |
| Boards | Five modelled half-boards (glTF) with light rigs, plus coin, crowns, row tiles, ribbons, pennants | Script-built (Blender Python → glTF), CC0 textures |
| Environment | Five cubemaps, five LUTs | Own |
| VFX | Class effects, per-card entries, particle sprites, flipbooks, trail strips, noise, decals | Own / CC0 |
| UI | 9-slice panels, ornaments, strokes | Own |
| Fonts | Spectral and Spectral SC (five static faces, ADR 0132); Inter for the card numbers | `assets-local/fonts/spectral` (Google Fonts, OFL); Goldberry |
| Audio | Effects, music, voice lines per locale, cue map | Own audio pack |

## 12. Acceptance

- Side-by-side frames against the reference set for each screen and card LOD; every E color replaced by a sampled value.
- Board and HUD rectangles within ±4 px of the measured table at 1080p.
- Each clip in section 7 within ±2 frames of its reference at 60 fps.
- Each cue slot in section 8 mapped to pack files and level-matched; unmapped slots listed by the baker.
- Golden-frame tests for every shader in section 5 at each quality tier.
- No card of a shipped faction has a `todo` effect entry.
- All HUD screens checked in both locales at 1280×720 and 1920×1080.
