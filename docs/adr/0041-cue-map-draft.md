# ADR 0041 — Cue map draft: the cue catalogue, the `:audio` module and the cue map check

Status: Accepted (M0, 2026-10-05). Covers the M0 exit item "cue map drafted" (plan section 11; design system 8).

## Context

Design system 8 says: "A hand-edited cue map assigns pack files to the cue ids below; the baker validates it (every slot has at least one file, unused files are listed)." Voice files are keyed by line id and locale, and the card → lines table comes from the grab.

Inventory (2026-10-05):

- **There is no audio pack yet.** The only asset pack on disk (`~/Downloads/tavern.zip`) holds the display font alone. Effects, stingers, music and ambience have no files.
- **Voice lines are grabbed.** `dump/index.json` links each card to its lines, with en/ru files under `dump/audio/` (3,117 en and 3,044 ru files).
- The table in design system 8.2 names cue families whose members follow game vocabularies: damage flavors, statuses, row effects, factions, rarities. Some of those vocabularies already exist in `:rules`. Their lists differ a little from the design text. 6.3 has no Zeal, Immunity or Defender, and lists Bleeding and Vitality, which are counters in the rules. 6.4 lists Blood Moon (not a rules row effect) and lacks Cataclysm.

## Decision

1. **A new `:audio` module** (plan section 4) holds the cue model the game's cue player will use: `audio.cue.Bus` (music, ambience, sfx, ui, voice), `CueSlot` (id, bus, variants, loop, files), `CueMap` (read, write, `bundled()`) and `VoiceCues` (`voice.<lineId>.<locale>`). It depends on `:json` only, not on the rules. The cue ids are strings that the presenter will produce.
2. **The cue map is data in the game's resources.** It lives at `audio/src/main/resources/io/github/digitalsmile/tavern/audio/cue/cue-map.json`, schema 1. It has every cue with its bus, the variant count the design asks for, `loop` for beds, music and ambience, and `files` relative to the audio pack root, which are empty in the draft. Voice cues are not listed: `voice.locales` names the locales, and the lines come from the card → lines table. The file was generated once from the catalogue and is hand-edited from now on.
3. **The catalogue is expanded from the rules' enums** (`tools.cues.catalog.CueCatalog`), so a new status, row effect or faction shows up as a cue the map lacks. The reconciliation with the design text:
   - `hit.<flavor>` over the ten flavors of 6.1. Physical splits into steel, arrow and siege, and nature is kept (8.2 lists eight).
   - `status.<status>` over all of `Status` (Zeal, Immunity and Defender included) plus Bleeding and Vitality.
   - `row.<effect>.start` and `.loop` over `RowEffect` (Cataclysm in, Blood Moon out until the rules have it).
   - `leader.<faction>`, `music.<faction>` and `amb.<faction>` over the five factions with leaders, boards and battle themes (not Neutral).
   - `reward.<rarity>` over `Rarity`.
   - The UI ticks with "1–2" variants: `ui.click`, `deck.add` and `deck.remove` get 2, the rest 1.

   Draft total: **85 cues**: 73 SFX and UI, 7 music, 5 ambience. The design's other counts are taken as written.
4. **`tavern-tools cues`** (`tools.cues`) checks a cue map (the bundled one by default) against the catalogue and an audio pack directory (`--pack`, default `dump/audio-pack`, git-ignored).
   - **Errors** (exit status 1): cues the game plays that the map lacks, map cues the game never plays, the wrong bus, files the map names that the pack lacks.
   - **The state of the draft** (not errors): cues without files, cues with fewer files than variants, audio files in the pack no cue uses (`ogg`, `opus`, `wav`, `flac`, `mp3`).
   - **Voice coverage:** from the grab index it reports cards without a line, distinct lines (shared lines counted once), and files present or missing per locale. With `--data` (or `$TAVERN_DATA`) the count covers the collectible pool only.
5. **Tests pin map and catalogue together.** `CueCatalogTest` fails when the bundled map's ids, order or buses differ from the catalogue, or when `loop` is set on anything but `.loop` beds, music and ambience.

## Rejected

- **Cue ids as Java constants in `:audio`.** That would couple `:audio` to the rules' enums, or freeze the expansions by hand. The map stays data, the catalogue is the tools' check, and a test keeps the two in step.
- **Listing voice cues in the map.** 1,386 lines per locale for the collectible pool, all derivable from the grab. Hand-editing them would only add drift.
- **Mapping placeholder files now** (free sound libraries, or sounds from the card database). The design says the effects come from "the own audio pack". Placeholders would hide which slots really have audio. The check lists every unmapped slot instead.
- **Treating unmapped slots as errors.** A draft has no files, so the check must pass on it. "Every slot has a file" becomes the M5 exit (design system 12: "each cue slot in section 8 mapped to pack files and level-matched; unmapped slots listed by the baker").

## Consequences

- Run on the grab (2026-10-05, `--data data.json`):
  - The map: 85 cues, 0 with files, no errors, no pack found.
  - Voice: 579 collectible cards, 1,386 distinct lines. en has 1,383 files (3 missing), ru 1,348 (38 missing).
  - 222 collectible cards have no voice line on the card database. Over the pool that is 187 units, 160 specials, 55 artifacts, 35 leader abilities and 10 stratagems. Those cards deploy silently, or with a class cue once the cue player falls back. That decision belongs to M3/M5.
- The cue player (M3, core card sounds) reads `CueMap.bundled()`. The pack location and the format of the shipped audio (PCM bake for short effects, streamed music and voice, design system 8.1) are decided with the player.
- Tests: `BusTest`, `CueSlotTest`, `VoiceCuesTest`, `CueMapTest` (bundled map, round trip, duplicates, voice entries, schema, defaults), `CueCatalogTest`, `CueCheckTest` (every finding kind, a draft without a pack), `VoiceCoverageTest` (shared lines, scope, files per locale), `CuesConfigTest`, `CuesRunTest` (exit status, summary), `ToolsMainTest`.
