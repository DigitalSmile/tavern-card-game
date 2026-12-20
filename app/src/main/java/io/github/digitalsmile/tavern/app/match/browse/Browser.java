package io.github.digitalsmile.tavern.app.match.browse;

import io.github.digitalsmile.tavern.app.i18n.Lexicon;
import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.match.inspect.Inspector;
import io.github.digitalsmile.tavern.app.match.pick.PickCard;
import io.github.digitalsmile.tavern.app.match.view.TableSide;
import io.github.digitalsmile.tavern.host.view.Snapshot;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Optional;

/// The graveyard browser's contents (ADR 0058): a pure function of the state. Graveyards are open to
/// both players, so either side's can be browsed.
public final class Browser {

    private Browser() {
    }

    /// `seat`'s graveyard seen from `viewer`, through `filter`.
    public static Browse graveyard(Snapshot state, int viewer, TableSide seat, CardFilter filter, Lexicon lexicon) {
        int side = seat.side(viewer);
        var all = state.cards(side, Zone.GRAVEYARD);
        var filters = new ArrayList<String>();
        for (var each : CardFilter.values()) {
            long count = Arrays.stream(all).filter(id -> each.accepts(state.def(id).type())).count();
            filters.add(lexicon.get(each.label(), count));
        }
        var cards = new ArrayList<PickCard>();
        for (int i = all.length - 1; i >= 0; i--) {
            int id = all[i];
            var def = state.def(id);
            if (filter.accepts(def.type())) {
                cards.add(new PickCard(id, def.id(), lexicon.name(def.id()), Inspector.stats(state, id), Optional.empty()));
            }
        }
        var title = lexicon.get(seat == TableSide.PLAYER ? MatchMsg.BROWSE_YOUR_GRAVEYARD : MatchMsg.BROWSE_ENEMY_GRAVEYARD, all.length);
        return new Browse(seat, title, filters, filter, cards);
    }
}
