package io.github.digitalsmile.gwent.app.match.screen;

import dev.goldberry.widget.Widget;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.text.Text;
import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Stack;
import io.github.digitalsmile.gwent.app.character.AvatarSet;
import io.github.digitalsmile.gwent.app.character.AvatarView;
import io.github.digitalsmile.gwent.app.character.SeatedCharacter;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.hud.MatchStatus;
import io.github.digitalsmile.gwent.app.theme.GwentStyle;
import io.github.digitalsmile.gwent.app.theme.font.GameFace;
import io.github.digitalsmile.gwent.roster.character.Roster;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/// The HUD's widgets (ADR 0043, ADR 0046): here, the Character across the table (ADR 0136).
class MatchHudTest {

    private static final MatchStatus STATUS = new MatchStatus(1, "Your turn", List.of(), List.of(), Optional.empty(),
            Optional.empty());
    private static final Path AVATAR = Path.of("avatars/zyvik.png");

    private static List<String> texts(Column column) {
        return column.children().stream().filter(Text.class::isInstance).map(text -> ((Text) text).content()).toList();
    }

    private static Optional<Widget> opponent(List<Widget> widgets) {
        return widgets.stream().filter(widget -> widget instanceof Column column
                && MatchHud.OPPONENT.equals(column.attributes().id())).findFirst();
    }

    @Test
    void theCharacterAcrossTheTableShowsItsAvatarOverItsNameAndTitle() {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var widgets = MatchHud.of(STATUS, Texts.english(), () -> {
        }, false, false, Optional.of(new SeatedCharacter(zyvik, Optional.of(AVATAR))));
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
        assertEquals(2, column.children().size(), "no avatar");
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
    void aPlainAiHasNone() {
        var widgets = MatchHud.of(STATUS, Texts.english(), () -> {
        }, false, false, Optional.empty());
        assertTrue(opponent(widgets).isEmpty());
    }
}
