package io.github.digitalsmile.tavern.app.match.present;

import io.github.digitalsmile.tavern.app.match.MatchFixture;
import io.github.digitalsmile.tavern.app.match.view.CardView;
import io.github.digitalsmile.tavern.app.match.view.MatchProjection;
import io.github.digitalsmile.tavern.app.match.view.PileView;
import io.github.digitalsmile.tavern.app.match.view.Scoreboard;
import io.github.digitalsmile.tavern.app.match.view.TableSide;
import io.github.digitalsmile.tavern.app.match.view.SideBoard;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.board.Pile;
import io.github.digitalsmile.tavern.render.card.CardLook;
import io.github.digitalsmile.tavern.render.motion.MotionTokens;
import io.github.digitalsmile.tavern.render.scene.Placement;
import io.github.digitalsmile.tavern.render.scene.SceneCard;
import io.github.digitalsmile.tavern.render.vfx.EffectClass;
import io.github.digitalsmile.tavern.render.vfx.Flavor;
import io.github.digitalsmile.tavern.render.vfx.VfxCue;
import io.github.digitalsmile.tavern.render.weather.Weather;
import io.github.digitalsmile.tavern.rules.effect.Trigger;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.AbilityTriggered;
import io.github.digitalsmile.tavern.rules.event.Event.ArmorChanged;
import io.github.digitalsmile.tavern.rules.event.Event.CardDestroyed;
import io.github.digitalsmile.tavern.rules.event.Event.CardDrawn;
import io.github.digitalsmile.tavern.rules.event.Event.CardMoved;
import io.github.digitalsmile.tavern.rules.event.Event.CardPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.CoinFlipped;
import io.github.digitalsmile.tavern.rules.event.Event.OrderUsed;
import io.github.digitalsmile.tavern.rules.event.Event.Passed;
import io.github.digitalsmile.tavern.rules.event.Event.PowerChanged;
import io.github.digitalsmile.tavern.rules.event.Event.RoundEnded;
import io.github.digitalsmile.tavern.rules.event.Event.RoundStarted;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectChanged;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectEnded;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectSpawned;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectTriggered;
import io.github.digitalsmile.tavern.rules.event.Event.SpecialPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.StatusChanged;
import io.github.digitalsmile.tavern.rules.event.Event.TurnStarted;
import io.github.digitalsmile.tavern.rules.event.Event.VitalityChanged;
import io.github.digitalsmile.tavern.rules.event.PowerChangeCause;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.state.Outcome;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PresenterTest {

    private static final MotionTokens TOKENS = MotionTokens.bundled();
    /// A card's move, from the motion tokens rather than their value today (ADR 0208).
    private static final double MOVE = TOKENS.seconds(TOKENS.move());
    private static final CardLook LOOK = new CardLook(0x354A66, false, 1);

    @Test
    void drawsAreStaggeredAndTheNextBeatWaitsForTheLast() {
        var beats = Presenter.beats(List.of(new CardDrawn(0, 1, 11), new CardDrawn(0, 2, 12),
                new CardPlayed(0, 3, 13, Row.MELEE, 0)), 0, TOKENS, Scoreboard.EMPTY);
        assertEquals(List.of(0.0, 0.07, 0.07 + MOVE), beats.stream().map(Beat::at).toList());
        assertEquals(MOVE, beats.getLast().duration(), 1e-9, "a play by the human");
    }

    @Test
    void theOpponentsPlayIsHeldLongerAndValuesHaveTheirOwnBeats() {
        var beats = Presenter.beats(List.of(new CardPlayed(1, 3, 13, Row.MELEE, 0),
                new PowerChanged(4, 5, 2, PowerChangeCause.DAMAGE), new PowerChanged(4, 2, 4, PowerChangeCause.BOOST),
                new TurnStarted(0)), 0, TOKENS, Scoreboard.EMPTY);
        assertEquals(0.25 + 0.6 + MOVE, beats.get(0).duration(), 1e-9, "flip, hold, travel");
        assertEquals(0.45, beats.get(1).duration(), 1e-9, "damage");
        assertEquals(0.3, beats.get(2).duration(), 1e-9, "boost");
        assertEquals(0.4, beats.get(3).duration(), 1e-9, "turn change");
        assertEquals(beats.get(0).end(), beats.get(1).at(), 1e-9);
        assertTrue(beats.get(1).shown().contains(4));
    }

    @Test
    void beatsPlayTheirEventsEffectsInTheirSourcesFlavor() {
        var beats = Presenter.beats(List.of(new CardPlayed(0, 3, 13, Row.MELEE, 0),
                new PowerChanged(4, 5, 2, PowerChangeCause.DAMAGE, 3), new PowerChanged(5, 2, 4, PowerChangeCause.BOOST, 3),
                new CardDestroyed(4, 1, Zone.MELEE), new OrderUsed(0, 3, 1)), 0, TOKENS, Scoreboard.EMPTY,
                id -> id == 3 ? Flavor.ARCANE : Flavor.BLOOD, _ -> false);
        assertEquals(List.of(), beats.get(0).effects(), "the scene plays a deploy where the card lands");
        assertEquals(List.of(new VfxCue(EffectClass.DAMAGE, Flavor.ARCANE, 4)), beats.get(1).effects(),
                "a hit in its source's flavor");
        assertEquals(EffectClass.BOOST, beats.get(2).effects().getFirst().effect());
        assertEquals(List.of(new VfxCue(EffectClass.DESTROY, Flavor.FIRE, 4)), beats.get(3).effects());
        assertEquals(List.of(new VfxCue(EffectClass.ORDER, Flavor.ARCANE, 3)), beats.get(4).effects());
    }

    @Test
    void cardsSweptAtTheEndOfARoundBurnNot() {
        var swept = Presenter.effects(new CardDestroyed(4, 1, Zone.MELEE), true, _ -> Flavor.PHYSICAL);
        assertEquals(List.of(), swept);
        assertEquals(EffectClass.ARMOR_BREAK, Presenter.effects(new ArmorChanged(4, 3, 0, PowerChangeCause.DAMAGE), false,
                _ -> Flavor.PHYSICAL).getFirst().effect());
        assertEquals(EffectClass.DAMAGE, Presenter.effects(new ArmorChanged(4, 3, 1, PowerChangeCause.DAMAGE), false,
                _ -> Flavor.PHYSICAL).getFirst().effect(), "armor dented, not broken");
        assertEquals(EffectClass.RESURRECT, Presenter.effects(new CardMoved(4, 0, Zone.GRAVEYARD, 0, Zone.MELEE, 0),
                false, _ -> Flavor.PHYSICAL).getFirst().effect());
        assertEquals(List.of(), Presenter.effects(new PowerChanged(4, 5, 5, PowerChangeCause.DAMAGE, 3), false,
                _ -> Flavor.PHYSICAL), "no change, no hit");
    }

    @Test
    void theKeyframeAtABeatsStartCarriesItsEffects() {
        var state = MatchFixture.vanillaState(73);
        int unit = state.cards(0, Zone.HAND)[0];
        var before = table(Map.of(unit, Lane.PLAYER_MELEE), 7);
        var after = table(Map.of(unit, Lane.PLAYER_MELEE), 4);
        var timeline = Presenter.present(before, after, List.<Event>of(new TurnStarted(0),
                new PowerChanged(unit, 7, 4, PowerChangeCause.DAMAGE, unit)), MatchFixture.seen(state), 0, TOKENS);
        var hit = timeline.keyframes().stream().filter(k -> !k.effects().isEmpty()).findFirst().orElseThrow();
        assertEquals(0.4, hit.at(), 1e-9, "after the turn change, with the number");
        assertEquals(EffectClass.DAMAGE, hit.effects().getFirst().effect());
        assertEquals(Flavors.of(state.def(unit).faction()), hit.effects().getFirst().flavor());
        assertEquals(List.of(), timeline.keyframes().getFirst().effects());
    }

    @Test
    void aDamageFromASourceOnTheBoardFliesAndItsNumberChangesAtTheImpact() {
        var events = List.<Event>of(new PowerChanged(4, 5, 2, PowerChangeCause.DAMAGE, 3));
        var sourced = Presenter.beats(events, 0, TOKENS, Scoreboard.EMPTY, _ -> Flavor.PHYSICAL, key -> key == 3);
        assertEquals(new VfxCue(EffectClass.DAMAGE, Flavor.PHYSICAL, 4, 3), sourced.getFirst().effects().getFirst());
        assertEquals(0.37, sourced.getFirst().reveal(), 1e-9, "windup 120 ms, flight 250 ms (design system 7)");
        var unsourced = Presenter.beats(events, 0, TOKENS, Scoreboard.EMPTY, _ -> Flavor.PHYSICAL, _ -> false);
        assertEquals(VfxCue.NO_SOURCE, unsourced.getFirst().effects().getFirst().source());
        assertEquals(0, unsourced.getFirst().reveal(), "a hit from nowhere lands at once");
        var fast = Presenter.beats(events, 0, TOKENS.withSpeed(2), Scoreboard.EMPTY, _ -> Flavor.PHYSICAL, _ -> true);
        assertEquals(0.185, fast.getFirst().reveal(), 1e-9, "scaled by the speed setting");
    }

    @Test
    void aCardPulledAcrossTheCentreLineIsSeized() {
        assertEquals(EffectClass.SEIZE, Presenter.effects(new CardMoved(4, 1, Zone.MELEE, 0, Zone.RANGED, 0), false,
                _ -> Flavor.PHYSICAL).getFirst().effect());
        assertEquals(EffectClass.MOVE, Presenter.effects(new CardMoved(4, 0, Zone.MELEE, 0, Zone.RANGED, 0), false,
                _ -> Flavor.PHYSICAL).getFirst().effect());
    }

    @Test
    void theNumbersOfASourcedHitChangeAtItsImpactInTheTimeline() {
        var state = MatchFixture.vanillaState(74);
        int target = state.cards(0, Zone.HAND)[0];
        int source = state.cards(1, Zone.HAND)[0];
        var before = table(Map.of(target, Lane.PLAYER_MELEE, source, Lane.OPPONENT_MELEE), 7);
        var after = table(Map.of(target, Lane.PLAYER_MELEE, source, Lane.OPPONENT_MELEE), 4);
        var timeline = Presenter.present(before, after, List.<Event>of(
                new PowerChanged(target, 7, 4, PowerChangeCause.DAMAGE, source)), MatchFixture.seen(state), 0, TOKENS);
        var first = timeline.keyframes().getFirst();
        assertEquals(source, first.effects().getFirst().source(), "the effect starts the beat, from its source");
        assertEquals(7, power(first, target), "the old number through the flight");
        var hit = timeline.keyframes().stream().filter(k -> power(k, target) == 4).findFirst().orElseThrow();
        assertEquals(0.37, hit.at(), 1e-9);
    }

    @Test
    void theSpeedSettingShortensTheBeats() {
        var beats = Presenter.beats(List.of(new CardDrawn(0, 1, 11), new CardDrawn(0, 2, 12)), 0, TOKENS.withSpeed(2), Scoreboard.EMPTY);
        assertEquals(0.035, beats.get(1).at(), 1e-9);
    }

    @Test
    void aDrawnCardEntersFromItsDeckAndADestroyedOneLeavesForItsGraveyard() {
        var state = MatchFixture.vanillaState(71);
        int drawn = state.cards(0, Zone.HAND)[0];
        int doomed = state.cards(1, Zone.HAND)[0];
        state.moveCard(doomed, 1, Zone.GRAVEYARD);
        var before = table(Map.of(doomed, Lane.OPPONENT_MELEE));
        var after = table(Map.of(drawn, Lane.PLAYER_HAND));
        var timeline = Presenter.present(before, after, List.<Event>of(new CardDrawn(0, drawn, 11),
                new PowerChanged(doomed, 3, 0, PowerChangeCause.DAMAGE), new CardDestroyed(doomed, 1, Zone.MELEE)), MatchFixture.seen(state), 0, TOKENS);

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
        var state = MatchFixture.vanillaState(72);
        int stays = state.cards(0, Zone.HAND)[0];
        int moves = state.cards(0, Zone.HAND)[1];
        var before = table(Map.of(stays, Lane.PLAYER_MELEE, moves, Lane.PLAYER_HAND));
        var after = table(Map.of(stays, Lane.PLAYER_MELEE, moves, Lane.PLAYER_RANGED));
        var timeline = Presenter.present(before, after, List.of(), MatchFixture.seen(state), 0, TOKENS);
        assertEquals(1, timeline.keyframes().size());
        assertEquals(0, timeline.blocking());
        assertEquals(after.cards(), timeline.last().cards());
    }

    @Test
    void numbersChangeOnTheirBeat() {
        var state = MatchFixture.vanillaState(73);
        int unit = state.cards(0, Zone.HAND)[0];
        var before = table(Map.of(unit, Lane.PLAYER_MELEE), 4);
        var after = table(Map.of(unit, Lane.PLAYER_MELEE), 7);
        var timeline = Presenter.present(before, after, List.<Event>of(new TurnStarted(0),
                new PowerChanged(unit, 4, 7, PowerChangeCause.BOOST)), MatchFixture.seen(state), 0, TOKENS);
        assertEquals(4, power(timeline.keyframes().getFirst(), unit));
        assertEquals(7, power(timeline.last(), unit));
        assertEquals(0.4, timeline.last().at(), 1e-9, "after the turn change");
    }

    @Test
    void aLaneTheMixWouldOverfillShowsItsNewCards() {
        var state = MatchFixture.vanillaState(74);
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
                new CardPlayed(0, played, 2, Row.MELEE, 0)), MatchFixture.seen(state), 0, TOKENS);
        for (var keyframe : timeline.keyframes()) {
            long inHand = keyframe.cards().stream().filter(c -> c.placement().equals(Placement.in(Lane.PLAYER_HAND))).count();
            assertTrue(inHand <= Lane.PLAYER_HAND.capacity(), "at " + keyframe.at());
        }
    }

    @Test
    void theCoinTossOpensTheMatchAndAnOrderHasItsBeat() {
        var beats = Presenter.beats(List.of(new CoinFlipped(1), new OrderUsed(0, 5, 1)), 0, TOKENS, Scoreboard.EMPTY);
        assertEquals(1.2 + 0.25 + 0.15, beats.get(0).duration(), 1e-9, "toss, landing, banner");
        assertEquals(Optional.of(new Cue.Coin(TableSide.OPPONENT)), beats.get(0).cue());
        assertEquals(0.25, beats.get(1).duration(), 1e-9);
        assertTrue(beats.get(1).shown().contains(5));
        assertEquals(EffectClass.ORDER, beats.get(1).effects().getFirst().effect());
    }

    @Test
    void aLeadersOrderIsItsAbilityWithAFlareAndALongerHold() {
        var facts = new CardFacts(_ -> Flavor.ARCANE, _ -> false, id -> id == 7);
        var beats = Presenter.beats(List.of(new OrderUsed(0, 7, 0), new OrderUsed(0, 5, 1)), 0, TOKENS,
                Scoreboard.EMPTY, facts);
        assertEquals(Presenter.LEADER_HOLD, beats.get(0).duration(), 1e-9, "design system 7: blocking 1000 ms");
        assertEquals(EffectClass.LEADER, beats.get(0).effects().getFirst().effect());
        assertEquals(Flavor.ARCANE, beats.get(0).effects().getFirst().flavor());
        assertEquals(Presenter.LEADER_HOLD, beats.get(1).at(), 1e-9, "the ability's effect follows its flare");
        assertEquals(EffectClass.ORDER, beats.get(1).effects().getFirst().effect(), "a unit's Order");
        var fast = Presenter.beats(List.of(new OrderUsed(0, 7, 0)), 0, TOKENS.withSpeed(2), Scoreboard.EMPTY, facts);
        assertEquals(Presenter.LEADER_HOLD / 2, fast.getFirst().duration(), 1e-9);
    }

    @Test
    void aRoundIsScoredFromTheViewersSeat() {
        var before = new Scoreboard(2, Optional.empty(), SideBoard.EMPTY, SideBoard.EMPTY.withRoundWins(1));
        var beats = Presenter.beats(List.of(new RoundEnded(2, 10, 12, Outcome.PLAYER_1_WINS, 1, 1)), 1, TOKENS, before);
        assertEquals(Optional.of(new Cue.ScoreCompare(Optional.of(TableSide.PLAYER))), beats.get(0).cue());
        assertEquals(Optional.of(new Cue.RoundOver(2, 12, 10, Optional.of(TableSide.PLAYER), 1, 1)), beats.get(1).cue());
        assertEquals(Optional.of(new Cue.Crowns(List.of(TableSide.PLAYER), 1, 1)), beats.get(2).cue(),
                "the viewer, player 1, won their first round");
        var draw = Presenter.beats(List.of(new RoundEnded(1, 9, 9, Outcome.DRAW, 1, 1)), 0, TOKENS, Scoreboard.EMPTY);
        assertEquals(Optional.of(new Cue.RoundOver(1, 9, 9, Optional.empty(), 1, 1)), draw.get(1).cue());
        assertEquals(Optional.of(new Cue.Crowns(List.of(TableSide.PLAYER, TableSide.OPPONENT), 1, 1)), draw.get(2).cue(),
                "a draw that counts for both lights both");
        var none = Presenter.beats(List.of(new RoundEnded(1, 9, 9, Outcome.DRAW, 0, 0)), 0, TOKENS, Scoreboard.EMPTY);
        assertEquals(Optional.of(new Cue.Crowns(List.of(), 0, 0)), none.get(2).cue(), "one that counts for neither");
    }

    @Test
    void theEndOfARoundComparesShowsTheResultLightsTheCrownsThenSweeps() {
        var beats = Presenter.beats(List.of(new RoundEnded(1, 10, 8, Outcome.PLAYER_0_WINS, 1, 0),
                new CardDestroyed(4, 0, Zone.MELEE), new CardDestroyed(5, 1, Zone.MELEE)), 0, TOKENS, Scoreboard.EMPTY);
        assertEquals(List.of(0.0, 0.6, 2.1), beats.subList(0, 3).stream().map(Beat::at).toList(),
                "compare 600 ms, result 1500 ms, crowns 700 ms");
        assertEquals(2.8, beats.get(3).at(), 1e-9, "then the sweep");
        assertEquals(2.8 + Presenter.SWEEP_STAGGER, beats.get(4).at(), 1e-9, "30 ms apart");
        assertEquals(3.2 + Presenter.SWEEP_STAGGER, beats.stream().mapToDouble(Beat::end).max().orElseThrow(), 0.05,
                "about 3200 ms in all");
    }

    @Test
    void theBoardFollowsTheCuesOnTheirBeats() {
        var state = MatchFixture.vanillaState(75);
        var start = new Scoreboard(1, Optional.of(TableSide.OPPONENT), SideBoard.EMPTY, SideBoard.EMPTY);
        var end = new Scoreboard(2, Optional.of(TableSide.PLAYER), SideBoard.EMPTY.withRoundWins(1), SideBoard.EMPTY);
        var timeline = Presenter.present(board(table(Map.of()), start), board(table(Map.of()), end), List.<Event>of(
                new Passed(1, false), new RoundEnded(1, 10, 8, Outcome.PLAYER_0_WINS, 1, 0), new RoundStarted(2, 0),
                new TurnStarted(0)), MatchFixture.seen(state), 0, TOKENS);
        var frames = timeline.keyframes();
        var times = List.of(0.0, 0.3, 0.9, 2.4, 3.1, 3.35);
        assertEquals(times.size(), frames.size());
        for (int i = 0; i < times.size(); i++) {
            assertEquals(times.get(i), frames.get(i).at(), 1e-9, "pass, compare, result, crowns, round start, turn");
        }
        assertEquals(List.of(new Cue.Pass(TableSide.OPPONENT)), frames.get(0).cues());
        assertTrue(frames.get(0).board().opponent().passed(), "the plaque is stamped at once");
        assertEquals(0, frames.get(0).board().player().roundWins());
        assertEquals(0, frames.get(2).board().player().roundWins(), "not yet with the result banner");
        assertEquals(1, frames.get(3).board().player().roundWins(), "the crown lights after it");
        assertTrue(frames.get(3).board().opponent().passed(), "the plaque stays until the next round");
        assertEquals(1, frames.get(3).board().round());
        assertFalse(frames.get(4).board().opponent().passed());
        assertEquals(2, frames.get(4).board().round());
        assertEquals(Optional.of(TableSide.OPPONENT), frames.get(4).board().turn(), "still the coin of before");
        assertEquals(List.of(new Cue.Turn(TableSide.PLAYER)), frames.get(5).cues());
        assertEquals(end, timeline.last().board(), "the last keyframe shows the state's board");
    }

    @Test
    void theDeckCountsDownAsItsCardsAreDrawn() {
        var state = MatchFixture.vanillaState(76);
        int[] deck = state.cards(0, Zone.DECK);
        var before = board(table(Map.of()), deck(10));
        var after = board(table(Map.of(deck[0], Lane.PLAYER_HAND, deck[1], Lane.PLAYER_HAND)), deck(8));
        var timeline = Presenter.present(before, after, List.<Event>of(new CardDrawn(0, deck[0], 1),
                new CardDrawn(0, deck[1], 2), new TurnStarted(0)), MatchFixture.seen(state), 0, TOKENS);
        var counts = timeline.keyframes().stream().map(k -> k.board().player().deck().count()).toList();
        assertEquals(9, counts.getFirst(), "the first card is on its way, the second still on the deck");
        assertEquals(8, counts.get(1));
        assertEquals(8, counts.getLast());
    }

    @Test
    void theGraveyardKeepsItsTopUntilTheCardArrives() {
        var state = MatchFixture.vanillaState(77);
        int doomed = state.cards(1, Zone.HAND)[0];
        state.moveCard(doomed, 1, Zone.GRAVEYARD);
        var top = new CardLook(0x403D38, true, 9);
        var before = board(table(Map.of(doomed, Lane.OPPONENT_MELEE)), Scoreboard.EMPTY);
        var after = board(table(Map.of()), Scoreboard.EMPTY.with(TableSide.OPPONENT,
                SideBoard.EMPTY.withPiles(PileView.EMPTY, new PileView(1, top))));
        var timeline = Presenter.present(before, after, List.<Event>of(new PowerChanged(doomed, 3, 0, PowerChangeCause.DAMAGE),
                new CardDestroyed(doomed, 1, Zone.MELEE), new TurnStarted(0)), MatchFixture.seen(state), 0, TOKENS);
        var first = timeline.keyframes().getFirst().board().opponent().graveyard();
        assertEquals(new PileView(0, MatchProjection.Table.EMPTY.board().opponent().graveyard().top()), first);
        var gone = timeline.keyframes().stream().filter(k -> k.exits().containsKey(doomed)).findFirst().orElseThrow();
        assertEquals(new PileView(1, top), gone.board().opponent().graveyard());
    }

    @Test
    void statusesPlayAsTheyComeGoAndTick() {
        assertEquals(EffectClass.SHIELD, only(new StatusChanged(4, Status.SHIELD, true)));
        assertEquals(EffectClass.SHIELD_BREAK, only(new StatusChanged(4, Status.SHIELD, false)), "shattered by a hit");
        assertEquals(EffectClass.LOCK, only(new StatusChanged(4, Status.LOCK, true)));
        assertEquals(EffectClass.POISON, only(new StatusChanged(4, Status.POISON, true)));
        assertEquals(EffectClass.VEIL, only(new StatusChanged(4, Status.VEIL, true)));
        assertEquals(List.of(), Presenter.effects(new StatusChanged(4, Status.LOCK, false), false, _ -> Flavor.PHYSICAL));
        assertEquals(List.of(), Presenter.effects(new StatusChanged(4, Status.DOOMED, true), false, _ -> Flavor.PHYSICAL),
                "a mark alone");
        assertEquals(List.of(), Presenter.effects(new StatusChanged(4, Status.SHIELD, true), true, _ -> Flavor.PHYSICAL),
                "nothing in a round's sweep");
        assertEquals(Flavor.POISON, Presenter.effects(new StatusChanged(4, Status.POISON, true), false,
                _ -> Flavor.PHYSICAL).getFirst().flavor());
    }

    @Test
    void vitalityAndBleedingPlayOnTheirTicksAndWhenGiven() {
        assertEquals(Optional.of(EffectClass.VITALITY), Presenter.vitality(0, 3), "given");
        assertEquals(Optional.of(EffectClass.VITALITY), Presenter.vitality(3, 2), "a tick");
        assertEquals(Optional.of(EffectClass.VITALITY), Presenter.vitality(1, 0), "the last tick");
        assertEquals(Optional.of(EffectClass.BLEEDING), Presenter.vitality(0, -2));
        assertEquals(Optional.of(EffectClass.BLEEDING), Presenter.vitality(-2, -1));
        assertEquals(Optional.empty(), Presenter.vitality(3, 0), "purged");
        assertEquals(Optional.empty(), Presenter.vitality(-3, 0));
        assertEquals(EffectClass.BLEEDING, only(new VitalityChanged(4, -2, -1)));
        var beats = Presenter.beats(List.of(new VitalityChanged(4, 2, 1), new VitalityChanged(5, 2, 0)), 0, TOKENS,
                Scoreboard.EMPTY);
        assertEquals(1, beats.size(), "a purge makes no beat");
        assertEquals(0.15, beats.getFirst().duration(), 1e-9, "a tick is `fast`");
        assertEquals(EffectClass.VITALITY, beats.getFirst().effects().getFirst().effect());
    }

    @Test
    void aSecondPoisonDissolvesItsCardInThePoisonFlavor() {
        int poisoned = 4;
        int hit = 5;
        var before = new MatchProjection.Table(List.of(new SceneCard(poisoned, Placement.in(Lane.OPPONENT_MELEE), LOOK),
                new SceneCard(hit, Placement.in(Lane.OPPONENT_MELEE), LOOK)), Map.of(
                poisoned, new CardView(poisoned, 1, Zone.MELEE, Optional.of(new CardView.Known("P", TestCards.unit(1, 5), 5, 0,
                        List.of(Status.POISON), ""))),
                hit, new CardView(hit, 1, Zone.MELEE, Optional.of(new CardView.Known("H", TestCards.unit(2, 5), 2, 0,
                        List.of(), "")))));
        var events = List.<Event>of(new StatusChanged(hit, Status.POISON, true), new PowerChanged(hit, 2, 0,
                PowerChangeCause.DAMAGE), new CardDestroyed(hit, 1, Zone.MELEE), new CardDestroyed(poisoned, 1, Zone.MELEE));
        assertEquals(Set.of(poisoned), Presenter.poisonDeaths(events, before), "the one hit to 0 died of the damage");
        var facts = new CardFacts(_ -> Flavor.PHYSICAL, _ -> false, _ -> false, Set.of(poisoned)::contains);
        assertEquals(Flavor.POISON, Presenter.effects(new CardDestroyed(poisoned, 1, Zone.MELEE), false, facts)
                .getFirst().flavor());
        assertEquals(Flavor.FIRE, Presenter.effects(new CardDestroyed(hit, 1, Zone.MELEE), false, facts)
                .getFirst().flavor());
    }

    @Test
    void aRowsWeatherComesActsAndGoesOnItsBeats() {
        var frost = new RowEffectSpawned(1, Row.MELEE, RowEffect.FROST, 3);
        var beats = Presenter.beats(List.of(frost, new RowEffectTriggered(1, Row.MELEE, RowEffect.FROST, 2),
                new RowEffectChanged(1, Row.MELEE, RowEffect.FROST, 2, 3),
                new RowEffectEnded(1, Row.MELEE, RowEffect.FROST)), 0, TOKENS, Scoreboard.EMPTY);
        assertEquals(List.of(Optional.<Cue>of(new Cue.Sky(Lane.OPPONENT_MELEE, Optional.of(Weather.FROST))),
                Optional.<Cue>of(new Cue.Strike(Lane.OPPONENT_MELEE, Weather.FROST)),
                Optional.<Cue>of(new Cue.Sky(Lane.OPPONENT_MELEE, Optional.empty()))),
                beats.stream().map(Beat::cue).toList(), "a change of turns makes no beat");
        assertEquals(0.25, beats.get(0).duration(), 1e-9);
        assertEquals(0.15, beats.get(2).duration(), 1e-9, "it goes `fast`");
        var dream = Presenter.beats(List.of(new RowEffectTriggered(0, Row.RANGED, RowEffect.DRAGONS_DREAM, 1),
                new RowEffectTriggered(0, Row.RANGED, RowEffect.DRAGONS_DREAM, 0)), 0, TOKENS, Scoreboard.EMPTY);
        assertEquals(List.of(Optional.<Cue>of(new Cue.Strike(Lane.PLAYER_RANGED, Weather.DRAGONS_DREAM))),
                dream.stream().map(Beat::cue).toList(), "a Dragon's Dream ignites only as it runs out");
        var board = Presenter.cue(Scoreboard.EMPTY, new Cue.Sky(Lane.PLAYER_MELEE, Optional.of(Weather.RAIN)));
        assertEquals(Map.of(Lane.PLAYER_MELEE, Weather.RAIN), board.weather());
        assertEquals(Map.of(), Presenter.cue(board, new Cue.Sky(Lane.PLAYER_MELEE, Optional.empty())).weather());
        assertEquals(board, Presenter.cue(board, new Cue.Strike(Lane.PLAYER_MELEE, Weather.RAIN)));
    }

    @Test
    void aCardsOwnMomentsNameTheCardForItsEntry() {
        var facts = new CardFacts(_ -> Flavor.ARCANE, _ -> false, id -> id == 7, _ -> false, Set.of(4)::contains,
                id -> 1000 + id);
        var order = Presenter.effects(new OrderUsed(0, 5, 1), false, facts).getFirst();
        assertEquals(new VfxCue(EffectClass.ORDER, Flavor.ARCANE, 5).withCard(1005), order);
        assertEquals(1007, Presenter.effects(new OrderUsed(0, 7, 0), false, facts).getFirst().card(), "a leader's too");
        var cast = Presenter.effects(new SpecialPlayed(0, 6, 99), false, facts).getFirst();
        assertEquals(EffectClass.CAST, cast.effect());
        assertEquals(1006, cast.card());
        var tick = Presenter.effects(new AbilityTriggered(3, Trigger.TURN_END), false, facts).getFirst();
        assertEquals(EffectClass.TICK, tick.effect());
        assertEquals(1003, tick.card());
        assertEquals(List.of(), Presenter.effects(new AbilityTriggered(3, Trigger.DEPLOY), false, facts),
                "a Deploy is the landing's");
        assertEquals(List.of(), Presenter.effects(new AbilityTriggered(3, Trigger.TURN_END), true, facts),
                "nothing in a round's sweep");
        var destroyed = Presenter.effects(new CardDestroyed(4, 0, Zone.MELEE), false, facts);
        assertEquals(List.of(EffectClass.DESTROY, EffectClass.DEATHWISH), destroyed.stream().map(VfxCue::effect).toList(),
                "a Deathwish plays as its card burns, while it can be seen");
        assertEquals(VfxCue.NO_CARD, destroyed.getFirst().card(), "the destroy is the class's");
        assertEquals(1004, destroyed.getLast().card());
        assertEquals(EffectClass.DAMAGE, Presenter.effects(new PowerChanged(4, 5, 3, PowerChangeCause.DAMAGE, 3), false,
                facts).getFirst().effect());
        assertEquals(VfxCue.NO_CARD, Presenter.effects(new PowerChanged(4, 5, 3, PowerChangeCause.DAMAGE, 3), false,
                facts).getFirst().card(), "a hit is no card's moment");
    }

    @Test
    void aTickIsAFastBeatAndADeathwishMakesNoBeatOfItsOwn() {
        var events = List.<Event>of(new AbilityTriggered(3, Trigger.TURN_END), new AbilityTriggered(4, Trigger.DEATHWISH),
                new AbilityTriggered(5, Trigger.DEPLOY));
        var beats = Presenter.beats(events, 0, TOKENS, Scoreboard.EMPTY);
        assertEquals(1, beats.size());
        assertEquals(0.15, beats.getFirst().duration(), 1e-9);
        assertEquals(Set.of(4), Presenter.deathwishes(events));
    }

    /// The one effect `event` plays, outside a round's sweep.
    private static EffectClass only(Event event) {
        var effects = Presenter.effects(event, false, _ -> Flavor.PHYSICAL);
        assertEquals(1, effects.size(), event.toString());
        return effects.getFirst().effect();
    }

    private static Scoreboard deck(int count) {
        return Scoreboard.EMPTY.with(TableSide.PLAYER, SideBoard.EMPTY.withPiles(PileView.EMPTY.withCount(count), PileView.EMPTY));
    }

    private static MatchProjection.Table board(MatchProjection.Table table, Scoreboard board) {
        return new MatchProjection.Table(table.cards(), table.views(), board);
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
