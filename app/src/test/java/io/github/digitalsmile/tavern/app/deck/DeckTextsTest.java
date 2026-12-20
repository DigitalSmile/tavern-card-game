package io.github.digitalsmile.tavern.app.deck;

import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.ForeignFaction;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.NeutralLeader;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.NotImplemented;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.ProvisionsExceeded;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.Slot;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.TooFewCards;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.TooFewUnits;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.TooManyCopies;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.TooManyOffFaction;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.WrongCardType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class DeckTextsTest {

    private static final List<DeckViolation> ALL = List.of(
            new WrongCardType(Slot.MAIN, 7, CardType.STRATAGEM), new NeutralLeader(7),
            new ForeignFaction(7, Faction.NILFGAARD, Faction.NORTHERN_REALMS), new TooManyOffFaction(8, 6),
            new TooFewCards(20, 25),
            new TooFewUnits(10, 13), new ProvisionsExceeded(170, 165), new TooManyCopies(7, CardColor.GOLD, 2, 1),
            new NotImplemented(7));

    @Test
    void everyViolationIsSaidWithItsCardsAndNumbers() {
        var texts = Texts.english();
        assertEquals(List.of("Card cannot be in this slot", "the leader has no faction", "Card is of another faction",
                        "8 Off-faction cards of at most 6", "20 of at least 25 cards", "10 of at least 13 units", "170 of 165 provisions",
                        "too many copies of Card", "Card is not playable yet"),
                ALL.stream().map(violation -> DeckTexts.violation(violation, texts, _ -> "Card")).toList());
    }

    @ParameterizedTest
    @EnumSource(Language.class)
    void everyLanguageSaysThemAll(Language language) {
        for (var violation : ALL) {
            assertFalse(DeckTexts.violation(violation, Texts.of(language), _ -> "X").isBlank());
        }
    }
}
