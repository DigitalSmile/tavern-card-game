package io.github.digitalsmile.gwent.app.match.screen;

import dev.goldberry.image.Image;
import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.paint.CanvasStyle;
import dev.goldberry.paint.Frame;
import dev.goldberry.render.PixelBuffer;
import dev.goldberry.render.model.DisplayScale;
import dev.goldberry.render.model.LogicalSize;
import dev.goldberry.render.model.PhysicalSize;
import dev.goldberry.render.model.PixelFormat;
import dev.goldberry.widget.Element;
import dev.goldberry.widgets.text.Run;
import io.github.digitalsmile.gwent.app.card.face.CardFaces;
import io.github.digitalsmile.gwent.app.card.face.CardStyle;
import io.github.digitalsmile.gwent.app.card.face.FaceAssets;
import io.github.digitalsmile.gwent.app.card.face.FaceComposer;
import io.github.digitalsmile.gwent.app.card.face.FaceRequest;
import io.github.digitalsmile.gwent.app.card.face.PortraitMarks;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.inspect.CardDetails.Explained;
import io.github.digitalsmile.gwent.app.match.inspect.CardDetails;
import io.github.digitalsmile.gwent.app.theme.GwentStyle;
import io.github.digitalsmile.gwent.app.theme.font.GameFace;
import io.github.digitalsmile.gwent.render.token.ColorTokens;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.card.Rarity;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The inspect view in a Goldberry offscreen session: its parts are there, Close closes, and a
/// picture of it goes to `build/reports` (Ciri's real face, boosted, armored and shielded, where the
/// grab is there). The portrait's numbers, the Shield's ward and the badges for numbers past the
/// digits (ADR 0055).
class InspectViewTest {

    private static final LabelInks INKS = LabelInks.of(ColorTokens.bundled());
    private static final int WIDTH = 200;
    private static final int HEIGHT = 287;

    private static final CardDetails CIRI = new CardDetails(3, 112101, "Ciri", "Unit · Gold · Neutral · legendary",
            "Witcher", "your melee", new CardDetails.Stats(true, 8, 6, 2, 9, true),
            "Deploy: Damage 3 enemy units by 1.\nWhen you lose a round, move self back to your hand.",
            "<span class=\"keyword deploy\">Deploy</span>: Damage 3 enemy units by 1.\nWhen you lose a round, "
                    + "move self back to your hand.",
            List.of(new Explained("Deploy", "Trigger this ability when played.")),
            List.of(new Explained("Shield", "Blocks the next instance of damage or a status."),
                    new Explained("Boosted by 2 (base power 6)", ""), new Explained("Armor 2", "Absorbs damage.")),
            "I go wherever I please, whenever I please.");

    @Test
    void theAbilitysKeywordsAreGoldRunsInsideTheirSentences() {
        var sheets = GwentStyle.stylesheets();
        var view = InspectView.of(CIRI, Optional.empty(), Texts.english(), INKS, () -> {
        });
        try (var session = Offscreen.of(1600, 900).stylesheets(sheets).fonts(GameFace.sources()).session(view)) {
            session.frame();
            var keywords = new ArrayList<String>();
            var texts = new ArrayList<String>();
            collect(session.byId(InspectView.ABILITY).orElseThrow(), keywords, texts);
            assertEquals(List.of("Deploy"), keywords);
            assertEquals(List.of(": Damage 3 enemy units by 1.", "When you lose a round, move self back to your hand."),
                    texts);
        }
    }

    private static void collect(Element element, List<String> keywords, List<String> texts) {
        if (element.widget() instanceof Run run) {
            (element.classes().contains("inspect-keyword") ? keywords : texts).add(run.text());
        }
        for (var child : element.children()) {
            collect(child, keywords, texts);
        }
    }

    @Test
    void aLongCardStaysInsideASmallWindowAndItsTextGrowsWithTheWindow() {
        var keywords = new ArrayList<Explained>();
        for (int i = 0; i < 14; i++) {
            keywords.add(new Explained("Keyword " + i, "What keyword " + i + " means, said at some length."));
        }
        var talkative = new CardDetails(3, 112101, "Ciri", CIRI.kind(), "Witcher", "your melee", CIRI.stats(),
                "Deploy: " + "Damage an enemy unit by 1. ".repeat(12), "", keywords, CIRI.effects(), CIRI.flavor());
        var sizes = new ArrayList<Double>();
        for (var window : new int[][]{{1280, 720}, {1920, 1080}}) {
            var view = InspectView.of(talkative, Optional.empty(), Texts.english(), INKS, () -> {
            });
            try (var session = Offscreen.of(window[0], window[1]).stylesheets(GwentStyle.stylesheets())
                    .fonts(GameFace.sources()).session(view)) {
                session.frame();
                var panel = session.regions().stream()
                        .filter(region -> region.owner() == session.byId(InspectView.PANEL).orElseThrow())
                        .findFirst().orElseThrow();
                assertTrue(panel.top() >= 0 && panel.top() + panel.height() <= window[1],
                        "inside the window, the text scrolled (ADR 0156): " + panel);
                var name = session.byId(InspectView.TEXT).orElseThrow().children().getFirst();
                sizes.add((double) session.regions().stream().filter(region -> region.owner() == name).findFirst()
                        .orElseThrow().height());
            }
        }
        assertTrue(sizes.getLast() > sizes.getFirst() * 1.25, "the name larger in the larger window: " + sizes);
        assertTrue(sizes.getLast() >= 36, "a 36 px line at least at 1920: " + sizes);
    }

