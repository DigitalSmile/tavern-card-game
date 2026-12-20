# ADR 0003 — Card data import and the runtime card pool

Status: Accepted (M0, 2026-10-03). Decisions 1 and 4 amended by [ADR 0017](0017-card-data-from-the-dump-at-runtime.md): the game builds the pool from `data.json` at runtime; card-import is a report and nothing reads `cards.json`.

## Context

Plan section 5: `card-import` reads the dump, keeps the five factions and Neutral, drops Syndicate and coin-dependent cards, and produces card definitions and English and Russian strings. Each `CardDef` has an `implemented` flag that gates decks, rewards and the builder. Analysis of the 14.4.0 dump:

- 1,381 cards: 190 Syndicate, 1,191 in scope (including 121 `NonOwnable` tokens).
- Keyword markup `<span class="keyword deploy">` is inconsistently cased (`Deploy`/`deploy`, `Spring`/`spring`).
- The coin mechanics (`coin`, `tribute`, `profit`, `bounty`, `fee`, `gang`, `intimidate`, `insanity`, `hoard`, `vice`) occur **only** on Syndicate cards, and no in-scope card mentions coins.
- **No card has empty ability text**, so there are no vanilla cards in the standalone game's pool.

## Decision

1. `tavern-tools card-import` writes three things to `dump/card-data/` (git-ignored, because it contains CD PROJEKT RED text):
   - `cards.json` (schema 1): stats, enums in the rules spelling (`NORTHERN_REALMS`, `LEADER_ABILITY`, …), categories, lower-cased keywords, art and audio ids, premium flag, set, token flag, `hasAbility`, related ids, plus the excluded ids with their reasons;
   - `strings/{locale}.json`: name, category, ability text and HTML, keyword HTML, and flavor per card;
   - `keywords.json`: cards per keyword, overall and per faction. This is the histogram the plan uses to size the scripting work.
2. **Exclusion rules:** Syndicate as main or secondary faction, Syndicate-only keywords, and ability text mentioning coins. The last two are a safety net for future dumps.
3. **Premium flags** come from a grabber run (`--grabbed <dir>`, reads `index.json`), because the dump has no premium information.
4. **The coverage gate is decided at runtime, not at import.** `:cards` loads `cards.json` into a `CardPool` (implementing the rules' `CardCatalog` lookup). A card is `implemented` when `AbilityScripts.covers(id)` is true (M2 registers scripts), or when it is a unit without ability text. Tokens are never collectible.
5. `CoverageReport` lists implemented and total cards per faction, and the keywords that block the most unimplemented cards (the plan's "remaining cards by missing primitive").

## Consequences

- Until M2 registers scripts, no real card is playable. M1 matches use the synthetic vanilla decks in `:sim` (`DemoDecks`).
- Top blocking keywords in 14.4.0: `deploy` 540, `order` 334, `spawn` 225, `melee` 128, `ranged` 115, `doomed` 103, `zeal` 100, `summon` 70. M2 should start with Deploy/Order damage and boost primitives.
- The dump is 14.4.0, while the site shows 14.9.0. The grabber's `cards/*.json` carry the 14.9.0 attributes. **Decided 2026-10-03 (owner):** the game uses the dump's 14.4.0 stats and texts (plan section 1: "values as in the dump"); the 14.9.0 attributes stay reference only. Scripts and their reference definitions follow 14.4.0 as well.
