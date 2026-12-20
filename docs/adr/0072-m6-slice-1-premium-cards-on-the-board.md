# ADR 0072 — M6 planned in two slices, and slice 1: premium cards on the board

Status: Accepted (M6, 2026-10-07). Starts M6, "Premium cards" (plan section 11: "Baker video pipeline, decoder pool, playback policies, premium in board and inspect view"). M5's plan is done (ADR 0071), and what it still lacks waits on inputs: the reference set and an audio pack. Amended by [ADR 0074](0074-premium-defaults-focus-and-always-inspect.md).

## Context

The baker video pipeline already exists. Spike C (ADR 0016) chose the streams: a VP9 board stream at 270 × 388 with no sound, and an AV1 inspect stream at 558 × 800 with Opus. ADR 0025 baked all 1,268 cards and reviewed them, and ADR 0037 added a poster per stream. The bake lives in `dump/premium-baked/` with a schema-2 `manifest.json`. What M6 still needs is the runtime: decoding, a policy that decides which cards play, and the picture on the card.

The plan (section 8) is specific:

- a decoder pool with a cap on concurrent streams;
- a setting with three policies: off, hovered/inspected/just-played only, or all visible up to the cap;
- Y/U/V planes uploaded and converted when the face is composed;
- the static art loaded first and kept as the fallback;
- video is view-only and never touches the rules or replays.

The design system has premium off the Low tier ("premium hover-only") and the full policy on High.

What Goldberry build 8 offers:

- `MediaPlayer` loops seamlessly (GB-003) and decodes VP9 and AV1. It hands out each picture as Y'CbCr planes (`PictureForm.PLANES`, `VideoPlanes`) when a view asks for planes, and it takes a silent sink.
- `goldberry-gpu`'s `VideoLayer` uploads a picture's planes and converts them in a shader. It handles the matrix (BT.601/709/2020), the range and the chroma siting, as `video-view` shows them. It draws over the whole of one `GpuTexture`.
- `GpuFrame.generateMipmaps` fills a render-target texture's mip chain.

## Decision

### M6 in two slices

| Slice | ADR | What |
|---|---|---|
| 1 | this | Premium cards on the board: the decoder pool, the playback policies and their setting, the video under the card's frame, the stills of placeholder art |
| 2 | [0073](0073-m6-slice-2-inspect-stream-and-foil-border.md) | The inspect view plays the inspect stream with its sound; the premium border's foil response (design system: "Video art, foil response on the border") |

### The render side (`render.video`, `render.card`)

