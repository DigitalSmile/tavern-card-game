# ADR 0071 — M5 slice 6b: the VFX lab

Status: Accepted (M5, 2026-10-06). The second part of slice 6 (ADR 0060, split in ADR 0070).

## Context

Design system 6.5 asks for a VFX lab: "a dev screen that plays one entry on a test board with timeline scrub, loop, slow motion, hot reload and the reference video side by side."

ADR 0070 made the entries data, one JSON file per card. Without the lab, the only way to see an entry was to play a match until the card came up.

What makes the lab more than a screen:

- **The scene's clock.** It must never go back: springs, the particle field's step and the effects' collections all assume so.
- **Particles.** They are simulated on the GPU, step by step from the scene's time ([ADR 0061](0061-m5-slice-2-compute-particles.md)).
  - A burst asked for in the past was born late at its origin, with age 0.
  - Particles alive when the scene was placed again kept flying.
- **No captures.** The M0 reference set does not exist yet, so no entry has a capture to play beside it.

## Decision

### The lab (`app.lab`), `--lab`

1. **Launching.** `./gradlew run --args='--lab'` opens the lab instead of a match.
   - `--lab-card=<id>` opens it on a card.
   - `--lab-entries=<dir>` plays and watches a directory.
   - Either of those implies `--lab`.
   - Without `--lab-entries`, `LabEntries.locate` finds the repository's `render/src/main/resources/.../vfx/cards` from the working directory or its parent, so `./gradlew run` (working directory `app/`) watches the sources. Elsewhere it plays the bundled entries.
2. **`LabPlayer`** is a virtual clock for the lab's scene:
   - It runs at the rate (×0.25, ×0.5, ×1) while playing and stands still while paused, so it never goes back.
   - An effect starts at a virtual time. Its timeline runs to the effect's time (`Budget.time`) plus 0.4 s.
   - **Scrubbing** to a point pauses there and starts the effect that far in the past.
   - **Loop** plays the effect again past the end. Without it, the player stops at the end.

   Every method takes the real time, so the player is tested without a host.
3. **`LabSubject`** is the card and moment being played, cued as the game cues it:
   - the moment's class (a unit or artifact lands, any other card casts);
   - the faction's flavor, gold or bronze, the card's id;
   - its budget (bronze, gold or leader).
4. **`LabBoard`** is the test board. The card lies in the middle of the player's melee row, or in the player's leader slot for a leader's ability. Plain grey cards fill four rows around it.
5. **`LabEntries`** holds the entries: the bundled ones, or those of a watched directory.
   - The directory is read again when a file changes, by name, modification time and size, polled every 0.5 s.
   - A file that does not read leaves the last good entries playing, and the panel shows the error.
6. **`LabScreen`** draws the game's `BoardRenderer` at the run's `--quality`, with a panel along the bottom (`lab.css`):
   - previous and next card, its name, id, place in the list and coverage;
   - the moments of its entry;
   - the timeline slider;
   - play/pause, restart, loop, the rate;
   - the time;
   - the effect's time against its budget, or what it spends over it;
   - the reference capture's id and where it should be, or "no capture yet";
   - where the entries come from, and the last error.

   **Each tick** (every 50 ms) the panel follows the playback, a loop plays the effect again, and the entries are polled.

   **Replaying** places the board again (`BoardScene.cards(List)`, which lets everything go) and plays the effect at the player's start: in the past after a scrub.

### The renderer, for the scrub

1. **`Particle.age`.**
   - A particle reaches the GPU with an age in its first row's `w` (until now always 0).
   - `Particle.aged(seconds)` moves it on the CPU as `particle_sim` would: in 1/60 s steps, with gravity, drag and the same bounce off the table.
   - `ParticlePass.simulate` ages every burst by how late it is (`now − emission.at`) and leaves out particles already dead. In a match a burst is at most a frame late, so nothing there changes visibly; the goldens are unchanged.
2. **`BoardScene.epoch`** goes up whenever the cards are placed at once. `BoardRenderer` then calls `ParticlePass.clear()`, which empties the GPU's slots. A new match also starts without the last one's particles.

## Deferred

- **The reference video.** The panel names the capture and where it should be (`dump/reference/<id>`). Playing it beside the board comes with the reference set.
- **Keyboard shortcuts** (space to play, arrows for cards): the buttons do for a dev screen.
- **Cards without an entry.** The lab walks the entries. A card with none has nothing to tune until an entry is written for it.

## Rejected

- **Scrubbing by moving the scene's clock back.** Springs, particles and effect collections assume time only moves forward. Starting the effect in the past keeps the scene's clock monotonic.
- **Replaying particles on scrub by running the GPU simulation forward.** That means many dispatches per scrub. The CPU ages the few hundred particles of a burst in microseconds, with the shader's rules.
- **A file watcher service.** Polling every half second is simple, portable and enough for one person editing one file.

## Consequences

- `./gradlew run --args='--lab --lab-card=122101'` plays the Bloody Baron's moments on a test board. Saving its file plays the change at once, and the panel shows its time against its budget.
- Particles born late, in the lab or a slow frame, appear where they should be. Placing the cards at once lets all particles go.
- Tests:
  - `LabPlayerTest`: rate, pause, loop, stop, scrub.
  - `LabSubjectTest`: cues, kinds, budgets, the board.
  - `LabEntriesTest`: reread on change, errors keep the last good entries, locating the sources.
  - `LabScreenTest`: opening on a card, pause, next and previous, the loop placing the board again, a saved entry playing.
  - `GameOptionsTest`: `--lab` and its options.
  - `EmitterTest`: `Particle.aged`. `BoardSceneMotionTest`: the epoch. `BudgetTest`: `Budget.time`.
- Checked on the GPU: the lab on the Bloody Baron, with artwork faces.
