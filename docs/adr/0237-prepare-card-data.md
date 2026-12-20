# ADR 0237 — Prepare local card data from gwent.one

Status: Accepted (2026-12-20). Amends [ADR 0017](0017-card-data-from-the-dump-at-runtime.md).

## Decision

Run `./gradlew prepareCardData` explicitly to set up a checkout. The task uses the same `TAVERN_DATA` path as the game, defaulting to the ignored `data.json` at the repository root. It checks an existing file without downloading or replacing it. Gradle's offline mode requires an existing file. Builds, tests and game launches never fetch card data.

Use the [gwent.one API](https://api.gwent.one/) with the [project's 14.4.0 balance](../findings.md). The full multilingual request returned HTTP 500 and 502 during testing. Fetch the game's two languages separately and join the flat rows by card ID. Check the response version, language, matching IDs and attributes, then build the runtime pool and verify every scripted card has English and Russian names. Write the validated JSON atomically. The runtime still applies the faction filter.

The task downloads only card data. The [optional asset grabber](../tools/grabber.md) still requires an explicit origin. The README shows gameplay with optional artwork from the owner's showcase. The art pack and downloaded data stay outside Git.

## Verification

Compare the generated dump with the original multilingual file by card ID. All 1,381 cards matched on IDs, attributes and both languages. The game loaded 1,191 cards after filtering. The generated file has a different byte digest, so keep the same file throughout a calibration run.
