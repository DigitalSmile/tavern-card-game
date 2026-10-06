package io.github.digitalsmile.gwent.app.match.present;

import io.github.digitalsmile.gwent.app.match.MatchFixture;
import io.github.digitalsmile.gwent.app.match.view.CardView;
import io.github.digitalsmile.gwent.app.match.view.MatchProjection;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.board.Pile;
import io.github.digitalsmile.gwent.render.card.CardLook;
import io.github.digitalsmile.gwent.render.motion.MotionTokens;
import io.github.digitalsmile.gwent.render.scene.Placement;
import io.github.digitalsmile.gwent.render.scene.SceneCard;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.CardDestroyed;
import io.github.digitalsmile.gwent.rules.event.Event.CardDrawn;
import io.github.digitalsmile.gwent.rules.event.Event.CardPlayed;
import io.github.digitalsmile.gwent.rules.event.Event.PowerChanged;
import io.github.digitalsmile.gwent.rules.event.Event.TurnStarted;
import io.github.digitalsmile.gwent.rules.event.PowerChangeCause;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PresenterTest {

    private static final MotionTokens TOKENS = MotionTokens.bundled();
    private static final double MOVE = 0.38;
    private static final CardLook LOOK = new CardLook(0x354A66, false, 1);

    @Test
    void drawsAreStaggeredAndTheNextBeatWaitsForTheLast() {
        var beats = Presenter.beats(List.of(new CardDrawn(0, 1, 11), new CardDrawn(0, 2, 12),
                new CardPlayed(0, 3, 13, Row.MELEE, 0)), 0, TOKENS);
        assertEquals(List.of(0.0, 0.07, 0.07 + MOVE), beats.stream().map(Beat::at).toList());
        assertEquals(MOVE, beats.getLast().duration(), 1e-9, "a play by the human");
    }

    @Test
    void theOpponentsPlayIsHeldLongerAndValuesHaveTheirOwnBeats() {
        var beats = Presenter.beats(List.of(new CardPlayed(1, 3, 13, Row.MELEE, 0),
                new PowerChanged(4, 5, 2, PowerChangeCause.DAMAGE), new PowerChanged(4, 2, 4, PowerChangeCause.BOOST),
                new TurnStarted(0)), 0, TOKENS);
        assertEquals(0.25 + 0.6 + MOVE, beats.get(0).duration(), 1e-9, "flip, hold, travel");
        assertEquals(0.45, beats.get(1).duration(), 1e-9, "damage");
        assertEquals(0.3, beats.get(2).duration(), 1e-9, "boost");
        assertEquals(0.4, beats.get(3).duration(), 1e-9, "turn change");
        assertEquals(beats.get(0).end(), beats.get(1).at(), 1e-9);
        assertTrue(beats.get(1).shown().contains(4));
    }

    @Test
    void theSpeedSettingShortensTheBeats() {
        var beats = Presenter.beats(List.of(new CardDrawn(0, 1, 11), new CardDrawn(0, 2, 12)), 0, TOKENS.withSpeed(2));
        assertEquals(0.035, beats.get(1).at(), 1e-9);
    }

    @Test
    void aDrawnCardEntersFromItsDeckAndADestroyedOneLeavesForItsGraveyard() {
        var state = MatchFixture.vanilla(71).state();
        int drawn = state.cards(0, Zone.HAND)[0];
        int doomed = state.cards(1, Zone.HAND)[0];
        state.moveCard(doomed, 1, Zone.GRAVEYARD);
        var before = table(Map.of(doomed, Lane.OPPONENT_MELEE));
        var after = table(Map.of(drawn, Lane.PLAYER_HAND));
        var timeline = Presenter.present(before, after, List.<Event>of(new CardDrawn(0, drawn, 11),
                new PowerChanged(doomed, 3, 0, PowerChangeCause.DAMAGE), new CardDestroyed(doomed, 1, Zone.MELEE)), state, 0, TOKENS);

        var first = timeline.keyframes().getFirst();
        assertEquals(Map.of(drawn, Pile.PLAYER_DECK), first.entrances());
        assertTrue(keys(first).contains(doomed), "the doomed card is still there at first");
        var gone = timeline.keyframes().stream().filter(k -> k.exits().containsKey(doomed)).findFirst().orElseThrow();
        assertEquals(Pile.OPPONENT_GRAVEYARD, gone.exits().get(doomed));
        assertEquals(MOVE + 0.45, gone.at(), 1e-9, "after the draw and the damage");
        assertTrue(!keys(gone).contains(doomed));
        assertEquals(List.of(drawn), keys(timeline.last()));
        assertEquals(gone.at() + 0.15 + MOVE, timeline.blocking(), 1e-9);
    }

    @Test
    void unchangedCardsAndUnexplainedChangesShowAtOnce() {
        var state = MatchFixture.vanilla(72).state();
        int stays = state.cards(0, Zone.HAND)[0];
        int moves = state.cards(0, Zone.HAND)[1];
        var before = table(Map.of(stays, Lane.PLAYER_MELEE, moves, Lane.PLAYER_HAND));
        var after = table(Map.of(stays, Lane.PLAYER_MELEE, moves, Lane.PLAYER_RANGED));
        var timeline = Presenter.present(before, after, List.of(), state, 0, TOKENS);
        assertEquals(1, timeline.keyframes().size());
        assertEquals(0, timeline.blocking());
        assertEquals(after.cards(), timeline.last().cards());
    }

    @Test
    void numbersChangeOnTheirBeat() {
        var state = MatchFixture.vanilla(73).state();
        int unit = state.cards(0, Zone.HAND)[0];
        var before = table(Map.of(unit, Lane.PLAYER_MELEE), 4);
        var after = table(Map.of(unit, Lane.PLAYER_MELEE), 7);
        var timeline = Presenter.present(before, after, List.<Event>of(new TurnStarted(0),
                new PowerChanged(unit, 4, 7, PowerChangeCause.BOOST)), state, 0, TOKENS);
        assertEquals(4, power(timeline.keyframes().getFirst(), unit));
        assertEquals(7, power(timeline.last(), unit));
        assertEquals(0.4, timeline.last().at(), 1e-9, "after the turn change");
    }

    @Test
    void aLaneTheMixWouldOverfillShowsItsNewCards() {
        var state = MatchFixture.vanilla(74).state();
        int[] hand = state.cards(0, Zone.HAND);
        var beforeLanes = new HashMap<Integer, Lane>();
        for (int i = 0; i < 10; i++) {
            beforeLanes.put(hand[i], Lane.PLAYER_HAND);
        }
        int played = hand[0];
        int drawn = state.cards(0, Zone.DECK)[0];
        var afterLanes = new HashMap<>(beforeLanes);
        afterLanes.put(played, Lane.PLAYER_MELEE);
        afterLanes.put(drawn, Lane.PLAYER_HAND);
        var timeline = Presenter.present(table(beforeLanes), table(afterLanes), List.<Event>of(new CardDrawn(0, drawn, 1),
                new CardPlayed(0, played, 2, Row.MELEE, 0)), state, 0, TOKENS);
        for (var keyframe : timeline.keyframes()) {
            long inHand = keyframe.cards().stream().filter(c -> c.placement().equals(Placement.in(Lane.PLAYER_HAND))).count();
            assertTrue(inHand <= Lane.PLAYER_HAND.capacity(), "at " + keyframe.at());
        }
    }

    private static List<Integer> keys(Keyframe keyframe) {
        return keyframe.cards().stream().map(SceneCard::key).toList();
    }

    private static int power(Keyframe keyframe, int key) {
        return keyframe.views().get(key).card().orElseThrow().power();
    }

    private static MatchProjection.Table table(Map<Integer, Lane> lanes) {
        return table(lanes, 5);
    }

    private static MatchProjection.Table table(Map<Integer, Lane> lanes, int power) {
        var cards = new ArrayList<SceneCard>();
        var views = new HashMap<Integer, CardView>();
        // In the projection's order: lane by lane (the enum's order), then by key.
        lanes.entrySet().stream().sorted(Map.Entry.<Integer, Lane>comparingByValue().thenComparing(Map.Entry.comparingByKey()))
                .forEach(entry -> {
            cards.add(new SceneCard(entry.getKey(), Placement.in(entry.getValue()), LOOK));
            views.put(entry.getKey(), new CardView(entry.getKey(), 0, Zone.MELEE, Optional.of(
                    new CardView.Known("Card", TestCards.unit(1, 5), power, 0, List.of(), ""))));
        });
        return new MatchProjection.Table(cards, views);
    }
}
