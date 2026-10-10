package io.github.digitalsmile.gwent.app.match.screen;

import dev.goldberry.widget.Widget;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.text.Text;
import dev.goldberry.input.hit.HitTest;
import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.Element;
import dev.goldberry.widget.semantics.Role;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Stack;
import io.github.digitalsmile.gwent.app.character.AvatarSet;
import io.github.digitalsmile.gwent.app.character.AvatarView;
import io.github.digitalsmile.gwent.app.character.SeatedCharacter;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.hud.MatchResult;
import io.github.digitalsmile.gwent.app.match.hud.MatchStatus;
import io.github.digitalsmile.gwent.app.theme.GwentStyle;
import io.github.digitalsmile.gwent.app.theme.font.GameFace;
import io.github.digitalsmile.gwent.roster.character.Roster;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/// The HUD's widgets (ADR 0043, ADR 0046): here, the Character across the table (ADR 0136).
class MatchHudTest {

    private static final MatchStatus STATUS = new MatchStatus(1, "Your turn", List.of(), List.of(), Optional.empty(),
            Optional.empty());
    private static final Path AVATAR = Path.of("avatars/zyvik.png");

    /// The texts of `column` and of the columns in it, in order.
    private static List<String> texts(Column column) {
        var out = new ArrayList<String>();
        for (var child : column.children()) {
            if (child instanceof Text text) {
                out.add(text.content());
            } else if (child instanceof Column inner) {
                out.addAll(texts(inner));
            }
        }
        return out;
    }

    private static Optional<Widget> opponent(List<Widget> widgets) {
        return widgets.stream().filter(widget -> widget instanceof Column column
                && MatchHud.OPPONENT.equals(column.attributes().id())).findFirst();
    }

    @Test
    void theCharacterAcrossTheTableShowsItsAvatarOverItsNameAndTitle() {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var widgets = MatchHud.of(STATUS, Texts.english(), () -> {
        }, false, false, Optional.of(new SeatedCharacter(zyvik, Optional.of(AVATAR))), Optional.empty());
        var column = assertInstanceOf(Column.class, opponent(widgets).orElseThrow());
        assertTrue(column.classes().contains("match-text"), "placed by match.css, the pointer let through");
        var avatar = column.children().getFirst();
        assertTrue(AvatarView.shows(avatar, AVATAR));
        assertEquals(List.of("Zyvik", "Kaedweni sergeant"), texts(column));
    }

    @Test
    void itsNameAndTitleFollowTheLanguageAndStandAloneWithoutAnAvatar() {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var column = assertInstanceOf(Column.class,
                MatchHud.opponent(new SeatedCharacter(zyvik, Optional.empty()), Texts.of(Language.RUSSIAN)));
        assertEquals(1, column.children().size(), "no avatar: the plate alone");
        assertEquals(List.of(zyvik.name().in("ru"), zyvik.title().in("ru")), texts(column));
    }

    @Test
    void theAvatarIsLargeAndStepsWithTheWindow() {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var avatar = AvatarSet.locate().of(zyvik);
        assumeTrue(avatar.isPresent(), "the art set's avatars");
        var sizes = new ArrayList<Float>();
        for (var window : new int[][]{{1920, 1080}, {1600, 900}, {1280, 720}}) {
            var view = new Stack(List.of(MatchHud.opponent(new SeatedCharacter(zyvik, avatar), Texts.english())),
                    Attributes.NONE);
            try (var session = Offscreen.of(window[0], window[1]).stylesheets(GwentStyle.stylesheets())
                    .fonts(GameFace.sources()).session(view)) {
                session.frame();
                var picture = session.byId(MatchHud.OPPONENT_AVATAR).orElseThrow();
                var region = session.regions().stream().filter(found -> found.owner() == picture).findFirst()
                        .orElseThrow();
                sizes.add(region.width());
                assertTrue(region.left() + region.width() <= window[0], "in the window");
            }
        }
        assertEquals(List.of(240f, 200f, 156f), sizes, "ADR 0157");
    }

