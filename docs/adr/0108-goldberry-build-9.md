# ADR 0108 — Goldberry build 9: the video slots as one array, keywords as gold runs, held keys fire once, the close crosses in the corner

Status: Accepted (2026-10-09). Updates the pin of [ADR 0062](0062-goldberry-build-8.md). Its pin updated by [ADR 0164](0164-goldberry-build-10.md).

## Context

Goldberry published build 9 of `2026.2-SNAPSHOT` (`2026.2-20261008.160943-9`). Its commit of 2026-10-08 answers every open issue of [goldberry-issues.md](../goldberry-issues.md), GB-019 to GB-031:

| Issue | Fix |
|---|---|
| GB-019, GB-020 | `dev.goldberry.media.gpu.PictureRenderer` draws a decoded `Picture` into a `GpuTexture` or one layer of an array (`TextureView`); the `VideoLayer` and `VideoImage` stay inside Goldberry |
| GB-021 | `rich-text` and `run`: one paragraph of styled runs that wraps as one text |
| GB-022 | `host.shortcut(shortcut, action, owner, Repeat.IGNORE)` declines a held key's auto-repeats; `Session.hold(key, repeats)` drives it in a test |
| GB-023 | an absolute child is placed against its containing block's padding box, inside the border |
| GB-024, GB-025, GB-026 | `border-image` (nine-slice), `url()` background layers with `background-size` and `background-repeat`, image regions (`#xywh=`, `ImageSource.region`, `Image.cropped`) |
| GB-027 to GB-030 | sRGB and block-compressed texture formats, cube and 3D textures |
| GB-031 | `SamplerSpec.withAnisotropy(max)`, clamped to 16 |

Four places in the game were written against the intended API and waited (house rule: no workarounds): the video slots, the inspect view's card text, the window's keys and the panels' close crosses. The rest (GB-024 to GB-030) is for the UI sprite kit and the boards' texture sets, which are not started yet.

## Decision

1. **Pin build 9** (`gradle.properties`). The full build passed on it before any change.
2. **GB-019, GB-020: the video slots are one texture array.**
   - `render.video.VideoSlots` makes one `Texture2DArray` (`B8G8R8A8`, 270 × 388, a mip chain) with a layer per slot the quality shows (at least one), and a `PictureRenderer` per layer. A changed picture is rendered into its layer and the array's mips are regenerated. Unused layers are cleared black once.
   - The card shader (`card.frag.hlsl`) binds `videos` as a `Texture2DArray` at slot 2 beside the faces and the shadow map and samples `float3(uv, slot)`: three bindings instead of fourteen, and no `switch`. The slot count no longer touches the shader, so the cap can follow the quality tier alone. The shaders were recompiled (DXC 1.9, SPIRV-Cross).
   - The provider hands over `Picture`s: `VideoProvider`, `PremiumCards`, `PremiumVideos` and `StreamPool` carry `Map<Long, Picture>`. `app.premium.Pictures` (the game's copy of Goldberry's picture-to-image mapping) and its test are gone. `StreamPool` no longer maps pictures: the decoder's picture is handed out as it is, the same instance while it is shown, since `PictureRenderer` tells pictures apart by identity as the old layer did.
   - `:render` depends on `goldberry-media` now (`PictureRenderer`, `Picture`); it reads nothing of a `MediaPlayer`.
3. **GB-021: the card text as rich text.**
   - `app.match.inspect.AbilityMarkup` parses the dump's `ability_html` (every card of every language has it, checked against dump 14.4.0): a paragraph per line, its `<span class="keyword …">` spans as keyword spans with their key (`deploy`, `consume`), the rest plain, other tags dropped, an empty line a pause. A text without markup is paragraphs of plain spans. `AbilityText`, the regex over the plain text, is gone.
   - `CardDetails` carries `abilityHtml` beside the plain `ability` (`Inspector` takes it from the card's strings) and gives the parts through `abilityParts()`.
   - `InspectView.ability` builds a `RichText` per paragraph: a keyword is a `Run` classed `inspect-keyword` and by its key; the rest plain runs. `tavern.css` styles `rich-text.inspect-ability-text > run.inspect-keyword` gold and bold. A keyword in the middle of a sentence ("give it Bleeding equal to…") is gold now, as the original shows it; the boxed label of a lone keyword (ADR 0079) is gone with the regex that found it.
4. **GB-022: a held key fires once.** `app.keys.KeyBindings` binds every `Control` with `Repeat.IGNORE`: all of them are commands or toggles. `SceneInput` keeps hearing Space go down and up (ADR 0091).
5. **GB-023: the close crosses sit in the corner.** `tavern.css` is unchanged (`top: 10px; right: 10px`, the house rule kept the documented CSS). `MatchScreenTest` now asserts the cross within 12 px of the panel's top right corner (10 px and the 2 px border) instead of allowing the padding.
6. **GB-031: 8× anisotropy** on the face array's sampler (`FaceTextures`) and the video array's (`VideoSlots`), design system 4.
7. **GB-024 to GB-030 are fixed and not taken up yet.** The nine-slice panels, the tiled grain, the sprite sheet regions, the compressed, sRGB, cube and volume textures all belong to the UI sprite kit and the boards (design system 2, 4, 11), which wait on their art. The issue entries say where each goes.

## Consequences

- No Goldberry issue is open.
- Tests:
  - `VideoSlotsGpuTest`: a picture converted into its layer with its mips, the other layer left black, an unchanged picture not drawn again.
  - `BoardRendererGpuTest` and `MatchScreenTest` hand `VideoPlanes` to the provider; `PlayerDecoderTest` checks the decoder's planes themselves.
  - `AbilityMarkupTest` (replaces `AbilityTextTest`): keywords wherever they stand, a lone keyword, pauses, a key lower-cased, a keyword without a key, other tags dropped, Russian, plain text, nothing.
  - `InspectViewTest`: the keywords are gold runs inside their sentences; `InspectorTest`: the markup reaches the details.
  - `MatchScreenTest.aKeyHeldDownFiresOnce`: Esc held for five repeats opens the menu once; G held opens the browser once. The close-cross assertions are tight.
  - `StreamPoolTest`, `PremiumVideosTest`: the pool without the mapping.
- The goldens did not change: the card shader draws the same picture without a video.
