# The board renderer (`:render`) and the game shell (`:app`)

The board is an SDL_GPU scene drawn into a Goldberry `canvas3d`, with Goldberry widgets over it ([ADR 0038](adr/0038-spike-a-gpu-board-in-goldberry.md)). `:render` has the scene and knows nothing of the rules. `:app` maps cards onto it and hosts it in a window.

## Play a match

```bash
export JAVA_HOME=~/.jdks/corretto-25.0.4.1
./gradlew -q run                                                         # a match against the tier 1 AI (ADR 0043)
./gradlew -q run --args='--seed=42 --ai=random --speed=1.5'              # a fixed seed, the random AI, faster animation
./gradlew -q run --args='--autoplay --frames=900 --capture=match.png'  # a match that plays itself, its last frame photographed
```

| Argument | Meaning |
|---|---|
| `--seed=N` | the first match's seed (a fresh one per run without it; "New match" takes a fresh one) |
| `--ai=lookahead\|1\|random\|0` | the opponent's tier (default tier 1) |
| `--character=ID` | a Character of the roster (`zyvik`, `jorulf` …) as the opponent instead of the tier, with its own deck under `--autoplay`; the HUD shows its avatar (ADR 0136) |
| `--speed=1..2` | the animation speed setting (design system 1.3), scaling every clip (default 1) |
| `--ai-pace=MS` | an artificial thinking time for the opponent (default 0: the timeline shows its moves) |
| `--autoplay` | an agent of the same tier plays your seat too |
| `--lang=en\|ru` | this run's language, over the menu's stored choice (ADR 0048) |
| `--cards=simple\|artwork` | this run's card style, over the menu's stored choice (ADR 0049) |
| `--quality=low\|medium\|high` | the render features' tier (default Medium; ADR 0060): Low has no MSAA, a 1024² shadow map, no bloom, no effect lights and no blur behind the panels (it only dims); High a 4096² shadow map, shockwave distortion (ADR 0064) and chromatic impulses (ADR 0067). Premium videos at once: 2 on Low (in focus only), 8 on Medium, 12 on High (ADR 0072) |
| `--premium=off\|focused\|all` | which premium cards play their video on the table in this run, over the menu's stored choice (ADR 0072): none, the hovered and just-played ones (the default, ADR 0074), or every face-up card up to the tier's count; a card shown whole always plays |
| `--msaa=1\|2\|4\|8` | the board's samples per pixel, over the tier's (Medium's 4: 4× MSAA, ADR 0051); a count the device lacks falls to the most it has (ADR 0062) |
| `--frames=N`, `--capture=<file>` | Goldberry's launcher: stop after N frames and write the last one as a PNG, as the screen showed it, widgets and all (ADR 0047) |
| `--spike` | M0 Spike A instead (below) |

Every action is animated by the presenter's timeline (ADR 0044): draws come from the deck, plays arc and slam onto the row, the opponent's cards turn over on the way, destroyed cards fly to the graveyard, numbers change on their beat; clicks wait while a blocking clip plays. Drag a hand card onto a row to play it, or click it and then the row (a special: drop or click on the board); the row opens a gap where it will land, and the hand spreads around the hovered card (ADR 0045). Marked cards (pulsing green rim) are what a click can act on: cards to swap in the mulligan, playable cards, cards whose Order can be used, legal targets. The panel at the right has Done, Pass or End turn, the leader ability (or click your leader, left of your rows), and one button per option of a choice, also for options that are not on the table (deck, graveyard, rows, Create offers, yes/no). The board shows the rest (ADR 0046): row totals at the right end of each row; the totals, crowns and the turn coin in the right column, hand counts at its top and bottom; deck and graveyard stacks beside the hands with their counts. Over the board: "PASSED" plaques; banners for the coin, turns and rounds; a result banner at the end. Since ADR 0056 the totals, crowns, coin, row tiles and pile diamonds are props in the scene, lit and shadowed (the totals, crowns and coin by the board's right rail since ADR 0066), their counts drawn from a digit layer of the face array in gwent's `gnum.ttf`; the hand counts, plaques and banners stay in the overlay. A match opens with the coin and the deal. Top left are the Menu button, the round and the prompt, the log is at the left edge, the hovered card at the right. The menu switches the language and the card style and starts a new match (ADR 0048, ADR 0049).

## Lights and shadows

The board is lit by the blockout rig of the design system (ADR 0052): a warm key light from the left and above (azimuth −35°, elevation 55°), a hemisphere fill and a cool rim light. The key light casts shadows. A depth-only pass draws the frame and the cards into a 2048² shadow map (1024² on Low, 4096² on High), and the play surface and the frame read it with 3 × 3 PCF. Cards cast shadows and receive them: the card shader reads the faces and the shadow map each through its own sampler (ADR 0062). The board stands on a blockout table with four rails (`BlockoutMesh`). The rig is `LightRig.blockout()`, and the shaders share `lighting.hlsli` and `shadow.hlsli`.

## HDR and the post chain

The scene is drawn in HDR (ADR 0060): into a half-float texture, through a multisampled one on Medium and High. Glows are drawn brighter than 1: the mark's rim, the Shield's ward, a leading score's trim, the lit crowns, the coin's ring. The post chain (`PostChain`) then brings the scene into the canvas:

1. A bloom of five levels, each half the one before. The first keeps only what is above 1, with a soft knee, so only the glows bloom. The levels are added back up with a tent filter.
2. A tone curve: the identity up to 0.85, then a shoulder towards 1, on the brightest channel so a glow keeps its hue.
3. A subtle vignette, and grain of 1.5 eight-bit steps.

The scene stays display-referred: below the knee the colours are what the lit shaders computed. The settings are `PostParameters`, and the quality tier (`Quality`) switches the samples, the shadow map's size and the bloom.

Since ADR 0067:
- **Depth of field:** while the picker, a browsed graveyard or the inspect view covers the board, `BoardScene.focus` eases it out of focus over 0.3 s. `dof_blur.frag` blurs the scene at half size (across and down, twice) after the bloom, and the final pass blends to it and dims the board by 45%; the panels' scrims are light. On Low the board only dims.
- **Screen impulses:** effects can carry a vignette pulse or a chromatic impulse (`Layer.Impulse`). A leader's ability does both; a gold card's landing splits the colours a little. The chromatic split is High's.

## Particles

Bursts of particles are simulated on the GPU (ADR 0061). An `Emitter` is data: a shape on the table (a point, a ring, a disc, a card's edges), how many particles, and ranges of life, speed, rise and size, with gravity, drag, growth, an HDR colour and an opacity. 0 adds light, and more covers what is behind, as dust does. The scene takes bursts at times of its clock (`BoardScene.emit`). Each frame the renderer uploads the due ones into a ring of slots in a storage buffer, `particle_sim.comp` moves them, and `particle.vert`/`particle.frag` draw them as soft quads facing the camera, after the cards. A card played onto a row kicks up dust from under its edges as it lands. The budget is 8,192 particles, or 2,048 on Low with a quarter of each burst.

## Effects

The VFX library (`render.vfx`, ADR 0063) builds the effect classes of design system 6.2 as data: an `Effect` is bursts of particles over a card, card-surface tracks and camera shakes, in a flavor's colours. The tracks are a flash, a glow, a dissolve or materialize, a sweep up the card, or a jolt. The presenter's beats carry `VfxCue`s for their events: hits, boosts, heals, armor, destroys, banishes, spawns, summons, resurrections, moves, Orders and transforms. Each plays in its source's faction flavor, and the screen plays it on the scene when the keyframe shows. A card that lands from a hand plays the deploy impact. The card shader draws the tracks, from two more per-instance float4s. A dissolve burns from the edges with a glowing rim, and the shadow pass leaves the burned part out. The camera the board is drawn through shakes; the one it is picked through does not.

Since ADR 0064 effects also bring:
- **Point lights:** up to 8, in the shaders' rig, off on Low.
- **Ribbons:** a damage's projectile flies from its source on the board to its target, and the number changes as it lands. Summoned, resurrected and seized cards trail light.
- **Marks on the table:** a scorch where a card burned, a dust ring where one landed.
- **Shockwaves:** on High, a full-screen pass bends the picture around a banish or a gold card's landing.

Since ADR 0068 the statuses of design system 6.3 show on the cards. `CardMarks` carries the render's `CardStatus`es, packed as bits over the armor's thousands, and `status.hlsli` draws them on the face: Lock's chains, Poison's film with rising bubbles, Veil's violet shimmer, Doomed's purple edge, the Shield's fresnel, and Spying's eye and Resilience's anchor on status discs at the bottom left. Their effects play as they come and go: a Shield raised or shattered by a hit, chains snapping, Poison taking hold, a Veil drawn, and Bleeding's droplets and Vitality's pulse on each tick. A card destroyed by a second Poison dissolves green.

Since ADR 0117 a table with art draws each half's ground plate and rail in its board's pictures (`GroundPass`, `render.board.art`): sRGB colour and normal maps with GPU-made mips, read with 16× anisotropy, the blockout until both halves are uploaded. The art set is `assets-local/game` (`-Dgwent.art`), described in board-art.md.

Since ADR 0069 the row effects of design system 6.4 show on their rows (`render.weather`). Each `Weather` is a preset of one template: `board.frag` (and a board's `ground.frag`, through `weather.hlsli`, ADR 0117) changes the ground under it (ice, damp, wet with rain rings, scorched veins, a green tinge), `RowEffectPass` draws three layers of drifting haze over the row (`row_effect.vert/frag`), particles fall or rise every so often (snow, rain streaks, cinders, spores), a light hangs over the row (cold, red, green, or lightning flashes), and frost rimes the cards (`CardSurface.frost`). A row effect acting strikes: a burst over the row and a flash; a Dragon's Dream ignites as it runs out. Particles can now stretch along their motion (`Emitter.stretch`), which is how rain falls in streaks.

## Card faces

The cards look one of two ways, chosen in the menu (ADR 0049). **Artwork** shows each card's art in gwent.one's frame set, with its name on a ribbon, and the factions' backs. **Simple** is the procedural face of M3 with the name on its banner. Either way the numbers that change in play (power, armor, charges, cooldown) are painted over the scene.

The art comes from the asset dump: `-Dgwent.assets=<dir>`, else `GWENT_ASSETS`, else `./dump`. Gradle passes the repository's `dump` to runs and tests. Run the grabber (`scripts/grab-assets.sh`) and then `gwent-tools atlas` to bake the frame set. Without them, artwork shows dark faces with names, and the menu says so.

Faces are composed on a background thread with Goldberry's painter at 256 × 368, with mips made on the CPU. They are uploaded into one texture array of 96 layers, a few per frame, and evicted least recently drawn first. A match makes its faces ahead when it starts. A card shows its procedural face until its composed one arrives. The power and armor are drawn on artwork faces in gwent.one's digits, from a number sheet of two layers of the same array, green when boosted, red when damaged; a shielded card wears a golden ward; names show in a plate over the hovered card, and a hovered hand card is zoomed to twice a row card's size, facing the camera (ADR 0053). Hand cards are 1.3× a row card; the inspect view's portrait is composed with the card's power (tinted like the shader's), its armor and, around it, the Shield's ward (ADR 0055).

A right click on a visible card, or a click on one that would do nothing, shows it whole (ADR 0050): its artwork face at 512 × 736 with its current power and armor, its ability, what its keywords mean, its effects now and its flavour.

## Premium cards

Premium cards play their animated art on the table (ADR 0072). The videos come from the premium bake, `gwent-tools premium`'s output in `<dump>/premium-baked` (ADR 0016): the 270 × 388 VP9 board stream of each card. Without a bake every card shows its still, and the menu says so.

- **Which play.** The menu's "Animated cards" row, or `--premium=` for one run: *Off*; *In focus* (the default, ADR 0074), the hovered card and the cards an effect plays on (a card just played, a target hit), each for 4 s after; *All*, every face-up card, focused ones first, then those already playing, then the nearest. At most 2 at once on Low (in focus only), 8 on Medium, 12 on High.
- **How.** A pool of Goldberry `MediaPlayer`s decodes them, looping and silent, as Y'CbCr planes. Each video has a slot, a 270 × 388 texture with its mip chain, into which Goldberry's `VideoLayer` converts each new picture. The card shader draws the slot under the card's overlay (its artwork front without the art), faded in over the still in 0.35 s, and out again when it stops.
- **The inspect view.** A premium card shown whole plays, whatever the policy (ADR 0074), its 558 × 800 AV1 inspect stream with its sound, under the portrait's frame and numbers, once the stream plays; the still portrait shows until then (ADR 0073). While a panel covers the board, the board's videos rest.
- **Foil.** A premium card's border carries a pastel sheen that slides with its angle to the eye and a band of light running round it (design system 3.2, ADR 0073).
- **Stills.** A card's still is its static art. The 36 cards whose art on gwent.one is a card back take their still from their video's poster (ADR 0025, ADR 0037).

## The VFX lab

```bash
./gradlew -q run --args='--lab'                                   # every card with an effect entry
./gradlew -q run --args='--lab --lab-card=122101 --quality=high'  # open on the Bloody Baron, at High
./gradlew -q run --args='--lab --lab-entries=/path/to/entries'    # play and watch another directory
```

The lab (ADR 0071) plays one moment of one card on a test board through the game's renderer: the card in the middle of the player's melee row (a leader in its slot) among plain cards. The panel along the bottom has:

- the card (previous, next) and its moments;
- the timeline to scrub;
- play/pause, restart, loop, and the rate (×0.25, ×0.5, ×1);
- the effect's time against its budget;
- the reference capture, if the entry names one;
- where the entries come from.

Run from the repository, it watches `render/src/main/resources/io/github/digitalsmile/gwent/render/vfx/cards` and plays an entry again as soon as its file is saved; a file that does not read leaves the last good entries playing and shows the error. See [docs/tools/vfx.md](tools/vfx.md) for the entries' format and the coverage report.

## Run the spike

```bash
./gradlew -q run --args='--spike'                                        # the demo board until the window is closed
./gradlew -q run --args='--spike --frames=600'                           # 600 frames, then the report
./gradlew -q run --args='--spike --frames=600 --stress=2000'             # 2,000 more cards over the board
./gradlew -q run --args='--spike --frames=200 --capture=board.png'       # frame 200 as a PNG, widgets and all
```

It needs `data.json` (the starter decks' names and stats, ADR 0017) and a GPU: Vulkan on Linux, Metal on macOS, Direct3D 12 on Windows. Move the pointer over a card to lift it. Click a card to select it, and click it again, the surface, or with the right button to clear the selection. The two buttons bottom right keep their clicks; the text top left shows that the scene did not hear them.

| Argument | Read by | Meaning |
|---|---|---|
| `--frames=N` | Goldberry's launcher | stop after N frames |
| `--size=WxH` | Goldberry's launcher | window size |
| `--stress=N` | the spike | N extra cards floating over the board, for measuring the instanced draw |
| `--capture=<file>` | Goldberry's launcher | with `--frames`, the last frame as a PNG, composited as the screen showed it (ADR 0047) |

At the end it logs (through Logback, to stderr; ADR 0039), for example:

```text
23:17:39.375 INFO  [main] i.g.d.gwent.app.spike.SpikeA - Spike A: Presents through the GPU (vulkan); vulkan, 29 cards at 1600x900.
  board renderer: 600 frames, CPU per frame mean 0.674 ms, p50 0.602 ms, p95 1.132 ms, max 14.103 ms
  window: 600 frame(s) painted, 7 late; paint mean 3.68 ms, worst 699.46 ms; display 99.9 Hz
```

Goldberry's switches apply as well. Pass them through `JAVA_TOOL_OPTIONS`: `-Dgoldberry.gpu.composite=never` reads the canvas back into a CPU frame, and `-Dgoldberry.gpu=off` shows Goldberry's notice instead of the board.

## Shaders

The HLSL sources are in `render/src/main/shaders` (`card.vert`, `card.frag`, `board.vert`, `board.frag`, the props' and signs', and the post chain's `post.vert`, `bloom_down.frag`, `bloom_up.frag`, `post_final.frag`, the particles' `particle_sim.comp`, `particle.vert`, `particle.frag`, the cards' shadow `card_shadow.frag` with `dissolve.hlsli`, and the effects' `ribbon.vert/frag`, `decal.vert/frag` and `distort.frag` with `noise.hlsli`, and the depth of field's `dof_blur.frag`; the statuses' `status.hlsli`; the row effects' `row_effect.vert/frag`; the boards' art, `ground.vert/frag` and `rail.vert/frag` with `weather.hlsli`, ADR 0117). A source is `<name>.vert.hlsl`, `<name>.frag.hlsl` or `<name>.comp.hlsl`. The compiled SPIR-V, DXIL and MSL are committed under `render/src/main/resources/io/github/digitalsmile/gwent/render/shaders`, with `shaders.properties` holding each source's SHA-256. After editing a shader:

```bash
./gradlew :render:compileShaders -Pgwent.dxc=/path/to/dxc -Pgwent.spirvCross=/path/to/spirv-cross
```

`ShaderManifestTest` fails while a source and its bytecode disagree. `BoardRendererGpuTest` renders the board on the device through Goldberry's `OffscreenGpu` and compares it with the golden pictures in `render/src/test/resources/golden` (ADR 0051); after a deliberate change to the picture, rewrite them with `./gradlew :render:test -Pgwent.golden.update`. Without the properties the task looks at `$DXC` and `$SPIRV_CROSS`, then at the `PATH`. Both tools come with the Vulkan SDK. DXC is also published as release archives at microsoft/DirectXShaderCompiler (`linux_dxc_*.tar.gz`). SPIRV-Cross builds from KhronosGroup/SPIRV-Cross with CMake (`ninja spirv-cross`).

SDL_GPU's binding rules apply:
- A vertex input's location is its `TEXCOORD` index.
- Vertex uniforms are `register(bN, space1)`.
- Fragment uniforms are `register(bN, space3)`.
- Fragment textures and samplers are `register(tN, space2)` and `register(sN, space2)`, combined for SPIR-V with `[[vk::combinedImageSampler]]`.
- Matrices are `row_major`, and the floats pushed from Java are `Mat4`'s rows in order.

## Coordinates

- **World space.** Right-handed, y up. One unit is a card's height. The play surface is the xz plane at y = 0, with the player at +z. `BoardLayout` has the rows, slots and the camera: 63° pitch, 38° field of view, 9 units from (0, 0, 0.75) (ADR 0065). It keeps the horizontal view of 16:9 on narrower screens, which show a little more depth instead.
- **Clip space.** SDL_GPU's: y up, depth 0 at the near plane and 1 at the far plane (`Mat4.perspective`).
- **Screen positions.** Fractions of the view from its top left, as Goldberry's `PointerEvent.Local` gives them. `Camera.ray(fx, fy, aspect)` and `Camera.screen(point, aspect)` are inverses of each other.
