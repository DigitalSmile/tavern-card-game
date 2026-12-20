# ADR 0162 — A Character in every match, talking throughout

Status: Accepted (2026-10-10). Amends [ADR 0158](0158-the-characters-speak.md), [ADR 0160](0160-the-huds-blocks-on-the-kits-plates.md) and [ADR 0136](0136-expansion-slice-5c-the-characters-avatars.md). The owner said:
- "The character text should be centered in panel";
- "I cannot see any text from character while playing. It should constantly say something";
- "Make the same behaviour with character avatar to every game mode";
- and the log showed `dropping "text-align": right is not a valid value`.

## Context

Only the Classic Random game (and an autoplay with `--character`) seats a Character. Free play against one of its Tiers, and the plain autoplay, had no avatar and no lines, so a player there saw none of ADR 0158. Where a Character sat, it spoke only at the ends of rounds and the match, and now and then (50–90%) about passes and big swings, never within 6 s of a line's end. In a whole round that was a handful of lines.

## Decision

1. **Every match has a Character across the table** (`app.character.StandIn`). A plain AI (`Opponent.OfTier`) gets a stand-in: one of the roster's Characters of the opponent deck's faction (any Character when no one plays it), picked by the match's seed. It brings its avatar, name plate and voice. The AI still plays as its Tier: the stand-in is only its face. `TavernApp.newMatch` seats it.
2. **It talks throughout** (`Banter`):
   - Three new situations, with three lines per voice and language each (546 lines in all): `PLAYED`, its own ordinary move; `PLAYER_PLAYED`, the player's; and `IDLE`, the player thinking over a turn for 14 s (`Banter.IDLE_AFTER`, once per position).
   - `SpeechCue` names every move now: the ordinary ones after the passes, swings and falling behind.
   - Passes, swings and falling behind are always spoken about, ordinary moves three times in four.
   - A line shows for 6 s. The next may come 3.5 s after a line's start (`Banter.GAP`) and takes the place of the one shown, so a line is on screen most of the time while the match moves.
   - The Russian lines keep to the rule of ADR 0158; one mystic line that slipped into a feminine past tense was rewritten.
3. **Centred**: the bubble's words are centred in it, and the name and title on the name plate. The old `text-align: right` rule is gone. Goldberry knows `start`, `center` and `end`, so it dropped the rule with the warning.

## Consequences

- A real autoplay run at 1920 × 1080: the Nilfgaard starter's stand-in (Happen, bathhouse steward) on the centred name plate, a rogue's line centred in the bubble. No `text-align` warning in the log.
- Tests:
  - `StandInTest`: of the deck's faction, the same for the same seed, any Character for Neutral, none for an empty roster.
  - `RandomGameMatchTest`: the Tier's AI has a Nilfgaard stand-in.
  - `BanterTest`: swings always and ordinary moves only mostly; a new line within the shown one's time.
  - `SpeechCueTest`: smaller moves are ordinary ones; no move, nothing to say.
  - `BanterBookTest`: every voice has all 13 situations.
  - `MatchScreenTest.theCharacterTalksThroughTheMatch`: five turns through the screen; at least three different lines, one shown in at least 60% of the frames after the greeting.
