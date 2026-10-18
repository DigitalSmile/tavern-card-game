# ADR 0221 — Refactoring phase 6.4: the board scene as a facade, the renderer's frame in steps

Status: Accepted (2026-10-18). Item 4 of phase 6 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0220](0220-refactoring-phase-5b-the-series-rules-and-the-cups-field.md).

## Context

`render.scene.BoardScene` (913 lines) held everything the board scene does:

- what the player points at, selects, drags and marks;
- where each card belongs;
- the cards' tweens, springs and ghosts;
- the effects' emissions, lights, decals, weather and impulses;
- picking.

`BoardRenderer.render` was one method of about 140 lines.

The pictures must not change, and neither may the scene's timing or `BoardScene`'s public API, which the app drives.

## Decision

`BoardScene` (531 lines) is the facade over five package-private parts of `render.scene`:

| Part | Lines | Holds |
|---|---|---|
| `SceneInput` | 142 | the hovered, selected, marked and dragged cards, the drag point, the gap, the marked and hovered piles; each setter says whether anything changed, so the scene's revision moves exactly where it did |
| `SceneLayout` | 108 | where each card belongs (`targets`), with the hand's spread, the board's zoom, the drag's height and tilt and the lifts |
| `CardMotion` | 251 | tweens, ghosts, springs, turns, poses and when the scene settles, with the play and pile arcs |
| `EffectPlayback` | 223 | emissions and their seeds, surfaces, shake, lights, ribbons, decals, ripples, impulses, focus, weather and the card effects |
| `ScenePicker` | 72 | picking a card or the surface along a ray |

`SceneLayout` is a part the plan did not name: both motion and picking read where the cards belong.

A card that lands asks for its deploy effect. `CardMotion.send` returns the landings, and the facade plays them after the loop, in the same order and with the same seeds. `instances()`, `live()` and `anchors()` stay in the facade, because they combine all the parts.

`BoardRenderer.render` (21 lines) calls private steps, with the GPU's commands in the same order:

- `upload`, which returns the frame's prepared buffers and uniforms;
- `textures`, for the faces, signs and videos;
- `shadows`;
- `drawScene` with `board` (the boards or the blockout);
- then the particles, lights and post chain.

Also: `CardEffects.entries()` uses `toList()` (a JDK 25 spot fix of ADR 0204).

## Consequences

- 18 tests more in render (452 → 470): `SceneInputTest` 3, `SceneLayoutTest` 4, `CardMotionTest` 4, `EffectPlaybackTest` 4, `ScenePickerTest` 3.
- The goldens and the shaders are unchanged; the app's match screen tests pass as they were.
- A new kind of scene state goes into its part, not into the facade.
