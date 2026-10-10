# ADR 0177 — Custom Cups on the setup page

Status: Accepted (2026-10-10). The second of M11's follow-ups ([ADR 0170](0170-m11-slice-5-load-and-m11-done.md)). It uses the Cup rules of [ADR 0167](0167-m11-slice-2-cups-and-the-tournament-controller.md) and extends the setup page of [ADR 0169](0169-m11-slice-4-the-tournaments-pages.md). ADR 0174–0176 are taken by the calibration work going on beside this one.

## Context

Game-flow 7.3, setup step 2:

> Custom: field of 4, 8 or 16; opponents hand-picked, filled by Tier range and faction, or random; Bracket knockout or league (league up to 8); Series Bo1, Bo3 or Bo5 Conquest with Lineup size and Bans to match.

Game-flow 9, scenario 3, plays a custom Cup with Lineups of two. ADR 0167 built the rules: `CupRules` with `FieldRule.HandPicked`, `ByTier` and `Anyone`, knockout and league, and any `SeriesFormat`. Until now the setup page offered only the three presets.

## Decision

1. **`tournament.cup.CustomCup`** is the custom Cup as the page edits it. It is a value whose changes keep it valid. It holds:
   - the field;
   - the opponents' kind (`BY_TIER`, `ANYONE`, `HAND_PICKED`);
   - the Tier range and the faction (empty for any);
   - the Characters picked;
   - the bracket, the Series' length and the Bans.

   **The Lineup follows from the Series.** A best of `n` needs `(n + 1) / 2` decks left after the Bans, so the Lineup is that number plus the Bans. The player picks the length and the Bans, never the Lineup itself. A Lineup holds at most five decks (one per released faction), so the Bans go from 0 up to `5 - (n + 1) / 2`. A shorter Series cuts the Bans to what it allows.

   **The Tier range stays in order.** Raising the bottom above the top lifts the top with it, and lowering the top lowers the bottom.

   **Picking:**
   - `toggle` picks a Character, or lets them go.
   - Nothing is picked once the field is full.
   - A smaller field drops the last ones picked.
   - The picks, the Tier range and the faction are kept while another kind of opponents is chosen.

   **Validity:**
   - `ready(roster)`: a hand-picked field is full, or enough Characters fit the rule (`Field.candidates`, taken out of `Field.draw`).
   - `rules()` builds `CupRules`.

   **The default** is a league of four T1–T2 Characters, best of one. It is the smallest Cup and is none of the presets.
2. **`TournamentSetup`** holds a preset, or nothing when the Cup is custom, plus the custom Cup. It gains `customise`, `edit`, `format`, `ready` and `customised`. The custom Cup is kept while a preset is chosen, so going back to Custom finds it as it was. The Lineup's places follow the format of the Cup chosen.
3. **The page** (`app.tournament.CustomCupView`) adds "Custom" after the presets. When it is chosen, these rows show:
   - Entrants: 4, 8, 16;
   - Bracket: knockout, league;
   - Series: best of 1, 3, 5;
   - Bans each;
   - Opponents: by Tier, anyone, hand-picked.

   **By Tier** shows "From … to …" over the Tiers some Character has (T5 waits for the grand master), and the faction: any, or one of the five.

   **Hand-picked** shows "Picked n of m" and every Character as a button ("Zyvik · T1"), in the roster's order. The buttons wrap and the list scrolls (`.home-picks`). A Character can no longer be picked once the field is full.

   **What does not fit cannot be pressed:** a league of 16, or 16 in a league. "Only n Characters fit; the Cup needs m." shows when the roster cannot fill the field. Enter is disabled until the Cup is ready.
4. **The rules line** says who fills the field: "T1–T2", "T1–T2 of Skellige", "any Tier" or "hand-picked". The Run hub's line uses the same wording.
5. **Naming.** A custom Cup is named "Tournament" on the hub, the Cup result page and the Records tab, as before. A custom Cup with exactly a preset's rules is that preset: `CupPreset.of(rules)` names it, and the Record keeps it by the preset's word. That is fair, since it is the same Cup.

## Consequences

- Every custom Cup game-flow names can be set up, entered and played. A Run may mix presets and custom Cups.
- Scenario 3's custom Cup with Lineups of two can be set up: a best of three with no Ban, or a best of one with one Ban.
- Tests:
  - `CustomCupTest`: the default, the Lineup from the Series, a league of at most eight, the Tier range in order, a field the roster cannot fill, picking up to the field and letting go;
  - `TournamentSetupTest`;
  - `TournamentFlowTest.aCustomCupIsSetUpOnThePageAndEntered`: the page from Custom to the hub, a hand-picked Cup entered against the three picked;
  - `TextsTest`: two lines that read the same in Russian.
- Next of M11's follow-ups: the Dossier's results per deck, and the Characters' Series as watchable replays.
