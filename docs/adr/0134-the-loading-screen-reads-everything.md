# ADR 0134 — The loading screen reads everything ahead, without the turning arc

Status: Accepted (2026-10-09). Amends [ADR 0092](0092-cards-made-ahead-behind-a-loading-screen.md) and [ADR 0128](0128-the-loading-bar-and-a-wider-menu.md). The owner asked: "remove circle while loading. Add to loading stage all other assets".

## Decision

1. **No turning arc.** `LoadingMark` and `#loading-mark` are gone. The loading screen is the title, the kit's bar and the count, now "Loading n / m" ("Загрузка").
2. **A preload is a list of parts** (`Preload.Part`: a kind for the log and a supplier of a future). Every part starts at once and is counted when it is done or has failed. A part that throws as it starts counts as failed. `Preload.start(CardFaces, PreloadPlan)` keeps ADR 0092's faces as parts.
3. **`app.loading.GameAssets`** lists everything the menu and its first match show:
   - the cards' faces and portraits (ADR 0092), when the cards are drawn with art;
   - every menu backdrop, picture and mask (`BackdropLoader.loads()`), not only the first one the canvas asks for;
   - the table objects' pictures (`BoardArtProvider.fetchTable()`);
   - the boards of the menu's first decks: `PreloadPlan` now keeps the decks' factions, and `fetch(BoardKey)` reads each board that has art once;
   - every picture of the UI kit (`UiKit.pictures()`), read through `StyleImages.provider()` under the very address `kit.css` names (`UiKit.address`), so the stylesheet finds them decoded.

   The loaders the screens use are the ones that read ahead: `TavernApp` makes the backdrops' loader once and gives it to both the preload and the canvas, and `boards()` serves the preload and the matches.
4. **The loading screen shows whenever there is anything to read**, not only for the art style's cards. With simple cards it reads the backdrops, the boards and the kit. With no art set and simple cards there is nothing to read, and the menu shows at once.
5. Fonts are not part of it. Goldberry's font book opens each face on its UI thread when it is first drawn, and the loading screen's own title draws Spectral SC.

## Consequences

- A real run at 1600 × 900 with art: "preloading {face=46, portrait=40, backdrop=4, table=1, board=2, kit=87}", all 180 read in 1.6 s. With simple cards, 94 in 0.24 s. The capture at the 8th frame: the title, the bar at 139 / 180, over the dimmed tavern, with no arc.
- Tests:
  - `GameAssetsTest`: every kind is a part, the cards first; nothing is read before the preload starts; a board is read once, and a faction without art reads none; without art only the kit; nothing at all, no parts.
  - `PreloadTest.aPartThatFailsOrThrowsAsItStartsIsCountedDone`.
  - `BackdropLoaderTest`: every backdrop started once, each load done with its pictures.
  - `BoardArtLoaderTest.fetchingABoardOrTheTableIsDoneOnceTheirPicturesAre`.
  - `UiKitTest.thePicturesAreEachFileOnceAndTheirAddressIsTheStylesheetsOwn`.
  - `LoadingScreenTest` checks that there is no arc.
