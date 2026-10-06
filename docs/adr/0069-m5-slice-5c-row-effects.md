# ADR 0069 — M5 slice 5c: the row effects

Status: Accepted (M5, 2026-10-06). The last part of slice 5 (ADR 0060, split in ADR 0067).

## Context

Design system 6.4 asks for "one template (ground blend mask, volume layers, particles, light, loop sound) with presets":

| Preset | Look |
|---|---|
| Frost | Ice creeping over the ground mask, cold mist, snow particles, frost on cards |
| Fog | Layered soft volume, low contrast, muffled loop |
| Rain | Streak particles, ripple normals, wet ground |
| Storm | Rain plus lightning flashes with a dynamic light |
| Blood Moon | Red light volume, moon glow |
| Dragon's Dream | Green gas, ignition burst when triggered |

Design system 5 names a `row_effect` shader ("row volume: layered noise, tint, light") and a `frost` parameter on `card_surface`.

What the rules have:

- `RowEffect` is Frost, Fog, Rain, Storm, Cataclysm or Dragon's Dream. There is no Blood Moon.
- `GameState.rowEffect(side, row)` holds the effects.
- The events:
  - `RowEffectSpawned` when an effect comes; a replaced one ends first.
  - `RowEffectTriggered` each turn it acts, its damage following.
  - `RowEffectEnded` when it runs out or is cleared.
  - `RowEffectChanged` when its turns change.
- Dragon's Dream acts only on its last trigger.

What the game showed before this slice: no row effect at all. Only the log named them.

## Decision

### `render.weather`: the template and its presets

