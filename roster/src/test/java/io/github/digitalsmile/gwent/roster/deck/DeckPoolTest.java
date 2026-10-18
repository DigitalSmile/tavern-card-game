package io.github.digitalsmile.gwent.roster.deck;

import io.github.digitalsmile.gwent.ai.habit.Move;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.DeckValidator;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The deck pool of the first release (game-flow 5, ADR 0098) on the real dump.
@Tag("data")
class DeckPoolTest {

    /// Game-flow's table: deck → leader ability and Plan.
    private static final Map<String, String> LEADERS = Map.ofEntries(
            Map.entry("nr-siege", "Stockpile"), Map.entry("nr-commandos", "Mobilization"),
            Map.entry("nr-orders", "Inspired Zeal"), Map.entry("nr-shields", "Shieldwall"),
            Map.entry("nr-control", "Pincer Maneuver"), Map.entry("nr-knights", "Royal Inspiration"),
            Map.entry("nr-uprising", "Uprising"), Map.entry("ng-tactics", "Enslave"),
            Map.entry("ng-soldiers", "Imperial Formation"), Map.entry("ng-status", "Imposter"),
            Map.entry("ng-lockup", "Imprisonment"), Map.entry("ng-assimilate", "Double Cross"),
            Map.entry("ng-control", "Tactical Decision"), Map.entry("ng-knights", "Toussaintois Hospitality"),
            Map.entry("mo-thrive", "Force of Nature"), Map.entry("mo-swarm", "Arachas Swarm"),
            Map.entry("mo-wildhunt", "White Frost"), Map.entry("mo-deathwish", "Overwhelming Hunger"),
            Map.entry("mo-carapace", "Carapace"), Map.entry("mo-vampires", "Blood Scent"),
            Map.entry("mo-relicts", "Fruits of Ysgith"),
            Map.entry("st-dwarves", "Mahakam Forge"), Map.entry("st-handbuff", "Invigorate"),
            Map.entry("st-movement", "Guerilla Tactics"), Map.entry("st-traps", "Precision Strike"),
            Map.entry("st-elves", "Deadeye Ambush"), Map.entry("st-harmony", "Call of Harmony"),
            Map.entry("st-symbiosis", "Nature's Gift"), Map.entry("sk-warriors", "Reckless Flurry"), Map.entry("sk-pirates", "Onslaught"),
            Map.entry("sk-alchemy", "Battle Trance"), Map.entry("sk-rain", "Rage of the Sea"),
            Map.entry("sk-graveyard", "Blaze of Glory"), Map.entry("sk-selfwound", "Ursine Ritual"),
            Map.entry("sk-fury", "Patricidal Fury"));
    private static final Map<String, Plan> PLANS = Map.ofEntries(
            Map.entry("nr-siege", Plan.R1_ALL_IN), Map.entry("nr-commandos", Plan.R1_TEMPO_BLEED),
            Map.entry("nr-orders", Plan.R1_TEMPO_BLEED), Map.entry("nr-shields", Plan.R1_CHEAP_LONG_R3),
            Map.entry("nr-control", Plan.ADAPTIVE), Map.entry("nr-knights", Plan.R1_CHEAP_LONG_R3),
            Map.entry("nr-uprising", Plan.R1_ALL_IN), Map.entry("ng-tactics", Plan.CARDS_FIRST),
            Map.entry("ng-soldiers", Plan.R1_TEMPO_BLEED), Map.entry("ng-status", Plan.R1_CHEAP_LONG_R3),
            Map.entry("ng-lockup", Plan.CARDS_FIRST), Map.entry("ng-assimilate", Plan.ADAPTIVE),
            Map.entry("ng-control", Plan.CARDS_FIRST), Map.entry("ng-knights", Plan.R1_TEMPO_BLEED),
            Map.entry("mo-thrive", Plan.R1_ALL_IN), Map.entry("mo-swarm", Plan.R1_ALL_IN),
            Map.entry("mo-wildhunt", Plan.R1_TEMPO_BLEED), Map.entry("mo-deathwish", Plan.R1_TEMPO_BLEED),
            Map.entry("mo-carapace", Plan.R1_CHEAP_LONG_R3), Map.entry("mo-vampires", Plan.R1_CHEAP_LONG_R3),
            Map.entry("mo-relicts", Plan.R1_CHEAP_LONG_R3),
            Map.entry("st-dwarves", Plan.R1_CHEAP_LONG_R3), Map.entry("st-handbuff", Plan.CARDS_FIRST),
            Map.entry("st-movement", Plan.ADAPTIVE), Map.entry("st-traps", Plan.ADAPTIVE),
            Map.entry("st-elves", Plan.R1_ALL_IN), Map.entry("st-harmony", Plan.R1_CHEAP_LONG_R3),
            Map.entry("st-symbiosis", Plan.R1_CHEAP_LONG_R3), Map.entry("sk-warriors", Plan.R1_ALL_IN), Map.entry("sk-pirates", Plan.R1_TEMPO_BLEED),
            Map.entry("sk-alchemy", Plan.CARDS_FIRST), Map.entry("sk-rain", Plan.CARDS_FIRST),
            Map.entry("sk-graveyard", Plan.CARDS_FIRST), Map.entry("sk-selfwound", Plan.R1_CHEAP_LONG_R3),
            Map.entry("sk-fury", Plan.CARDS_FIRST));

    private final DeckPool pool = DeckPool.standard();
    private final CardData data = CardData.standard();