1. **`CardPremium(overlay, video)`** is on the `CardLook`. It holds two opaque keys: the composed overlay (the front without its art) and the video. Either both are present or neither (`CardPremium.NONE`). Marks keep it.
2. **`VideoSlots`.** There are `VideoSlots.MAX` = 12 textures at the board stream's size, `B8G8R8A8`, each with its mip chain. When a slot's picture changes, Goldberry's `VideoLayer` converts the picture into the slot and `generateMipmaps` fills the slot's levels, so a small card does not shimmer. An unchanged picture is not drawn again. Every slot starts out cleared, so none is ever read uninitialised. `VideoLayer` cannot draw into a layer of an array (GB-019), so each slot is its own texture, and the card shader binds all 12 beside its face array and shadow map (14 of a stage's 16).
3. **`SlotTable`** is the GPU-free half: which video is in which slot, and how far each has faded in.
   - A video keeps its slot while it is given pictures.
   - A new video takes a free slot, else the slot that has been fading out longest, else it waits.
   - A video that stops fades out over 0.35 s on its last picture, from the level it had reached, then frees its slot.
   - A video that comes back while fading fades in again from where it was.
4. **`VideoWishes`** lists the table's candidates each frame: one wish per video of a drawn card with moving art. A wish is focused when the card is hovered (> 0.5) or an effect plays on its surface. Frost doesn't count, since a whole row wears it. Its distance is that of the nearest copy. A face-down card's look has no moving art, so it never wishes.
5. **`VideoProvider`** answers the wishes, at most the renderer's slot count. It returns `Map<Long, VideoImage>`, the same image instance for as long as a picture is shown. `BoardRenderer.videos(...)` sets it, and `VideoProvider.NONE` is the default.
6. **The renderer**, before the scene pass:
   - asks the provider for pictures and updates the slots;
   - asks for the overlay face only of cards whose video has a slot, so the face array (96 layers) is not filled with overlays;
   - packs each instance's new fourth vector: the overlay's layer, the slot and the fade (`CardInstance.STRIDE` 128 → 144, vertex input 11).

   A video shows only once its overlay is resident.
7. **`card.frag`.** The still is the procedural face under the composed front, as before. The moving face is the slot's picture (full bleed, like the art) under the overlay, sampled trilinearly with the face's gradients. The front is `lerp(still, moving, fade)`, and the number sheet and statuses go on top as before.
8. **`Quality.videos`**, the decoder cap: 2 on Low, 8 on Medium and 12 on High. ADR 0016 measured 16 board streams at 121% of a core.

### The app side (`app.premium`, the faces, the settings)

1. **`faces.premium.PremiumCatalog`** (`:faces`) is the game's reader of the bake's manifest: `PremiumCard` (board and inspect `PremiumStream`s, placeholder flag), with cards that have an error left out. `tavern-tools premium` keeps writing it, and a round-trip test in `:tools` holds the writer and the reader to one format.
2. **`PremiumAssets`** is the bake at `<dump>/premium-baked`, with stream paths that exist. `placeholderStill` is the inspect poster (else the board poster) of a card whose static art is a card back (ADR 0025).
3. **`VideoKey`** packs a card's board video into a `long` under a mark of its own: never 0, never a face key.
4. **`StreamPool`**, the decoder pool:
   - It runs up to the cap of `VideoDecoder`s.
   - A video no longer asked for pauses its decoder and parks it for the next one; parked decoders beyond the cap are closed.
   - Each new picture becomes one `VideoImage`, kept while it is shown.

   `PlayerDecoder` is the Goldberry implementation: a looping `MediaPlayer` with a `SilentAudioSink` and a view attached as `PLANES`.
5. **`Pictures`** turns a `Picture` into the GPU's `VideoImage`: planes stay planes, a converted picture becomes BGRA, and the bytes are borrowed. This is Goldberry's own private mapping (`GpuVideoPresenter.image`). GB-020 asks for it to be public, and this class goes when it is.
6. **`PremiumPolicy`** has three values: `OFF`, `FOCUSED` and `ALL`.
   - `under(Tier)` holds `ALL` back to `FOCUSED` on Low.
   - **`PremiumVideos`** applies the policy each frame:
     - `FOCUSED` plays the focused cards and keeps each one playing for 4 s after it was last focused. A card just played keeps moving a while, since its deploy effect focused it. The renderer finds this out itself, so the presenter needs no plumbing.
     - `ALL` plays every wish.
   - Wishes without a stream are left out before the cap. The rest are ordered focused first, then those already playing, so a card that moves a little doesn't swap places with a neighbour, then the nearest. The result is capped at the renderer's slots and the pool's cap.
7. **Faces.**
   - `FaceKey.Kind.OVERLAY` and `FaceRequest.Overlay` are composed as the artwork front's frame sprites without the art.
   - `FaceComposer` takes a still per card. A placeholder art gives way to its premium poster on the board and in the inspect view.
   - `CardLooks.premium(IntPredicate)` puts a `CardPremium` on a card with a board video in the artwork style only. The simple style stays simple.
8. **The setting.**
   - `Settings.premium` is stored with the language and the style, `ALL` by default (`FOCUSED` since ADR 0074).
   - `--premium=off|focused|all` overrides it for one run.
   - The menu has an "Animated cards" row (Off, In focus, All) and says when no bake was found.
   - The screen sets the policy at start and on a change, and stops the videos when it is left.
   - The app needs `goldberry-media` and its FFmpeg natives for the target.

## Measurements

These are from the owner's machine (i7-4790K, GTX 1660 Ti), High tier, an autoplayed match (seed 7), and the app's CPU over 8 s mid-match:

| Policy | CPU |
|---|---|
| Off | 128% of a core |
| In focus | 148% |
| All (12 streams) | 187% |

Twelve board streams cost about 0.6 of a core, in line with ADR 0016. In the capture of the same frame with the policy all and off, the 12 nearest face-up cards (the hand, the leader, two board cards) differ inside their art window and nowhere on their frames: the video plays under the overlay.

## Deferred

- The inspect view's stream with sound, and the foil border: slice 2.
- A cross-fade that uses the alignment rectangle (ADR 0016) so the still and the video meet without a jump. The fade already hides most of the jump, and many loops are re-staged scenes that no rectangle fits (ADR 0025).
- The slots as one texture array, when GB-019 is fixed.
- Video on cards in the picker, the browser and the history strip, which are 2D images: slice 2 or later, if wanted.

## Rejected

- **Composing every video frame into the face on the CPU** (scale, overlay, mips, a 0.5 MB upload per card per frame). It is a Java Lanczos per picture at 60 fps for up to 12 cards. The GPU converts and filters the planes for nothing.
- **Our own Y'CbCr conversion in `card.frag`**, with the planes as `R8` arrays. It would repeat Goldberry's matrices, range handling and chroma siting, which `VideoLayer` already gets right and tests against swscale. It would also give up the mips.
- **One overlay-and-still face per premium card for the whole match.** It would double the face layers a match needs (96 in the array). An overlay is asked for only while its video has a slot, composed in about 30 ms, and the fade covers that.
- **Premium in the simple style.** The simple faces are deliberately plain (ADR 0049).
- **Deciding "just played" in the presenter.** The renderer already sees the effect playing on the card, so it needs no new event.

## Consequences

- Tests:
  - `:render`: `SlotTableTest`, `VideoWishesTest`, `CardInstanceTest` (the premium vector, only with the overlay there), `QualityTest`. The GPU tests are `VideoSlotsGpuTest` (a synthetic I420 picture converted into its slot, red at level 0 and at mip 4, an unchanged picture not drawn again) and `BoardRendererGpuTest.aPremiumCardsVideoFadesInUnderItsOverlay` (the still first, the video after the fade, in a session with a continuous canvas).
  - `:faces`: `PremiumCatalogTest`.
  - `:tools`: `PremiumManifestTest.theGameReadsWhatTheBakeWrites`.
  - `:app`: `PremiumPolicyTest`, `VideoKeyTest`, `PremiumAssetsTest`, `StreamPoolTest`, `PremiumVideosTest`, `PicturesTest`, and `PlayerDecoderTest` (Goldberry plays card 112101's real board stream as I420 270 × 388, skipped without the bake), plus `FaceComposerTest` (overlay, placeholder still), `FaceKeyTest`, `CardLooksTest`, `SettingsStoreTest`, `GameOptionsTest` and `MatchScreenTest` (the menu's row, the policy kept, the videos stopped when the screen goes).
- Checked in the game: captures with the policy all and off at the same frame (`--seed=7 --autoplay --frames=900`).
- GB-019 and GB-020 are filed.
