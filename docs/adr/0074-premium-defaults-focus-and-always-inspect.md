# ADR 0074 — Premium defaults: the cards in focus play, and a card shown whole always plays

Status: Accepted (M6, 2026-10-07). The owner's request after ADR 0073: "Make it play only on focus by default" and "Play always when open card". Amends ADR 0072 (the default policy) and ADR 0073 (the inspect view under the Off policy).

## Context

ADR 0072 made `ALL` the default policy, so up to 12 cards moved on the table at once. ADR 0073 played the inspect stream unless the policy was `OFF`. The owner wants a calmer table by default, and wants the card shown whole to move every time.

## Decision

1. `Settings.DEFAULT.premium` is `FOCUSED`: the hovered card and the cards an effect plays on, each for 4 s after (ADR 0072). The two-argument `Settings` constructor and the `PremiumVideos` the app makes start from it too. A value already stored in the user's preferences stays. The menu or `--premium=` change it.
2. `PremiumVideos.inspect` plays the card's inspect stream whatever the policy, `OFF` included. Setting the policy no longer stops it. The policy is now only about the table.

## Consequences

- Tests: `PremiumVideosTest.aCardShownWholeAsksForItsStreamWhateverThePolicy`. `MatchScreenTest` now checks that the policy is in focus by default, and that All is picked and kept.
- On Low nothing changes: `ALL` was already held back to `FOCUSED` there.
