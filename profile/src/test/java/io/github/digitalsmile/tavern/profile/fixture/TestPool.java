package io.github.digitalsmile.tavern.profile.fixture;

import io.github.digitalsmile.tavern.cards.pool.CardPool;
import io.github.digitalsmile.tavern.cards.pool.PoolEntry;
import io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.withImplemented;

/// A small synthetic pool for the deck builder's tests.
///
/// - Northern Realms leaders 1 (bonus 15) and 2 (bonus 10), Nilfgaard leader 3, a Neutral leader 4
///   and an unimplemented Northern Realms leader 5;
/// - stratagems: Tactical Advantage (Neutral, 0, non-ownable as in the dump) and 11 (Northern Realms, 2), 12 (Nilfgaard);
/// - Northern Realms bronze units 100–119 (provision 4, 5, 6, 7 cycling) and golds 130–139
///   (provision 9–13, categories "Soldier");
/// - Neutral bronze special 200 (5) and gold unit 201 (10, "Witcher");
/// - Nilfgaard bronze unit 300; a token 400 and an unimplemented unit 401 of Northern Realms;
/// - Neutral bronze units 500–519 that cost nothing, to fill a deck.
public final class TestPool {

    public static final int NR_LEADER = 1;
    public static final int NR_LEADER_SMALL = 2;
    public static final int NG_LEADER = 3;
    public static final int NEUTRAL_LEADER = 4;
    public static final int UNIMPLEMENTED_LEADER = 5;
    public static final int TACTICAL_ADVANTAGE = NeutralLeaderCards.TACTICAL_ADVANTAGE;
    public static final int NR_STRATAGEM = 11;
    public static final int NG_STRATAGEM = 12;
    public static final int NEUTRAL_SPECIAL = 200;
    public static final int WITCHER = 201;
    public static final int NG_UNIT = 300;
    public static final int TOKEN = 400;
    public static final int UNIMPLEMENTED = 401;
    public static final int FREE = 500;
    public static final int FREE_COUNT = 20;

    private static final Map<Integer, String> NAMES = Map.of(100, "Kaedweni Knight", 101, "Lyrian Scytheman",
            WITCHER, "Geralt", NEUTRAL_SPECIAL, "Alzur's Thunder");

    private TestPool() {
    }

    public static CardPool pool() {
        var entries = new ArrayList<PoolEntry>();
        entries.add(entry(card(NR_LEADER, Faction.NORTHERN_REALMS, CardType.LEADER_ABILITY, CardColor.LEADER, 0, 15)));
        entries.add(entry(card(NR_LEADER_SMALL, Faction.NORTHERN_REALMS, CardType.LEADER_ABILITY, CardColor.LEADER, 0,
                10)));
        entries.add(entry(card(NG_LEADER, Faction.NILFGAARD, CardType.LEADER_ABILITY, CardColor.LEADER, 0, 15)));
        entries.add(entry(card(NEUTRAL_LEADER, Faction.NEUTRAL, CardType.LEADER_ABILITY, CardColor.LEADER, 0, 15)));
        entries.add(entry(withImplemented(card(UNIMPLEMENTED_LEADER, Faction.NORTHERN_REALMS, CardType.LEADER_ABILITY,
                CardColor.LEADER, 0, 15), false)));
        entries.add(new PoolEntry(card(TACTICAL_ADVANTAGE, Faction.NEUTRAL, CardType.STRATAGEM, CardColor.GOLD, 0, 0),
                "NonOwnable", true, true, 0, List.of()));
        entries.add(entry(card(NR_STRATAGEM, Faction.NORTHERN_REALMS, CardType.STRATAGEM, CardColor.GOLD, 0, 2)));
        entries.add(entry(card(NG_STRATAGEM, Faction.NILFGAARD, CardType.STRATAGEM, CardColor.GOLD, 0, 0)));
        for (int i = 0; i < 20; i++) {
            entries.add(entry(card(100 + i, Faction.NORTHERN_REALMS, CardType.UNIT, CardColor.BRONZE, 3, 4 + i % 4)));
        }
        for (int i = 0; i < 10; i++) {
            entries.add(entry(card(130 + i, Faction.NORTHERN_REALMS, CardType.UNIT, CardColor.GOLD, 8, 9 + i % 5,
                    List.of("Soldier"))));
        }
        entries.add(entry(card(NEUTRAL_SPECIAL, Faction.NEUTRAL, CardType.SPECIAL, CardColor.BRONZE, 0, 5)));
        entries.add(entry(card(WITCHER, Faction.NEUTRAL, CardType.UNIT, CardColor.GOLD, 6, 10, List.of("Witcher"))));
        entries.add(entry(card(NG_UNIT, Faction.NILFGAARD, CardType.UNIT, CardColor.BRONZE, 3, 4)));
        entries.add(new PoolEntry(card(TOKEN, Faction.NORTHERN_REALMS, CardType.UNIT, CardColor.BRONZE, 1, 0), "token",
                true, false, 0, List.of()));
        entries.add(entry(withImplemented(card(UNIMPLEMENTED, Faction.NORTHERN_REALMS, CardType.UNIT, CardColor.BRONZE,
                3, 4), false)));
        for (int i = 0; i < FREE_COUNT; i++) {
            entries.add(entry(card(FREE + i, Faction.NEUTRAL, CardType.UNIT, CardColor.BRONZE, 1, 0)));
        }
        return CardPool.of(entries);
    }

    /// English test names; `#id` for the rest.
    public static IntFunction<String> names() {
        return id -> NAMES.getOrDefault(id, "#" + id);
    }

    public static CardDef card(int id, Faction faction, CardType type, CardColor color, int power, int provision) {
        return card(id, faction, type, color, power, provision, List.of());
    }

    private static CardDef card(int id, Faction faction, CardType type, CardColor color, int power, int provision,
                                List<String> categories) {
        var rarity = color == CardColor.BRONZE ? Rarity.COMMON : Rarity.LEGENDARY;
        return new CardDef(id, faction, type, color, rarity, power, 0, provision, categories, Set.of(), id, false, true);
    }

    private static PoolEntry entry(CardDef def) {
        return new PoolEntry(def, "base", false, true, 0, List.of());
    }
}
