package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.css.Stylesheet;
import dev.goldberry.css.Theme;
import dev.goldberry.css.cascade.CascadeLayer;
import dev.goldberry.input.hit.HitTest;
import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.Element;
import dev.goldberry.widget.semantics.Role;
import dev.goldberry.widgets.Controls;
import dev.goldberry.widgets.controls.pressable.Pressable;
import dev.goldberry.widgets.text.RichText;
import dev.goldberry.widgets.text.Run;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.hud.Command;
import io.github.digitalsmile.tavern.app.match.inspect.CardDetails;
import io.github.digitalsmile.tavern.app.match.pick.Pick;
import io.github.digitalsmile.tavern.app.match.pick.PickCard;
import io.github.digitalsmile.tavern.render.token.ColorTokens;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Mulligan;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The card picker in a Goldberry offscreen session: its cards and buttons, a press submitting the
/// card's action, a card that cannot be picked or a busy picker refusing presses, the hide button,
/// and the pane reading out the card the pointer is on (ADR 0151).
class PickViewTest {

    private static final LabelInks INKS = LabelInks.of(ColorTokens.bundled());
    private static final CardDetails.Stats STATS = new CardDetails.Stats(true, 5, 4, 0, 6, false);

    private static CardDetails details(int i) {
        return new CardDetails(i, 100 + i, "Card " + i, "Unit · Bronze · Neutral · common", "Soldier", "your hand",
                STATS, "Deploy: Boost self by " + i + ".", "<keyword=deploy>Deploy</keyword>: Boost self by " + i + ".",
                List.of(new CardDetails.Explained("Deploy", "Ability is triggered when this card is placed.")),
                List.of(), "");
    }

    private static Pick pick(int cards) {
        var list = new ArrayList<PickCard>();
        for (int i = 0; i < cards; i++) {
            list.add(new PickCard(i, details(i), i == 1 ? Optional.empty() : Optional.of(new Mulligan(i))));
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
                () -> hidden.set(true), 0, _ -> {
                });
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
    void thePaneReadsOutTheCardItIsGivenWithItsAbilityAndKeywords() {
        var view = PickView.of(pick(10), _ -> Optional.empty(), Texts.english(), INKS, false, _ -> {
        }, () -> {
        }, 3, _ -> {
        });
        try (var session = screen().session(view)) {
            session.frame();
            assertEquals("Card 3", text(session, PickView.READ_NAME));
            var ability = session.byId(PickView.READ_ABILITY).orElseThrow();
            var words = ((RichText) ability.children().getFirst().widget()).runs().stream().map(Run::text)
                    .reduce("", String::concat);
            assertEquals("Deploy: Boost self by 3.", words);
            var pane = region(session, session.byId(PickView.READ).orElseThrow());
            var cards = region(session, session.byId(PickView.CARDS).orElseThrow());
            assertTrue(pane.left() >= cards.left() + cards.width(), "at the right of the cards");
            assertTrue(session.byId(PickView.cardId(3)).orElseThrow().widget() instanceof Pressable card
                    && card.classes().contains("pick-card-read"), "the card read out is marked");
            assertTrue(session.overruns().stream().noneMatch(overrun -> overrun.toString().contains("pick")),
                    session.overruns().toString());
        }
        var past = PickView.of(pick(2), _ -> Optional.empty(), Texts.english(), INKS, false, _ -> {
        }, () -> {
        }, 7, _ -> {
        });
        try (var session = screen().session(past)) {
            session.frame();
            assertEquals("Card 1", text(session, PickView.READ_NAME), "past the last card: the last");
        }
    }

    @Test
    void thePanelKeepsItsSizeWhicheverCardItReads() {
        var list = new ArrayList<PickCard>();
        list.add(new PickCard(0, new CardDetails(0, 100, "Short", "Unit", "", "your hand", STATS, "", "", List.of(),
                List.of(), ""), Optional.of(new Mulligan(0))));
        var keywords = new ArrayList<CardDetails.Explained>();
        for (int i = 0; i < 12; i++) {
            keywords.add(new CardDetails.Explained("Keyword " + i, "What keyword " + i + " means, at some length."));
        }
        list.add(new PickCard(1, new CardDetails(1, 101, "A card with a long name that wraps", "Unit · Gold",
                "Soldier, Aristocrat", "your hand", STATS, "Deploy: " + "Boost self by 1. ".repeat(20), "", keywords,
                List.of(), ""), Optional.of(new Mulligan(1))));
        var pick = new Pick(Pick.Kind.MULLIGAN, "Mulligan", "Click a card to swap it.", list,
                List.of(new Command("Done", new EndMulligan())));
        var sizes = new ArrayList<String>();
        for (int reading : new int[]{0, 1}) {
            var view = PickView.of(pick, _ -> Optional.empty(), Texts.english(), INKS, false, _ -> {
            }, () -> {
            }, reading, _ -> {
            });
            try (var session = screen().session(view)) {
                session.frame();
                var panel = region(session, session.byId(PickView.PANEL).orElseThrow());
                sizes.add(panel.left() + " " + panel.top() + " " + panel.width() + " " + panel.height());
            }
        }
        assertEquals(sizes.getFirst(), sizes.getLast(), "no jump between a short card and a long one (ADR 0153)");
    }

    @Test
    void thePointerOnACardAsksForItToBeReadOut() {
        var read = new ArrayList<Integer>();
        var view = PickView.of(pick(10), _ -> Optional.empty(), Texts.english(), INKS, false, _ -> {
        }, () -> {
        }, 0, read::add);
        try (var session = screen().session(view)) {
            session.frame();
            var seventh = region(session, session.byId(PickView.cardId(7)).orElseThrow());
            session.router().pointerMoved(seventh.left() + seventh.width() / 2, seventh.top() + 20);
            session.router().pointerMoved(seventh.left() + seventh.width() / 2 + 3, seventh.top() + 24);
            assertFalse(read.isEmpty(), "told as the pointer comes onto it");
            assertTrue(read.stream().allMatch(index -> index == 7), read.toString());
            var second = region(session, session.byId(PickView.cardId(1)).orElseThrow());
            session.router().pointerMoved(second.left() + 10, second.top() + 10);
            assertEquals(1, read.getLast(), "a card that cannot be picked is read out too");
        }
    }

    private static String text(Session session, String id) {
        return ((Text) session.byId(id).orElseThrow().widget()).content();
    }

    @Test
    void aBusyPickerRefusesPresses() {
        var submitted = new ArrayList<Action>();
        var view = PickView.of(pick(3), _ -> Optional.empty(), Texts.english(), INKS, true, submitted::add, () -> {
        }, 0, _ -> {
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
        }, 0, _ -> {
        });
        try (var session = screen().session(view)) {
            session.frame();
            assertTrue(session.byId(PickView.CARDS).isEmpty(), "no cards");
            assertTrue(session.byId(PickView.READ).isEmpty(), "and nothing to read out");
            session.click(session.byRole(Role.BUTTON, "Yes").orElseThrow());
            assertEquals(List.of(yes), submitted);
        }
    }
}
