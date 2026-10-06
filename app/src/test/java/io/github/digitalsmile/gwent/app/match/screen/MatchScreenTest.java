package io.github.digitalsmile.gwent.app.match.screen;

import dev.goldberry.css.Stylesheet;
import dev.goldberry.css.Theme;
import dev.goldberry.css.cascade.CascadeLayer;
import dev.goldberry.input.hit.HitTest;
import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.Element;
import dev.goldberry.widget.semantics.Role;
import dev.goldberry.widgets.Controls;
import io.github.digitalsmile.gwent.app.match.AiTurn;
import io.github.digitalsmile.gwent.app.match.MatchFixture;
import io.github.digitalsmile.gwent.app.match.MatchSession;
import io.github.digitalsmile.gwent.render.board.BoardLayout;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.token.ColorTokens;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.state.Phase;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The match screen in a Goldberry offscreen session (ADR 0043): the real widget tree, the pointer
/// routed as in a window. No GPU here, so the 3D canvas paints Goldberry's notice; the overlay and
/// the routing are what is tested. The AI's moves wait in a queue until the test answers them.
class MatchScreenTest {

    private static final int WIDTH = 1600;
    private static final int HEIGHT = 900;
    private static final double ASPECT = WIDTH / (double) HEIGHT;

    private final Deque<Pending> pending = new ArrayDeque<>();
    private Session session;
    private MatchScreen.ScreenState state;

    private record Pending(AiTurn turn, Consumer<Action> answer) {
    }

    @BeforeEach
    void open() {
        var sheets = new ArrayList<Stylesheet>(Controls.stylesheets(Theme.NORD_DARK));
        sheets.add(Stylesheet.resource(CascadeLayer.APPLICATION, MatchScreen.class, "match.css"));
        AiRunner queued = (turn, answer) -> pending.add(new Pending(turn, answer));
        session = Offscreen.of(WIDTH, HEIGHT).stylesheets(sheets).session(new MatchScreen(
                () -> MatchFixture.controller(MatchFixture.vanilla(61)), queued, LabelInks.of(ColorTokens.bundled()),
                Optional.empty()));
        session.frame();
        var root = session.byId(MatchScreen.ROOT).orElseThrow();
        state = (MatchScreen.ScreenState) ((Element) root.parent()).state().orElseThrow();
    }

    @AfterEach
    void close() {
        session.close();
    }

    @Test
    void theSceneAndTheNumbersFillTheWindow() {
        for (var id : List.of(MatchScreen.ROOT, MatchScreen.CANVAS, MatchScreen.LABELS)) {
            var region = region(id);
            assertEquals(WIDTH, region.width(), id);
            assertEquals(HEIGHT, region.height(), id);
        }
        assertTrue(session.byId(MatchHud.INFO).isPresent());
        assertEquals(state.controller().table().cards().size(), state.scene().cards().size());
    }

    @Test
    void aWholeRoundIsPlayedWithClicksAndButtons() throws IOException {
        var match = state.controller().session();
        answerTheAi();
        assertTrue(match.humanToAct());
        assertEquals(Phase.MULLIGAN, match.state().phase());
        session.click(button("Done"));
        answerTheAi();
        assertEquals(Phase.PLAYING, match.state().phase());

        int card = match.state().cards(MatchSession.HUMAN, Zone.HAND)[0];
        clickOnCard(card);
        assertEquals(OptionalInt.of(card), state.scene().selected(), "picked up");
        clickOnLane(Lane.PLAYER_MELEE);
        assertEquals(Zone.MELEE, match.state().zoneOf(card), "played where it was dropped");
        writeFrame("match-screen-turn.png");

        answerTheAi();
        session.click(button("Pass"));
        answerTheAi();
        assertTrue(match.state().round() >= 2 || match.isOver() || match.state().hasPassed(MatchSession.HUMAN));
    }

    /// Answers the AI's queued moves until it is the human's turn.
    private void answerTheAi() {
        for (int i = 0; i < 100 && !pending.isEmpty(); i++) {
            var next = pending.poll();
            next.answer().accept(next.turn().search().get());
            session.frame();
        }
    }

    private Element button(String label) {
        session.frame();
        return session.byRole(Role.BUTTON, label).orElseThrow(() -> new AssertionError("no button " + label));
    }

    private void clickOnCard(int key) {
        var index = state.scene().cards().stream().map(c -> c.key()).toList().indexOf(key);
        var centre = state.scene().instances().get(index).model().transformPoint(Vec3.ZERO);
        var screen = state.scene().camera().screen(centre, ASPECT);
        session.click(screen.x() * WIDTH, screen.y() * HEIGHT);
    }

    private void clickOnLane(Lane lane) {
        var point = new Vec3(BoardLayout.ROW_HALF_WIDTH - 0.2f, 0, BoardLayout.laneZ(lane));
        var screen = state.scene().camera().screen(point, ASPECT);
        session.click(screen.x() * WIDTH, screen.y() * HEIGHT);
    }

    private void writeFrame(String name) throws IOException {
        var out = Path.of("build", "reports", name);
        Files.createDirectories(out.getParent());
        Files.write(out, session.frame().encodePng());
    }

    private HitTest.Region region(String id) {
        var element = session.byId(id).orElseThrow();
        return session.regions().stream().filter(region -> region.owner() == element).findFirst().orElseThrow();
    }
}