    @Test
    void theCardIsShownWholeAndClosedWithItsButton() throws IOException {
        var closed = new AtomicBoolean();
        var sheets = GwentStyle.stylesheets();
        var view = InspectView.of(CIRI, portrait(), Texts.english(), INKS, () -> closed.set(true));
        try (var session = Offscreen.of(1600, 900).stylesheets(sheets).fonts(GameFace.sources()).session(view)) {
            session.frame();
            for (var id : List.of(InspectView.SCRIM, InspectView.PANEL, InspectView.FACE, InspectView.TEXT)) {
                assertTrue(session.byId(id).isPresent(), id);
            }
            var out = Path.of("build", "reports", "inspect-view.png");
            Files.createDirectories(out.getParent());
            Files.write(out, session.frame().encodePng());
            session.click(session.byId(InspectView.CLOSE).orElseThrow());
            assertTrue(closed.get());
        }
    }

    @Test
    void thePortraitCarriesThePowerInItsToneAndTheArmor() {
        assertEquals(new PortraitMarks(8, OptionalInt.of(INKS.boosted()), 2), InspectView.marks(CIRI.stats(), INKS));
        assertEquals(new PortraitMarks(4, OptionalInt.of(INKS.damaged()), 0),
                InspectView.marks(new CardDetails.Stats(true, 4, 6, 0, 5, false), INKS));
        assertEquals(new PortraitMarks(6, OptionalInt.empty(), 0),
                InspectView.marks(new CardDetails.Stats(true, 6, 6, 0, 5, false), INKS), "the printed colour");
        assertEquals(PortraitMarks.PRINTED, InspectView.marks(new CardDetails.Stats(false, 0, 0, 0, 7, false), INKS),
                "a special has no power");
    }

    @Test
    void aShieldedCardWearsTheGoldenWard() {
        var shielded = paint(new InspectView.Portrait(Optional.empty(), CIRI.stats(), INKS));
        var plain = paint(new InspectView.Portrait(Optional.empty(), new CardDetails.Stats(true, 8, 6, 2, 9, false), INKS));
        int edge = shielded.argb(WIDTH / 2, 2);
        assertTrue(red(edge) > 0x90 && green(edge) > 0x70 && (edge & 0xFF) < green(edge), "golden at the edge: " + Integer.toHexString(edge));
        int bare = plain.argb(WIDTH / 2, 2);
        assertTrue(red(bare) < 0x50, "no ward without the Shield: " + Integer.toHexString(bare));
    }

    @Test
    void numbersTheFaceCannotShowGoOnBadges() {
        var face = new InspectView.Portrait(Optional.of(Image.ofArgb(1, 1, new int[]{0xFF000000})),
                new CardDetails.Stats(true, 25, 6, 3, 9, false), INKS);
        assertFalse(face.onFace(25), "gwent.one has no digit above 20");
        assertTrue(face.onFace(3));
        assertFalse(new InspectView.Portrait(Optional.empty(), CIRI.stats(), INKS).onFace(8), "no face, no digits");
        var painted = paint(face);
        int x = (int) Math.round(InspectView.BADGE_X * WIDTH);
        int y = (int) Math.round(InspectView.BADGE_Y * HEIGHT);
        assertEquals(INKS.disc() & 0xFFFFFF, painted.argb(x + 1, y - (int) (WIDTH * 0.06)) & 0xFFFFFF, 0x202020,
                "the power's disc");
    }

    /// `portrait` painted on a face-shaped canvas.
    private static Image paint(InspectView.Portrait portrait) {
        var buffer = PixelBuffer.allocate(new PhysicalSize(WIDTH, HEIGHT), PixelFormat.BGRA32_PREMULTIPLIED);
        var frame = Frame.over(buffer, DisplayScale.ONE, 0);
        try {
            frame.fill(0xFF000000);
            portrait.paint(frame, new LogicalSize(WIDTH, HEIGHT), CanvasStyle.none());
        } finally {
            frame.end();
        }
        return Image.of(buffer);
    }

    private static int red(int argb) {
        return argb >>> 16 & 0xFF;
    }

    private static int green(int argb) {
        return argb >>> 8 & 0xFF;
    }

    /// Ciri's artwork face when the grab is there, else none.
    private static Optional<Image> portrait() {
        var assets = FaceAssets.locate();
        if (assets.isEmpty() || assets.get().art(1007).isEmpty()) {
            return Optional.empty();
        }
        var def = new CardDef(112101, Faction.NEUTRAL, CardType.UNIT, CardColor.GOLD, Rarity.LEGENDARY, 6, 0, 9,
                List.of(), Set.of(), 1007, true, true);
        return Optional.of(Image.of(new FaceComposer(assets).compose(new FaceRequest.Portrait(def,
                InspectView.marks(CIRI.stats(), INKS)), CardFaces.PORTRAIT_WIDTH, CardFaces.PORTRAIT_HEIGHT)));
    }
}
