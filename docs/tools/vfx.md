# VFX entries and their coverage

Design: [ADR 0070](../adr/0070-m5-slice-6a-per-card-effect-entries.md), [ADR 0139](../adr/0139-expansion-slice-5d-the-new-starters-effect-entries.md) (the five starters), [design system 6.5](../design/gwent-design-system.md).

Every card can carry an effect entry of its own: one JSON file per card, `<cardId>.json`, in `render/src/main/resources/io/github/digitalsmile/gwent/render/vfx/cards/`, listed in `index.txt` there. An entry names the card's ability moments (`deploy`, `order`, `deathwish`, `tick`, `leader`). Each moment is one of:

- `class`: the class effect is the right answer;
- `todo`: not settled yet, and the class effect plays meanwhile;
- `own`: the class effect, changed.

`gwent-tools vfx` reports how the entries cover a pool of cards.

```bash
export JAVA_HOME=~/.jdks/corretto-25.0.4.1
./gradlew -q :tools:run --args="vfx --strict"              # the starter pool, todo is an error
./gradlew -q :tools:run --args="vfx --pool=scripted"       # every scripted card
# draft the missing entries of a faction into the sources, then report (ADR 0140)
./gradlew -q :tools:run --args="vfx --pool=scripted --draft --faction=skellige --entries=$PWD/render/src/main/resources/io/github/digitalsmile/gwent/render/vfx/cards"
```

| Option | Default | Meaning |
|---|---|---|
| `--entries <dir>` | the bundled entries | entries' directory, e.g. a working tree being edited |
| `--data <file>` | `$GWENT_DATA`, `-Dgwent.data`, `./data.json` | gwent.one dump |
| `--pool <name>` | `starter` | `starter` (the five starter decks, leaders and stratagem, ADR 0139) or `scripted` |
| `--strict` | off | a todo in the pool is an error |
| `--draft` | off | before the report, draft an entry for every card of the pool that has none, into `--entries` (required); never overwrites a file, adds new files to its `index.txt` |
| `--faction <list>` | every faction | draft only these: `northern-realms`, `nilfgaard`, `monsters`, `skellige`, `scoiatael`, `neutral` |

The report gives:

- the moments as own, class and todo, per faction;
- the todo list;
- own effects over their budget: blocking time (bronze 1.2 s, gold 2.0 s, leader 3.0 s), 2,000 particles, two lights, one distortion layer;
- entries' moments their card does not have.

The exit status is 1 for an effect over budget or an unneeded moment, and with `--strict` for a todo too.

## Drafting entries

`--draft` ([ADR 0140](../adr/0140-effect-drafter-and-the-monsters-entries.md)) writes a first entry for every card without one, by ADR 0070's rule:

- a leader's ability is `own`;
- a gold card's signature moment is `own`: its cast, or its deploy when the text has a Deploy or it has no other moment, else its Order, Deathwish or tick;
- a bronze special's cast is `own`;
- bronze units and artifacts are `class`.

An own moment's motif comes from that moment's sentences of the English ability text. A hazard it names wins (Frost, Fog, Blood Moon, …); otherwise the verb that comes first wins (Damage, Boost, Consume, Lock, Spawn, …). With no verb, the motif is the faction's ring and glow. Each draft is printed as `id name: deploy STRIKE`; read the list against the cards and edit a file where a pick is wrong. A later draft never writes over it.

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
