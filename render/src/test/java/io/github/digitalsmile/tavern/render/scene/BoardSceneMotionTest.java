package io.github.digitalsmile.tavern.render.scene;

import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.board.Pile;
import io.github.digitalsmile.tavern.render.card.CardLook;
import io.github.digitalsmile.tavern.render.math.Vec3;
import io.github.digitalsmile.tavern.render.motion.MotionTokens;
import io.github.digitalsmile.tavern.render.particle.Bursts;
import io.github.digitalsmile.tavern.render.vfx.CardSurface;
import io.github.digitalsmile.tavern.render.vfx.DecalKind;
import io.github.digitalsmile.tavern.render.vfx.DecalMark;
import io.github.digitalsmile.tavern.render.vfx.EffectClass;
import io.github.digitalsmile.tavern.render.vfx.Flavor;
import io.github.digitalsmile.tavern.render.vfx.Layer;
import io.github.digitalsmile.tavern.render.vfx.VfxCue;
import io.github.digitalsmile.tavern.render.vfx.card.CardEffects;
import io.github.digitalsmile.tavern.render.vfx.card.CardEntry;
import io.github.digitalsmile.tavern.render.vfx.card.CardMoment;
import io.github.digitalsmile.tavern.render.vfx.card.Coverage;
import io.github.digitalsmile.tavern.render.vfx.card.MomentEntry;
import io.github.digitalsmile.tavern.render.weather.Weather;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The scene's motion (ADR 0044) on a clock the test sets.
class BoardSceneMotionTest {

    private static final CardLook LOOK = new CardLook(0x354A66, false, 1);
    private static final MotionTokens TOKENS = MotionTokens.bundled();
    private static final double MOVE = TOKENS.seconds(TOKENS.move());

    private double now;
    private final BoardScene scene = BoardScene.board(() -> now);

    private static SceneCard card(int key, Lane lane) {
        return new SceneCard(key, Placement.in(lane), LOOK);
    }

    private Vec3 centre(int index) {
        return scene.instances().get(index).model().transformPoint(Vec3.ZERO);
    }

    @Test
    void aPlayedCardTravelsFromTheHandAndLandsOnItsSlot() {
        scene.cards(List.of(card(1, Lane.PLAYER_HAND)));
        var inHand = centre(0);
        scene.cards(List.of(card(1, Lane.PLAYER_MELEE)), Motion.of(TOKENS));
        assertTrue(centre(0).near(inHand, 1e-5f), "it starts where it was drawn");
        assertTrue(scene.animating());
        now = MOVE / 2;
        var halfWay = centre(0);
        assertTrue(halfWay.y() > BoardLayout.REST_Y + 0.1f, "it arcs: " + halfWay);
        now = MOVE;
        assertFalse(scene.animating());
        var slot = BoardLayout.cardPose(Lane.PLAYER_MELEE, 0, 1, 0).position();
        assertTrue(centre(0).near(slot, 1e-5f));
    }

    @Test
    void aPlayedCardKicksUpDustWhereAndWhenItLands() {
        scene.cards(List.of(card(1, Lane.PLAYER_HAND), new SceneCard(2, Placement.in(Lane.PLAYER_HAND),
                new CardLook(0x354A66, true, 2))));
        scene.cards(List.of(card(1, Lane.PLAYER_MELEE), new SceneCard(2, Placement.in(Lane.PLAYER_HAND),
                new CardLook(0x354A66, true, 2))), Motion.of(TOKENS));
        assertEquals(List.of(), scene.due(MOVE - 0.01), "not before it lands");
        var due = scene.due(MOVE);
        assertEquals(1, due.size());
        var slot = BoardLayout.cardPose(Lane.PLAYER_MELEE, 0, 1, 0).position();
        assertTrue(due.getFirst().origin().near(slot, 1e-4f), "where the card lies: " + due.getFirst().origin());
        assertEquals(MOVE, due.getFirst().at(), 1e-9);
        assertEquals(Bursts.deployDust(false), due.getFirst().emitter());
        assertEquals(List.of(), scene.due(MOVE + 1), "taken once");
    }

