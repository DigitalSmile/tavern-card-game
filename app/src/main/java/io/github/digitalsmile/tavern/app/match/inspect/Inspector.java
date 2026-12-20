package io.github.digitalsmile.tavern.app.match.inspect;

import io.github.digitalsmile.tavern.app.i18n.Lexicon;
import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.inspect.CardDetails.Explained;
import io.github.digitalsmile.tavern.cards.strings.KeywordGlossary;
import io.github.digitalsmile.tavern.host.view.Snapshot;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/// Works out a card's [CardDetails] from the state (ADR 0050): its strings from the dump in the
/// lexicon's language, its keywords explained by its own tooltip lines, and its live effects
/// explained by the language's keyword glossary.
public final class Inspector {

    private Inspector() {
    }

    /// The details of card instance `id`, seen from `viewer`.
    public static CardDetails of(Snapshot state, int id, int viewer, Lexicon lexicon) {
        return details(id, state.def(id), where(state, id, viewer, lexicon), stats(state, id),
                effects(state, id, lexicon), lexicon);
    }

    /// The details printed on `def`, a card that is not on the table (a Create effect's offer, ADR
    /// 0151), known as `instance`: no place, nothing on it, its printed numbers.
    public static CardDetails printed(int instance, CardDef def, Lexicon lexicon) {
        return details(instance, def, "", printed(def), List.of(), lexicon);
    }

    private static CardDetails details(int id, CardDef def, String where, CardDetails.Stats stats,
                                       List<Explained> effects, Lexicon lexicon) {
        var strings = lexicon.cards().strings().apply(def.id());
        var keywords = KeywordGlossary.parse(strings.keywordHtml()).stream()
                .map(keyword -> new Explained(keyword.title(), keyword.text()))
                .toList();
        return new CardDetails(id, def.id(), lexicon.name(def.id()), kind(def.color(), def.type(), def.faction(),
                def.rarity(), lexicon), strings.category().strip(), where, stats,
                lexicon.cards().ability().apply(def.id()).strip(), strings.abilityHtml().strip(), keywords,
                effects, strings.flavor().strip());
    }

    /// The numbers on card instance `id`'s face now.
    public static CardDetails.Stats stats(Snapshot state, int id) {
        var def = state.def(id);
        var unit = def.type() == CardType.UNIT;
        return new CardDetails.Stats(unit, unit ? state.power(id) : 0, def.power(), state.armor(id), def.provision(),
                state.hasStatus(id, Status.SHIELD));
    }

    /// The numbers printed on `def`: a card that is not on the table yet (a Create effect's offer).
    public static CardDetails.Stats printed(CardDef def) {
        var unit = def.type() == CardType.UNIT;
        return new CardDetails.Stats(unit, unit ? def.power() : 0, def.power(), 0, def.provision(), false);
    }

    /// `Unit · Gold · Neutral · legendary`; a leader ability's colour goes without saying.
    static String kind(CardColor color, CardType type, Faction faction, Rarity rarity, Lexicon lexicon) {
        var parts = new ArrayList<String>();
        parts.add(capitalise(lexicon.get(Texts.type(type)), lexicon));
        if (color != CardColor.LEADER) {
            parts.add(lexicon.get(Texts.color(color)));
        }
        parts.add(lexicon.get(Texts.faction(faction)));
        parts.add(lexicon.get(Texts.rarity(rarity)));
        return String.join(" · ", parts);
    }

    /// `your melee`, `enemy graveyard`.
    static String where(Snapshot state, int id, int viewer, Lexicon lexicon) {
        return lexicon.get(state.sideOf(id) == viewer ? MatchMsg.WHERE_YOURS : MatchMsg.WHERE_ENEMY,
                lexicon.get(Texts.zone(state.zoneOf(id))));
    }

    /// What is on the card now, each with what it means where the glossary knows.
    static List<Explained> effects(Snapshot state, int id, Lexicon lexicon) {
        var glossary = lexicon.cards().glossary();
        var out = new ArrayList<Explained>();
        for (var status : Status.values()) {
            if (state.hasStatus(id, status)) {
                var keyword = glossary.find(key(status));
                out.add(new Explained(keyword.map(KeywordGlossary.Keyword::title)
                        .orElseGet(() -> capitalise(lexicon.get(Texts.status(status)), lexicon)),
                        keyword.map(KeywordGlossary.Keyword::text).orElse("")));
            }
        }
        int vitality = state.vitality(id);
        if (vitality != 0) {
            var keyword = glossary.find(vitality > 0 ? "vitality" : "bleeding");
            var title = keyword.map(KeywordGlossary.Keyword::title).orElse(vitality > 0 ? "Vitality" : "Bleeding");
            out.add(new Explained(lexicon.get(MatchMsg.EFFECT_TURNS, title, Math.abs(vitality)),
                    keyword.map(KeywordGlossary.Keyword::text).orElse("")));
        }
        if (state.timer(id) > 0) {
            var keyword = glossary.find("timer");
            out.add(new Explained(lexicon.get(MatchMsg.EFFECT_TURNS, keyword.map(KeywordGlossary.Keyword::title).orElse("Timer"),
                    state.timer(id)), keyword.map(KeywordGlossary.Keyword::text).orElse("")));
        }
        var def = state.def(id);
        if (def.type() == CardType.UNIT && state.power(id) != def.power()) {
            int delta = state.power(id) - def.power();
            out.add(new Explained(lexicon.get(delta > 0 ? MatchMsg.EFFECT_BOOSTED : MatchMsg.EFFECT_DAMAGED, Math.abs(delta),
                    def.power()), ""));
        }
        if (state.armor(id) > 0) {
            var keyword = glossary.find("armor");
            out.add(new Explained(lexicon.get(MatchMsg.EFFECT_ARMOR, keyword.map(KeywordGlossary.Keyword::title)
                    .orElse("Armor"), state.armor(id)), keyword.map(KeywordGlossary.Keyword::text).orElse("")));
        }
        if (state.charges(id) > 0) {
            out.add(new Explained(lexicon.get(MatchMsg.EFFECT_CHARGES, state.charges(id)), ""));
        }
        if (state.cooldown(id) > 0) {
            out.add(new Explained(lexicon.get(MatchMsg.EFFECT_COOLDOWN, state.cooldown(id)), ""));
        }
        if (state.counter(id) > 0) {
            out.add(new Explained(lexicon.get(MatchMsg.EFFECT_COUNTER, state.counter(id)), ""));
        }
        return out;
    }

    /// The glossary's key of a status: its keyword's markup class.
    static String key(Status status) {
        return switch (status) {
            case RESILIENCE -> "resilient";
            case IMMUNITY -> "immune";
            default -> status.name().toLowerCase(Locale.ROOT);
        };
    }

    private static String capitalise(String text, Lexicon lexicon) {
        return text.isEmpty() ? text : text.substring(0, 1).toUpperCase(lexicon.language().locale()) + text.substring(1);
    }
}
