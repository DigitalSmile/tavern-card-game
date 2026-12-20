package io.github.digitalsmile.tavern.app.theme;

import dev.goldberry.css.Stylesheet;
import dev.goldberry.css.Theme;
import dev.goldberry.css.cascade.CascadeLayer;
import dev.goldberry.widgets.Controls;
import io.github.digitalsmile.tavern.app.control.ChoiceBar;
import io.github.digitalsmile.tavern.app.flow.FlowScreen;
import io.github.digitalsmile.tavern.app.lab.LabScreen;
import io.github.digitalsmile.tavern.app.match.screen.MatchScreen;
import io.github.digitalsmile.tavern.app.theme.kit.UiKit;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// The game's stylesheets in cascade order (ADR 0079): Goldberry's dark theme and controls, the
/// screens' sheets (layout and their own colours) and the game's controls' (ADR 0189), then `tavern.css`, the game's look over all of
/// them: leather and gold buttons, fields and panels, and the card text's styles. Last, when the
/// art set has the owner's UI kit, its sprites over the buttons, fields, panels and banners
/// ([UiKit], ADR 0127).
public final class TavernStyle {

    private TavernStyle() {
    }

    /// The kit's sheet, made once: the art set is looked for on first use.
    private static final class Kit {
        static final Optional<UiKit> KIT = UiKit.locate();
        static final Optional<Stylesheet> SHEET = KIT.map(UiKit::stylesheet);
    }

    /// The owner's UI kit, when the art set has one (ADR 0127).
    public static Optional<UiKit> kit() {
        return Kit.KIT;
    }

    public static List<Stylesheet> stylesheets() {
        var sheets = new ArrayList<>(base());
        Kit.SHEET.ifPresent(sheets::add);
        return List.copyOf(sheets);
    }

    /// The sheets without the kit: the look drawn from colours (ADR 0079).
    public static List<Stylesheet> base() {
        var sheets = new ArrayList<>(Controls.stylesheets(Theme.NORD_DARK));
        sheets.add(Stylesheet.resource(CascadeLayer.APPLICATION, MatchScreen.class, "match.css"));
        sheets.add(Stylesheet.resource(CascadeLayer.APPLICATION, LabScreen.class, "lab.css"));
        sheets.add(Stylesheet.resource(CascadeLayer.APPLICATION, FlowScreen.class, "flow.css"));
        sheets.add(Stylesheet.resource(CascadeLayer.APPLICATION, ChoiceBar.class, "controls.css"));
        sheets.add(Stylesheet.resource(CascadeLayer.APPLICATION, TavernStyle.class, "tavern.css"));
        return List.copyOf(sheets);
    }
}
