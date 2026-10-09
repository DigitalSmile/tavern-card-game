package io.github.digitalsmile.gwent.app.match.screen;

import dev.goldberry.image.Image;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.controls.pressable.Pressable;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.canvas.Canvas;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.board.HudPanel;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.match.pick.Pick;
import io.github.digitalsmile.gwent.app.match.pick.PickCard;
import io.github.digitalsmile.gwent.rules.action.Action;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/// The card picker (ADR 0057; design system 9.2, "Mulligan" and "Choice popup"): on a scrim that
/// dims the board and stops the pointer, the title and what to do, the cards in rows of
/// [#PER_ROW], each its artwork face with its numbers now (the inspect view's portrait) and its
/// name, pressed to pick it; under them the commands (Done, Skip, or Yes and No of a question with
/// no cards) and a button that hides the picker to look at the board. Hidden, only a button to
/// bring it back stays, by the menu. Placed by `match.css`.
public final class PickView {

    public static final String SCRIM = "pick-scrim";
    public static final String PANEL = "pick-panel";
    public static final String CARDS = "pick-cards";
    public static final String HIDE = "pick-hide";
    public static final String SHOW = "pick-show";
    /// Cards to a row: ten cards, a full hand, in two rows.
    static final int PER_ROW = 5;

    private PickView() {
    }

    /// The picker of `pick`.
    ///
    /// @param portraits the faces composed so far, by card; empty while one is on its way
    /// @param busy      whether an animation is playing: nothing can be pressed until it ends
    /// @param submit    what pressing a card or a command does with its action
    /// @param hide      what the hide button does
    public static Widget of(Pick pick, Function<PickCard, Optional<Image>> portraits, Texts texts, LabelInks inks,
                            boolean busy, Consumer<Action> submit, Runnable hide) {
        var lines = new ArrayList<Widget>();
        lines.add(new Text(pick.title(), Attributes.NONE.classes("pick-title")));
        lines.add(new Text(pick.prompt(), Attributes.NONE.classes("pick-prompt")));
        var rows = new ArrayList<Widget>();
        for (int from = 0; from < pick.cards().size(); from += PER_ROW) {
            var row = new ArrayList<Widget>();
            for (int index = from; index < Math.min(pick.cards().size(), from + PER_ROW); index++) {
                var card = pick.cards().get(index);
                row.add(card(card, portraits.apply(card), inks, busy, submit, cardId(index)));
            }
            rows.add(new Row(row, Attributes.NONE.classes("pick-row")));
        }
        // A yes/no question has no cards, only its answers (ADR 0125).
        if (!rows.isEmpty()) {
            lines.add(new Column(rows, Attributes.NONE.id(CARDS)));
        }
        var buttons = new ArrayList<Widget>();
        for (var command : pick.commands()) {
            buttons.add(new Button(command.label(), () -> submit.accept(command.action())));
        }
        buttons.add(new Button(texts.get(Msg.PICK_HIDE), hide).withAttributes(Attributes.NONE.id(HIDE)));
        lines.add(new Row(buttons, Attributes.NONE.classes("pick-buttons")));
        return new HudPanel(List.of(new Column(lines, Attributes.NONE.id(PANEL))), Attributes.NONE.id(SCRIM));
    }

    /// The picker hidden: one button by the menu that brings it back.
    public static Widget hidden(Texts texts, Runnable show) {
        return new HudPanel(List.of(new Button(texts.get(Msg.PICK_SHOW), show)), Attributes.NONE.id(SHOW));
    }

    /// The id of the picker's card `index`, counted from 0.
    public static String cardId(int index) {
        return "pick-card-" + index;
    }

    /// One card: its face over its name, pressed to pick it when it can be.
    static Widget card(PickCard card, Optional<Image> portrait, LabelInks inks, boolean busy, Consumer<Action> submit,
                       String id) {
        var face = new Canvas(new InspectView.Portrait(portrait, card.stats(), inks), null,
                Attributes.NONE.classes("pick-face"));
        var name = new Text(card.name(), Attributes.NONE.classes("pick-name"));
        Runnable press = card.action().<Runnable>map(action -> () -> submit.accept(action)).orElse(null);
        return new Pressable(card.name(), press, busy || card.action().isEmpty(), List.of(face, name),
                Attributes.NONE.id(id).classes("pick-card"));
    }
}
