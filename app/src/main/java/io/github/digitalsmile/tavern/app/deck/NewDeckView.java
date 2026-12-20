package io.github.digitalsmile.tavern.app.deck;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.pressable.Pressable;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.scroll.Scroll;
import dev.goldberry.widgets.core.scroll.ScrollAxis;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.art.ArtCrop;
import io.github.digitalsmile.tavern.app.art.ArtPanel;
import io.github.digitalsmile.tavern.app.art.MenuArt;
import io.github.digitalsmile.tavern.app.control.CrestPicker;
import io.github.digitalsmile.tavern.app.control.FactionCrests;
import io.github.digitalsmile.tavern.app.i18n.BuilderMsg;
import io.github.digitalsmile.tavern.app.i18n.DecksMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.json.Words;
import io.github.digitalsmile.tavern.app.widget.Ui;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;

/// A new deck's first steps (ADR 0190), as tavern's deck builder takes them: the faction by its crest, then
/// its leader abilities as tiles over their art, one of which opens the deck builder on a new deck.
public final class NewDeckView {

    /// The leaders' tiles.
    public static final String LEADERS = "new-deck-leaders";

    private NewDeckView() {
    }

    /// The id of the tile that starts a new deck led by `cardId`.
    public static String leaderId(int cardId) {
        return "leader-" + cardId;
    }

    /// The id of the faction's crest.
    public static String factionId(Faction faction) {
        return "new-deck-" + Words.of(faction);
    }

    /// The page's lines under its title: the factions, then the chosen faction's leaders.
    ///
    /// @param leaders  the chosen faction's leader abilities
    /// @param factions the factions' names
    /// @param names    the cards' names
    public static List<Widget> of(List<Faction> all, Faction chosen, List<CardDef> leaders, Texts texts,
                                  Function<Faction, String> factions, IntFunction<String> names, MenuArt art,
                                  Consumer<Faction> faction, Consumer<CardDef> start) {
        var lines = new ArrayList<Widget>();
        lines.add(Ui.label(texts.get(DecksMsg.NEW_DECK_FACTION)));
        lines.add(CrestPicker.of(FactionCrests.of(all, NewDeckView::factionId, factions, art), chosen, faction,
                "crest-picker-large"));
        lines.add(Ui.label(texts.get(BuilderMsg.BUILDER_CHOOSE_LEADER)));
        var tiles = new ArrayList<Widget>();
        for (var leader : leaders) {
            var name = names.apply(leader.id());
            tiles.add(new Pressable(name, () -> start.accept(leader), false, List.of(
                    ArtPanel.of(art.art(leader.id(), ArtCrop.TILE), name,
                            List.of(new Text(name, Attributes.NONE.classes("leader-tile-name"))),
                            Attributes.NONE.classes("leader-tile-art"))),
                    Attributes.NONE.id(leaderId(leader.id())).classes("leader-tile")));
        }
        lines.add(new Scroll(List.of(new Row(tiles, Attributes.NONE.id(LEADERS).classes("leader-tiles"))),
                ScrollAxis.VERTICAL, Attributes.NONE.classes("leader-tiles-scroll")));
        return lines;
    }
}