1. **`Weather`** is the render's own list of the six effects. Its `code` (1 to 6) is what the shaders read.
2. **`WeatherPreset`** holds what each one brings:
   - a haze (the volume's colour), a density and a glow (how much of the haze is its own light);
   - its falling particles and how often they come;
   - a light, steady or in lightning flashes;
   - the frost it lays on the cards;
   - the burst of its strike.

   The presets are made once.

   | Weather | Ground (`board.frag`) | Volume | Particles | Light | Strike |
   |---|---|---|---|---|---|
   | Frost | ice creeping in over 2.5 s, glossy | a low cold mist | snow drifting down | faint cold blue | ice shards |
   | Fog | damp | thick grey layers billowing large | — | — | a billow |
   | Rain | wet, darker, glossy, rings spreading (ripple normals) | a light haze | streaks | — | splashes |
   | Storm | as rain | a dark haze, lit by the flashes | heavier streaks | lightning flashes | splashes |
   | Cataclysm | scorched, with glowing veins | red air, glowing | cinders | red | embers |
   | Dragon's Dream | tinged green | green gas, glowing | spores rising | faint green | ignition: flames all along the row |

3. **Cataclysm takes the design's Blood Moon look** ("red light volume, moon glow"), with cinders. The rules' sixth hazard is Cataclysm, and they have no Blood Moon.
4. **`Weathers`** is the scene's state:
   - **Fades.** Each row's weather fades in over 0.6 s and out over 0.6 s. A replaced one crossfades.
   - **Bursts.** `due` makes a burst of the weather's particles every so often over the row, thinned while it fades. A backlog older than 1 s is skipped, not caught up. Falling particles start 1.4 over the table, rising ones at the table.
   - **Lights.** `lights` gives one light per lit row, 2.4 over its middle with a reach of 5.5. Lightning is one flicking 0.25 s flash in each 3.2 s, at a place drawn from the weather's seed.
   - **Strikes.** `strike` bursts the strike's emitter over the row and flashes the row's light. That includes a row whose weather has just run out: Dragon's Dream ignites as it ends.
   - **Frost.** `frost` gives a row's frost on its cards.
   - **For the shaders.** `ground` gives `board.frag` a `(code, amount, age, z)` per row, and `volumes` gives the `RowVolume`s.
5. **`BoardScene`:**
   - `weather(Map<Lane, Weather>)` sets the rows, and `strike(lane, weather)` plays a strike.
   - The rows' bursts join `due`, and their lights join `lights()` (still at most 8, the brightest).
   - Cards on a frosted row get `CardSurface.frost`.
   - `cards(List)` (a new match) clears the weather.

### On the GPU

1. **`board.frag`** gets the four rows' weather. Under each one it changes the ground before lighting, with soft edges around the row:
   - ice from noise against the creep, glossy;
   - damp ground under fog;
   - wet ground under rain and storm: darker, shinier, its normal bent by rain rings;
   - scorched ground with glowing veins (emissive) under a cataclysm;
   - a green tinge under a Dragon's Dream.
2. **`RowEffectPass`** draws `row_effect.vert/frag`:
   - Each volume is three quads over its row, at heights its weather gives: low for frost, high for fog and rain.
   - They are drawn after the cards and before the particles, premultiplied "over", depth-tested without writing.
   - The fragment is drifting two-octave noise in the haze, thinning to nothing at the quad's edges. It is as dense as the preset, and brighter by its glow and by a flash.
   - A `RowVolume` instance is 64 bytes, one per layer. At most 8 volumes: four rows, each with one weather coming and one going.
3. **Frost on cards.** `CardSurface.frost` rides in the instance's last free float. `card.frag` draws a rime creeping in from the face's edge, crystalline and glinting, and a cold cast over the card.
4. **Streaks.** `Particle` and `Emitter` get a `stretch`, in seconds of motion. The particle grows to 80 bytes, its fifth `float4` the stretch. `particle.vert` draws a stretched particle's quad along its motion as the camera sees it, as long as its travel over the stretch. Rain falls in streaks. Every other emitter keeps 0 and looks as before.

### In the app

1. **`Scoreboard.weather`** (`Map<Lane, Weather>`) is built by `MatchProjection` from the state through `RowWeather`, which maps the rules' effects and lanes.
2. **Two new cues**, `Cue.Sky(lane, weather)` and `Cue.Strike(lane, weather)`, set by the presenter:
   - `RowEffectSpawned`: a `base` beat with `Sky(lane, weather)`.
   - `RowEffectTriggered`: a `base` beat with a `Strike`. For a Dragon's Dream, only its last trigger.
   - `RowEffectEnded`: a `fast` beat with `Sky(lane, none)`.
   - `RowEffectChanged`: no beat.

   `Sky` changes the keyframes' boards from its beat on. Banners and announcements ignore both cues.
3. **`MatchScreen`** sets the scene's weather from each keyframe's board and from the settled board, and plays the keyframe's strikes.

## Deferred

- **The loop sounds** ("muffled loop") wait on the audio pack, like every cue (ADR 0041).
- **Soft particles and a depth resolve.** The volumes are horizontal layers over cards that lie flat, and their quads thin out at the edges, so they do not cut the cards. Fog needed no soft particles. A lifted or hovered card passes through the layers with a hard line, which is acceptable for now. Soft particles come with the first effect that needs them.
- **Turns left on a row effect.** The design system has no mark for it. The log names the effect.

## Rejected

- **A full-screen fog pass reading depth.** It needs the scene's depth sampled, which with MSAA means a resolve. It also gives no per-row look the template's layers do not.
- **Rain as round particles.** Round drops would read as hail or snow, not rain. Stretching along the motion is one branch in the vertex shader.
- **Weather in `SideBoard`.** The scene speaks in lanes, and the cues name a lane. One map on the board is what both sides need.
- **A banner for each row effect.** The design gives row effects no banner. The log says what came.

## Consequences

- Frost glazes its row and rimes its cards under a cold mist and snow; fog hangs grey over its row; rain darkens and wets the table in streaks and rings; a storm flashes; a cataclysm glows red with cinders; a Dragon's Dream breathes green gas and bursts into flames when it runs out.
- Tests:
  - `WeatherTest`: codes and presets.
  - `WeathersTest`: fades and crossfades, the ground's layout, bursts thinned and without a backlog, rising gas, strikes and the ignition after the end, steady and flickering lights, lightning's share, frost per row, `RowVolume`'s layout.
  - `EmitterTest`: the stretch onto the particles and into the 80 bytes.
  - `CardInstanceTest`: frost in the last float.
  - `BoardSceneMotionTest`: frost on a frosted row's cards only, lights, volumes, bursts, the ground's order, strikes, cleared with the cards.
  - `MatchProjectionTest`: the weather from either seat.
  - `PresenterTest`: the cues' beats and durations, Dragon's Dream's last trigger, `cue` on the board.
  - `BoardRendererGpuTest`:
    - ice is bluer and wet ground darker than dry;
    - rime brightens a frosted card's edge;
    - the `weather` golden (fog, cataclysm, frost, Dragon's Dream on the four rows).
- Checked on the GPU: the `weather` golden by eye, and seed 42 autoplay at High (the opponent's Impenetrable Fog over the player's ranged row).