    @Test
    void aGoldCardsDustIsHeavierAndBurstsHaveSeedsOfTheirOwn() {
        var gold = new CardLook(0x354A66, true, 2);
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_HAND), gold), card(2, Lane.OPPONENT_HAND)));
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_RANGED), gold), card(2, Lane.OPPONENT_MELEE)),
                Motion.of(TOKENS));
        var due = scene.due(MOVE);
        assertEquals(2, due.size(), "the opponent's play lands too");
        assertEquals(Bursts.deployDust(true), due.getFirst().emitter());
        assertNotEquals(due.get(0).seed(), due.get(1).seed());
    }

    @Test
    void placingCardsAtOnceDropsTheBurstsAskedFor() {
        scene.cards(List.of(card(1, Lane.PLAYER_HAND)));
        scene.cards(List.of(card(1, Lane.PLAYER_MELEE)), Motion.of(TOKENS));
        scene.emit(Bursts.deployDust(false), Vec3.ZERO, 0);
        scene.cards(List.of(card(1, Lane.PLAYER_MELEE)));
        assertEquals(List.of(), scene.due(10));
    }

    @Test
    void aMoveBetweenRowsKicksUpNothing() {
        scene.cards(List.of(card(1, Lane.PLAYER_MELEE)));
        scene.cards(List.of(card(1, Lane.PLAYER_RANGED)), Motion.of(TOKENS));
        assertEquals(List.of(), scene.due(10));
    }

    @Test
    void anEffectsBurstFollowsItsCardAndItsTracksShowOnIt() {
        scene.cards(List.of(card(1, Lane.PLAYER_MELEE)));
        scene.play(new VfxCue(EffectClass.DAMAGE, Flavor.FIRE, 1));
        var instance = scene.instances().getFirst();
        assertTrue(instance.surface().flash() > 0.9f, "the hit flash at once");
        var due = scene.due(0);
        assertEquals(1, due.size(), "the sparks");
        var slot = BoardLayout.cardPose(Lane.PLAYER_MELEE, 0, 1, 0).position();
        assertTrue(due.getFirst().origin().near(slot.plus(new Vec3(0, 0.05f, 0)), 1e-4f), "over the card");
        now = 1;
        assertEquals(CardSurface.NONE, scene.instances().getFirst().surface(), "over");
    }

    @Test
    void aBurstOverACardNotOnTheTableIsDropped() {
        scene.cards(List.of(card(1, Lane.PLAYER_MELEE)));
        scene.play(new VfxCue(EffectClass.SPAWN, Flavor.PHYSICAL, 9));
        assertEquals(List.of(), scene.due(5));
    }

    @Test
    void aLandingShakesTheCameraTheBoardIsDrawnThroughButNotTheOneItIsPickedThrough() {
        scene.cards(List.of(card(1, Lane.PLAYER_HAND)));
        scene.cards(List.of(card(1, Lane.PLAYER_MELEE)), Motion.of(TOKENS));
        assertEquals(scene.camera(), scene.view(), "still before the landing");
        now = MOVE + 0.03;
        assertNotEquals(scene.camera().eye(), scene.view().eye(), "shaken as it lands");
        assertEquals(BoardLayout.camera(), scene.camera(), "picking keeps the still camera");
        now = MOVE + 1;
        assertEquals(scene.camera(), scene.view());
    }

    @Test
    void aDestroyedCardBurnsAwayAndStaysGoneOnItsWayOut() {
        scene.cards(List.of(card(1, Lane.PLAYER_MELEE)));
        scene.play(new VfxCue(EffectClass.DESTROY, Flavor.FIRE, 1));
        now = 0.35;
        float halfway = scene.instances().getFirst().surface().dissolve();
        assertTrue(halfway > 0.3f && halfway < 0.8f, "burning: " + halfway);
        now = 0.6;
        scene.cards(List.of(), new Motion(TOKENS, Map.of(), Map.of(1, Pile.PLAYER_GRAVEYARD), Map.of()));
        now = 0.7;
        assertEquals(1, scene.instances().getFirst().surface().dissolve(), "the ghost stays burned away");
    }

    @Test
    void aSourcedHitWindsUpOnItsSourceFliesAndLightsTheTargetAtTheImpact() {
        scene.cards(List.of(card(1, Lane.PLAYER_MELEE), card(2, Lane.OPPONENT_MELEE)));
        scene.play(new VfxCue(EffectClass.DAMAGE, Flavor.FIRE, 1, 2));
        var instances = scene.instances();
        assertTrue(instances.get(1).surface().glow() >= 0 && instances.get(0).surface().flash() == 0,
                "the windup on the source, nothing on the target yet");
        now = 0.06;
        assertTrue(scene.instances().get(1).surface().glow() > 0.5f, "the source glows");
        now = 0.2;
        assertEquals(1, scene.vfx().ribbons().size(), "the projectile in flight");
        assertEquals(0, scene.vfx().lights().size());
        now = 0.38;
        assertTrue(scene.instances().getFirst().surface().flash() > 0.5f, "the hit flash at the impact");
        assertEquals(1, scene.vfx().lights().size(), "the impact's light");
        var light = scene.vfx().lights().getFirst();
        var slot = BoardLayout.cardPose(Lane.PLAYER_MELEE, 0, 1, 0).position();
        assertEquals(slot.x(), light.position().x(), 0.05f, "over the target");
    }

    @Test
    void aFramesEffectsReadTheClockOnce() {
        int[] reads = {0};
        var counted = BoardScene.board(() -> {
            reads[0]++;
            return now;
        });
        counted.cards(List.of(card(1, Lane.PLAYER_MELEE), card(2, Lane.OPPONENT_MELEE)));
        counted.play(new VfxCue(EffectClass.DAMAGE, Flavor.FIRE, 1, 2));
        counted.instances();
        now = 0.2;
        reads[0] = 0;

        var vfx = counted.vfx();

        assertEquals(1, reads[0], "one time for the lights, ribbons, decals and waves");
        assertEquals(0.2, vfx.now());
        assertEquals(1, vfx.ribbons().size(), "the projectile in flight");
    }

    @Test
    void aHitWhoseSourceIsNotOnTheTableLandsAtOnce() {
        scene.cards(List.of(card(1, Lane.PLAYER_MELEE)));
        scene.play(new VfxCue(EffectClass.DAMAGE, Flavor.FIRE, 1, 7));
        assertTrue(scene.instances().getFirst().surface().flash() > 0.9f);
        assertEquals(0, scene.vfx().ribbons().size(), "no projectile");
    }

    @Test
    void aDestroyedCardLeavesAScorchAndALandingADustRing() {
        scene.cards(List.of(card(1, Lane.PLAYER_HAND), card(2, Lane.PLAYER_MELEE)));
        scene.play(new VfxCue(EffectClass.DESTROY, Flavor.FIRE, 2));
        scene.cards(List.of(card(1, Lane.PLAYER_MELEE), card(2, Lane.PLAYER_MELEE)), Motion.of(TOKENS));
        now = MOVE + 0.01;
        var kinds = scene.vfx().decals().stream().map(DecalMark::kind).toList();
        assertTrue(kinds.contains(DecalKind.SCORCH) && kinds.contains(DecalKind.DUST_RING), "both marks: " + kinds);
    }

    @Test
    void aSummonedCardTrailsLightFromItsDeck() {
        scene.cards(List.of(card(1, Lane.PLAYER_MELEE)), new Motion(TOKENS, Map.of(1, Pile.PLAYER_DECK), Map.of(), Map.of()));
        scene.play(new VfxCue(EffectClass.SUMMON, Flavor.PHYSICAL, 1));
        now = MOVE / 2;
        var trail = scene.vfx().ribbons().getFirst();
        var deck = BoardLayout.pile(Pile.PLAYER_DECK).position();
        assertTrue(trail.points().getFirst().minus(deck).length() < trail.points().getLast().minus(deck).length(),
                "from where the card came, towards where it goes");
    }

    @Test
    void aBanishSendsOutAShockwave() {
        scene.cards(List.of(card(1, Lane.PLAYER_MELEE)));
        scene.play(new VfxCue(EffectClass.BANISH, Flavor.ARCANE, 1));
        now = 0.1;
        assertEquals(1, scene.vfx().waves().size());
        now = 1;
        assertEquals(0, scene.vfx().waves().size());
    }

    @Test
    void aDrawnCardComesFromItsDeck() {
        scene.cards(List.of(card(1, Lane.PLAYER_HAND)), new Motion(TOKENS, Map.of(1, Pile.PLAYER_DECK), Map.of(), Map.of()));
        assertTrue(centre(0).near(BoardLayout.pile(Pile.PLAYER_DECK).position(), 1e-5f));
        now = MOVE + 0.01;
        assertTrue(centre(0).near(BoardLayout.cardPose(Lane.PLAYER_HAND, 0, 1, 0).position(), 1e-5f));
    }

    @Test
    void aSpawnedCardPopsInAtItsPlace() {
        scene.cards(List.of(card(1, Lane.OPPONENT_MELEE)), Motion.of(TOKENS));
        var start = scene.instances().getFirst().model();
        assertTrue(Math.abs(start.get(0, 0)) < 0.7f, "it starts small");
        now = 1;
        assertEquals(1f, Math.abs(scene.instances().getFirst().model().get(0, 0)), 1e-5);
    }

    @Test
    void aDestroyedCardFliesToTheGraveyardAsAGhostThatCannotBePicked() {
        scene.cards(List.of(card(1, Lane.OPPONENT_MELEE), card(2, Lane.OPPONENT_MELEE)));
        var gone = BoardLayout.cardPose(Lane.OPPONENT_MELEE, 0, 2, 0).position();
        scene.cards(List.of(card(2, Lane.OPPONENT_MELEE)),
                new Motion(TOKENS, Map.of(), Map.of(1, Pile.OPPONENT_GRAVEYARD), Map.of()));
        assertEquals(2, scene.instances().size(), "the card and the ghost");
        var screen = scene.camera().screen(gone, 16 / 9.0);
        assertTrue(scene.pick(screen.x(), screen.y(), 16 / 9.0).map(c -> c.key() != 1).orElse(true), "the ghost is not picked");
        now = MOVE + 0.01;
        assertEquals(1, scene.instances().size(), "the ghost has arrived and gone");
    }

    @Test
    void cardsComeFromAndGoToTheTopOfTheirPile() {
        scene.piles(Map.of(Pile.PLAYER_DECK, new PileStack(10, LOOK), Pile.PLAYER_GRAVEYARD, new PileStack(4, LOOK)));
        scene.cards(List.of(card(1, Lane.PLAYER_HAND), card(2, Lane.PLAYER_MELEE)));
        scene.cards(List.of(card(1, Lane.PLAYER_HAND), card(3, Lane.PLAYER_HAND)),
                new Motion(TOKENS, Map.of(3, Pile.PLAYER_DECK), Map.of(2, Pile.PLAYER_GRAVEYARD), Map.of()));
        assertTrue(centre(1).near(BoardLayout.pileTop(Pile.PLAYER_DECK, 10).position(), 1e-5f), "drawn off the top");
        now = MOVE * 0.999;
        var ghost = scene.instances().get(2).model().transformPoint(Vec3.ZERO);
        var top = BoardLayout.pileTop(Pile.PLAYER_GRAVEYARD, 4).position();
        assertTrue(ghost.near(top, 0.05f), "at the graveyard: " + ghost);
        assertEquals(top.y(), ghost.y(), 0.005, "laid on its top, not into it");
    }

    @Test
    void thePilesAreDrawnLayerByLayerAfterTheCardsAndNeverPicked() {
        var back = new CardLook(0, false, 0);
        scene.cards(List.of(card(1, Lane.PLAYER_HAND)));
        long revision = scene.revision();
        scene.piles(Map.of(Pile.OPPONENT_DECK, new PileStack(7, back), Pile.OPPONENT_GRAVEYARD, new PileStack(0, LOOK)));
        assertTrue(scene.revision() > revision);
        var instances = scene.instances();
        assertEquals(1 + BoardLayout.layers(7), instances.size(), "an empty pile draws nothing");
        assertEquals(back, instances.getLast().look());
        var top = instances.getLast().model().transformPoint(Vec3.ZERO);
        assertTrue(top.near(BoardLayout.pileLayer(Pile.OPPONENT_DECK, BoardLayout.layers(7) - 1).position(), 1e-5f));
        var screen = scene.camera().screen(BoardLayout.pile(Pile.OPPONENT_DECK).position(), 16 / 9.0);
        assertEquals(Optional.empty(), scene.pick(screen.x(), screen.y(), 16 / 9.0));
        revision = scene.revision();
        scene.piles(Map.of(Pile.OPPONENT_DECK, new PileStack(7, back), Pile.OPPONENT_GRAVEYARD, new PileStack(0, LOOK)));
        assertEquals(revision, scene.revision(), "the same piles change nothing");
    }

    @Test
    void aStaggerDelaysTheStart() {
        scene.cards(List.of(card(1, Lane.PLAYER_HAND)));
        var start = centre(0);
        scene.cards(List.of(card(1, Lane.PLAYER_RANGED)), new Motion(TOKENS, Map.of(), Map.of(), Map.of(1, 0.5)));
        now = 0.4;
        assertTrue(centre(0).near(start, 1e-5f), "still waiting");
        assertEquals(0.5 + MOVE, scene.settledAt(), 1e-9);
    }

    @Test
    void placingAtOnceStopsEverything() {
        scene.cards(List.of(card(1, Lane.PLAYER_HAND)));
        scene.cards(List.of(card(1, Lane.PLAYER_MELEE)), Motion.of(TOKENS));
        scene.cards(List.of(card(1, Lane.PLAYER_RANGED)));
        assertFalse(scene.animating());
        assertTrue(centre(0).near(BoardLayout.cardPose(Lane.PLAYER_RANGED, 0, 1, 0).position(), 1e-5f));
    }

    @Test
    void aDraggedCardFloatsOverThePointerAndItsLaneClosesUp() {
        scene.cards(List.of(card(1, Lane.PLAYER_HAND), card(2, Lane.PLAYER_HAND), card(3, Lane.PLAYER_HAND)));
        var point = new Vec3(1, 0, 0.6f);
        scene.drag(2, point);
        now = 2;
        var dragged = centre(1);
        assertTrue(dragged.near(point.plus(new Vec3(0, SceneLayout.DRAG_HEIGHT, 0)), 1e-3f), dragged.toString());
        var slots = BoardLayout.cardPose(Lane.PLAYER_HAND, 1, 2, 0).position();
        assertTrue(centre(2).near(slots, 1e-3f), "the third card took the second's place");
        scene.drop();
        now = 4;
        assertTrue(centre(1).near(BoardLayout.cardPose(Lane.PLAYER_HAND, 1, 3, 0).position(), 1e-3f), "back in its slot");
    }

    @Test
    void aGapOpensWhereTheCardWouldLand() {
        scene.cards(List.of(card(1, Lane.PLAYER_MELEE), card(2, Lane.PLAYER_MELEE)));
        scene.gap(Optional.of(new Gap(Lane.PLAYER_MELEE, 1)));
        now = 2;
        assertTrue(centre(0).near(BoardLayout.cardPose(Lane.PLAYER_MELEE, 0, 3, 0).position(), 1e-3f));
        assertTrue(centre(1).near(BoardLayout.cardPose(Lane.PLAYER_MELEE, 2, 3, 0).position(), 1e-3f), "moved past the gap");
        scene.gap(Optional.empty());
        now = 4;
        assertTrue(centre(1).near(BoardLayout.cardPose(Lane.PLAYER_MELEE, 1, 2, 0).position(), 1e-3f));
    }

    @Test
    void theHandSpreadsAroundTheHoveredCard() {
        scene.cards(List.of(card(1, Lane.PLAYER_HAND), card(2, Lane.PLAYER_HAND), card(3, Lane.PLAYER_HAND)));
        scene.hover(OptionalInt.of(2));
        now = 2;
        float left = BoardLayout.cardPose(Lane.PLAYER_HAND, 0, 3, 0).position().x();
        float right = BoardLayout.cardPose(Lane.PLAYER_HAND, 2, 3, 0).position().x();
        assertEquals(left - SceneLayout.HAND_SPREAD, centre(0).x(), 1e-3);
        assertEquals(right + SceneLayout.HAND_SPREAD, centre(2).x(), 1e-3);
    }

    @Test
    void aCardLeavesItsTweenWithoutAJump() {
        // A move between rows eases in and out, so it arrives at rest (a play's slam does not).
        scene.cards(List.of(card(1, Lane.PLAYER_MELEE)));
        scene.cards(List.of(card(1, Lane.PLAYER_RANGED)), Motion.of(TOKENS));
        now = MOVE - 0.001;
        var almost = centre(0);
        now = MOVE + 0.001;
        assertTrue(centre(0).near(almost, 0.01f), "the spring takes over where the tween ends");
    }

    @Test
    void aRowsWeatherFrostsItsCardsLightsItAndLetsItsParticlesFall() {
        scene.cards(List.of(card(1, Lane.PLAYER_MELEE), card(2, Lane.PLAYER_RANGED), card(3, Lane.PLAYER_HAND)));
        scene.weather(Map.of(Lane.PLAYER_MELEE, Weather.FROST, Lane.OPPONENT_MELEE, Weather.CATACLYSM));
        now = 2;
        var instances = scene.instances();
        assertTrue(instances.get(0).surface().frost() > 0.5f, "the frosted row's card");
        assertEquals(0, instances.get(1).surface().frost(), "the next row's");
        assertEquals(0, instances.get(2).surface().frost(), "a hand card's");
        assertTrue(scene.vfx().lights().stream().anyMatch(light -> light.position().z() < 0), "the cataclysm's light");
        assertEquals(2, scene.volumes().size());
        assertTrue(scene.due(now).stream().anyMatch(burst -> burst.origin().z() == BoardLayout.laneZ(Lane.PLAYER_MELEE)),
                "snow over the row");
        assertEquals(Weather.FROST.code(), scene.ground()[8], "the player's melee row is third");
        long before = scene.revision();
        scene.strike(Lane.OPPONENT_MELEE, Weather.CATACLYSM);
        assertTrue(scene.revision() > before);
        assertTrue(scene.due(now).stream().anyMatch(burst -> burst.emitter().equals(Weather.CATACLYSM.preset().strike())));
        scene.cards(List.of());
        assertTrue(scene.volumes().isEmpty(), "placing cards at once clears the weather: a new match");
    }

    @Test
    void aCardLandsWithItsOwnDeployEntryAndCuesPlayTheirCardsMoment() {
        var lit = new MomentEntry(Coverage.OWN, Optional.empty(), Optional.empty(), Set.of(),
                List.of(new Layer.Light(new Vec3(2, 2, 2), 1.5f, 0.3f, 0, 0.5)), Optional.empty());
        scene.effects(CardEffects.of(List.of(new CardEntry(500, "Lamp", Map.of(CardMoment.DEPLOY, lit,
                CardMoment.ORDER, lit)))));
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_HAND), LOOK, 500),
                new SceneCard(2, Placement.in(Lane.PLAYER_HAND), LOOK)));
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), LOOK, 500),
                new SceneCard(2, Placement.in(Lane.PLAYER_MELEE), LOOK)), Motion.of(TOKENS));
        now = MOVE + 0.01;
        assertEquals(1, scene.vfx().lights().size(), "the landing of card 500 lights; the unknown card's does not");
        now = 5;
        scene.play(new VfxCue(EffectClass.ORDER, Flavor.PHYSICAL, 2).withCard(500));
        assertEquals(2, scene.vfx().lights().size(), "an Order's class light, and its entry's");
    }

    @Test
    void placingCardsAtOnceStartsANewEpochAndMovingThemDoesNot() {
        long epoch = scene.epoch();
        scene.cards(List.of(card(1, Lane.PLAYER_HAND)), Motion.of(TOKENS));
        assertEquals(epoch, scene.epoch(), "cards on their way");
        scene.cards(List.of(card(1, Lane.PLAYER_HAND)));
        assertEquals(epoch + 1, scene.epoch(), "everything let go, particles too");
    }
}
