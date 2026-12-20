package io.github.digitalsmile.tavern.app.lab;

import dev.goldberry.css.Stylesheet;
import dev.goldberry.css.Theme;
import dev.goldberry.css.cascade.CascadeLayer;
import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.Element;
import dev.goldberry.widget.semantics.Role;
import dev.goldberry.widgets.Controls;
import io.github.digitalsmile.tavern.app.card.face.CardFaces;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.render.quality.Quality;
import io.github.digitalsmile.tavern.render.quality.Tier;
import io.github.digitalsmile.tavern.render.vfx.card.CardMoment;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.util.ArrayList;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The lab on the game's entries and the real dump (ADR 0071).
@Tag("data")
class LabScreenTest {

    private Session session;

    @AfterEach
    void close() {
        if (session != null) {
            session.close();
        }
    }

    private LabScreen.LabState open(LabEntries entries, OptionalInt card) {
        var sheets = new ArrayList<Stylesheet>(Controls.stylesheets(Theme.NORD_DARK));
        sheets.add(Stylesheet.resource(CascadeLayer.APPLICATION, LabScreen.class, "lab.css"));
        var data = CardData.standard();
        session = Offscreen.of(1280, 720).stylesheets(sheets).session(new LabScreen(entries, id -> data.pool().find(id),
                data::name, CardFaces.NONE, Quality.of(Tier.LOW), card));
        session.frame();
        var root = session.byId(LabScreen.ROOT).orElseThrow();
        return (LabScreen.LabState) ((Element) root.parent()).state().orElseThrow();
    }

    @Test
    void itPlaysTheChosenCardsMomentOnTheTestBoard() {
        var state = open(LabEntries.bundled(), OptionalInt.of(122101));
        var subject = state.subject().orElseThrow();
        assertEquals(122101, subject.def().id());
        assertEquals(CardMoment.DEPLOY, subject.moment(), "its first moment");
        assertTrue(state.scene().cards().stream().anyMatch(card -> card.key() == LabBoard.SUBJECT && card.card() == 122101));
        assertTrue(state.budget().contains("within budget"), state.budget());
        assertTrue(state.reference().contains("no capture"), state.reference());
        assertTrue(state.player().playing());
        session.click(session.byRole(Role.BUTTON, "Pause").orElseThrow());
        session.frame();
        assertFalse(state.player().playing());
        session.click(session.byId(LabScreen.NEXT).orElseThrow());
        session.frame();
        assertTrue(state.subject().orElseThrow().def().id() != 122101, "the next card");
        session.click(session.byId(LabScreen.PREVIOUS).orElseThrow());
        session.frame();
        assertEquals(122101, state.subject().orElseThrow().def().id());
    }

    @Test
    void aLoopingEffectStartsAgainAndTheEpochFollows() {
        var state = open(LabEntries.bundled(), OptionalInt.of(202148));
        assertEquals(CardMoment.LEADER, state.subject().orElseThrow().moment());
        long epoch = state.scene().epoch();
        session.advance(Duration.ofMillis(Math.round(state.player().length() * 1000) + 300));
        session.frame();
        assertTrue(state.scene().epoch() > epoch, "the board placed again for the next round of the loop");
    }

    @Test
    void savingAnEntryPlaysItAgain(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("122101.json"), """
                {"card": 122101, "moments": {"deploy": {"coverage": "class"}}}""");
        var state = open(LabEntries.watching(dir), OptionalInt.empty());
        assertTrue(state.budget().contains("0.90 s"), state.budget());
        Files.writeString(dir.resolve("122101.json"), """
                {"card": 122101, "moments": {"deploy": {"coverage": "own",
                  "layers": [{"type": "shake", "amplitude": 0.01, "at": 0, "duration": 1.8}]}}}""");
        Files.setLastModifiedTime(dir.resolve("122101.json"),
                FileTime.fromMillis(System.currentTimeMillis() + 5000));
        for (int i = 0; i < LabScreen.POLL_TICKS; i++) {
            state.tick();
        }
        assertTrue(state.budget().contains("1.80 s"), "the new entry plays: " + state.budget());
    }
}
