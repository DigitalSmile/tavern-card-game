# ADR 0236 — Tavern Card Game and Apache-2.0

Status: Accepted (2026-12-06). Amends [ADR 0235](0235-source-only-checkout.md).

## Decision

- Use Tavern Card Game for the desktop product and `tavern` for the Java package, Gradle convention plugins, configuration properties and environment keys. The launchers are `tavern-card-game`, `tavern-host` and `tavern-tools`.
- License the original source under Apache-2.0 and ship the license with application distributions and the calibration bundle. Preserve the separate SIL Open Font License for the bundled Spectral fonts and the CD PROJEKT RED fan-work notice in the README.
- Use an explicitly configured origin and artwork path for the optional asset grabber. The core game still reads local card data and optional local art.
- Emit `tavern-replay` for new replays and accept existing replay files and saves. Multiplayer peers use protocol 10 with renamed replay messages. The save schemas and replay contents retain their existing fields.

## Migration

- Set `TAVERN_PROFILE` or `-Dtavern.profile` to the existing `profile.json` to keep the previous profile directory and its saves. The new defaults use a Tavern directory in the platform’s application data location.
- Build a fresh calibration bundle for the next measurement. A Java package rename changes the bytecode fingerprints that the deck benchmark cache records.

## Verification

- The Java 25 build passes, including renderer goldens and the headless multiplayer scenario. The replay reader was also checked against original version 1 and 2 replays.
- The source and documentation scan checks filenames and contents, including UTF-16 strings in binary resources. The rename regenerated the shader manifest with identical compiled shaders.
