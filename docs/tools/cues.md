# Cue map check

Design: [ADR 0041](../adr/0041-cue-map-draft.md), cue table in [design system 8.2](../design/tavern-design-system.md).

The cue map assigns audio pack files to every cue id the game plays. It is hand-edited, and the game ships it as `audio/src/main/resources/io/github/digitalsmile/tavern/audio/cue/cue-map.json`. `tavern-tools cues` checks it against the cues the game plays (expanded from the rules' enums) and against an audio pack directory. It also reports how the grabbed voice lines cover the cards.

```bash
export JAVA_HOME=~/.jdks/corretto-25.0.4.1
./gradlew -q :tools:installDist
tools/build/install/tavern-tools/bin/tavern-tools cues --data data.json
```

| Option | Default | Meaning |
|---|---|---|
| `--map <file>` | the bundled map | cue map to check |
| `--pack <dir>` | `<dump>/audio-pack` | audio pack root, the map's files are relative to it |
| `--dump <dir>` | `dump` | grabber output root (`index.json`, `audio/`) |
| `--data <file>` | `-Dtavern.data`, `$TAVERN_DATA` | the card database dump; voice coverage over the collectible pool only |

Exit status 1 when the map lacks a cue the game plays, lists one the game never plays, puts a cue on the wrong bus, or names a file the pack lacks. Cues without files, cues with fewer files than variants and unused pack files are reported but are not errors: that is the state of a draft.

## The map

```json
{
  "schema": 1,
  "voice": {"locales": ["en", "ru"]},
  "cues": {
    "card.land.gold": {"bus": "sfx", "variants": 3, "files": ["sfx/land-gold-1.ogg", "sfx/land-gold-2.ogg", "sfx/land-gold-3.ogg"]},
    "row.frost.loop": {"bus": "sfx", "variants": 1, "loop": true, "files": []},
    "music.skellige": {"bus": "music", "loop": true, "files": []}
  }
}
```

- `bus`: `music`, `ambience`, `sfx`, `ui` or `voice`.
- `variants`: how many files the design asks for. The player picks them round-robin with ±3% pitch.
- `loop`: row-effect beds, music and ambience.
- `files`: paths below the pack root. To map a cue, add its files here and run the check.
- Voice cues (`voice.<lineId>.<locale>`) are not listed. They come from the grab's card → lines table for the locales in `voice.locales`.

## Cue families

| Family | Expanded over |
|---|---|
| `hit.<flavor>` | steel, arrow, siege, fire, frost, lightning, arcane, poison, blood, nature |
| `status.<status>` | the rules' `Status`, plus bleeding and vitality |
| `row.<effect>.start`, `row.<effect>.loop` | the rules' `RowEffect` |
| `leader.<faction>`, `music.<faction>`, `amb.<faction>` | the five factions with leaders and boards |
| `reward.<rarity>` | the rules' `Rarity` |

The rest are single cues: card handling, boost and heal, armor, destroy and banish, spawn and summon, order, coin, turns, pass, round and match results, UI ticks, `music.menu` and `music.final-round`.
