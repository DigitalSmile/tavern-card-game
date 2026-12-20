package io.github.digitalsmile.tavern.app.deck;

import io.github.digitalsmile.tavern.app.i18n.DecksMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.ForeignFaction;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.NeutralLeader;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.NotImplemented;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.ProvisionsExceeded;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.TooFewCards;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.TooFewUnits;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.TooManyCopies;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.TooManyOffFaction;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.WrongCardType;

import java.util.function.IntFunction;

/// A deck's validation line in the player's language (ADR 0076): what keeps it from being played,
/// one violation at a time, cards by name.
public final class DeckTexts {

    private DeckTexts() {
    }

    /// `violation` said in `texts`, with the cards named by `names`.
    public static String violation(DeckViolation violation, Texts texts, IntFunction<String> names) {
        return switch (violation) {
            case WrongCardType(_, int card, _) -> texts.get(DecksMsg.VIOLATION_WRONG_SLOT, names.apply(card));
            case NeutralLeader _ -> texts.get(DecksMsg.VIOLATION_NEUTRAL_LEADER);
            case ForeignFaction(int card, _, _) -> texts.get(DecksMsg.VIOLATION_FOREIGN, names.apply(card));
            case TooManyOffFaction(int count, int maximum) -> texts.get(DecksMsg.VIOLATION_OFF_FACTION, count, maximum);
            case TooFewCards(int count, int minimum) -> texts.get(DecksMsg.VIOLATION_TOO_FEW_CARDS, count, minimum);
            case TooFewUnits(int count, int minimum) -> texts.get(DecksMsg.VIOLATION_TOO_FEW_UNITS, count, minimum);
            case ProvisionsExceeded(int total, int limit) -> texts.get(DecksMsg.VIOLATION_PROVISIONS, total, limit);
            case TooManyCopies(int card, _, _, _) -> texts.get(DecksMsg.VIOLATION_COPIES, names.apply(card));
            case NotImplemented(int card) -> texts.get(DecksMsg.VIOLATION_NOT_IMPLEMENTED, names.apply(card));
        };
    }
}
