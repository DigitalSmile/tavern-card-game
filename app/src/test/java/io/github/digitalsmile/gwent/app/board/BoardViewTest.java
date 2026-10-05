package io.github.digitalsmile.gwent.app.board;

import dev.goldberry.bind.Property;
import dev.goldberry.css.Stylesheet;
import dev.goldberry.css.Theme;
import dev.goldberry.css.cascade.CascadeLayer;
import dev.goldberry.input.event.PointerEvent;
import dev.goldberry.input.hit.HitTest;
import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.Element;
import dev.goldberry.widgets.Controls;
import io.github.digitalsmile.gwent.app.demo.DemoBoardFixture;
import io.github.digitalsmile.gwent.render.card.CardLook;
import io.github.digitalsmile.gwent.render.math.Mat4;
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.scene.Placement;
import io.github.digitalsmile.gwent.render.scene.SceneCard;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The fall-through of Spike A in a Goldberry offscreen session, which routes the pointer as a
/// window does (ADR 0038). There is no GPU here, so the canvas paints Goldberry's notice; what is
/// tested is who hears the pointer.
class BoardViewTest {

    private static final int WIDTH = 1600;
    private static final int HEIGHT = 900;
    private static final double ASPECT = WIDTH / (double) HEIGHT;

    private Session session;
    private BoardView.BoardState state;

    @BeforeEach
    void open() {
        var sheets = new ArrayList<Stylesheet>(Controls.stylesheets(Theme.NORD_DARK));
        sheets.add(Stylesheet.resource(CascadeLayer.APPLICATION, BoardView.class, "board.css"));
        session = Offscreen.of(WIDTH, HEIGHT).stylesheets(sheets)
                .session(new BoardView(DemoBoardFixture.board(), Property.of("offscreen"), _ -> {
                }, Optional.empty()));
        session.frame();
        var root = session.byId(BoardView.ROOT).orElseThrow();
        state = (BoardView.BoardState) ((Element) root.parent()).state().orElseThrow();
    }

    @AfterEach
    void close() {
        session.close();
    }

    @Test
    void theSceneAndItsCanvasFillTheWindow() {
        for (var id : List.of(BoardView.ROOT, BoardView.CANVAS)) {
            var region = region(id);
            assertEquals(0, region.left(), id);
            assertEquals(0, region.top(), id);
            assertEquals(WIDTH, region.width(), id);
            assertEquals(HEIGHT, region.height(), id);
        }
    }

    @Test
    void aClickOnACardSelectsItAndASecondClickClearsIt() {
        var card = state.scene().cards().getFirst();
        clickOn(0);
        assertEquals(OptionalInt.of(card.key()), state.scene().selected());
        assertTrue(state.status().selected().startsWith("Unit 1"), state.status().selected());
        assertEquals(state.status().selected(), state.status().lastClick());
        clickOn(0);
        assertTrue(state.scene().selected().isEmpty());
    }

    @Test
    void aClickOnTheSurfaceClearsTheSelection() {
        clickOn(0);
        var centre = state.scene().camera().screen(Vec3.ZERO, ASPECT);
        session.click(centre.x() * WIDTH, centre.y() * HEIGHT);
        assertTrue(state.scene().selected().isEmpty());
        assertEquals("the board", state.status().lastClick());
    }

    @Test
    void aButtonKeepsItsClickFromTheScene() {
        clickOn(0);
        var before = state.status();
        session.click(BoardHud.PASS);
        session.click(BoardHud.END_TURN);
        session.click(BoardHud.END_TURN);
        assertEquals(1, state.status().passes());
        assertEquals(2, state.status().turnsEnded());
        assertEquals(before.lastClick(), state.status().lastClick(), "the scene heard none of them");
        assertEquals(before.selected(), state.status().selected());
    }

    @Test
    void hoverFindsTheCardUnderThePointer() {
        hoverOn(3);
        assertEquals(OptionalInt.of(state.scene().cards().get(3).key()), state.scene().hovered());
        assertTrue(state.status().hovered().startsWith("Unit"), state.status().hovered());
        state.left();
        assertTrue(state.scene().hovered().isEmpty());
    }

    /// The point of the spike's routing: text over the board lets the pointer through, a panel
    /// does not, and a card behind the panel is not left hovered when the pointer moves onto it.
    @Test
    void thePointerFallsThroughTextButNotThroughAPanel() {
        var underText = cardUnder(BoardHud.STATUS, 1000);
        var underPanel = cardUnder(BoardHud.ACTIONS, 1001);
        state.scene().cards(List.of(underText, underPanel));
        assertTrue(state.scene().pick(fraction(BoardHud.ACTIONS)[0], fraction(BoardHud.ACTIONS)[1], ASPECT)
                .isPresent(), "a card is behind the panel");

        session.hover(BoardHud.STATUS);
        assertEquals(OptionalInt.of(1000), state.scene().hovered(), "text lets the move through");
        session.hover(BoardHud.ACTIONS);
        assertTrue(state.scene().hovered().isEmpty(), "the panel keeps the move, and the hover goes");

        clickAt(BoardHud.STATUS);
        assertEquals(OptionalInt.of(1000), state.scene().selected(), "text lets the click through");
        clickAt(BoardHud.ACTIONS);
        assertEquals(OptionalInt.of(1000), state.scene().selected(), "the panel keeps the click");
    }

    @Test
    void aSecondaryClickClearsTheSelection() {
        clickOn(0);
        var centre = screenOf(0);
        state.clicked(PointerEvent.Button.SECONDARY, new ScenePoint(centre.x(), centre.y(), ASPECT));
        assertTrue(state.scene().selected().isEmpty());
        assertTrue(state.status().lastClick().endsWith("(secondary)"), state.status().lastClick());
    }

    private void clickOn(int index) {
        var screen = screenOf(index);
        session.click(screen.x() * WIDTH, screen.y() * HEIGHT);
    }

    /// A click at the middle of `id`'s box, on whatever is drawn there.
    private void clickAt(String id) {
        var at = fraction(id);
        session.click((float) at[0] * WIDTH, (float) at[1] * HEIGHT);
    }

    private void hoverOn(int index) {
        var screen = screenOf(index);
        session.hover(screen.x() * WIDTH, screen.y() * HEIGHT);
    }

    private Vec3 screenOf(int index) {
        var centre = state.scene().instances().get(index).model().transformPoint(Vec3.ZERO);
        return state.scene().camera().screen(centre, ASPECT);
    }

    /// A large card lying on the surface right under the middle of the widget `id`.
    private SceneCard cardUnder(String id, int key) {
        var at = fraction(id);
        var ray = state.scene().camera().ray(at[0], at[1], ASPECT);
        var onSurface = ray.at(-ray.origin().y() / ray.direction().y());
        var pose = Mat4.translation(onSurface.plus(new Vec3(0, 0.01f, 0)))
                .times(Mat4.rotationX(-Math.PI / 2))
                .times(Mat4.scaling(2));
        return new SceneCard(key, Placement.at(pose), new CardLook(0x808080, false, key));
    }

    private double[] fraction(String id) {
        var region = region(id);
        return new double[] {(region.left() + region.width() / 2) / WIDTH, (region.top() + region.height() / 2) / HEIGHT};
    }

    private HitTest.Region region(String id) {
        var element = session.byId(id).orElseThrow();
        return session.regions().stream().filter(region -> region.owner() == element).findFirst().orElseThrow();
    }
}
