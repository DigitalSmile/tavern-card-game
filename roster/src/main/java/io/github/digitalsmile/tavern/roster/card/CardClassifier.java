package io.github.digitalsmile.tavern.roster.card;

import io.github.digitalsmile.tavern.ai.card.CardClass;
import io.github.digitalsmile.tavern.ai.card.CardClasses;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.pool.PoolEntry;
import io.github.digitalsmile.tavern.rules.card.CardDef;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/// Works out what each card does from its English ability text and keywords (ADR 0105), for the
/// Characters' `answers` and the Signature rules that read card classes:
///
/// | Class | When |
/// |---|---|
/// | removal | it damages, destroys, locks, poisons, banishes, seizes or resets, and names an enemy or "a unit" |
/// | engine | a unit or artifact with an Order, Cooldown, charges or Patience, or a turn end or "whenever" in its text |
/// | boost | it boosts something other than itself |
/// | protect | it heals, or gives a Shield or Vitality to an ally, a unit or its neighbours |
/// | draw | it draws, looks at the top of a deck, shuffles, or puts a hand card back |
/// | wound | it damages an allied unit or itself, or (a unit or artifact) the unit to its right or left, outside quoted Infusions (ADR 0116) |
/// | move | it moves a unit, "it" or all units of a row to the other row (ADR 0116) |
/// | trigger | it consumes an allied unit, destroys an (adjacent) allied unit, or triggers a Deathwish (ADR 0116) |
///
/// A reading of words, not of the scripts: a card may be missed or mislabelled, and `CardClassifierTest`
/// pins the cards the rules care about most.
public final class CardClassifier {

    private static final List<String> REMOVING = List.of("damage", "destroy", "lock", "poison", "banish", "seize",
            "reset the power");
    private static final Pattern A_UNIT = Pattern.compile("(damage|destroy|lock|poison|banish) (a|all|\\d+) units?");
    private static final Set<String> ENGINE_WORDS = Set.of("order", "cooldown", "charge", "patience");
    private static final Pattern BOOSTS = Pattern.compile("boost (?!self)");
    private static final Pattern DRAWS = Pattern.compile("(?<!opponent )\\bdraws? (a|up|as|the|\\d)");
    private static final Pattern MOVES = Pattern.compile("\\bmove (a|an|all|it|\\d+)\\b[^.\\n]*to the other row");
    private static final List<String> FIXES = List.of("look at the top", "shuffle", "from your hand to the top of");
    private static final Pattern QUOTED = Pattern.compile("\"[^\"]*\"");
    private static final Pattern WOUNDS = Pattern.compile("damage (an |a random |another )?allied units?|damage self");
    private static final Pattern WOUNDS_BESIDE = Pattern.compile("damage the unit to the (right|left)");
    private static final Pattern TRIGGERS = Pattern.compile(
            "consume an allied unit|destroy an (adjacent )?allied unit|trigger [^.:\\n]*deathwish");

    private CardClassifier() {
    }

    /// The classes of every card of `data`'s pool.
    public static CardClasses classify(CardData data) {
        var english = data.strings("en");
        var byCard = new HashMap<Integer, Set<CardClass>>();
        data.pool().entries().map(PoolEntry::def).forEach(def -> {
            var text = english.find(def.id()).map(strings -> strings.ability()).orElse("");
            var classes = classify(def, text);
            if (!classes.isEmpty()) {
                byCard.put(def.id(), classes);
            }
        });
        return CardClasses.of(byCard);
    }

    /// The classes of the game's cards, worked out once.
    public static CardClasses standard() {
        return Standard.CLASSES;
    }

    private static final class Standard {
        static final CardClasses CLASSES = classify(CardData.standard());
    }

    /// The classes of `card` with the ability `text`.
    static Set<CardClass> classify(CardDef card, String text) {
        var t = text.toLowerCase(Locale.ROOT);
        var classes = EnumSet.noneOf(CardClass.class);
        if (REMOVING.stream().anyMatch(t::contains) && (t.contains("enemy") || A_UNIT.matcher(t).find())) {
            classes.add(CardClass.REMOVAL);
        }
        if (card.type().isBoardCard() && (card.keywords().stream().anyMatch(ENGINE_WORDS::contains)
                || t.contains("at the end of your turn") || t.contains("whenever"))) {
            classes.add(CardClass.ENGINE);
        }
        if (BOOSTS.matcher(t).find()) {
            classes.add(CardClass.BOOST);
        }
        if (t.contains("heal") || (t.contains("shield") || t.contains("vitality"))
                && (t.contains("allied") || t.contains("a unit") || t.contains("adjacent"))) {
            classes.add(CardClass.PROTECT);
        }
        if (DRAWS.matcher(t).find() || FIXES.stream().anyMatch(t::contains)) {
            classes.add(CardClass.DRAW);
        }
        var own = QUOTED.matcher(t).replaceAll("");
        if (WOUNDS.matcher(own).find() || card.type().isBoardCard() && WOUNDS_BESIDE.matcher(own).find()) {
            classes.add(CardClass.WOUND);
        }
        if (MOVES.matcher(t).find()) {
            classes.add(CardClass.MOVE);
        }
        if (TRIGGERS.matcher(t).find()) {
            classes.add(CardClass.TRIGGER);
        }
        return classes;
    }
}
