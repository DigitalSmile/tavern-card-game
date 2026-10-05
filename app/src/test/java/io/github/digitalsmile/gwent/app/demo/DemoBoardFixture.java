package io.github.digitalsmile.gwent.app.demo;

import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;

import java.util.ArrayList;
import java.util.List;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.special;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;

/// A demo board of synthetic cards, so the board's tests need no dump: "Unit <id>" and
/// "Special <id>", the player's first unit id 1.
public final class DemoBoardFixture {

    private DemoBoardFixture() {
    }

    /// 7 units and 8 specials for the player, 7 Nilfgaard units (the last one gold) and 7 specials for
    /// the opponent.
    public static List<List<CardDef>> decks() {
        var player = new ArrayList<CardDef>();
        var opponent = new ArrayList<CardDef>();
        for (var i = 1; i <= 7; i++) {
            player.add(unit(i, i + 1));
            opponent.add(unit(100 + i, i, Faction.NILFGAARD, i == 7 ? CardColor.GOLD : CardColor.BRONZE, 5));
        }
        for (var i = 1; i <= 8; i++) {
            player.add(special(50 + i));
            if (i <= 7) {
                opponent.add(special(150 + i));
            }
        }
        return List.of(player, opponent);
    }

    public static DemoBoard board() {
        var decks = decks();
        return DemoBoard.of(decks.get(0), decks.get(1), DemoBoardFixture::name);
    }

    public static String name(int id) {
        return (id % 100 > 50 ? "Special " : "Unit ") + id;
    }
}
