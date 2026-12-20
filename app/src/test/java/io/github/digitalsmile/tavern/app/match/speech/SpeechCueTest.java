package io.github.digitalsmile.tavern.app.match.speech;

import io.github.digitalsmile.tavern.app.character.banter.Situation;
import io.github.digitalsmile.tavern.app.match.view.CardView;
import io.github.digitalsmile.tavern.app.match.view.MatchProjection;
import io.github.digitalsmile.tavern.app.match.view.Scoreboard;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.CardPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.MatchEnded;
import io.github.digitalsmile.tavern.rules.event.Event.Passed;
import io.github.digitalsmile.tavern.rules.event.Event.RoundEnded;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.state.Outcome;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// What a change gives the Character across the table to speak about (ADR 0158), from its seat
/// (the player's seat is 0, the Character's 1).
class SpeechCueTest {

    private static final int PLAYER = 0;
    private static final int CHARACTER = 1;

    /// A table with the player's and the Character's row units of these powers.
    private static MatchProjection.Table table(List<Integer> players, List<Integer> characters) {
        var views = new LinkedHashMap<Integer, CardView>();
        int id = 0;
        for (int power : players) {
            views.put(id, unit(id++, PLAYER, power));
        }
        for (int power : characters) {
            views.put(id, unit(id++, CHARACTER, power));
        }
        views.put(id, new CardView(id, CHARACTER, Zone.HAND, Optional.empty()));
        return new MatchProjection.Table(List.of(), views, Scoreboard.EMPTY);
    }

    private static CardView unit(int id, int side, int power) {
        return new CardView(id, side, Zone.MELEE, Optional.of(new CardView.Known("Card", TestCards.unit(10 + id, power),
                power, 0, List.of(), "")));
    }

    private static Optional<Situation> cue(MatchProjection.Table before, MatchProjection.Table after, Event... events) {
        return SpeechCue.of(before, after, List.of(events), PLAYER);
    }

    private static final MatchProjection.Table EVEN = table(List.of(5), List.of(5));

    @Test
    void theEndsOfTheMatchAndTheRoundComeFirst() {
        assertEquals(Optional.of(Situation.MATCH_WON), cue(EVEN, EVEN,
                new RoundEnded(3, 10, 20, Outcome.PLAYER_1_WINS, 1, 2), new MatchEnded(Outcome.PLAYER_1_WINS, 1, 2)));
        assertEquals(Optional.of(Situation.MATCH_LOST), cue(EVEN, EVEN, new MatchEnded(Outcome.PLAYER_0_WINS, 2, 0)));
        assertEquals(Optional.of(Situation.ROUND_WON), cue(EVEN, EVEN, new Passed(PLAYER, false),
                new RoundEnded(1, 10, 20, Outcome.PLAYER_1_WINS, 0, 1)));
        assertEquals(Optional.of(Situation.ROUND_LOST), cue(EVEN, EVEN,
                new RoundEnded(1, 30, 20, Outcome.PLAYER_0_WINS, 1, 0)));
        assertEquals(Optional.empty(), cue(EVEN, EVEN, new RoundEnded(1, 20, 20, Outcome.DRAW, 1, 1)),
                "a drawn round says nothing");
    }

    @Test
    void aPassIsTheCharactersOwnOrThePlayersChoice() {
        assertEquals(Optional.of(Situation.PLAYER_PASSED), cue(EVEN, EVEN, new Passed(PLAYER, false)));
        assertEquals(Optional.empty(), cue(EVEN, EVEN, new Passed(PLAYER, true)), "an empty hand's pass is no choice");
        assertEquals(Optional.of(Situation.PASSED), cue(EVEN, EVEN, new Passed(CHARACTER, false)));
    }

    @Test
    void aMoveThatSwingsTheScoresIsAStrongPlay() {
        var played = new CardPlayed(CHARACTER, 9, 19, Row.MELEE, 0);
        assertEquals(Optional.of(Situation.STRONG_PLAY), cue(EVEN, table(List.of(5), List.of(5, SpeechCue.SWING)), played));
        assertEquals(Optional.of(Situation.PLAYED), cue(EVEN, table(List.of(5), List.of(5, SpeechCue.SWING - 1)), played),
                "a smaller move is an ordinary one (ADR 0162)");
        var theirs = new CardPlayed(PLAYER, 9, 19, Row.MELEE, 0);
        assertEquals(Optional.of(Situation.PLAYER_STRONG_PLAY), cue(EVEN, table(List.of(5, 4), List.of(0)), theirs),
                "four points up and five of the Character's gone");
    }

    @Test
    void fallingFarBehindIsSaidOnceAsItHappens() {
        var played = new CardPlayed(PLAYER, 9, 19, Row.MELEE, 0);
        var behind = table(List.of(5, SpeechCue.BEHIND), List.of(5));
        assertEquals(Optional.of(Situation.FALLING_BEHIND), cue(table(List.of(5, 8), List.of(5)), behind, played),
                "a seven-point move, not a strong play, that leaves it fifteen behind");
        var further = table(List.of(5, SpeechCue.BEHIND + 2), List.of(5));
        assertEquals(Optional.of(Situation.PLAYER_PLAYED), cue(behind, further, played),
                "already behind: an ordinary move");
        assertEquals(Optional.empty(), cue(behind, behind), "no move, nothing to say");
    }
}
