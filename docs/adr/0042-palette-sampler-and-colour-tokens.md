# ADR 0042 — The palette sampler, and the colour tokens as data

Status: Accepted (M0, 2026-10-05). Covers the M0 item "`palette-sampler`" (plan sections 4 and 11). The calibration itself waits for the reference set.

## Context

Design system 0 says: "Everything is a token. Values live in data files … Colors are corrected with `palette-sampler` on reference screenshots." The colour tokens existed only as the table in design system 1.1. That's 81 values once the combined cells are split: 65 measured (M) from a bot's constants and Play Store screenshots, 16 estimated (E). No code read them. The reference set (60 fps captures and 1080p screenshots of the original client) does not exist yet, and only the owner can make it.

## Decision

1. **The colour tokens are a data file in `:render`.** It lives at `render/src/main/resources/io/github/digitalsmile/tavern/render/token/colors.json`, read by `render.token.ColorTokens`, with `ColorToken` and `ColorSource` (M/E). `:render` is the lowest view module: the scene's shaders and, through `:app`, the HUD theme both read it. Each token has a group, an sRGB `#RRGGBB` value, its source, its use and, once measured, its `sample` (the picture and regions). The file is a transcription of design system 1.1. Combined cells become separate tokens: `monsters-plate`, `scoiatael-shade`, `neutral-plate`, `banner-type-top`/`-bottom`, and `ink-900`/`ink-800` and the like. From now on **the file is authoritative**, and the design system table describes it.
2. **`tavern-tools palette`** (`tools.palette`) is the sampler. A **samples file** lists, per token, a picture and regions of flat colour in it. A token may be sampled in several pictures, and its pixels are pooled. For each token the sampler reports:
   - the **per-channel median** of the pooled pixels, which is the value. It is robust against an outline or a glint in the region.
   - the mean and the pixel count.
   - the **spread**: the mean CIEDE2000 of the pixels from the median. Above 4 the region is flagged "uneven" because it mixes colours, such as a gradient or texture.
   - the **CIEDE2000 difference** from the current value. Above `--threshold` (2.0) the token is flagged "off".

   `--write` puts the medians into the token file, sets the source to M and records the sample. `--probe <picture> --region x,y,w,h` measures one region and lists the three closest tokens, for finding regions by hand.
3. **Colour science in the tools only** (`tools.palette.color`). It decodes sRGB to linear, converts to XYZ with the sRGB primaries and D65, then to CIELAB, and computes CIEDE2000 after Sharma, Wu and Dalal (2005). Tests check it against their published pairs. The game itself needs only the sRGB → linear step, which belongs to its shaders.
4. **Samples files and pictures live with the reference set** (`dump/reference/`, git-ignored, CDPR IP). Only the token file and the code are committed. A samples file is small and can be committed later, beside the reference index, if the owner wants the measurements reproducible from the repository.
5. **`tools.geom.Rect`**, added with the atlas baker (ADR 0040), is shared with the sampler.

## Rejected

- **Mean or mode as the value.** The mean is pulled by stray pixels. The mode of 24-bit colours is unstable on noisy captures. A per-channel median of a flat region is what a person picking a colour means.
- **A medoid in Lab.** It is closer to perceptual, but O(n²), and on flat regions it is no different from the channel median.
- **Writing tokens in linear or float form.** The design system's tokens are sRGB hex, and shaders convert. Keeping the file in the table's form keeps the two comparable.
- **Sampling automatically, without regions** (clustering a screenshot's palette). It can't tell which cluster is which token. The regions are the measurement procedure and must be chosen by a person, once per reference picture.

## Consequences

- The sampler is ready, and its output is the token file the game reads. The calibration run waits for the reference set (STATUS, Next).
- A smoke probe on the grabbed frame layers works, for example the gold border's left edge at `12,600,14,200`: median `#BC9F49`, spread 11.9, so uneven, as a textured frame should be. It is not a measurement. Web-sized frame layers are not reference screenshots, and no token was changed.
- `colors.json` and `cue-map.json` are in exactly the format the JSON writer produces, so a `--write` run changes only the measured lines.
- Tests: `ColorTokenTest`, `ColorTokensTest` (the bundled table, round trip, replace by name, duplicates, schema), `LabTest`, `DeltaETest` (Sharma pairs, symmetry), `MeasurementTest` (flat region, stray pixel, channels apart), `RegionSamplerTest`, `SampleSetTest`, `PaletteConfigTest`, `PaletteRunTest` (measure, flag and write; probe; unknown token, bad region, missing picture), `ToolsMainTest`.