    @Test
    void theResultIsLargeWithItsRoundsInATableAndTwoWaysOn() {
        var result = new MatchResult(MatchResult.Verdict.VICTORY, "You win the match",
                List.of(new MatchResult.RoundScore(1, 30, 63), new MatchResult.RoundScore(2, 41, 20),
                        new MatchResult.RoundScore(3, 52, 50)), 2, 1, List.of("Score: 40 points"));
        var again = new AtomicInteger();
        var left = new AtomicInteger();
        var heights = new ArrayList<Float>();
        for (var window : new int[][]{{1920, 1080}, {1280, 720}}) {
            var view = new Stack(List.of(MatchHud.result(result, Texts.english(), again::incrementAndGet,
                    Optional.of(left::incrementAndGet))), Attributes.NONE);
            try (var session = Offscreen.of(window[0], window[1]).stylesheets(GwentStyle.stylesheets())
                    .fonts(GameFace.sources()).session(view)) {
                session.frame();
                var banner = region(session, MatchHud.BANNER);
                assertTrue(banner.top() >= 0 && banner.top() + banner.height() <= window[1], "in the window: " + banner);
                var won = session.byId(MatchHud.ROUNDS_WON).orElseThrow();
                assertEquals("Rounds won 2 – 1", ((Text) won.widget()).content());
                var gold = new ArrayList<String>();
                collect(session.byId(MatchHud.BANNER).orElseThrow(), gold);
                assertEquals(List.of("63", "41", "52"), gold, "each round's winning score in gold");
                session.click(session.byRole(Role.BUTTON, "Play again").orElseThrow());
                session.click(session.byId(MatchHud.LEAVE).orElseThrow());
                heights.add(session.regions().stream().filter(found -> found.owner()
                        == session.byId(MatchHud.BANNER).orElseThrow().children().getFirst()).findFirst().orElseThrow()
                        .height());
            }
        }
        assertEquals(2, again.get());
        assertEquals(2, left.get(), "Main menu, where there is one");
        assertTrue(heights.getFirst() >= 76, "the verdict's line at least 76 px: " + heights);
        var noMenu = new Stack(List.of(MatchHud.result(result, Texts.english(), () -> {
        }, Optional.empty())), Attributes.NONE);
        try (var session = Offscreen.of(1600, 900).stylesheets(GwentStyle.stylesheets()).session(noMenu)) {
            session.frame();
            assertTrue(session.byId(MatchHud.LEAVE).isEmpty(), "no menu to go back to");
            assertTrue(session.byId(MatchHud.NEW_MATCH).isPresent());
        }
    }

    @Test
    void aTournamentsMatchOffersOnlyContinueWhichLeavesForItsSeries() {
        // given: a Tournament Match's result (ADR 0169)
        var result = new MatchResult(MatchResult.Verdict.DEFEAT, "You lose the match", List.of(), 0, 2, List.of());
        var again = new AtomicInteger();
        var left = new AtomicInteger();
        var view = new Stack(List.of(MatchHud.result(result, Texts.english(), again::incrementAndGet,
                Optional.of(left::incrementAndGet), false)), Attributes.NONE);
        try (var session = Offscreen.of(1600, 900).stylesheets(GwentStyle.stylesheets()).session(view)) {
            session.frame();
            // then: Continue alone
            assertTrue(session.byId(MatchHud.NEW_MATCH).isEmpty(), "no other match outside the Series");
            assertTrue(session.byId(MatchHud.LEAVE).isEmpty());
            session.click(session.byId(MatchHud.CONTINUE).orElseThrow());
        }
        assertEquals(0, again.get());
        assertEquals(1, left.get());
    }

    private static HitTest.Region region(Session session, String id) {
        var element = session.byId(id).orElseThrow();
        return session.regions().stream().filter(found -> found.owner() == element).findFirst().orElseThrow();
    }

    private static void collect(Element element, List<String> gold) {
        if (element.classes().contains("match-result-score-won") && element.widget() instanceof Text text) {
            gold.add(text.content());
        }
        element.children().forEach(child -> collect(child, gold));
    }

    @Test
    void aPlainAiHasNone() {
        var widgets = MatchHud.of(STATUS, Texts.english(), () -> {
        }, false, false, Optional.empty(), Optional.empty());
        assertTrue(opponent(widgets).isEmpty());
    }
}
