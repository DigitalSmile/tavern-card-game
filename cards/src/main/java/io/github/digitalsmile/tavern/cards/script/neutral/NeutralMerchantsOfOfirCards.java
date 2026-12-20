package io.github.digitalsmile.tavern.cards.script.neutral;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.effect.DeckPosition;
import io.github.digitalsmile.tavern.rules.script.Ability;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.monsters.MonstersMerchantsOfOfirCards.URN_OF_SHADOWS;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.BASILISK_VENOM;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.CEREMONIAL_DAGGER;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.CRYSTAL_SKULL;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.CURSED_SCROLL;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.ENCHANTED_ARMOR;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards.MAGIC_LAMP;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMerchantsOfOfirCards.COLLAR;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsMerchantsOfOfirCards.ENGINEERING_SOLUTION;
import static io.github.digitalsmile.tavern.cards.script.scoiatael.ScoiataelMerchantsOfOfirCards.AEN_SEIDHE_SABER;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeMerchantsOfOfirCards.MASK_OF_UROBOROS;

/// Neutral cards of the Merchants of Ofir set (ADR 0033) and the Desert Treasure they spawn; the set's
/// Neutral stratagems are in [NeutralLeaderCards].
public final class NeutralMerchantsOfOfirCards {

    public static final int RADEYAH = 202478;
    public static final int MATTA_HUURI = 202480;
    public static final int DULLA_KHAMANNI = 202481;
    public static final int RUNEWRIGHT = 202482;
    public static final int OFIRI_MERCHANT = 202487;
    public static final int DESERT_TREASURE = 202569;
    public static final int SAER_QUAN = 202483;
    public static final int KING_COBRA = 202486;
    public static final int MARAAL = 202479;
    public static final int CARAVAN_VANGUARD = 202484;
    public static final int CARAVAN_GUARD = 202485;

    /// Each scripted faction's stratagem (Merchants of Ofir).
    private static final Map<Faction, Integer> FACTION_STRATAGEMS = Map.of(
            Faction.NORTHERN_REALMS, ENGINEERING_SOLUTION, Faction.NILFGAARD, COLLAR,
            Faction.SCOIATAEL, AEN_SEIDHE_SABER, Faction.MONSTERS, URN_OF_SHADOWS, Faction.SKELLIGE, MASK_OF_UROBOROS);

    private NeutralMerchantsOfOfirCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // If your starting deck has no duplicates, Deploy (Melee): Spawn your faction stratagem on this row.
                // Deploy (Ranged): Create a Neutral stratagem on this row.
                card(RADEYAH, CardScript.builder()
                        .deploy(ctx -> {
                            if (!Conditions.noDuplicates(ctx)) {
                                return;
                            }
                            if (ctx.row().orElseThrow() == Row.MELEE) {
                                var stratagem = FACTION_STRATAGEMS.get(ctx.state().leader(ctx.side()).faction());
                                if (stratagem != null) {
                                    ctx.spawn(stratagem, ctx.side(), Row.MELEE);
                                }
                            } else {
                                ctx.create(1);
                            }
                        })
                        .creation(1, Sources.cards(BASILISK_VENOM, CRYSTAL_SKULL, ENCHANTED_ARMOR, CURSED_SCROLL,
                                        CEREMONIAL_DAGGER, MAGIC_LAMP),
                                (ctx, stratagem) -> ctx.spawn(stratagem, ctx.side(), ctx.row().orElseThrow()))),
                // Deploy (Ranged): If neither player has passed and your opponent's hand is not full, they draw the
                // lowest-cost card, and you draw the highest-cost card. (From their own decks; ties go to the
                // topmost card.)
                card(MATTA_HUURI, CardScript.builder()
                        .deploy(ctx -> {
                            var state = ctx.state();
                            if (ctx.row().orElseThrow() != Row.RANGED || state.hasPassed(0) || state.hasPassed(1)
                                    || state.zoneSize(ctx.enemy(), Zone.HAND) >= state.rules().handLimit()) {
                                return;
                            }
                            Comparator<Integer> cost = Comparator.comparingInt(id -> state.def(id).provision());
                            topFirst(ctx, ctx.enemy()).stream().min(cost).ifPresent(ctx::drawCard);
                            topFirst(ctx, ctx.side()).stream().max(cost).ifPresent(ctx::drawCard);
                        })),
                // Deploy: If you control Runewright, Spawn Desert Treasure on this row.
                card(DULLA_KHAMANNI, CardScript.builder().deploy(treasure(RUNEWRIGHT))),
                // Deploy: If you control Dulla kh'Amanni, Spawn Desert Treasure on this row.
                card(RUNEWRIGHT, CardScript.builder().deploy(treasure(DULLA_KHAMANNI))),
                // Deploy: Swap the top card of your opponent's deck with yours.
                card(OFIRI_MERCHANT, CardScript.builder()
                        .deploy(ctx -> {
                            Optional<Integer> mine = Targets.topOfDeck(ctx, ctx.side(), 1).stream().findFirst();
                            Optional<Integer> theirs = Targets.topOfDeck(ctx, ctx.enemy(), 1).stream().findFirst();
                            if (mine.isPresent() && theirs.isPresent()) {
                                ctx.moveToDeck(mine.get(), ctx.enemy(), DeckPosition.TOP);
                                ctx.moveToDeck(theirs.get(), ctx.side(), DeckPosition.TOP);
                            }
                        })),
                // Doomed. Zeal. Order: Spawn and play a random legendary unit from any faction.
                card(DESERT_TREASURE, CardScript.builder()
                        .statuses(Status.DOOMED, Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.createRandom(1, 0))
                        .creation(1, Sources.catalog(Sources.legendary().and(Sources.unit())),
                                (ctx, unit) -> ctx.createAndPlay(unit))),
                // Deploy: Damage an enemy unit by the number of units you control.
                card(SAER_QUAN, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.damage(target, ctx.allyUnits().size()))),
                // Deploy: Poison an enemy unit.
                card(KING_COBRA, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.poison(target))),
                // Deploy: Poison an enemy unit. Order (Melee): Poison an enemy unit.
                card(MARAAL, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .order(OrderSpec.once(), Abilities.ON_MELEE, ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.poison(target))),
                // Deploy (Melee): Boost self by 3. Deploy (Ranged): Spawn a base copy of self on this
                // row. Bonded: Combine both abilities instead.
                card(CARAVAN_VANGUARD, CardScript.builder()
                        .deploy(ctx -> {
                            boolean bonded = Conditions.bonded(ctx);
                            var row = ctx.row().orElseThrow();
                            if (bonded || row == Row.MELEE) {
                                ctx.boost(ctx.self(), 3);
                            }
                            if (bonded || row == Row.RANGED) {
                                ctx.spawn(ctx.state().def(ctx.self()).id(), ctx.state().sideOf(ctx.self()), row);
                            }
                        })),
                // Deploy: Damage an enemy unit by 1. Increase this damage by 1 for every 3 power the target has.
                card(CARAVAN_GUARD, CardScript.builder()
                        .deployTarget(Targets::enemyUnit,
                                (ctx, target) -> ctx.damage(target, 1 + ctx.state().power(target) / 3))));
    }

    /// "If you control `partner`, Spawn Desert Treasure on this row."
    private static Ability treasure(int partner) {
        return ctx -> {
            if (Conditions.controls(ctx, partner)) {
                ctx.spawn(DESERT_TREASURE, ctx.side(), ctx.row().orElseThrow());
            }
        };
    }

    /// `player`'s deck, top card first.
    private static List<Integer> topFirst(EffectContext ctx, int player) {
        return Arrays.stream(ctx.state().cards(player, Zone.DECK)).boxed().toList().reversed();
    }
}
