package io.github.digitalsmile.gwent.cards.script.scoiatael;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// The Scoia'tael tokens the base set's cards Spawn (Elven Deadeye, Rowdy Dwarf, Young Dryad,
/// Wandering Treant) and the cards of later sets it Spawns and plays: Tempering (Mahakam Forge,
/// Saskia), Dryad's Caress (Saskia) and Brokilon Sentinel (Precision Strike); Dana Méadbh (Call of
/// Harmony) and Treant Mantis: Strike (Treant Mantis: Stalk) of the Crimson Curse set (ADR 0112). Each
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

    private static final String DWARF = "Dwarf";
    private static final String DRYAD = "Dryad";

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
                card(TREANT_MANTIS_STRIKE, CardScript.builder()));
    }
}
