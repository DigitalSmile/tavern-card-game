package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersPriceOfPowerCards.BLOODY_MISTRESS;

/// Monsters tokens that scripted cards create (ADR 0030): the Drone of Sandor de Baccalà, Arachas
/// Swarm and the Arachas cards, the Harpy of the Harpy Egg (the Monsters starter deck), the Ekimmara
/// of Overwhelming Hunger, the Woodland Spirit of Force of Nature and the Frightener that Frightener:
/// Dormant awakens into (the Monsters base set); the Gernichora's Fruit of Fruits of Ysgith (slice 3b,
/// ADR 0112); the Rat of the Merchants of Ofir Specters and Wererat (slice 3c); Auberon: Invader and Auberon:
/// Conqueror, the three Red Riders options and Gernichora (Master Mirror and Price of Power, slice 3d).
public final class MonstersTokenCards {

    /// Sandor de Baccalà spawns it into the opponent's deck; Arachas Swarm, Arachas Nest and Arachas
    /// Behemoth spawn it on the controller's rows.
    public static final int DRONE = 132304;
    /// A Harpy Egg's Deathwish spawns it.
    public static final int HARPY = 132315;
    /// Overwhelming Hunger spawns it on the destroyed unit's row; Blood Scent, Crimson Curse, Katakan and
    /// Dettlaff van der Eretein spawn it too.
    public static final int EKIMMARA = 132313;
    /// Force of Nature spawns and plays it.
    public static final int WOODLAND_SPIRIT = 202706;
    /// Frightener: Dormant transforms into it.
    public static final int FRIGHTENER_AWAKENED = 202104;
    /// Fruits of Ysgith spawns it on an allied row.
    public static final int GERNICHORAS_FRUIT = 202183;
    /// Plague Maiden, Noonwraith, Nightwraith and Wererat spawn it.
    public static final int RAT = 202567;
    /// Auberon: King evolves into it.
    public static final int AUBERON_INVADER = 202604;
    /// Auberon: Invader evolves into it (Devotion).
    public static final int AUBERON_CONQUEROR = 202605;
    /// Red Riders' options, spawned and played.
    public static final int RED_RIDERS_PRECISION = 202703;
    public static final int RED_RIDERS_SPREAD = 202704;
    public static final int RED_RIDERS_CHARGE = 203125;
    /// Bloody Mistress transforms into it, and it back into her.
    public static final int GERNICHORA = 202994;

    private static final String WILD_HUNT = "Wild Hunt";
    private static final int PRECISION_FROST_TURNS = 4;
    private static final int SPREAD_FROST_TURNS = 2;
    private static final int CHARGE_FROST_TURNS = 2;

    private MonstersTokenCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Doomed.
                card(DRONE, CardScript.builder().statuses(Status.DOOMED)),
                // Doomed.
                card(HARPY, CardScript.builder().statuses(Status.DOOMED)),
                // Doomed.
                card(EKIMMARA, CardScript.builder().statuses(Status.DOOMED)),
                // Doomed.
                card(WOODLAND_SPIRIT, CardScript.builder().statuses(Status.DOOMED)),
                // Immunity.
                card(FRIGHTENER_AWAKENED, CardScript.builder().statuses(Status.IMMUNITY)),
                // Doomed. Thrive.
                card(GERNICHORAS_FRUIT, MonstersKeywords.thrive(CardScript.builder().statuses(Status.DOOMED))),
                // Doomed.
                card(RAT, CardScript.builder().statuses(Status.DOOMED)),
                // Deploy: Create and play a bronze Wild Hunt unit. Devotion: At the start of the round, while in hand
                // or deck, evolve. (It evolves into Auberon: Conqueror.)
                card(AUBERON_INVADER, Abilities.evolveWithDevotion(AUBERON_CONQUEROR, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.catalog(MonstersMasterMirrorCards.bronzeWildHuntUnit()),
                                EffectContext::createAndPlay))),
                // Veil. Deploy: Spawn and play a bronze Wild Hunt unit from your starting deck. Whenever you play a Wild
                // Hunt unit, boost it by 1. (A base copy, every one offered.)
                card(AUBERON_CONQUEROR, CardScript.builder()
                        .statuses(Status.VEIL)
                        .deploy(ctx -> ctx.chooseCard(1))
                        .creation(1, Sources.startingDeck(false, MonstersMasterMirrorCards.bronzeWildHuntUnit()),
                                EffectContext::createAndPlay)
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(unit, WILD_HUNT)
                                    && Board.isOnBoard(ctx.state(), unit)) {
                                ctx.boost(unit, 1);
                            }
                        })),
                // Spawn Frost on an enemy row for 4 turns.
                card(RED_RIDERS_PRECISION, Abilities.rowEffect(RowEffect.FROST, PRECISION_FROST_TURNS)),
                // Spawn Frost on both enemy rows for 2 turns.
                card(RED_RIDERS_SPREAD, CardScript.builder()
                        .deploy(ctx -> MonstersMasterMirrorCards.frostOnBothEnemyRows(ctx, SPREAD_FROST_TURNS))),
                // Spawn Frost on an enemy row for 2 turns, then replay a bronze Wild Hunt unit. (An allied one.)
                card(RED_RIDERS_CHARGE, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.enemy()), (ctx, row) -> {
                            ctx.spawnRowEffect(row, RowEffect.FROST, CHARGE_FROST_TURNS);
                            ctx.choose(2);
                        })
                        .choice(2, ctx -> ctx.allyUnits().stream()
                                .filter(id -> MonstersMasterMirrorCards.bronzeWildHunt(ctx.state(), id)).toList(),
                                Abilities::replay)),
                // At the end of your turn, transform self into Bloody Mistress without changing power. Sabbath: At the
                // end of your turn, boost self by 1 for each allied Gernichora's Fruit instead.
                card(GERNICHORA, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (!MonstersKeywords.sabbath(ctx)) {
                                MonstersPriceOfPowerCards.transformKeepingPower(ctx, BLOODY_MISTRESS);
                                return;
                            }
                            int fruits = (int) ctx.allyUnits().stream()
                                    .filter(id -> ctx.state().def(id).id() == GERNICHORAS_FRUIT).count();
                            if (fruits > 0) {
                                ctx.boost(ctx.self(), fruits);
                            }
                        })));
    }
}
