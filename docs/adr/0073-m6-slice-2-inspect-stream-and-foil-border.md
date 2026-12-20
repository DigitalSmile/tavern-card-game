# ADR 0073 — M6 slice 2: the inspect view plays the inspect stream, and the premium border is foil

Status: Accepted (M6, 2026-10-07). The second and last slice of M6's plan (ADR 0072). Amended by [ADR 0074](0074-premium-defaults-focus-and-always-inspect.md).

## Context

Slice 1 (ADR 0072) brought premium cards onto the board, using the 270 × 388 VP9 board streams. Two things in the plan and the design system were left:

- **The inspect view.** The plan (section 8) says: "full-resolution art or premium loop with text and tooltips". Spike C (ADR 0016) baked an inspect stream for it: AV1 at 558 × 800, with Opus at 96 kb/s, one at a time, about 40% of a core. The inspect view (ADR 0050, ADR 0055) shows a portrait composed at 512 × 736 (the art, the frame, the power and armor in the card database's digits) in a 372 × 534 box, the card's aspect.
- **The border.** Design system 3.2: "Premium — Video art, foil response on the border."

Goldberry has `video-view` (`VideoView`), a widget that shows a `MediaPlayer`'s pictures in its box with a `Fit`, on the GPU where it can. The player plays sound through the default device unless it is given another sink.

## Decision

1. **The portrait's overlay.**
   - `FaceRequest.PortraitOverlay(def, marks)` is the portrait without its art: the frame sprites and the numbers now.
   - The composer's portrait is split: `art(...)`, then `portraitFrame(...)`. The overlay skips the art.
   - `CardFaces.portraitOverlay` (none by default) and `FaceCache.portraitOverlay` compose it on the cache's worker at the portrait's size, like the portrait.
2. **`InspectVideo`** (`app.premium`) is the inspect view's player.
   - There is one `MediaPlayer`, made on the first premium card shown whole. It loops at volume 0.6 through the default audio device.
   - `play(cardId, onPlaying)` opens the card's inspect stream and runs `onPlaying` on the UI thread once, when the player reports `PLAYING`. A later `play` or a `stop` makes an earlier showing's report stale.
   - `stop()` pauses. A card without an inspect stream plays nothing and makes no player.
3. **`PremiumCards.inspect` / `endInspect`.** `PremiumVideos` plays the inspect stream unless the policy is off. Turning the policy off stops it. (Since ADR 0074 it plays whatever the policy.) "In focus" counts a card shown whole as focused, as the plan's "hovered/inspected/just-played" says.
4. **The inspect view** (`InspectView.Moving(player, overlay)`):
   - While a premium card's stream plays and its overlay is composed, the face is a `Stack` of a `VideoView` (`Fit.FILL`; the stream has the art's aspect, which is the box's) and the overlay portrait.
   - Until then, and for every other card, the face is the still portrait as before, so the face never goes black waiting for the first picture.
   - `match.css` sizes both layers to the face.
5. **The screen.**
   - `MatchScreen` plays the inspected card's stream when a card is shown whole, keeps it while only the card's numbers change, and stops it when the view closes, the inspection ends or the screen goes.
   - While a panel covers the board (the picker, a browsed graveyard, the inspect view), the board is out of focus and its videos rest: the renderer gets `VideoProvider.NONE` and the board's decoders pause. The inspect stream gets the CPU.
6. **The foil border** (`card.frag`, `foil`):
   - A premium card's instance sets the premium vector's `w` to 1 (`CardInstance`), whether or not its video plays.
   - Its front's border band (0.026 card units, the card database's border, fading over 0.016) takes an additive sheen at strength 0.2, desaturated halfway to white:
     - the hue slides with the angle to the eye (`n · v`), across the card, and slowly with time;
     - a narrow band of light runs diagonally round it;
     - it is stronger where the card turns away from the eye.
   - The first try at full saturation and 0.32 drowned the gold, so it was toned down.

## Rejected

- **A `VideoView` alone, with the frame drawn over it by CSS or the painter.** The frame and the digits are the composer's (ADR 0055). An overlay composed the same way lines up with the still to the pixel.
- **Playing the board stream, upscaled, in the inspect view.** That is 270 × 388 in a 372 × 534 box, at twice the board's size. The inspect stream exists for this.
- **A volume setting now.** The game has no other sound yet (core card sounds wait on an audio pack). The volume belongs with the cue map's buses (ADR 0041) when there is something to balance against.
- **Foil from a texture** (a holographic pattern map). No asset exists for it, and the procedural sheen follows the card's angle for nothing.

## Consequences

- Tests:
  - `FaceComposerTest.aPortraitOverlayIsThePortraitWithoutTheArt`.
  - `InspectVideoTest`: no stream, no player; card 112101's real AV1 + Opus stream plays, loops, at the volume, and says so once. It is skipped without the bake.
  - `MatchScreenTest.aPremiumCardShownWholePlaysItsStreamUnderItsFrameAndTheTableRests`: the stream asked for once, the video under the frame, the table's videos stopped, closing stops the stream.
  - `PremiumVideosTest` (adjusted).
  - `CardInstanceTest` (`w` is 1 for a premium card, video or not).
  - `BoardRendererGpuTest.aPremiumCardsBorderIsFoilAndItsArtIsNot`: the art's centre is unchanged, the picture differs.
- Checked: board captures with the foil, before and after toning it down. The inspect view was captured through a scratch harness on the GPU, with the real faces and streams: Siege Master's stream plays under its frame, and two captures 0.7 s apart differ. An offscreen session does not run `Goldberry.ui()` tasks, so the harness drained its own queue. It was not kept.
- M6's plan is done. Left: the slots as one array (GB-019) and `Pictures` replaced by Goldberry's mapping (GB-020), both waiting on Goldberry.
