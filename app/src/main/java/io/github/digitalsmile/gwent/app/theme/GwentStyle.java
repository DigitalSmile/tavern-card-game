package io.github.digitalsmile.gwent.app.theme;

import dev.goldberry.css.Stylesheet;
import dev.goldberry.css.Theme;
import dev.goldberry.css.cascade.CascadeLayer;
import dev.goldberry.widgets.Controls;
import io.github.digitalsmile.gwent.app.home.HomeScreen;
import io.github.digitalsmile.gwent.app.lab.LabScreen;
import io.github.digitalsmile.gwent.app.match.screen.MatchScreen;

import java.util.ArrayList;
import java.util.List;

/// The game's stylesheets in cascade order (ADR 0079): Goldberry's dark theme and controls, the
/// screens' sheets (layout and their own colours), then `gwent.css`, the game's look over all of
/// them: leather and gold buttons, fields and panels, and the card text's styles.
public final class GwentStyle {

    private GwentStyle() {
    }

    public static List<Stylesheet> stylesheets() {
        var sheets = new ArrayList<>(Controls.stylesheets(Theme.NORD_DARK));
        sheets.add(Stylesheet.resource(CascadeLayer.APPLICATION, MatchScreen.class, "match.css"));
        sheets.add(Stylesheet.resource(CascadeLayer.APPLICATION, LabScreen.class, "lab.css"));
        sheets.add(Stylesheet.resource(CascadeLayer.APPLICATION, HomeScreen.class, "home.css"));
        sheets.add(Stylesheet.resource(CascadeLayer.APPLICATION, GwentStyle.class, "gwent.css"));
        return List.copyOf(sheets);
    }
}
