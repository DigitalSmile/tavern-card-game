# ADR 0130 — The animated menu backdrop on the GPU

Status: Accepted (2026-10-09). Follows [ADR 0129](0129-the-menu-backdrops-prepared.md); the backdrop plan's way 3 ("a canvas3d backdrop"), with the differences below. The owner asked: "use menu images as background, rotate them with animation" and "add animation with GPU to the images, like it is described in readme".

## Decision

1. **`render.menu.MenuBackdrop`, a `Canvas3dRenderer`**: one full-screen pass a frame (`post.vert`'s triangle and the new `menu_backdrop.frag`, four samplers, one uniform buffer) straight into the canvas, no depth, no post chain. The pictures and masks come from `BackdropLoader`, which decodes all four off the UI thread on two daemon threads as soon as the canvas is first made, and keeps them; one backdrop is uploaded a frame, with its mips (`B8G8R8A8_UNORM`, read as stored, ADR 0118). Until the first is there the canvas is the menu's dark wood (`#120D0A`).
2. **The rooms in turn** (`BackdropCycle`): each shows for 24 s, the next fading in over the last 3.5 s, round and round in the manifest's order. Each zooms in by 7% over its time on the screen (from its fade in to the end of its fade out, so there is no jump as one takes over), drifting one way and the next the other way. The first room comes out of black over 1.5 s, once. A picture still on its way is skipped: the first one on the GPU shows instead, and the fade waits for it.
3. **One clock across screens.** The same instance serves the loading screen and the menus. A canvas made again (the loading screen giving way to the menu, the menu shown again after a match) carries the clock on, so the rooms do not start over and do not come out of black again. A match takes the canvas out of the tree, which frees its textures.
4. **What moves** (`menu_backdrop.frag`, all a function of the seconds):
   - **Cover**: a narrower window keeps the picture's right edge (the fire and the table are at the right), a wider one its bottom; the zoom is round a point right of the middle.
   - **Flames** (the mask's red): the picture is read a little aside and from below as far as a pixel is flame, from two noises, so tongues lean and lick; their cores brighten by up to 30% and pulse.
   - **Firelight** (green): ±5%, ±3.5% sines and a ±4.5% noise make the candles and hearths breathe unsteadily, with a warm halo where the light is strongest.
   - **Embers**: two grids of sparks (70 × 8 and 120 × 14 cells over the picture), one per cell, each rising through its cell over its life and swaying, lit by the firelight where it rose (its cell's bottom), so they rise from the fires only. **Motes**, on Medium and High (where the board has bloom): a slow, faint grid of 46 × 26 in the fire's light.
   - **Haze**: a ±2.5% brightness noise drifting across; the whole dimmed to 84% and a vignette (corners at 50%) so the menu reads over the middle.
   - The two rooms are blended in the shader (the fading one drawn too only while it fades).
5. **The screens.** `LoadingScreen` and `FlowScreen` take an `Optional<Canvas3dRenderer>` (their old constructors keep none); `app.backdrop.Backdrops.under` puts the page over a continuous `canvas3d` (`#backdrop-stage`, `#backdrop`), and the page wears `over-backdrop`: the menu's own colour goes, the loading screen dims the room by half under its title, bar and count. `TavernApp` makes the backdrop when the art set has rooms (`BackdropManifest.locate`).

**Different from the README.** The masks are made from the pictures (ADR 0129), not painted, with one light channel for candles and hearths and none for window glass or moonlight. Embers and motes are procedural in the fragment shader rather than `ParticlePass`: no camera, no compute pass, nothing to step, and they cannot leave the fire's light. The pass draws into the canvas directly, not through the HDR target and `PostChain`, so there is no bloom: the cores and halo are brightened in the shader instead, within what the screen shows. Reduced motion is not read yet.

## Consequences

- Seen offscreen with the GPU at 1600 × 900: the tavern under the main menu with embers over the candles and hearth, the war camp fading in, the palace salon; the loading screen over the tavern.
- The fix to ADR 0128's short-window type (13 px, the toolkit's) is in this commit: `FlowScreenTest`'s Random game rolls decks at random, and some rows overran at 15 px.
- Tests: `BackdropCycleTest` (each in turn, the fade at the end, round again; the zoom carries on as the next takes over, the drift alternates; one backdrop never fades; out of black), `MenuBackdropGpuTest` (the dark colour until a picture is there; out of black, the flame moving more than four times as much as the bare wall, glowing over it; the next room halfway in at the middle of the fade), `BackdropsTest` (a page over the canvas wears `over-backdrop`; without a backdrop it is alone), `FlowScreenTest.everyPageStandsOverTheBackdropWhenThereIsOne`.
- Open: reduced motion (a still frame), and the README's per-room lights (moonlit windows, the hearth apart from the candles) if hand-painted masks come.
