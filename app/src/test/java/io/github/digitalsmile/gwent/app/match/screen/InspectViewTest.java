package io.github.digitalsmile.gwent.app.match.screen;

import dev.goldberry.css.Stylesheet;
import dev.goldberry.css.Theme;
import dev.goldberry.css.cascade.CascadeLayer;
import dev.goldberry.image.Image;
import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.widgets.Controls;
import io.github.digitalsmile.gwent.app.card.face.CardFaces;
import io.github.digitalsmile.gwent.app.card.face.CardStyle;
import io.github.digitalsmile.gwent.app.card.face.FaceAssets;
import io.github.digitalsmile.gwent.app.card.face.FaceComposer;
import io.github.digitalsmile.gwent.app.card.face.FaceRequest;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.inspect.CardDetails.Explained;
import io.github.digitalsmile.gwent.app.match.inspect.CardDetails;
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
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertTrue;

/// The inspect view in a Goldberry offscreen session: its parts are there, Close closes, and a
/// picture of it goes to `build/reports` (Ciri's real face where the grab is there).
class InspectViewTest {

    private static final CardDetails CIRI = new CardDetails(3, 112101, "Ciri", "Unit · Gold · Neutral · legendary",
            "Witcher", "your melee", new CardDetails.Stats(true, 8, 6, 2, 9),
            "Deploy: Damage 3 enemy units by 1.\nWhen you lose a round, move self back to your hand.",
            List.of(new Explained("Deploy", "Trigger this ability when played.")),
            List.of(new Explained("Shield", "Blocks the next instance of damage or a status."),
                    new Explained("Boosted by 2 (base power 6)", ""), new Explained("Armor 2", "Absorbs damage.")),
            "I go wherever I please, whenever I please.");

    @Test
    void theCardIsShownWholeAndClosedWithItsButton() throws IOException {
        var closed = new AtomicBoolean();
        var sheets = new ArrayList<Stylesheet>(Controls.stylesheets(Theme.NORD_DARK));
        sheets.add(Stylesheet.resource(CascadeLayer.APPLICATION, MatchScreen.class, "match.css"));
        var view = InspectView.of(CIRI, portrait(), Texts.english(), LabelInks.of(ColorTokens.bundled()),
                () -> closed.set(true));
        try (var session = Offscreen.of(1600, 900).stylesheets(sheets).session(view)) {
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

    /// Ciri's artwork face when the grab is there, else none.
    private static Optional<Image> portrait() {
        var assets = FaceAssets.locate();
        if (assets.isEmpty() || assets.get().art(1007).isEmpty()) {
            return Optional.empty();
        }
        var def = new CardDef(112101, Faction.NEUTRAL, CardType.UNIT, CardColor.GOLD, Rarity.LEGENDARY, 6, 0, 9,
                List.of(), Set.of(), 1007, true, true);
        return Optional.of(Image.of(new FaceComposer(assets).compose(new FaceRequest.Front(def, "Ciri", CardStyle.ARTWORK),
                CardFaces.PORTRAIT_WIDTH, CardFaces.PORTRAIT_HEIGHT)));
    }
}
