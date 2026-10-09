package io.github.digitalsmile.gwent.app.match.pick;

import io.github.digitalsmile.gwent.app.i18n.Lexicon;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.match.hud.Command;
import io.github.digitalsmile.gwent.app.match.hud.MatchStatusBuilder;
import io.github.digitalsmile.gwent.app.match.inspect.Inspector;
import io.github.digitalsmile.gwent.host.view.Question;
import io.github.digitalsmile.gwent.host.view.Snapshot;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.EndMulligan;
import io.github.digitalsmile.gwent.rules.action.Action.Mulligan;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.resolution.ChoiceKind;
import io.github.digitalsmile.gwent.rules.resolution.PendingChoice;
import io.github.digitalsmile.gwent.rules.state.Phase;
import io.github.digitalsmile.gwent.rules.state.Zone;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// When the card picker is up and what it shows (ADR 0057; design system 9.2, "Mulligan" and
/// "Choice popup"): a pure function of the state, the viewer's legal actions and the language.
///
/// - The mulligan, while it is the viewer's: their hand in order, each card swapped by a press while
///   swaps are left and the deck has a replacement, and Done.
/// - A choice of the viewer's whose options are cards the table does not let them click: in a deck
///   or graveyard, in the opponent's hand, or a Create effect's offers (card ids). Every option is a
///   card; an optional question adds Skip.
/// - A yes/no question of the viewer's: no cards, Yes and No (ADR 0125: the action panel is gone).
///
/// A row question and a choice among cards on the rows or in the viewer's hand are answered on the
/// board.
public final class Picks {

    private Picks() {
    }

    /// The picker for the viewer now, if it is up.
    public static Optional<Pick> of(Snapshot state, int viewer, List<Action> legal, Lexicon lexicon,
                                    CardCatalog catalog) {
        if (state.isOver() || legal.isEmpty() || state.activePlayer() != viewer) {
            return Optional.empty();
        }
        if (state.phase() == Phase.MULLIGAN) {
            return Optional.of(mulligan(state, viewer, legal, lexicon));
        }
        return state.pendingChoice().filter(choice -> offTable(state, viewer, choice))
                .map(choice -> choice(state, choice, legal, lexicon, catalog));
    }

    private static Pick mulligan(Snapshot state, int viewer, List<Action> legal, Lexicon lexicon) {
        var cards = new ArrayList<PickCard>();
        for (int id : state.cards(viewer, Zone.HAND)) {
            var swap = new Mulligan(id);
            cards.add(new PickCard(id, state.def(id).id(), lexicon.name(state.def(id).id()), Inspector.stats(state, id),
                    legal.contains(swap) ? Optional.of(swap) : Optional.empty()));
        }
        var commands = legal.contains(new EndMulligan())
                ? List.of(new Command(lexicon.get(Msg.COMMAND_DONE), new EndMulligan())) : List.<Command>of();
        return new Pick(Pick.Kind.MULLIGAN, lexicon.get(Msg.PICK_MULLIGAN),
                lexicon.get(Msg.PICK_MULLIGAN_PROMPT, state.mulligansLeft(viewer)), cards, commands);
    }

    private static Pick choice(Snapshot state, Question choice, List<Action> legal, Lexicon lexicon,
                               CardCatalog catalog) {
        var cards = new ArrayList<PickCard>();
        var commands = new ArrayList<Command>();
        for (int option : choice.options()) {
            var answer = new Choose(List.of(option));
            if (!legal.contains(answer)) {
                continue;
            }
            if (option == PendingChoice.DECLINE) {
                commands.add(new Command(lexicon.get(Msg.OPTION_SKIP), answer));
            } else if (choice.kind() == ChoiceKind.OPTION) {
                commands.add(new Command(lexicon.get(option == 1 ? Msg.OPTION_YES : Msg.OPTION_NO), answer));
            } else if (choice.kind() == ChoiceKind.CARD) {
                catalog.find(option).ifPresent(def -> cards.add(new PickCard(PickCard.OFFER, option,
                        lexicon.name(option), Inspector.printed(def), Optional.of(answer))));
            } else {
                int cardId = state.def(option).id();
                cards.add(new PickCard(option, cardId, lexicon.name(cardId), Inspector.stats(state, option),
                        Optional.of(answer)));
            }
        }
        var prompt = choice.kind() == ChoiceKind.OPTION ? lexicon.get(Msg.CHOOSE_YES_NO)
                : choice.remaining() > 1 ? lexicon.get(Msg.PICK_CHOICE_PROMPT_MANY, choice.remaining())
                : lexicon.get(Msg.PICK_CHOICE_PROMPT);
        return new Pick(Pick.Kind.CHOICE, MatchStatusBuilder.question(state, choice, lexicon), prompt, cards, commands);
    }

    /// Whether `choice` is answered on the picker: any Create offer, a target that is neither on a
    /// row nor in the viewer's hand, and yes/no.
    static boolean offTable(Snapshot state, int viewer, Question choice) {
        return switch (choice.kind()) {
            case CARD, OPTION -> true;
            case TARGET -> choice.options().stream().anyMatch(option -> option != PendingChoice.DECLINE
                    && state.has(option) && !(state.zoneOf(option).isRow()
                    || state.zoneOf(option) == Zone.HAND && state.sideOf(option) == viewer));
            case ROW -> false;
        };
    }
}
