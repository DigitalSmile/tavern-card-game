package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.image.Image;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.controls.pressable.Pressable;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.canvas.Canvas;
import dev.goldberry.widgets.core.scroll.Scroll;
import dev.goldberry.widgets.core.scroll.ScrollAxis;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.board.HudPanel;
import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.pick.Pick;
import io.github.digitalsmile.tavern.app.match.pick.PickCard;
import io.github.digitalsmile.tavern.app.widget.Css;
import io.github.digitalsmile.tavern.app.widget.HoverWatch;
import io.github.digitalsmile.tavern.rules.action.Action;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;

/// The card picker (ADR 0057; design system 9.2, "Mulligan" and "Choice popup"): on a scrim that
/// dims the board and stops the pointer, the title and what to do, the cards in rows of
/// [#PER_ROW], each its artwork face with its numbers now (the inspect view's portrait) and its
/// name, pressed to pick it; beside them the pane that reads out one card (ADR 0151): its name, kind
/// and categories, its ability with the keywords in gold, and what the keywords mean, in the inspect
/// view's words and larger than a card's name, scrolled when it says more than the cards' height
/// holds. It reads the card under the pointer, and keeps the last one read while the pointer is
/// between cards. Under them the commands (Done, Skip, or Yes and
/// No of a question with no cards) and a button that hides the picker to look at the board. Hidden,
/// only a button to bring it back stays, by the menu. Placed by `match.css`.
public final class PickView {

    public static final String SCRIM = "pick-scrim";
    public static final String PANEL = "pick-panel";
    public static final String CARDS = "pick-cards";
    public static final String READ = "pick-read";
    public static final String READ_NAME = "pick-read-name";
    public static final String READ_ABILITY = "pick-read-ability";
    public static final String HIDE = "pick-hide";
    public static final String SHOW = "pick-show";
    /// Cards to a row: ten cards, a full hand, in two rows.
    static final int PER_ROW = 5;

    private PickView() {
    }

    /// The picker of `pick`, reading out its card `reading` (clamped to its cards).
    ///
    /// @param portraits the faces composed so far, by card; empty while one is on its way
    /// @param busy      whether an animation is playing: nothing can be pressed until it ends
    /// @param submit    what pressing a card or a command does with its action
    /// @param hide      what the hide button does
    /// @param read      told the index of a card the pointer is on, on every move over it
    public static Widget of(Pick pick, Function<PickCard, Optional<Image>> portraits, Texts texts, LabelInks inks,
                            boolean busy, Consumer<Action> submit, Runnable hide, int reading, IntConsumer read) {
        var lines = new ArrayList<Widget>();
        lines.add(new Text(pick.title(), Attributes.NONE.classes(Css.PICK_TITLE)));
        lines.add(new Text(pick.prompt(), Attributes.NONE.classes(Css.PICK_PROMPT)));
        int shown = reading(pick, reading);
        var rows = new ArrayList<Widget>();
        for (int from = 0; from < pick.cards().size(); from += PER_ROW) {
            var row = new ArrayList<Widget>();
            for (int index = from; index < Math.min(pick.cards().size(), from + PER_ROW); index++) {
                var card = pick.cards().get(index);
                int at = index;
                row.add(new HoverWatch(card(card, portraits.apply(card), inks, busy, submit, cardId(index), index == shown),
                        () -> read.accept(at), Attributes.NONE.classes("pick-slot")));
            }
            rows.add(new Row(row, Attributes.NONE.classes("pick-row")));
        }
        // A yes/no question has no cards, only its answers (ADR 0125).
        if (!rows.isEmpty()) {
            var body = new ArrayList<Widget>();
            body.add(new Column(rows, Attributes.NONE.id(CARDS)));
            // Scrolled when its card says more than the cards' height holds; a card of its own each,
            // so another card is read from its top.
            body.add(new Scroll(List.of(read(pick.cards().get(shown), texts)), ScrollAxis.VERTICAL,
                    Attributes.NONE.key(shown).classes("pick-read-scroll")));
            lines.add(new Row(body, Attributes.NONE.classes("pick-body")));
        }
        var buttons = new ArrayList<Widget>();
        for (var command : pick.commands()) {
            buttons.add(new Button(command.label(), () -> submit.accept(command.action())));
        }
        buttons.add(new Button(texts.get(MatchMsg.PICK_HIDE), hide).withAttributes(Attributes.NONE.id(HIDE)));
        lines.add(new Row(buttons, Attributes.NONE.classes(Css.PICK_BUTTONS)));
        return new HudPanel(List.of(new Column(lines, Attributes.NONE.id(PANEL))), Attributes.NONE.id(SCRIM));
    }

    /// The card of `pick` read out for `reading`: that one, or the nearest there is.
    public static int reading(Pick pick, int reading) {
        return Math.clamp(reading, 0, Math.max(0, pick.cards().size() - 1));
    }

    /// The picker hidden: one button by the menu that brings it back.
    public static Widget hidden(Texts texts, Runnable show) {
        return new HudPanel(List.of(new Button(texts.get(MatchMsg.PICK_SHOW), show)), Attributes.NONE.id(SHOW));
    }

    /// The id of the picker's card `index`, counted from 0.
    public static String cardId(int index) {
        return "pick-card-" + index;
    }

    /// One card: its face over its name, pressed to pick it when it can be; marked while it is read.
    static Widget card(PickCard card, Optional<Image> portrait, LabelInks inks, boolean busy, Consumer<Action> submit,
                       String id, boolean read) {
        var face = new Canvas(new InspectView.Portrait(portrait, card.stats(), inks), null,
                Attributes.NONE.classes("pick-face"));
        var name = new Text(card.name(), Attributes.NONE.classes("pick-name"));
        Runnable press = card.action().<Runnable>map(action -> () -> submit.accept(action)).orElse(null);
        var classes = read ? Attributes.NONE.id(id).classes(Css.PICK_CARD, "pick-card-read")
                : Attributes.NONE.id(id).classes(Css.PICK_CARD);
        return new Pressable(card.name(), press, busy || card.action().isEmpty(), List.of(face, name), classes);
    }

    /// The pane reading out `card`: its name, and with its details its kind, categories, ability and
    /// keywords.
    static Widget read(PickCard card, Texts texts) {
        var lines = new ArrayList<Widget>();
        lines.add(new Text(card.name(), Attributes.NONE.id(READ_NAME).classes("pick-read-name")));
        card.details().ifPresent(details -> {
            lines.add(new Text(details.kind(), Attributes.NONE.classes("pick-read-kind")));
            if (!details.categories().isEmpty()) {
                lines.add(new Text(details.categories(), Attributes.NONE.classes("pick-read-categories")));
            }
            if (!details.ability().isEmpty()) {
                lines.add(InspectView.ability(details, READ_ABILITY));
            }
            if (!details.keywords().isEmpty()) {
                lines.add(new Text(texts.get(MatchMsg.INSPECT_KEYWORDS), Attributes.NONE.classes(Css.INSPECT_HEADING)));
                details.keywords().forEach(keyword -> lines.add(InspectView.explained(keyword)));
            }
        });
        return new Column(lines, Attributes.NONE.id(READ));
    }
}
