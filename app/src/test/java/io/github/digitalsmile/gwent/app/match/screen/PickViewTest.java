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
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.hud.Command;
import io.github.digitalsmile.gwent.app.match.inspect.CardDetails;
import io.github.digitalsmile.gwent.app.match.pick.Pick;
import io.github.digitalsmile.gwent.app.match.pick.PickCard;
import io.github.digitalsmile.gwent.render.token.ColorTokens;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.EndMulligan;
import io.github.digitalsmile.gwent.rules.action.Action.Mulligan;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The card picker in a Goldberry offscreen session: its cards and buttons, a press submitting the
/// card's action, a card that cannot be picked or a busy picker refusing presses, the hide button.
class PickViewTest {

    private static final LabelInks INKS = LabelInks.of(ColorTokens.bundled());
    private static final CardDetails.Stats STATS = new CardDetails.Stats(true, 5, 4, 0, 6, false);

    private static Pick pick(int cards) {
        var list = new ArrayList<PickCard>();
        for (int i = 0; i < cards; i++) {
            list.add(new PickCard(i, 100 + i, "Card " + i, STATS, i == 1 ? Optional.empty() : Optional.of(new Mulligan(i))));
        }
        return new Pick(Pick.Kind.MULLIGAN, "Mulligan", "Click a card to swap it.", list,
                List.of(new Command("Done", new EndMulligan())));
    }

    private static Offscreen screen() {
        var sheets = new ArrayList<Stylesheet>(Controls.stylesheets(Theme.NORD_DARK));
        sheets.add(Stylesheet.resource(CascadeLayer.APPLICATION, MatchScreen.class, "match.css"));
        return Offscreen.of(1600, 900).stylesheets(sheets);
    }

    @Test
    void aPressPicksACardAndTheCommandsAndHideWork() throws IOException {
        var submitted = new ArrayList<Action>();
        var hidden = new AtomicBoolean();
        var view = PickView.of(pick(10), _ -> Optional.empty(), Texts.english(), INKS, false, submitted::add,
                () -> hidden.set(true));
        try (var session = screen().session(view)) {
            session.frame();
            assertTrue(session.byId(PickView.PANEL).isPresent());
            assertTrue(session.byId(PickView.cardId(9)).isPresent(), "ten cards");
            var first = session.byId(PickView.cardId(0)).orElseThrow();
            var sixth = session.byId(PickView.cardId(5)).orElseThrow();
            assertTrue(region(session, sixth).top() > region(session, first).top(), "five to a row");
            assertEquals(region(session, sixth).left(), region(session, first).left(), 1e-3, "in columns");
            session.click(first);
            session.click(session.byId(PickView.cardId(1)).orElseThrow());
            assertEquals(List.of(new Mulligan(0)), submitted, "the card that cannot be picked refuses the press");
            session.click(session.byId(PickView.HIDE).orElseThrow());
            assertTrue(hidden.get());
            var out = Path.of("build", "reports", "pick-view.png");
            Files.createDirectories(out.getParent());
            Files.write(out, session.frame().encodePng());
        }
    }

    private static HitTest.Region region(Session session, Element element) {
        return session.regions().stream().filter(region -> region.owner() == element).findFirst().orElseThrow();
    }

    @Test
    void aBusyPickerRefusesPresses() {
        var submitted = new ArrayList<Action>();
        var view = PickView.of(pick(3), _ -> Optional.empty(), Texts.english(), INKS, true, submitted::add, () -> {
        });
        try (var session = screen().session(view)) {
            session.frame();
            session.click(session.byId(PickView.cardId(0)).orElseThrow());
            assertTrue(submitted.isEmpty());
        }
    }

    @Test
    void hiddenItIsOneButtonThatBringsItBack() {
        var shown = new AtomicBoolean();
        try (var session = screen().session(PickView.hidden(Texts.english(), () -> shown.set(true)))) {
            session.frame();
            session.click(session.byId(PickView.SHOW).orElseThrow());
            assertTrue(shown.get());
        }
    }

    @Test
    void aYesNoQuestionShowsItsAnswersAndNoCards() {
        var submitted = new ArrayList<Action>();
        var yes = new Choose(List.of(1));
        var question = new Pick(Pick.Kind.CHOICE, "Card 10: yes or no?", "yes or no?", List.of(),
                List.of(new Command("Yes", yes), new Command("No", new Choose(List.of(0)))));
        var view = PickView.of(question, _ -> Optional.empty(), Texts.english(), INKS, false, submitted::add, () -> {
        });
        try (var session = screen().session(view)) {
            session.frame();
            assertTrue(session.byId(PickView.CARDS).isEmpty(), "no cards");
            session.click(session.byRole(Role.BUTTON, "Yes").orElseThrow());
            assertEquals(List.of(yes), submitted);
        }
    }
}