    @Test
    void theReleasedDecksComeByFactionStarterFirst() {
        // The first release's 16 (ADR 0098), the three starters of the expansion's slice 1 (ADR 0109) and the
        // The five Monsters, five Skellige and three Scoia'tael archetypes of slice 2 (ADR 0110), the Traps of
        // slice 3a (ADR 0111), the six archetypes of slice 3b (ADR 0112) and the Symbiosis of slice 3e.
        assertEquals(40, pool.all().size());
        assertEquals(List.of(Faction.NORTHERN_REALMS, Faction.NILFGAARD, Faction.MONSTERS, Faction.SKELLIGE,
                Faction.SCOIATAEL), pool.factions());
        for (var faction : pool.factions()) {
            var decks = pool.of(faction);
            int expected = switch (faction) {
                case NORTHERN_REALMS, NILFGAARD -> 8;
                case MONSTERS -> 8;
                case SCOIATAEL -> 8;
                case SKELLIGE -> 8;
                default -> 1;
            };
            assertEquals(expected, decks.size(), faction.toString());
            assertTrue(decks.getFirst().starter(), faction + "'s starter first");
            assertEquals(1, decks.stream().filter(PredefinedDeck::starter).count());
        }
        for (var id : LEADERS.keySet()) {
            assertTrue(pool.find(id).isPresent(), id + ": every deck of game-flow's table is released");
        }
    }

    @Test
    void everyArchetypeLeadsWithGameFlowsLeaderAbilityAndPlan() {
        for (var deck : pool.all()) {
            if (deck.starter()) {
                continue;
            }
            assertEquals(LEADERS.get(deck.id()), data.name(deck.list().leaderId()), deck.id());
            assertEquals(Optional.of(PLANS.get(deck.id())), deck.plan(), deck.id());
            assertEquals(deck.faction(), data.pool().require(deck.list().leaderId()).faction(), deck.id());
            assertTrue(!deck.habits().isEmpty(), deck.id());
        }
        assertEquals(LEADERS.keySet().size(), pool.all().stream().filter(deck -> !deck.starter()).count());
    }

    @Test
    void everyHabitLeansOnWhatItsDeckHolds() {
        for (var deck : pool.all()) {
            var cards = deck.deck(data.pool()).cards();
            for (var habit : deck.habits()) {
                assertFalse(habit.leans().isEmpty(), deck.id() + ": " + habit.text());
                for (var lean : habit.leans()) {
                    if (lean.move() == Move.PLAY || lean.move() == Move.ORDER) {
                        assertTrue(cards.stream().anyMatch(lean.card()::matches),
                                deck.id() + ": no card for " + habit.text());
                    }
                }
            }
        }
    }

    @Test
    void everyLeaderAbilityHasItsArchetypeDeckAndAStarterLeadsWithOneOfThem() {
        var pool = DeckPool.standard();
        assertEquals(35, pool.leaders().size(), "one archetype deck per leader ability");
        for (int leader : pool.leaders()) {
            var archetype = pool.archetype(leader).orElseThrow();
            assertEquals(leader, archetype.list().leaderId());
            assertFalse(archetype.starter(), archetype.id());
        }
        assertTrue(pool.archetype(-1).isEmpty());
        var siege = pool.find("nr-siege").orElseThrow();
        assertEquals(siege, pool.archetype(pool.find("nr-starter").orElseThrow().list().leaderId()).orElseThrow());
    }

    @Test
    void aDeckWithAnotherListKeepsItsIdentityAndItsLeaderAbility() {
        var siege = DeckPool.standard().find("nr-siege").orElseThrow();
        var cards = new ArrayList<>(siege.list().cardIds());
        Collections.reverse(cards);
        var list = new DeckList(siege.list().leaderId(), siege.list().stratagemId(), cards);
        var built = siege.withList(list);
        assertEquals(list, built.list());
        assertEquals(List.of(siege.id(), siege.faction(), siege.names(), siege.plan(), siege.habits()),
                List.of(built.id(), built.faction(), built.names(), built.plan(), built.habits()));
        var other = DeckPool.standard().find("ng-knights").orElseThrow().list();
        assertThrows(IllegalArgumentException.class, () -> siege.withList(other));
    }

    @Test
    void everyDeckIsLegal() {
        var validator = new DeckValidator(RuleSet.STANDARD);
        for (var deck : pool.all()) {
            assertEquals(List.of(), validator.validate(deck.deck(data.pool())), deck.id());
        }
    }

    @Test
    void everyDeckHasAnEnglishAndARussianName() {
        for (var deck : pool.all()) {
            assertTrue(!deck.name("en").isBlank() && !deck.name("ru").isBlank(), deck.id());
            assertEquals(deck.name("en"), deck.name("de"), "English when a language has none");
        }
    }

    @Test
    void theNamesInTheFilesAreTheDumps() throws IOException {
        var wrong = new ArrayList<String>();
        for (var deck : pool.all()) {
            if (deck.starter()) {
                continue;
            }
            try (var in = DeckPool.class.getResourceAsStream("/io/github/digitalsmile/gwent/roster/deck/" + deck.id() + ".json")) {
                var root = JsonReader.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8)).asObject();
                for (var slot : List.of("leader", "stratagem")) {
                    var entry = root.object(slot);
                    if (!data.name(entry.integer("card")).equals(entry.string("name"))) {
                        wrong.add(deck.id() + " " + slot + " " + entry.string("name"));
                    }
                }
                for (var entry : root.array("cards").values()) {
                    var card = entry.asObject();
                    if (!data.name(card.integer("card")).equals(card.string("name"))) {
                        wrong.add(deck.id() + " " + card.integer("card") + " " + card.string("name"));
                    }
                }
            }
        }
        assertEquals(List.of(), wrong);
    }
}
