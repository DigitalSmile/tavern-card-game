# VFX entries and their coverage

Design: [ADR 0070](../adr/0070-m5-slice-6a-per-card-effect-entries.md), [ADR 0139](../adr/0139-expansion-slice-5d-the-new-starters-effect-entries.md) (the five starters), [design system 6.5](../design/tavern-design-system.md).

Every card can carry an effect entry of its own: one JSON file per card, `<cardId>.json`, in `render/src/main/resources/io/github/digitalsmile/tavern/render/vfx/cards/`, listed in `index.txt` there. An entry names the card's ability moments (`deploy`, `order`, `deathwish`, `tick`, `leader`). Each moment is one of:

- `class`: the class effect is the right answer;
- `todo`: not settled yet, and the class effect plays meanwhile;
- `own`: the class effect, changed.

`tavern-tools vfx` reports how the entries cover a pool of cards.

```bash
export JAVA_HOME=~/.jdks/corretto-25.0.4.1
./gradlew -q :tools:run --args="vfx --strict"              # the starter pool, todo is an error
./gradlew -q :tools:run --args="vfx --pool=scripted"       # every scripted card
```

| Option | Default | Meaning |
|---|---|---|
| `--entries <dir>` | the bundled entries | entries' directory, e.g. a working tree being edited |
| `--data <file>` | `-Dtavern.data`, `$TAVERN_DATA`, `./data.json` | the card database dump |
| `--pool <name>` | `starter` | `starter` (the five starter decks, leaders and stratagem, ADR 0139) or `scripted` |
| `--strict` | off | a todo in the pool is an error |

The report gives:

- the moments as own, class and todo, per faction;
- the todo list;
- own effects over their budget: blocking time (bronze 1.2 s, gold 2.0 s, leader 3.0 s), 2,000 particles, two lights, one distortion layer;
- entries' moments their card does not have.

The exit status is 1 for an effect over budget or an unneeded moment, and with `--strict` for a todo too.

## A card's moments

| Moment | When | Class it extends |
|---|---|---|
| `deploy` | the card is played | `DEPLOY` (a unit or artifact lands), `CAST` (any other card resolves) |
| `order` | its Order is used | `ORDER` |
| `deathwish` | its Deathwish fires; plays as the card burns | `DEATHWISH` |
| `tick` | a turn-end, turn-start or Timer ability acts | `TICK` |
| `leader` | a leader's ability is used | `LEADER` |

## An entry

```json
{
  "card": 122101,
  "name": "Bloody Baron",
  "moments": {
    "deploy": {"coverage": "class"},
    "order": {
      "coverage": "own",
      "flavor": "BLOOD",
      "layers": [
        {"type": "burst", "emitter": "droplets", "colour": [0.55, 0.03, 0.07], "count": 20, "lift": 0.03, "at": 0.05},
        {"type": "track", "kind": "glow", "colour": [2.0, 0.2, 0.2], "strength": 1, "at": 0.0, "duration": 0.4}
      ]
    }
  }
}
```

An own moment may also set `class` (the class it extends, e.g. `DAMAGE`), `drop` (the class effect's layer kinds to leave out: `burst`, `track`, `shake`, `light`, `ribbon`, `decal`, `ripple`, `impulse`) and `capture` (the reference capture it was matched against).

Each layer type takes its own members; times are seconds at speed ×1, colours are HDR `[r, g, b]`, and `anchor` is `target` (default) or `source`.

| Type | Members |
|---|---|
| `burst` | `emitter`, `colour`, `count`, `life`, `lift`, `at`, `anchor` |
| `track` | `kind`, `colour`, `strength`, `at`, `duration`, `anchor` |
| `shake` | `amplitude`, `at`, `duration` |
| `light` | `colour`, `radius`, `lift`, `at`, `duration`, `anchor` |
| `ribbon` | `kind` (`projectile`, `trail`), `colour`, `width`, `arc`, `at`, `duration` |
| `decal` | `kind` (`scorch`, `dust-ring`), `size`, `at`, `life` |
| `ripple` | `strength`, `radius`, `at`, `duration` |
| `impulse` | `kind` (`vignette`, `chromatic`), `strength`, `at`, `duration` |

- A burst's `emitter` is one of `sparks`, `motes`, `ring`, `shards` and `droplets` (with `colour` and `count`; `motes` also takes `life` as `[min, max]`), `embers` and `ash` (with `count`), or `deploy-dust` and `light-dust`.
- A track's `kind` is one of `flash`, `glow`, `dissolve`, `materialize`, `sweep` and `jolt`.
- A member the codec does not know is an error, so a misspelt one never passes silently.

After adding a file, add it to `index.txt`; `CardEffectsTest` checks that the two agree.

To see an entry while editing it, run the VFX lab: `./gradlew -q run --args='--lab --lab-card=<id>'` ([ADR 0071](../adr/0071-m5-slice-6b-vfx-lab.md), [render.md](../render.md#the-vfx-lab)).
