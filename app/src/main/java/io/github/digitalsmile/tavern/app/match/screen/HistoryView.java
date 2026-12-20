package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.image.Image;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.pressable.Pressable;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.canvas.Canvas;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.board.HudPanel;
import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.history.HistoryCard;
import io.github.digitalsmile.tavern.app.match.pick.PickCard;
import io.github.digitalsmile.tavern.app.match.view.TableSide;
import io.github.digitalsmile.tavern.app.widget.Css;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.IntConsumer;

/// The history strip (ADR 0058; design system 9.2, "History strip: left edge, last 8 played cards as
/// small thumbnails"): the cards played, oldest first, in rows of [#PER_ROW], each rimmed in its
/// player's side colour and pressed to see it whole. Only the thumbnails stop the pointer. Placed by
/// `match.css`.
public final class HistoryView {

    public static final String ID = "match-history";
    static final int PER_ROW = 4;

    private HistoryView() {
    }

    /// The id of the strip's card `index`, counted from 0.
    public static String cardId(int index) {
        return "history-card-" + index;
    }

    /// The strip of `cards`; nothing before the first card is played.
    ///
    /// @param inspect what pressing a thumbnail does with its instance
    public static Optional<Widget> of(List<HistoryCard> cards, Function<PickCard, Optional<Image>> portraits,
                                      Texts texts, LabelInks inks, IntConsumer inspect) {
        if (cards.isEmpty()) {
            return Optional.empty();
        }
        var lines = new ArrayList<Widget>();
        lines.add(new Text(texts.get(MatchMsg.HISTORY), Attributes.NONE.classes(Css.MATCH_TITLE)));
        for (int from = 0; from < cards.size(); from += PER_ROW) {
            var row = new ArrayList<Widget>();
            for (int index = from; index < Math.min(cards.size(), from + PER_ROW); index++) {
                var entry = cards.get(index);
                var card = entry.card();
                var face = new Canvas(new InspectView.Portrait(portraits.apply(card), card.stats(), inks), null,
                        Attributes.NONE.classes("history-face"));
                var thumbnail = new Pressable(card.name(), () -> inspect.accept(card.instance()), false, List.of(face),
                        Attributes.NONE.id(cardId(index)).classes("history-card",
                                entry.seat() == TableSide.PLAYER ? "history-mine" : "history-theirs"));
                row.add(new HudPanel(List.of(thumbnail), Attributes.NONE.classes("history-slot")));
            }
            lines.add(new Row(row, Attributes.NONE.classes("history-row")));
        }
        return Optional.of(new Column(lines, Attributes.NONE.id(ID).classes(Css.MATCH_TEXT, Css.MATCH_PLATE)));
    }
}
