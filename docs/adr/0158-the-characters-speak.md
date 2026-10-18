# ADR 0158 — The Characters speak

Status: Accepted (2026-10-10). The owner asked: "Create a text that they are telling the player in different situation, depending their character and game situation. Put it near avatar." Amended by [ADR 0162](0162-a-character-in-every-match-talking-throughout.md).

## Context

Since ADR 0136 the Character across the table shows its avatar, name and title in the match's top right corner (larger since ADR 0157). It said nothing. The roster (ADR 0099, ADR 0116) gives each of the 56 Characters a name, a title, a Tier, a deck, Values and Flaws, but no words.

## Decision

1. **A book of lines** (`app/character/banter/banter.json`, read by `BanterBook`). I wrote the content myself, as for the other content decisions.
   - Each Character speaks in one of seven voices, chosen from its title and Flaws: `soldier` (10, e.g. Zyvik, Jorulf, Thirteen), `noble` (10, e.g. Count Tybalt, Velerad, Matilda Vermentino), `scholar` (9, e.g. Shakeslock, Raymond Maarloeve), `rogue` (8, e.g. Bernard Tulle, Filibert Fourfingers), `folk` (7, e.g. Jonas, Simun Brambling), `mystic` (9, e.g. Abigail, Hjort, Vetala) and `brute` (3: Dodger, Wham-a-Wham, Niellen).
   - Each voice has three lines for each of ten `Situation`s, in English and Russian (420 lines).
   - Each Character has a greeting of its own in both languages, written from its title and Flaws (Zyvik: "Kaedwen doesn't lose. Not on my watch."; Simun Brambling: "P-please be gentle.").
   - The Russian lines never use the past tense of the speaker or of the player. That tense marks gender, and a voice mixes men and women while the player's gender is unknown. A Character's own greeting may use it, since its gender is known.
2. **Situations** (`SpeechCue`, a pure function of a change's events and its tables, seen from the Character's seat), in this order:
   - the match won or lost;
   - the round won or lost (a draw says nothing);
   - the player's pass (not one forced by an empty hand), or its own;
   - a move that swings the difference of the round's scores by 9 or more (`STRONG_PLAY`, or `PLAYER_STRONG_PLAY` for the player's move);
   - falling 15 or more points behind, said once as it happens.
   The greeting is the tenth situation. It comes when the match reaches its first turn: during the mulligan the picker would cover it.
3. **How often** (`Banter`, one per match):
   - The greeting and the ends of rounds and of the match are always spoken.
   - The rest only now and then (a pass by the player 90%, its own 70%, a strong play 50%, the player's 60%, falling behind 70%), and never within 6 seconds of the last line's end.
   - A line stays for 5 seconds. It is never the one said last for the same situation.
   - The choices are drawn from a generator seeded by the match's hash, so a replayed match says the same.
4. **Where**: a bubble left of the avatar, its point towards it (`MatchHud.speech`, `#match-speech`), in italics a little larger than the HUD's text (21, 19 and 16 px by the window's width).
   - With the art set, the bubble is the kit's tooltip mirrored so that its point is on the right. That is the manifest’s `speech` entry with mirrored slice insets.
   - Without the art set, a leather bubble.
   - It lets the pointer through, and is not drawn while a panel covers the board.

## Consequences

- Offscreen GPU pictures at 1920 × 1080 and 1280 × 720: Zyvik's greeting stands beside his avatar after the mulligan, over the far deck for its five seconds.
- Tests: `BanterBookTest` (every Character of the roster has a voice and a greeting in both languages, every voice three different short lines per situation and language; an unknown Character speaks folk), `BanterTest` (its own greeting first; the ends always; the rest after the quiet and by chance; never the same line twice in a row), `SpeechCueTest` (the ends first, a draw silent; the passes; the 9-point swing both ways; falling behind once), `MatchScreenTest.theCharacterGreetsOnceTheMulliganIsOverAndItsLineGoesAfterAWhile` (not over the picker; its own greeting beside the avatar after Done; gone after 5 s), `UiKitTest` (88 sprites).
