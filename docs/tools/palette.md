# Palette sampler

Design: [ADR 0042](../adr/0042-palette-sampler-and-colour-tokens.md). The tokens are in [design system 1.1](../design/tavern-design-system.md).

`tavern-tools palette` measures colour tokens on reference pictures and corrects the game's token file, `render/src/main/resources/io/github/digitalsmile/tavern/render/token/colors.json`.

```bash
export JAVA_HOME=~/.jdks/corretto-25.0.4.1
./gradlew -q :tools:installDist
T=tools/build/install/tavern-tools/bin/tavern-tools
$T palette --probe dump/reference/match-1080.png --region 1712,486,6,14     # one region: its colour and the closest tokens
$T palette --samples dump/reference/samples.json                            # every sampled token against colors.json
$T palette --samples dump/reference/samples.json --write                    # write the measured values (run from the repository root)
```

| Option | Default | Meaning |
|---|---|---|
| `--samples <file>` | – | samples file |
| `--images <dir>` | the samples file's directory | where the pictures are |
| `--tokens <file>` | `render/…/token/colors.json` | token file to compare with and to write |
| `--write` | off | write the measured values, mark them measured (M), record the sample |
| `--threshold <dE>` | `2.0` | flag tokens whose CIEDE2000 difference is above this |
| `--probe <picture>` | – | measure one region instead of a samples file |
| `--region x,y,w,h` | – | the probe's region |

## Samples file

```json
{
  "schema": 1,
  "samples": [
    {"token": "gold-300", "image": "match-1080.png", "regions": [[1712, 486, 6, 14]], "note": "leading score, round 2"},
    {"token": "frame-bronze", "image": "inspect-1080.png", "regions": [[612, 300, 8, 120], [1302, 300, 8, 120]], "note": "bronze border, both sides"}
  ]
}
```

Pick regions of **flat** colour: no outline, text edge or gradient. The value is the per-channel median, so a few stray pixels do no harm. A token may appear more than once, and its pixels are pooled across all its regions.

## Report

```
token                  src current  measured   dE00  pixels spread
gold-300               M   #D8C078  #D7BF79    0.45      84   0.61
frame-bronze           E   #9A6B43  #8A5F3B    4.30    1920   1.10 off
2 tokens measured, 1 off by more than 2.0, 0 from uneven regions
```

- `dE00`: CIEDE2000 between the current and the measured value. About 1 is barely visible side by side. Above `--threshold` the line says `off`.
- `spread`: the mean CIEDE2000 of the pixels from their median. Above 4 the line says `uneven`, and the region probably mixes colours.
