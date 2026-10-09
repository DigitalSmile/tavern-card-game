package io.github.digitalsmile.gwent.cards.script.scoiatael;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.scoiatael.ScoiataelWayOfTheWitcherCards.SABER_TOOTH_TIGER;

/// The Scoia'tael tokens the base set's cards Spawn (Elven Deadeye, Rowdy Dwarf, Young Dryad,
/// Wandering Treant) and the cards of later sets it Spawns and plays: Tempering (Mahakam Forge,
/// Saskia), Dryad's Caress (Saskia) and Brokilon Sentinel (Precision Strike); Dana Méadbh (Call of
/// Harmony) and Treant Mantis: Strike (Treant Mantis: Stalk) of the Crimson Curse set (ADR 0112); Saber-Tooth
/// Tiger: Stealth (Saber-Tooth Tiger) of the Way of the Witcher set. Tempering is an Iron Judgment card. Each
/// entry quotes the card text it implements.
public final class ScoiataelTokenCards {

    public static final int ELVEN_DEADEYE = 202184;
    public static final int ROWDY_DWARF = 202477;
    public static final int YOUNG_DRYAD = 202682;
    public static final int WANDERING_TREANT = 202683;
    public static final int BROKILON_SENTINEL = 202273;
    public static final int TEMPERING = 202473;
    public static final int DRYADS_CARESS = 202269;
    public static final int DANA_MEADBH = 202705;
    public static final int TREANT_MANTIS_STRIKE = 202293;
    public static final int SABER_TOOTH_TIGER_STEALTH = 202872;

    private static final String DWARF = "Dwarf";
    private static final String DRYAD = "Dryad";
    private static final int STEALTH_DAMAGE = 2;

    private ScoiataelTokenCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Doomed.
                card(ELVEN_DEADEYE, CardScript.builder().statuses(Status.DOOMED)),
                // Doomed.
                card(ROWDY_DWARF, CardScript.builder().statuses(Status.DOOMED)),
                // Doomed. Symbiosis.
                card(YOUNG_DRYAD, ScoiataelKeywords.symbiosis(CardScript.builder().statuses(Status.DOOMED))),
                // Doomed.
                card(WANDERING_TREANT, CardScript.builder().statuses(Status.DOOMED)),
                // Deploy: Damage an enemy unit by 2. Deathblow: Also Summon all copies of self from your deck to
                // this row.
                card(BROKILON_SENTINEL, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))
                        .deathblow((ctx, _) -> {
                            var row = ctx.row().orElse(Row.MELEE);
                            Targets.deck(ctx, (s, id) -> s.def(id).id() == BROKILON_SENTINEL)
                                    .forEach(id -> ctx.summon(id, row));
                        })),
                // Boost an allied unit by 5. If it's a Dwarf, also give it 2 Armor.
                card(TEMPERING, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 5);
                            if (ctx.state().hasCategory(target, DWARF)) {
                                ctx.gainArmor(target, 2);
                            }
                        })),
                // Purify an allied unit and boost it by 3. If you control a Dryad, also give it Vitality (3).
                card(DRYADS_CARESS, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.purify(target);
                            ctx.boost(target, 3);
                            if (!Targets.alliedWithCategory(ctx, DRYAD).isEmpty()) {
                                ctx.giveVitality(target, 3);
                            }
                        })),
                // Doomed. Harmony.
                card(DANA_MEADBH, ScoiataelKeywords.harmony(CardScript.builder().statuses(Status.DOOMED))),
                // No ability.
                card(TREANT_MANTIS_STRIKE, CardScript.builder()),
                // At the start of your turn, damage all enemy units that are alone on their row by 2 and transform
                // self into Saber-Tooth Tiger.
                card(SABER_TOOTH_TIGER_STEALTH, CardScript.builder()
                        .turnStart(ctx -> {
                            for (var row : Row.values()) {
                                var units = Board.row(ctx.state(), ctx.enemy(), row);
                                if (units.size() == 1) {
                                    ctx.damage(units.getFirst(), STEALTH_DAMAGE);
                                }
                            }
                            ctx.transform(ctx.self(), SABER_TOOTH_TIGER);
                        })));
    }
}
