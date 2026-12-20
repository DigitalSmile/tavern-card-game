# ADR 0092 — The cards made ahead, side by side, behind a loading screen

Status: Accepted (2026-10-07). The owner's request: "Make all resources loaded on app start (or make them appear faster). You can create a loader animation for that". Amended by [ADR 0128](0128-the-loading-bar-and-a-wider-menu.md) and [ADR 0134](0134-the-loading-screen-reads-everything.md).

## Context

The cards' faces and portraits came one by one. In a match the backs and fronts popped in over the opening, and in the deck builder and the collection the grid's portraits filled in card by card.

Measured on the real dump (`FaceTimingTest`, a throwaway probe):

- A face takes about 40 ms to compose. 17 ms of that decodes the card's art from the dump at its largest (992 × 1424), 11 ms scales it to the face's 256 × 368, and the rest draws the frame. A portrait, at twice the size, takes more.
- `FaceCache` composed everything on **one** virtual thread, and `FaceComposer.compose` was `synchronized`.
- A match of two starter decks needs about 46 faces, about 2 s. Each was asked for only when the renderer first met its card.

The composer keeps no state between faces: its fields are the assets, the atlas, the number font's bytes and the stills, all read only. Each compose draws into a buffer of its own. 64 fronts composed on 7 threads came out byte-identical to the same fronts composed one by one, in 0.47 s instead of 2.28 s.

## Decision

### Faces side by side

- `FaceComposer.compose` is no longer `synchronized`.
- `FaceCache.of` composes on a pool of daemon platform threads, one fewer than the cores (7 on the owner's 8), a notch under normal priority so the UI and the renderer come first.

### Waiting for faces and keeping portraits

- `CardFaces.load(keys)`: done once every face of `keys` is made or cannot be. A face asked for twice is made once (one future per face being made).
- `CardFaces.loadPortrait(card, marks)`: a portrait made ahead.
- `FaceCache` keeps the futures of the latest `PORTRAITS` (128) portraits, by card, numbers and overlay. A portrait made ahead or shown before comes back at once, and two screens asking for the same one share it. A failed portrait is logged and not kept.
- Both are defaults that are done at once, for `CardFaces.NONE` and the tests' faces.

### The loading screen

`app.loading`:

- **`PreloadPlan.forMenu(home, …)`**: what the main menu and its first match show.
  - **Faces**, the soonest needed first: the number sheets; the backs of both decks' factions; the fronts of the decks Play would start (the selected deck and its opponent; on a first run, or with an unreadable profile, both starters).
  - **Portraits** with the printed numbers the menus ask for: the decks' cards, then the rest of the collection, at most 96, within the cache's keeping.
  - The simple card style needs no fronts.
- **`Preload`**: asks for everything at once, so the workers make it side by side. It counts each part done (a failure counts) and never fails as a whole.
- **`LoadingScreen`** shows the title, a gold arc turning round a faint track, a bar filling and "Preparing the cards 63 / 86" ("Готовим карты"), all painted every frame from the clock and the count. Then the main menu.
  - An empty plan goes straight to the menu.
  - A preload past `PRELOAD_LIMIT` (20 s) is left to go on behind the menu.
- **`TavernApp.root`** puts it before the main menu when the art is there and the stored style is artwork. `--autoplay` and `--lab` skip it, as they skip the menu. The log says what is preloaded and how long it took.

### Measured

On the owner's machine (8 cores, the real dump, a first run): 46 faces and 40 portraits made in 1.6 s behind the loading screen. One worker would have taken about 5 s, card by card, as each came on screen. Matches with other decks (free play) and the menus' other pages make their cards about 5× faster than before.

### Left for later

- **A disk cache of the art scaled down.** The decode of the full-size art is the largest part left, about 40% of a face.
- Loading the frame atlas off the UI thread. It is decoded when the window's root is built, before the loading screen shows.

## Consequences

- `FaceCacheTest`:
  - a load is done once its faces are made or cannot be, and a face asked twice is made once;
  - a portrait made ahead is handed over without composing it again;
  - other numbers and the overlay are portraits of their own.
- `PreloadPlanTest`:
  - the sheets, then the backs, then each deck's cards once;
  - the collection's portraits after the decks', capped;
  - no fronts in the simple style;
  - on the real card data, both starters on a first run, then the player's deck, its opponent and the collection.
- `PreloadTest`: everything is asked at once and counted, a failure counts, and an empty plan is done at once.
- `LoadingScreenTest`, offscreen:
  - the menu shows once all is made, and is made once;
  - nothing to make goes straight to the menu;
  - past the limit the menu shows anyway.
- A capture of the real game shows the loading screen part way, then the menu.
