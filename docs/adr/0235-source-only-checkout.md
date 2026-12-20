# ADR 0235 — Source-only checkout and local art packs

Status: Accepted (2026-12-06). Amends [ADR 0117](0117-expansion-slice-5a-the-boards-art-on-the-table.md). Updated by [ADR 0236](0236-tavern-card-game-and-apache-2.md).

## Decision

- Remove the bundled artwork and its private catalog from repository history. Keep art packs, downloaded media, and the card dump in ignored local paths.
- Load optional art through the documented local pack directories. Without a pack, the renderer uses the procedural board and the application uses its default UI and card faces.
- Package the upstream Spectral and Spectral SC fonts with their SIL Open Font License. Keep synthetic GPU reference images and media fixtures for automated tests.
- Tag the M12 exit scenarios as card-data tests. They read the external dump through their fixture, so the data-free test run excludes them.

## Verification

- Scan the rewritten commits and their objects for the old artwork paths, LFS pointers, catalog identifiers, and original artwork blobs.
- Build in a checkout with no local art pack, and exercise the separate `-Ptavern.withoutData` test path. Check that the app JAR contains its five font files and license without bundled images, models, or videos.
