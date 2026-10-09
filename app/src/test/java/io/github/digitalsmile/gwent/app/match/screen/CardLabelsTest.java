package io.github.digitalsmile.gwent.app.match.screen;

import io.github.digitalsmile.gwent.app.match.view.CardView;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.card.CardLook;
import io.github.digitalsmile.gwent.render.card.CardMesh;
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.scene.BoardScene;
import io.github.digitalsmile.gwent.render.scene.Placement;
import io.github.digitalsmile.gwent.render.scene.SceneCard;
import io.github.digitalsmile.gwent.render.vfx.EffectClass;
import io.github.digitalsmile.gwent.render.vfx.Flavor;
import io.github.digitalsmile.gwent.render.vfx.VfxCue;
import io.github.digitalsmile.gwent.render.token.ColorTokens;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardLabelsTest {

    private static final CardLook LOOK = new CardLook(0x354A66, false, 1);
    private static final LabelInks INKS = LabelInks.of(ColorTokens.bundled());

    @Test
    void unitsShowPowerInItsInkAndArmorAboveZero() {
        var scene = BoardScene.board();
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), LOOK),
                new SceneCard(2, Placement.in(Lane.PLAYER_MELEE), LOOK),
                new SceneCard(3, Placement.in(Lane.PLAYER_HAND), LOOK),
                new SceneCard(4, Placement.in(Lane.OPPONENT_HAND), LOOK)));
        var boosted = known(1, TestCards.unit(10, 3), 5, 0, Zone.MELEE);
        var armored = known(2, TestCards.unit(11, 4), 2, 3, Zone.MELEE);
        var special = known(3, TestCards.special(12), 0, 0, Zone.HAND);
        var hidden = new CardView(4, 1, Zone.HAND, Optional.empty());
        var labels = new CardLabels(() -> scene, () -> Map.of(1, boosted, 2, armored, 3, special, 4, hidden), INKS)
                .labels(16 / 9.0);
        assertEquals(List.of("5", "2", "3"), labels.stream().map(CardLabels.Label::text).toList(),
                "two powers and one armor; no power on a special, nothing on a hidden card");
        assertEquals(INKS.boosted(), labels.get(0).ink());
        assertEquals(INKS.damaged(), labels.get(1).ink());
        assertEquals(INKS.armor(), labels.get(2).ink());
        assertTrue(labels.get(2).fx() > labels.get(1).fx(), "armor sits right of the power badge");
        assertTrue(labels.stream().allMatch(l -> l.fx() > 0 && l.fx() < 1 && l.fy() > 0 && l.fy() < 1));
    }

    @Test
    void aCardWithChargesShowsThemAtTheBottomElseItsCooldown() {
        var scene = BoardScene.board();
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), LOOK),
                new SceneCard(2, Placement.in(Lane.PLAYER_MELEE), LOOK)));
        var def = TestCards.special(13);
        var charged = new CardView(1, 0, Zone.MELEE, Optional.of(new CardView.Known("A", def, 0, 0, List.of(), "", 2, 0)));
        var cooling = new CardView(2, 0, Zone.MELEE, Optional.of(new CardView.Known("B", def, 0, 0, List.of(), "", -1, 3)));
        var labels = new CardLabels(() -> scene, () -> Map.of(1, charged, 2, cooling), INKS).labels(16 / 9.0);
        assertEquals(List.of("2", "3"), labels.stream().map(CardLabels.Label::text).toList());
        assertTrue(labels.stream().allMatch(l -> l.ink() == INKS.counter()));
        var badge = scene.anchors(CardLabels.BADGE, 16 / 9.0).getFirst();
        assertTrue(labels.getFirst().fy() > badge.fy(), "below the power badge, at the bottom of the face");
    }

    @Test
    void aCardBurningAwayLosesItsLabels() {
        double[] now = {0};
        var scene = BoardScene.board(() -> now[0]);
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), LOOK),
                new SceneCard(2, Placement.in(Lane.PLAYER_MELEE), LOOK)));
        var def = TestCards.special(13);
        var first = new CardView(1, 0, Zone.MELEE, Optional.of(new CardView.Known("A", def, 0, 0, List.of(), "", 2, 0)));
        var second = new CardView(2, 0, Zone.MELEE, Optional.of(new CardView.Known("B", def, 0, 0, List.of(), "", 4, 0)));
        var labels = new CardLabels(() -> scene, () -> Map.of(1, first, 2, second), INKS);
        scene.play(new VfxCue(EffectClass.DESTROY, Flavor.FIRE, 1));
        assertEquals(List.of("2", "4"), labels.labels(16 / 9.0).stream().map(CardLabels.Label::text).toList(),
                "the pause at zero before the burn");
        now[0] = 0.3;
        assertEquals(List.of("4"), labels.labels(16 / 9.0).stream().map(CardLabels.Label::text).toList());
    }

    @Test
    void whenTheFacesDrawTheNumbersTheLabelsLeaveThemOut() {
        var scene = BoardScene.board();
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), LOOK),
                new SceneCard(2, Placement.in(Lane.PLAYER_MELEE), LOOK),
                new SceneCard(3, Placement.in(Lane.PLAYER_MELEE), LOOK)));
        var drawn = known(1, TestCards.unit(10, 3), 5, 2, Zone.MELEE);
        var written = known(2, TestCards.unit(11, 4), 23, 0, Zone.MELEE);
        var beyond = known(3, TestCards.unit(12, 4), 1000, 0, Zone.MELEE);
        var labels = new CardLabels(() -> scene, () -> Map.of(1, drawn, 2, written, 3, beyond), INKS, () -> true)
                .labels(16 / 9.0);
        assertEquals(List.of("1000"), labels.stream().map(CardLabels.Label::text).toList(),
                "gwent.one's digits draw 0 to 20 and the digit sheet up to 999 (ADR 0120); beyond, the label");
    }

    @Test
    void theHoveredCardsNameStandsAboveIt() {
        var scene = BoardScene.board();
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_MELEE), LOOK),
                new SceneCard(4, Placement.in(Lane.OPPONENT_HAND), LOOK)));
        var views = Map.of(1, known(1, TestCards.unit(10, 3), 3, 0, Zone.MELEE),
                4, new CardView(4, 1, Zone.HAND, Optional.empty()));
        var labels = new CardLabels(() -> scene, () -> views, INKS);
        assertTrue(labels.nameTag(16 / 9.0).isEmpty(), "nothing hovered");
        scene.hover(OptionalInt.of(1));
        var tag = labels.nameTag(16 / 9.0).orElseThrow();
        assertEquals("Card 10", tag.name());
        var centre = scene.anchors(Vec3.ZERO, 16 / 9.0).getFirst();
        assertTrue(tag.fy() < centre.fy(), "at the card's top");
        scene.hover(OptionalInt.of(4));
        assertTrue(labels.nameTag(16 / 9.0).isEmpty(), "a hidden card keeps its name");
    }

    @Test
    void theHoveredCardsAbilityStandsBelowIt() {
        var scene = BoardScene.board();
        scene.cards(List.of(new SceneCard(1, Placement.in(Lane.PLAYER_HAND), LOOK),
                new SceneCard(2, Placement.in(Lane.PLAYER_HAND), LOOK),
                new SceneCard(4, Placement.in(Lane.OPPONENT_HAND), LOOK)));
        var def = TestCards.unit(10, 3);
        var views = Map.of(1, new CardView(1, 0, Zone.HAND, Optional.of(new CardView.Known("Card 10", def, 3, 0, List.of(),
                        "Deploy: boost self by 2."))),
                2, known(2, TestCards.unit(11, 3), 3, 0, Zone.HAND),
                4, new CardView(4, 1, Zone.HAND, Optional.empty()));
        var labels = new CardLabels(() -> scene, () -> views, INKS);
        assertTrue(labels.abilityTag(16 / 9.0).isEmpty(), "nothing hovered");
        scene.hover(OptionalInt.of(1));
        var tag = labels.abilityTag(16 / 9.0).orElseThrow();
        assertEquals("Deploy: boost self by 2.", tag.text());
        var centre = scene.anchors(Vec3.ZERO, 16 / 9.0).getFirst();
        var bottom = scene.anchors(new Vec3(0, -CardMesh.HEIGHT / 2, CardMesh.THICKNESS / 2), 16 / 9.0).getFirst();
        assertTrue(tag.top() < centre.fy() && tag.bottom() >= bottom.fy() - 1e-4, "the card's bounds");
        assertTrue(tag.left() < centre.fx() && tag.right() > centre.fx());
        // In a tall view there is room below the card: the box stands there, centred, at least the
        // view's share wide (ADR 0124).
        var box = CardLabels.abilityBox(tag, 1600, 4000, (text, size) -> text.length() * size / 2);
        assertTrue(box.top() >= tag.bottom() * 4000, "below the card");
        assertEquals((tag.left() + tag.right()) / 2 * 1600, box.left() + box.width() / 2, 1e-3, "centred under it");
        assertTrue(box.width() >= CardLabels.ABILITY_WIDTH * 1600 - 1e-9);
        // In a short one it moves up only as far as keeps it on the screen.
        var low = CardLabels.abilityBox(new CardLabels.AbilityTag(0.4f, 0.7f, 0.5f, 0.98f, tag.text()), 1600, 900,
                (text, size) -> text.length() * size / 2);
        assertEquals(900 * (1 - CardLabels.ABILITY_MARGIN), low.top() + low.height(), 1e-6);
        scene.hover(OptionalInt.of(2));
        assertTrue(labels.abilityTag(16 / 9.0).isEmpty(), "no ability, no box");
        scene.hover(OptionalInt.of(4));
        assertTrue(labels.abilityTag(16 / 9.0).isEmpty(), "a hidden card keeps its text");
    }

    private static CardView known(int id, CardDef def, int power, int armor, Zone zone) {
        return new CardView(id, 0, zone, Optional.of(new CardView.Known("Card " + def.id(), def, power, armor, List.of(), "")));
    }
}
