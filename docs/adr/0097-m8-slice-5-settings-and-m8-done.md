# ADR 0097 — M8 slice 5: the Settings screen, and M8 done

Status: Accepted (M8, 2026-10-07). Slice 5, the last of the plan in ADR 0093.

## Context

Game-flow 7.2 and design system 10 give Settings three groups:

- **Audio:** master, music, effects and voice volume; mute when the window loses focus.
- **Video:** display mode, resolution, v-sync or frame cap, render scale, anti-aliasing, board and card detail, card faces, premium playback.
- **Gameplay:** language, difficulty, animation speed, AI think-time cap, confirm before pass, automatic end of turn, tooltip detail, show the opponent's deck after a match, Dossier reset.

The plan's M8 line asks for "Gameplay and Video groups, Audio as levels without output". Until the Record exists (M9), settings live in the user's Java preferences (`PreferencesStore`, ADR 0048). Today they hold the language, the card faces and the premium policy. The animation speed (`--speed`), the quality tier (`--quality`, `--msaa`) and windowed or fullscreen (`--windowed`, F11) existed only as command-line options or keys.

## Decision

### What the page offers

Only what works today, so that no control does nothing in silence:

| Group | Setting | Takes effect |
|---|---|---|
| Gameplay | Language: English, Русский | at once (as before) |
| Gameplay | Animation speed: 1×, 1.5×, 2× (`AnimationSpeed`) | from the next match (the motion tokens' speed) |
| Video | Display: Fullscreen, Window (`DisplayMode`) | at once; F11 still toggles, and the stored mode follows it |
| Video | Board and card detail: Low, Medium, High (the render `Tier`) | from the next match, and the premium decoder pool at the next start |
| Video | Cards: Simple, Artwork; Animated cards: Off, In focus, All | as in the match's menu |
| Audio | Master, Music, Effects, Voice, 0–100 in steps of 10 (`AudioLevels`); Mute when the window is in the background | kept only. The page says the game has no sound yet |

The rest of game-flow's list waits for what gives it meaning. Difficulty and the AI think-time cap come with the search (M10), the Dossier reset with the Record (M9), and the opponent's deck after a match, tooltip detail, confirm before pass and automatic end of turn with the later screens. Resolution, v-sync, render scale and a separate anti-aliasing switch also wait: the quality tier sets the samples, and `--msaa` still overrides them.

The page is `app.settings.SettingsView`: the three groups side by side, on a wider panel (`home-panel-wide`), with "Speed and detail apply from the next match." under them. It is its own class because `FlowScreen` also imports the AI's `Tier`, which would clash with the render `Tier`. The choice rows wrap, and the page fits 1280 × 720 in both languages.

### The model

- `Settings(language, cards, premium, speed, display, quality, audio)`, with `with…` for each. `DEFAULT` is English, Artwork, In focus, 1×, Fullscreen, Medium, and the default volumes (80, music 60, muted in the background).
- `PreferencesStore` keeps every value under its own key (`speed`, `display`, `quality`, `volume-master`, …, `mute-unfocused`) through one `read` helper. A value that no longer parses falls back to its default, as before.

### Command line over settings

`GameOptions` now holds what the command line says, if it says anything: `speed` is an `OptionalDouble`, `quality` an `Optional<Quality>`, and `samples` an `OptionalInt`. `speed(settings)` and `quality(settings)` resolve them over the stored values. `--windowed` and Goldberry's sized launcher options still force a window of the game's size, whatever the stored mode, so captures are unchanged. `TavernApp` reads the quality and speed through them for the match screen, the premium videos and the VFX lab. It applies the stored display mode at start, and `FlowScreen` gets a `display` callback that switches the window at once.

### Not here

The pause menu keeps its own short list (language, card faces, premium), which a match can change while it is on. Game-flow's "Settings" entry in the pause menu, opening this page over the match, comes when the Record holds settings (M9).

## M8 is done

ADR 0086 set M8's exit criterion:

1. **"`:sim` batches run through `MatchHost` and replay to the same hashes."** Every batch match runs on a `MatchHost` with invariants as its audit and the Views following every card, and its replay is written, parsed and re-run to the live hash (ADR 0093). The same summary as before the host (3,000 lookahead vs. random, seed 2026), and all 21 deck sets with a View-played Seat.
2. **"A match in the game sees only its Seat's View (a test proves that no View leaks the other hand or deck order)."** `ViewLeakTest` shows a Seat's and a spectator's Views, facts and snapshots, are identical whatever the other Seat hides (ADR 0093, ADR 0094). `ViewsOnlyTest` shows no class of the app names the rules' state, and `MatchSessionTest` shows the human's snapshot never knows the AI's hand.

The milestone's line is done too: `:host` (ADR 0093), the match screen on its View (ADR 0094), replay format 2 and Concede in the pause menu (ADR 0095), the flow and the main menu with free play under New game (ADR 0096), and the Settings screen. One item moves: **Save and exit** belongs with M9's saves ("an unfinished match is saved as seed + decks + Intents, resumed by replay and shown under Load"). The plan's M9 line now names it.

## Checks

- `SettingValuesTest`: speeds and display modes read back from their words, speed labels, volumes stepping and clamped, a missing or out-of-range bus refused.
- `SettingsStoreTest`: every setting kept between runs; bad values for every new key fall back.
- `GameOptionsTest`: nothing given means the stored speed and tier; `--speed`, `--quality` and `--msaa` win over them.
- `FlowScreenTest`: Settings keeps a display change and applies it at once (only display changes move the window), and keeps the tier, speed, a volume and the mute; the language applies at once.
- The page was looked at offscreen at 1600 × 900 and 1280 × 720, in English and Russian. A real `--autoplay` run starts and plays with the stored settings untouched.

## Consequences

- Next is **M9**: Characters and the Classic Random game, the Record (which takes over the settings), and saves with Save and exit.
