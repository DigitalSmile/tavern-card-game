# ADR 0172 — The grabber skips Syndicate and coin cards

Status: Accepted (2026-10-10). Changes the card selection of [ADR 0002](0002-asset-grabber.md); uses the exclusion rules of [ADR 0003](0003-card-data-import.md).

## Context

The game has no Syndicate cards. `ExclusionRules` drops them, and every card that depends on coins, when the card pool is built from the dump: 190 of the 14.4.0 dump's 1,381 cards. The frame atlases leave Syndicate out too (ADR 0040).

The grabber (`tavern-tools grab`) still selected every card of the dump unless `--factions` was given. A default run downloaded the Syndicate cards' art, premium videos, voice lines and pages, and the `syndicate` card back. Nothing reads those files. That is about 14% of the cards' downloads wasted, and extra requests to the card database.

## Decision

1. **`Grabber.select` keeps only the cards card-import keeps.** It applies `ExclusionRules.reason` (faction, secondary faction, Syndicate-only keywords, text about coins), the same rules as `CardPool`, before `--cards`, `--factions` and `--limit`. Card backs follow the selected cards, so the `syndicate` back is no longer planned.
2. **`--include-excluded` brings them back.** It is a flag, off by default, for research on the full dump (for example the placeholder art ADR 0016 found on a Syndicate card). Without it, naming an excluded card with `--cards` grabs nothing.
3. **The run's first log line says so:** `…, Syndicate and coin cards skipped`.

Earlier output is left alone. Files and index entries that an earlier run wrote for excluded cards stay in `dump/`, because the index and manifest merge across runs (ADR 0002). Delete them by hand if the space matters.

## Consequences

- A default full run plans about 1,191 cards instead of 1,381, and six card backs instead of seven.
- `card-import` is unchanged. It reads the dump, not the grab output.
- Tests: `GrabberTest` (`syndicateAndCoinCardsAreSkippedByDefault`, `namingAnExcludedCardGrabsNothingWithoutTheFlag`, `includeExcludedGrabsEveryCardOfTheDump`, `missingCardBacksStayOutOfTheIndex`, and the card back tests updated for the fixture's skipped Skellige coin card) and `GrabberConfigTest` (the flag's default and parsing).
