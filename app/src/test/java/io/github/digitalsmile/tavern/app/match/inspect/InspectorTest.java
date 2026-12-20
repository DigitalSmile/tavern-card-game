package io.github.digitalsmile.tavern.app.match.inspect;

import io.github.digitalsmile.tavern.app.i18n.CardNames;
import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.i18n.Lexicon;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.MatchFixture;
import io.github.digitalsmile.tavern.app.match.MatchSession;
import io.github.digitalsmile.tavern.app.match.inspect.CardDetails.Explained;
import io.github.digitalsmile.tavern.cards.strings.CardStrings;
import io.github.digitalsmile.tavern.cards.strings.KeywordGlossary;
import io.github.digitalsmile.tavern.cards.strings.KeywordGlossary.Keyword;
import io.github.digitalsmile.tavern.host.view.Snapshot;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InspectorTest {

    private static final CardStrings STRINGS = new CardStrings("Knight", "Soldier", "Deploy: boost self by 2.",
            "<span class=\"keyword deploy\">Deploy</span>: boost self by 2.\n",
            "<span class=\"keyword\">Deploy:</span> Trigger this ability when played.", "For Temeria!");

    private static Lexicon lexicon(Language language, Map<String, Keyword> glossary) {
        return new Lexicon(Texts.of(language), new CardNames(id -> "Card " + id, _ -> "Deploy: boost self by 2.\n",
                _ -> STRINGS, new KeywordGlossary(language.code(), glossary)));
    }

    @Test
    void aCardIsToldWholeWithItsKeywordsAndFlavour() {
        var state = MatchFixture.vanillaState(71);
        int id = state.cards(MatchSession.HUMAN, Zone.HAND)[0];
        var def = state.def(id);
        var details = Inspector.of(Snapshot.of(state, Viewer.FIRST), id, MatchSession.HUMAN, lexicon(Language.ENGLISH, Map.of()));
        assertEquals("Card " + def.id(), details.name());
        assertEquals("Unit · Bronze · Northern Realms · common", details.kind());
        assertEquals("Soldier", details.categories());
        assertEquals("your hand", details.where());
        assertEquals("Deploy: boost self by 2.", details.ability());
        assertEquals("<span class=\"keyword deploy\">Deploy</span>: boost self by 2.", details.abilityHtml());
        assertEquals(List.of(new Explained("Deploy", "Trigger this ability when played.")), details.keywords());
        assertEquals(List.of(), details.effects(), "a fresh card has none");
        assertEquals("For Temeria!", details.flavor());
        assertEquals(new CardDetails.Stats(true, def.power(), def.power(), 0, def.provision(), false), details.stats());
    }

    @Test
    void effectsAreExplainedByTheGlossaryInTheCurrentLanguage() {
        var state = MatchFixture.vanillaState(72);
        int id = state.cards(MatchSession.HUMAN, Zone.HAND)[0];
        int base = state.def(id).power();
        state.setPower(id, base + 2);
        state.addStatus(id, Status.LOCK);
        state.addStatus(id, Status.RESILIENCE);
        state.setVitality(id, 2);
        state.setArmor(id, 3);
        state.setCounter(id, 1);
        var glossary = Map.of("lock", new Keyword("Lock", "Disables the abilities of a card."),
                "vitality", new Keyword("Vitality", "Boost by 1 on turn start."),
                "armor", new Keyword("Armor", "Absorbs damage."));
        var effects = Inspector.of(Snapshot.of(state, Viewer.FIRST), id, MatchSession.HUMAN, lexicon(Language.ENGLISH, glossary)).effects();
        assertFalse(Inspector.of(Snapshot.of(state, Viewer.FIRST), id, MatchSession.HUMAN, lexicon(Language.ENGLISH, glossary)).stats().shielded());
        assertEquals(List.of(new Explained("Lock", "Disables the abilities of a card."),
                new Explained("Resilience", ""),
                new Explained("Vitality, 2 turns", "Boost by 1 on turn start."),
                new Explained("Boosted by 2 (base power " + base + ")", ""),
                new Explained("Armor 3", "Absorbs damage."),
                new Explained("Counter at 1", "")), effects);
        state.setVitality(id, -3);
        state.setPower(id, base - 1);
        var russian = Inspector.of(Snapshot.of(state, Viewer.FIRST), id, MatchSession.HUMAN, lexicon(Language.RUSSIAN,
                Map.of("bleeding", new Keyword("Кровотечение", "Урон 1 в начале хода."))));
        assertEquals("Отряд · Бронза · Королевства Севера · обычная", russian.kind());
        assertEquals("у вас: рука", russian.where());
        assertEquals(new Explained("Кровотечение, ходов: 3", "Урон 1 в начале хода."), russian.effects().get(2));
        assertEquals(new Explained("Получила урон 1 (базовая сила " + base + ")", ""), russian.effects().get(3));
    }

    @Test
    void aShieldedCardSaysSoInItsStats() {
        var state = MatchFixture.vanillaState(73);
        int id = state.cards(MatchSession.HUMAN, Zone.HAND)[0];
        state.addStatus(id, Status.SHIELD);
        state.setArmor(id, 4);
        var stats = Inspector.of(Snapshot.of(state, Viewer.FIRST), id, MatchSession.HUMAN, lexicon(Language.ENGLISH, Map.of())).stats();
        assertTrue(stats.shielded());
        assertEquals(4, stats.armor());
    }

    @Test
    void statusesMeetTheirKeywords() {
        assertEquals("resilient", Inspector.key(Status.RESILIENCE));
        assertEquals("immune", Inspector.key(Status.IMMUNITY));
        assertEquals("shield", Inspector.key(Status.SHIELD));
    }
}
