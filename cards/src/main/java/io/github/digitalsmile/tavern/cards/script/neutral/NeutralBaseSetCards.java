package io.github.digitalsmile.tavern.cards.script.neutral;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Scenarios;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.script.Ability;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards.BITING_FROST;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards.IMPENETRABLE_FOG;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralStarterCards.TORRENTIAL_RAIN;

/// Neutral cards of the base set (ADR 0021) beyond the starter decks, its Unmillable cards included: the
/// Witchers and Vampires, Mages, Dragons, Constructs and the other units, the specials and artifacts, with the
/// tokens they make (Cow, Chort, Duda: Agitator and Companion); Scepter of Storms, which Vaedermakar names;
/// Ragh Nar Roog's Scenario (ADR 0018), Trial of the Grasses' and Tainted Ale's Infusions (ADR 0019),
/// Summoning Circle and Ale of the Ancestors (ADR 0034). Each entry quotes the card text it implements.
public final class NeutralBaseSetCards {

    public static final int CIRI = 112101;
    public static final int GERALT_IGNI = 112102;
    public static final int REGIS = 112104;
    public static final int REGIS_HIGHER_VAMPIRE = 112105;
    public static final int TRISS_MERIGOLD = 112106;
    public static final int VILLENTRETENMERTH = 112107;
    public static final int MYRGTABRAKKE = 112205;
    public static final int OCVIST = 112206;
    public static final int OPERATOR = 112208;
    public static final int ROACH = 112210;
    public static final int IRIS_VON_EVEREC = 112215;
    public static final int VAEDERMAKAR = 113208;
    public static final int TRISS_BUTTERFLIES = 122107;
    public static final int COLOSSAL_IFRIT = 132210;
    public static final int PRIMORDIAL_DAO = 132213;
    public static final int ENRAGED_IFRIT = 132404;
    public static final int FRENZIED_DAO = 132405;
    public static final int IRIS_COMPANIONS = 200083;
    public static final int STREGOBOR = 200091;
    public static final int ESKEL_PATHFINDER = 200236;
    public static final int SAESENTHESSIS_BLAZE = 201613;
    public static final int YENNEFER_DIVINATION = 201780;
    public static final int IHUARRAQUAX = 201817;
    public static final int ANGOULEME = 202149;
    public static final int DECOY = 113201;
    public static final int COMMANDERS_HORN = 113207;
    public static final int BEKKERS_DARK_MIRROR = 113315;
    public static final int WYVERN_SCALE_SHIELD = 133301;
    public static final int DOPPLER = 201631;
    public static final int SIHIL = 201632;
    public static final int MASTERFUL_SIHIL = 203203;
    public static final int BLACK_BLOOD = 201697;
    public static final int SCEPTER_OF_STORMS = 202220;
    public static final int SUNSET_WANDERERS = 202953;
    public static final int SUMMONING_CIRCLE = 200022;
    public static final int ALE_OF_THE_ANCESTORS = 200532;
    public static final int GERALT_OF_RIVIA = 112103;
    public static final int YENNEFER_CONJURER = 112113;
    public static final int CYPRIAN_WILEY = 112214;
    public static final int GAUNTER_ODIMM = 132215;
    public static final int WOLF_PACK = 132403;
    public static final int DORREGARAY_OF_VOLE = 200087;
    public static final int SCOUT = 201704;
    public static final int STAMMELFORDS_TREMORS = 113204;
    public static final int ALZURS_THUNDER = 113301;
    public static final int SWALLOW = 113310;
    public static final int DIMERITIUM_SHACKLES = 113319;
    public static final int WOLFSBANE = 200226;
    public static final int BONE_TALISMAN = 201598;
    public static final int BEKKERS_ROCKSLIDE = 201634;
    public static final int SPORES = 201744;
    public static final int CIRI_DASH = 112110;
    public static final int GERALT_AARD = 112111;
    public static final int OLGIERD_VON_EVEREC = 112207;
    public static final int FRANCIS_BEDLAM = 112213;
    public static final int MERIGOLDS_HAILSTORM = 113202;
    public static final int DIMERITIUM_BOMB = 113205;
    public static final int MANTICORE_VENOM = 113306;
    public static final int ARTEFACT_COMPRESSION = 200053;
    public static final int CROWS_EYE = 200224;
    public static final int MAHAKAM_ALE = 200519;
    public static final int GOLDEN_FROTH = 201749;
    public static final int JOHNNY = 112211;
    public static final int SARAH = 112212;
    public static final int PEASANT_MILITIA = 201753;
    public static final int ALZURS_DOUBLE_CROSS = 113209;
    public static final int MARCHING_ORDERS = 200019;
    public static final int ROYAL_DECREE = 200154;
    public static final int ARACHAS_VENOM = 200023;
    public static final int VIGOS_MUZZLE = 200225;
    public static final int ESKEL = 112202;
    public static final int VESEMIR = 112203;
    public static final int LAMBERT = 112204;
    public static final int UMAS_CURSE = 200058;
    public static final int AGUARA_TRUE_FORM = 200056;
    public static final int TRISS_TELEKINESIS = 201773;
    public static final int CLEAR_SKIES = 113303;
    public static final int ADRENALINE_RUSH = 113307;
    public static final int EPIDEMIC = 113308;
    public static final int LACERATE = 153301;
    public static final int COW = 201576;
    public static final int ROCK_BARRAGE = 201647;
    public static final int YENNEFER_OF_VENGERBERG = 112108;
    public static final int ZOLTAN_SCOUNDREL = 112109;
    public static final int DUDA_COMPANION = 112403;
    public static final int DUDA_AGITATOR = 112404;
    public static final int CARETAKER = 132106;
    public static final int KORATHI_HEATWAVE = 200018;
    public static final int AGUARA = 200062;
    public static final int NIVELLEN = 200089;
    public static final int LAMBERT_SWORDMASTER = 200235;
    public static final int GERMAIN_PIQUANT = 200523;
    public static final int DANDELION_VAINGLORY = 201774;
    public static final int THUNDERBOLT = 113311;
    public static final int PETRIS_PHILTER = 200008;
    public static final int GARRISON = 201639;
    public static final int MANDRAKE = 200223;
    public static final int GLORIOUS_HUNT = 201635;
    public static final int SCORCH = 113309;
    public static final int BLIZZARD = 113206;
    public static final int NECROMANCY = 200020;
    public static final int RENEW = 113316;
    public static final int HANMARVYNS_BLUE_DREAM = 200079;
    public static final int AVALLACH_SAGE = 112112;
    public static final int DUDU = 112201;
    public static final int PRIZE_WINNING_COW = 112209;
    public static final int CHORT = 200320;
    public static final int UNICORN = 112401;
    public static final int CHIRONEX = 112402;
    public static final int CARLO_VARESE = 122216;
    public static final int VESEMIR_MENTOR = 200237;
    public static final int GERALT_YRDEN = 201523;
    public static final int CIRI_NOVA = Conditions.CIRI_NOVA;
    public static final int GERALT_PROFESSIONAL = 201772;
    public static final int DANDELION_POET = 201776;
    public static final int RAGH_NAR_ROOG = 113101;
    public static final int TRIAL_OF_THE_GRASSES = 200078;
    public static final int TAINTED_ALE = 200530;

    private static final String DRAGON = "Dragon";
    private static final int CIRCLE_CHOICE = 80;
    private static final int CIRCLE_SUMMON = 81;
    private static final int ALE_CHOICE = 82;
    private static final int ALE_COOLDOWN = 2;
    private static final int ALE_BOOST = 3;
    private static final String CONSTRUCT = "Construct";
    private static final int IGNI_TOTAL = 40;
    private static final int IGNI_INITIATIVE_TOTAL = 25;
    private static final int ENRAGED_DAMAGE = 5;
    private static final int SCEPTER_DURATION = 3;
    private static final int MASTERFUL_DAMAGE = 3;
    private static final int ANGOULEME_BOOST = 6;
    /// Regis's memo: the row code above the number of units the row had.
    private static final int COUNT_BITS = 8;
    private static final int COUNT_MASK = (1 << COUNT_BITS) - 1;
    private static final String WITCHER = "Witcher";

    private NeutralBaseSetCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.concat(setCards().stream(), lastCards().stream()).toList();
    }

    private static List<ScriptedCard> setCards() {
        return Stream.of(witchersAndVampires(), mages(), dragons(), constructs(), others(), specials(), wanderers())
                .flatMap(List::stream).toList();
    }

    private static List<ScriptedCard> witchersAndVampires() {
        return List.of(
                // Deploy: Damage 3 enemy units by 1. When you lose a round, move self back to your hand. (From
                // the battlefield, at the end of the round, ADR 0035.)
                card(CIRI, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(1, 3))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .roundEnd(ctx -> {
                            if (Conditions.lostThisRound(ctx)) {
                                ctx.returnToHand(ctx.self());
                            }
                        })),
                // Deploy: Destroy the highest-power unit(s) on an enemy row with a total of 40 or more power.
                // Initiative: … with a total of 25 or more power instead.
                card(GERALT_IGNI, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> {
                            int total = Conditions.initiative(ctx) ? IGNI_INITIATIVE_TOTAL : IGNI_TOTAL;
                            return ctx.rows(ctx.enemy()).stream().filter(code -> rowTotal(ctx, code) >= total).toList();
                        }, (ctx, code) -> Board.highestPower(ctx.state(), ctx.unitsOn(code)).forEach(ctx::destroy))),
                // Deploy: Damage all units on an enemy row by 1. Initiative: If any were destroyed, repeat this
                // ability. (Until a pass destroys none.)
                card(REGIS, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.enemy()), (ctx, code) -> {
                            boolean initiative = Conditions.initiative(ctx);
                            regisPass(ctx, code, initiative);
                        })
                        .step(2, ctx -> {
                            int code = ctx.memo() >>> COUNT_BITS;
                            if (ctx.unitsOn(code).size() < (ctx.memo() & COUNT_MASK)) {
                                regisPass(ctx, code, true);
                            }
                        })),
                // Order (Melee): Drain an enemy unit by the amount of boost it has.
                card(REGIS_HIGHER_VAMPIRE, CardScript.builder()
                        .orderTarget(OrderSpec.once(), Abilities.ON_MELEE, Targets::enemyUnit, (ctx, target) -> {
                            var state = ctx.state();
                            int boost = Math.max(0, state.power(target) - state.def(target).power());
                            int dealt = state.hasStatus(target, Status.SHIELD) ? 0 : Math.min(boost, state.power(target));
                            ctx.damageIgnoringArmor(target, boost);
                            ctx.boost(ctx.self(), dealt);
                        })),
                // Deploy: Destroy an enemy unit with a primary category that is not in your starting deck.
                card(ESKEL_PATHFINDER, CardScript.builder()
                        .deployTarget(ctx -> {
                            var own = new HashSet<String>();
                            ctx.startingDeck(ctx.side()).forEach(id -> own.addAll(ctx.state().def(id).categories()));
                            return ctx.enemyUnits().stream()
                                    .filter(id -> primaryCategory(ctx.state(), id).filter(c -> !own.contains(c)).isPresent())
                                    .toList();
                        }, (ctx, target) -> ctx.destroy(target))),
                // Deploy: Destroy an enemy unit with 9 or more power.
                card(GERALT_OF_RIVIA, CardScript.builder()
                        .deployTarget(Targets.where(Targets::enemyUnit, (s, id) -> s.power(id) >= 9),
                                (ctx, target) -> ctx.destroy(target))),
                // Timer 4: Draw a card.
                card(CIRI_DASH, CardScript.builder()
                        .timer(4, ctx -> ctx.draw(ctx.side()))),
                // Deploy (Melee): Damage 3 enemy units by 2, then move them to the Ranged row.
                card(GERALT_AARD, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.chooseUpTo(1, 3)))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, 2);
                            ctx.move(target, Row.RANGED);
                        })),
                // Deploy (Adrenaline 4): Summon Vesemir and Lambert from your deck.
                card(ESKEL, CardScript.builder()
                        .deploy(summonWitchers(VESEMIR, LAMBERT))),
                // Deploy (Adrenaline 4): Summon Eskel and Lambert from your deck.
                card(VESEMIR, CardScript.builder()
                        .deploy(summonWitchers(ESKEL, LAMBERT))),
                // Deploy (Adrenaline 4): Summon Eskel and Vesemir from your deck.
                card(LAMBERT, CardScript.builder()
                        .deploy(summonWitchers(ESKEL, VESEMIR))),
                // Deploy: Damage an enemy unit and all copies of that unit on your opponent's side by 2.
                card(LAMBERT_SWORDMASTER, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.enemyUnits().stream()
                                .filter(id -> ctx.state().def(id).id() == ctx.state().def(target).id())
                                .forEach(id -> ctx.damage(id, 2)))),
                // Deploy: Boost all Witchers you control by 1. Adrenaline 4: Also boost all Witchers in your hand and deck.
                card(VESEMIR_MENTOR, CardScript.builder()
                        .deploy(ctx -> {
                            Targets.alliedWithCategory(ctx, "Witcher").forEach(id -> ctx.boost(id, 1));
                            if (Conditions.adrenaline(ctx, 4)) {
                                Targets.hand(ctx, Targets.category("Witcher")).forEach(id -> ctx.boost(id, 1));
                                Targets.deck(ctx, Targets.category("Witcher")).forEach(id -> ctx.boost(id, 1));
                            }
                        })),
                // Deploy (Melee): Reset the power of all units on a row. Adrenaline 2: Reset the power of all
                // units on an allied row instead.
                card(GERALT_YRDEN, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.chooseRow(1)))
                        .choice(1, ctx -> Conditions.adrenaline(ctx, 2) ? ctx.rows(ctx.side()) : ctx.allRows(),
                                (ctx, row) -> ctx.unitsOn(row).forEach(ctx::reset))),
                // Deploy: If your starting deck does not have cards with a provision cost of 10 or more, gain
                // Resilience, Shield, and Veil. Ciri: Nova and Golden Nekker are excluded from this condition.
                card(CIRI_NOVA, CardScript.builder()
                        .deploy(ctx -> {
                            if (Conditions.noCardOfTenProvisions(ctx)) {
                                ctx.give(ctx.self(), Status.RESILIENCE);
                                ctx.give(ctx.self(), Status.SHIELD);
                                ctx.give(ctx.self(), Status.VEIL);
                            }
                        })),
                // Deploy: Damage 3 units by 1. If you control another Witcher, also gain Zeal.
                // Order: Damage an enemy unit by 3. If its power is a multiple of 3, destroy it instead.
                card(GERALT_PROFESSIONAL, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.chooseUpTo(1, 3);
                            if (ctx.otherAllyUnits().stream()
                                    .anyMatch(id -> ctx.state().hasCategory(id, "Witcher"))) {
                                ctx.give(ctx.self(), Status.ZEAL);
                            }
                        })
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, Targets::enemyUnit, (ctx, target) -> {
                            if (ctx.state().power(target) % 3 == 0) {
                                ctx.destroy(target);
                            } else {
                                ctx.damage(target, 3);
                            }
                        })));
    }

    private static List<ScriptedCard> mages() {
        return List.of(
                // Deploy (Ranged): Reveal a random unit from your deck and damage an enemy unit by its power.
                card(TRISS_MERIGOLD, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.random(Targets.deckUnits(ctx)).ifPresent(unit -> {
                            ctx.reveal(unit);
                            ctx.choose(1, ctx.state().power(unit));
                        })))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, ctx.memo()))),
                // Deploy (Ranged): Reveal a random unit from your deck, then boost an allied unit by its power.
                card(YENNEFER_DIVINATION, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.random(Targets.deckUnits(ctx)).ifPresent(unit -> {
                            ctx.reveal(unit);
                            ctx.choose(1, ctx.state().power(unit));
                        })))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, ctx.memo()))),
                // Deploy (Ranged): Shuffle a card from your hand into your deck, then draw a unit of your choice
                // and boost it by 3.
                card(TRISS_BUTTERFLIES, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> {
                            ctx.choose(1);
                            ctx.then(2);
                        }))
                        .choice(1, EffectContext::hand, (ctx, card) -> ctx.shuffleIntoDeck(card))
                        .step(2, ctx -> ctx.choose(3))
                        .choice(3, Targets::deckUnits, (ctx, unit) -> {
                            ctx.drawCard(unit);
                            ctx.boost(unit, 3);
                        })),
                // Timer 2 (Ranged): Each player draws a unit and sets its power to 1.
                card(STREGOBOR, CardScript.builder()
                        .timer(2, ctx -> {
                            if (ctx.state().zoneOf(ctx.self()) != Zone.RANGED) {
                                return;
                            }
                            for (int player : new int[]{ctx.side(), ctx.enemy()}) {
                                if (ctx.state().zoneSize(player, Zone.HAND) < ctx.state().rules().handLimit()) {
                                    Targets.topOfDeck(ctx, player, Targets::unit).ifPresent(unit -> {
                                        ctx.drawCard(unit);
                                        ctx.setPower(unit, 1);
                                    });
                                }
                            }
                        })),
                // Deploy (Melee): Increase all row effect durations by 1. Deploy (Ranged): Decrease all row effect
                // durations by 1. If you control Scepter of Storms, increase or decrease the durations by 3
                // instead.
                card(VAEDERMAKAR, CardScript.builder()
                        .deploy(ctx -> {
                            int amount = Board.cards(ctx.state(), ctx.side()).stream()
                                    .anyMatch(id -> ctx.state().def(id).id() == SCEPTER_OF_STORMS) ? SCEPTER_DURATION : 1;
                            int delta = ctx.row().equals(Optional.of(Row.MELEE)) ? amount : -amount;
                            ctx.allRows().forEach(code -> ctx.changeRowEffect(code, delta));
                        })),
                // Deploy: Spawn a base copy of a bronze unit from your hand on this row and the opposite row.
                card(OPERATOR, CardScript.builder()
                        .deployTarget(ctx -> Targets.hand(ctx, (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id)),
                                (ctx, unit) -> {
                                    int cardId = ctx.state().def(unit).id();
                                    var row = ctx.row().orElseThrow();
                                    ctx.spawn(cardId, ctx.side(), row);
                                    ctx.spawn(cardId, ctx.enemy(), row);
                                })),
                // Zeal. Order: Deal 1 damage to the highest-power enemy unit(s). Cooldown: 1
                card(YENNEFER_CONJURER, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(1), ctx -> Board.highestPower(ctx.state(), ctx.enemyUnits())
                                .forEach(id -> ctx.damage(id, 1)))),
                // Deploy: Lock a unit.
                card(DORREGARAY_OF_VOLE, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> ctx.give(target, Status.LOCK))),
                // Deploy (Ranged): Create and play a bronze special card from either player's starting deck.
                card(TRISS_TELEKINESIS, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.create(1)))
                        .creation(1, Sources.bothStartingDecks(Sources.bronze().and(Sources.special())),
                                EffectContext::createAndPlay)),
                // Deploy (Melee): Damage all other units by 2. Deploy (Ranged): Boost all other units by 2.
                card(YENNEFER_OF_VENGERBERG, CardScript.builder()
                        .deploy(ctx -> {
                            boolean melee = ctx.row().orElseThrow() == Row.MELEE;
                            ctx.otherUnits().forEach(id -> {
                                if (melee) {
                                    ctx.damage(id, 2);
                                } else {
                                    ctx.boost(id, 2);
                                }
                            });
                        })),
                // Deploy (Ranged): Play an artifact from your deck.
                card(AVALLACH_SAGE, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.choose(1)))
                        .choice(1, ctx -> Targets.deck(ctx, (s, id) -> s.def(id).type() == CardType.ARTIFACT),
                                (ctx, target) -> ctx.playFromDeck(target))));
    }

    private static List<ScriptedCard> dragons() {
        ReactionAbility blaze = (ctx, player, unit, _) -> {
            if (player == ctx.enemy() && ctx.state().activePlayer() == ctx.side()
                    && ctx.state().def(unit).type() == CardType.UNIT) {
                ctx.boost(ctx.self(), 1);
            }
        };
        var saesenthessis = Abilities.lineage(CardScript.builder());
        for (var reaction : List.of(Reaction.UNIT_DESTROYED, Reaction.UNIT_BANISHED)) {
            saesenthessis.whenever(reaction, blaze).wheneverIn(Zone.HAND, reaction, blaze)
                    .wheneverIn(Zone.DECK, reaction, blaze);
        }
        return List.of(
                // Lineage. Timer 3: Destroy the highest-power unit(s) on the battlefield, excluding Dragons you
                // control.
                card(VILLENTRETENMERTH, Abilities.lineage(CardScript.builder())
                        .timer(3, ctx -> {
                            var candidates = ctx.allUnits().stream()
                                    .filter(id -> !(ctx.state().sideOf(id) == ctx.side()
                                            && ctx.state().hasCategory(id, DRAGON)))
                                    .toList();
                            Board.highestPower(ctx.state(), candidates).forEach(ctx::destroy);
                        })),
                // Lineage. Deploy: Draw a Dragon, then move a card from your hand to the bottom of your deck.
                // Order: Damage an enemy unit by 1. Charges: 0. At the start of the game, set the number of
                // Charges to match your Lineage. (The Lineage is kept in the counter; the charges come when it
                // enters the board.)
                card(MYRGTABRAKKE, CardScript.builder()
                        .gameStart(ctx -> {
                            int lineage = Abilities.lineage(ctx);
                            ctx.boost(ctx.self(), lineage);
                            ctx.addCounter(ctx.self(), lineage);
                        })
                        .deploy(ctx -> {
                            ctx.gainCharges(ctx.self(), ctx.counter());
                            Targets.topOfDeck(ctx, ctx.side(), Targets.category(DRAGON)).ifPresent(ctx::drawCard);
                            ctx.then(2);
                        })
                        .step(2, ctx -> ctx.choose(2))
                        .choice(2, EffectContext::hand, (ctx, card) -> ctx.putOnBottom(card))
                        .orderTarget(OrderSpec.charges(0), Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))),
                // Lineage. Deploy: Spawn Cataclysm on the opposite row for 2 turns. Timer 3: Damage all enemy units
                // by 1.
                card(OCVIST, Abilities.lineage(CardScript.builder())
                        .deploy(ctx -> ctx.spawnRowEffect(new RowRef(ctx.enemy(), ctx.row().orElseThrow()).code(),
                                RowEffect.CATACLYSM, 2))
                        .timer(3, ctx -> ctx.enemyUnits().forEach(id -> ctx.damage(id, 1)))),
                // Lineage. While in hand, deck, or on the battlefield, whenever an enemy unit is destroyed or
                // Banished during your turn, boost self by 1.
                card(SAESENTHESSIS_BLAZE, saesenthessis));
    }

    private static List<ScriptedCard> constructs() {
        return List.of(
                // Zeal. Order: Damage 3 adjacent enemy units by [0]. Increase this value by 1 for each Construct
                // you played this game. Cooldown: 3
                card(COLOSSAL_IFRIT, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .orderTarget(OrderSpec.cooldown(3), Targets::enemyUnit, (ctx, target) -> {
                            int damage = constructsPlayed(ctx);
                            var targets = new ArrayList<>(List.of(target));
                            targets.addAll(Board.adjacent(ctx.state(), target));
                            targets.forEach(id -> ctx.damage(id, damage));
                        })),
                // Shield. Deploy: Boost self by [0]. Increase this value by 1 for each Construct you played this
                // game.
                card(PRIMORDIAL_DAO, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .deploy(ctx -> ctx.boost(ctx.self(), constructsPlayed(ctx)))),
                // Deploy: Damage an enemy unit by [5]. Increase this value by 1 for each Construct you played this
                // game.
                card(ENRAGED_IFRIT, CardScript.builder()
                        .deployTarget(Targets::enemyUnit,
                                (ctx, target) -> ctx.damage(target, ENRAGED_DAMAGE + constructsPlayed(ctx)))),
                // Deploy: Play [1] Rock Barrage(s) from your deck. Increase this value by 1 for each Construct you
                // played this game. If no Rock Barrages are available, move an enemy unit to the other row
                // instead.
                card(FRENZIED_DAO, CardScript.builder()
                        .deploy(ctx -> {
                            var barrages = Targets.deck(ctx, (s, id) -> s.def(id).id() == ROCK_BARRAGE).reversed();
                            if (barrages.isEmpty()) {
                                ctx.choose(1);
                            } else {
                                barrages.stream().limit(1 + constructsPlayed(ctx)).forEach(ctx::playFromDeck);
                            }
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.move(target,
                                ctx.state().zoneOf(target) == Zone.MELEE ? Row.RANGED : Row.MELEE))));
    }

    private static List<ScriptedCard> others() {
        ReactionAbility goldPlayed = (ctx, player, card, _) -> {
            if (player == ctx.side() && card != ctx.self() && ctx.state().def(card).color() == CardColor.GOLD) {
                ctx.summon(ctx.self(), Targets.randomRow(ctx));
            }
        };
        return List.of(
                // When you play a gold card, Summon self from your deck to a random allied row.
                card(ROACH, CardScript.builder()
                        .wheneverIn(Zone.DECK, Reaction.UNIT_PLAYED, goldPlayed)
                        .wheneverIn(Zone.DECK, Reaction.SPECIAL_PLAYED, goldPlayed)
                        .wheneverIn(Zone.DECK, Reaction.ARTIFACT_PLAYED, goldPlayed)),
                // At the end of your turn, if this card is in your graveyard, boost all units in your deck by 1,
                // then Banish self.
                card(IRIS_VON_EVEREC, CardScript.builder()
                        .wheneverIn(Zone.GRAVEYARD, Reaction.TURN_ENDED, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                Targets.deckUnits(ctx).forEach(id -> ctx.boost(id, 1));
                                ctx.banish(ctx.self());
                            }
                        })),
                // Deploy: Draw a card of your choice, then Discard a random card. If you have Iris in your hand,
                // choose which card to Discard instead.
                card(IRIS_COMPANIONS, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.then(2);
                        })
                        .choice(1, EffectContext::deck, (ctx, card) -> ctx.drawCard(card))
                        .step(2, ctx -> {
                            if (Conditions.cardInHand(ctx, IRIS_VON_EVEREC)) {
                                ctx.choose(3);
                            } else {
                                ctx.random(ctx.hand()).ifPresent(ctx::discard);
                            }
                        })
                        .choice(3, EffectContext::hand, (ctx, card) -> ctx.discard(card))),
                // Deploy (Melee): Each player Summons the highest-provision cost unit from their deck to their
                // Melee row. Deploy (Ranged): Each player Summons the lowest-provision cost unit from their deck
                // to their Ranged row.
                card(IHUARRAQUAX, CardScript.builder()
                        .deploy(ctx -> {
                            var row = ctx.row().orElseThrow();
                            Comparator<Integer> byProvision = Comparator.comparingInt(id -> ctx.state().def(id).provision());
                            for (int player : new int[]{ctx.side(), ctx.enemy()}) {
                                var units = deckUnitsTopFirst(ctx.state(), player);
                                var pick = row == Row.MELEE ? units.stream().max(byProvision) : units.stream().min(byProvision);
                                pick.ifPresent(id -> ctx.summonFor(id, player, row));
                            }
                        })),
                // Deploy: Create and play an artifact from your opponent's starting deck. If your opponent has no
                // artifact in their starting deck, boost self by 6 instead.
                card(ANGOULEME, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.startingDeck(ctx.enemy()).stream()
                                    .anyMatch(id -> ctx.state().def(id).type() == CardType.ARTIFACT)) {
                                ctx.create(1);
                            } else {
                                ctx.boost(ctx.self(), ANGOULEME_BOOST);
                            }
                        })
                        .creation(1, Sources.startingDeck(true, def -> def.type() == CardType.ARTIFACT),
                                EffectContext::createAndPlay)),
                // Deploy (Melee): Choose a unit in your hand, then boost self by the number of units in your hand
                // with the same primary category. Deploy (Ranged): Boost self by 1 for each unique primary category
                // among units in your hand.
                card(DOPPLER, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.row().equals(Optional.of(Row.MELEE))) {
                                ctx.choose(1);
                            } else {
                                ctx.boost(ctx.self(), (int) handUnits(ctx).stream()
                                        .map(id -> primaryCategory(ctx.state(), id)).flatMap(Optional::stream)
                                        .distinct().count());
                            }
                        })
                        .choice(1, NeutralBaseSetCards::handUnits, (ctx, chosen) -> {
                            var category = primaryCategory(ctx.state(), chosen);
                            ctx.boost(ctx.self(), category.isEmpty() ? 0 : (int) handUnits(ctx).stream()
                                    .filter(id -> primaryCategory(ctx.state(), id).equals(category)).count());
                        })),
                // Deploy: Banish a unit with power 4 or less.
                card(CYPRIAN_WILEY, CardScript.builder()
                        .deployTarget(Targets.where(Targets::anyUnit, (s, id) -> s.power(id) <= 4),
                                (ctx, target) -> ctx.banish(target))),
                // Deploy: Give an enemy unit Doomed. Order: Destroy a Doomed enemy unit.
                card(GAUNTER_ODIMM, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.give(target, Status.DOOMED))
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, Targets.where(Targets::enemyUnit, (s, id) -> s.hasStatus(id, Status.DOOMED)),
                                (ctx, target) -> ctx.destroy(target))),
                // Deploy: Boost self by 1 for each allied unit on this row.
                card(WOLF_PACK, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(),
                                (int) ctx.thisRow().stream().filter(id -> id != ctx.self()).count()))),
                // Deploy: Move a unit to the other row.
                card(SCOUT, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> Board.rowOf(ctx.state(), target)
                                .ifPresent(row -> ctx.move(target, row.other())))),
                // Order: Heal self. Cooldown: 1
                card(OLGIERD_VON_EVEREC, CardScript.builder()
                        .order(OrderSpec.cooldown(1), ctx -> ctx.heal(ctx.self()))),
                // At the end of your turn, boost the lowest-power unit in your hand by 1.
                card(FRANCIS_BEDLAM, CardScript.builder()
                        .turnEnd(ctx -> ctx.lowestOne(Board.handUnits(ctx.state(), ctx.side())).ifPresent(id -> ctx.boost(id, 1)))),
                // Whenever you play a special card, damage a random enemy unit by 2.
                card(JOHNNY, CardScript.builder()
                        .whenever(Reaction.SPECIAL_PLAYED, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                ctx.random(ctx.enemyUnits()).ifPresent(id -> ctx.damage(id, 2));
                            }
                        })),
                // Whenever you play a special card, boost a random allied unit by 2.
                card(SARAH, CardScript.builder()
                        .whenever(Reaction.SPECIAL_PLAYED, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                ctx.random(ctx.allyUnits()).ifPresent(id -> ctx.boost(id, 2));
                            }
                        })),
                // Whenever you play a unit with Deploy, boost self by 1.
                card(PEASANT_MILITIA, CardScript.builder()
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, subject, _) -> {
                            if (player == ctx.side() && ctx.state().def(subject).keywords().contains("deploy")) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Deploy (Ranged): Create and play a special card from any faction.
                card(AGUARA_TRUE_FORM, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.create(1)))
                        .creation(1, Sources.catalog(Sources.special()), EffectContext::createAndPlay)),
                // Doomed.
                card(COW, CardScript.builder().statuses(Status.DOOMED)),
                // Deploy (Melee): Spawn and play Duda: Agitator. Deploy (Ranged): Spawn and play Duda: Companion.
                card(ZOLTAN_SCOUNDREL, CardScript.builder()
                        .deploy(ctx -> ctx.createAndPlay(ctx.row().orElseThrow() == Row.MELEE ? DUDA_AGITATOR
                                : DUDA_COMPANION))),
                // Zeal. Order: Purify a unit. Cooldown: 2.
                card(CARETAKER, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .orderTarget(OrderSpec.cooldown(2), Targets::anyUnit, (ctx, target) -> ctx.purify(target))),
                // Deploy (Melee): Lock a unit. Deploy (Ranged): Remove a unit's Lock.
                card(AGUARA, CardScript.builder()
                        .deploy(ctx -> ctx.choose(ctx.row().orElseThrow() == Row.MELEE ? 1 : 2))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.give(target, Status.LOCK))
                        .choice(2, Targets.where(Targets::anyUnit, (s, id) -> s.hasStatus(id, Status.LOCK)),
                                (ctx, target) -> ctx.remove(target, Status.LOCK))),
                // Deploy: Move all units on an enemy row to the other row.
                card(NIVELLEN, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.enemy()), (ctx, row) -> ctx.unitsOn(row)
                                .forEach(id -> ctx.move(id, Board.rowOf(ctx.state(), id).orElseThrow().other())))),
                // Deploy: Spawn 2 Cows to the right, then Spawn 2 Cows to the left of this unit.
                // Order: Spawn a Cow on this row. Cooldown: 3.
                card(GERMAIN_PIQUANT, CardScript.builder()
                        .deploy(ctx -> {
                            var row = ctx.row().orElseThrow();
                            int side = ctx.state().sideOf(ctx.self());
                            int index = ctx.state().indexOf(ctx.self());
                            for (int i = 0; i < 2; i++) {
                                ctx.spawnAt(COW, side, row, index + 1);
                            }
                            for (int i = 0; i < 2; i++) {
                                ctx.spawnAt(COW, side, row, index);
                            }
                        })
                        .order(OrderSpec.cooldown(3), ctx -> ctx.row()
                                .ifPresent(row -> ctx.spawn(COW, ctx.state().sideOf(ctx.self()), row)))),
                // Deploy: Destroy an enemy Beast.
                card(DANDELION_VAINGLORY, CardScript.builder()
                        .deployTarget(Targets.where(Targets::enemyUnit, (s, id) -> s.hasCategory(id, "Beast")),
                                (ctx, target) -> ctx.destroy(target))),
                // Deploy: Transform into a base copy of an enemy unit.
                card(DUDU, CardScript.builder()
                        .deployTarget(Targets::enemyUnit,
                                (ctx, target) -> ctx.transform(ctx.self(), ctx.state().def(target).id()))),
                // Order: Transform into Chort.
                card(PRIZE_WINNING_COW, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.transform(ctx.self(), CHORT))),
                // No ability.
                card(CHORT, CardScript.builder()),
                // Deploy: Boost an allied unit by 3. If you control Chironex, boost it by 6 instead. If you have
                // Chironex in your hand, also play it, then draw a card.
                card(UNICORN, CardScript.builder()
                        .deploy(ctx -> pair(ctx, CHIRONEX))
                        .choice(1, Targets::alliedUnit,
                                (ctx, target) -> ctx.boost(target, Conditions.controls(ctx, CHIRONEX) ? 6 : 3))),
                // Deploy: Damage an enemy unit by 3. If you control Unicorn, damage it by 6 instead. If you have
                // Unicorn in your hand, also play it, then draw a card.
                card(CHIRONEX, CardScript.builder()
                        .deploy(ctx -> pair(ctx, UNICORN))
                        .choice(1, Targets::enemyUnit,
                                (ctx, target) -> ctx.damage(target, Conditions.controls(ctx, UNICORN) ? 6 : 3))),
                // Deploy (Melee): Damage an enemy unit by 1 for each card in your hand.
                card(CARLO_VARESE, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, ctx.hand().size()))),
                // Deploy: Draw a card, then play a card.
                card(DANDELION_POET, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.draw(ctx.side());
                            ctx.choose(1);
                        })
                        .choice(1, ctx -> Targets.hand(ctx, NeutralBaseSetCards::playable),
                                (ctx, target) -> ctx.playFromHand(target))));
    }

    /// Sunset Wanderers, which use the start placements (ADR 0024).
    private static List<ScriptedCard> wanderers() {
        return List.of(
                // This card starts in the leftmost position of your hand. At the start of your turn, while in hand,
                // move self one position to the right, then boost self by 1. At the end of your turn, if you
                // haven't passed and there are no cards to the right of this card, Summon self from your hand to a
                // random allied row, then draw a card. (It starts on top of the deck, so it is drawn first.)
                card(SUNSET_WANDERERS, CardScript.builder()
                        .startPlacement(ctx -> ctx.putOnTop(ctx.self()))
                        .wheneverIn(Zone.HAND, Reaction.TURN_STARTED, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                ctx.moveInHand(ctx.self(), 1);
                                ctx.boost(ctx.self(), 1);
                            }
                        })
                        .wheneverIn(Zone.HAND, Reaction.TURN_ENDED, (ctx, player, _, _) -> {
                            var hand = ctx.hand();
                            if (player == ctx.side() && !ctx.state().hasPassed(ctx.side())
                                    && hand.getLast() == ctx.self()) {
                                ctx.summonFrom(ctx.self(), Zone.HAND, Targets.randomRow(ctx), -1);
                                ctx.draw(ctx.side());
                            }
                        })));
    }

    private static List<ScriptedCard> specials() {
        return List.of(
                // Shuffle an allied unit on the battlefield into your deck, then play the top unit from your deck.
                card(DECOY, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.then(2);
                        })
                        .choice(1, Targets::alliedUnit, (ctx, unit) -> ctx.shuffleIntoDeck(unit))
                        .step(2, ctx -> Targets.topOfDeck(ctx, ctx.side(), Targets::unit).ifPresent(ctx::playFromDeck))),
                // Boost 5 adjacent units by 2. Boost bronze units by an additional 1 for each gold unit adjacent to
                // them.
                card(COMMANDERS_HORN, CardScript.builder()
                        .deployTarget(Targets::alliedUnit, (ctx, center) -> {
                            var state = ctx.state();
                            var row = Board.row(state, state.sideOf(center), state.zoneOf(center).row().orElseThrow());
                            int index = row.indexOf(center);
                            for (var id : row.subList(Math.max(0, index - 2), Math.min(row.size(), index + 3))) {
                                if (state.def(id).type() != CardType.UNIT) {
                                    continue;
                                }
                                int extra = !Targets.bronze(state, id) ? 0 : (int) Board.adjacent(state, id).stream()
                                        .filter(n -> state.def(n).type() == CardType.UNIT
                                                && state.def(n).color() == CardColor.GOLD).count();
                                ctx.boost(id, 2 + extra);
                            }
                        })),
                // Choose a unit. If it's boosted, damage it by double the amount boosted. If it's damaged, boost
                // it by double the amount damaged.
                card(BEKKERS_DARK_MIRROR, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> {
                            int difference = ctx.state().power(target) - ctx.state().def(target).power();
                            if (difference > 0) {
                                ctx.damage(target, 2 * difference);
                            } else if (difference < 0) {
                                ctx.boost(target, -2 * difference);
                            }
                        })),
                // Boost an allied unit by 4 and give it a Shield. While in your graveyard, when you play a unit,
                // give it a Shield, then Banish self.
                card(WYVERN_SCALE_SHIELD, CardScript.builder()
                        .deployTarget(Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 4);
                            ctx.give(target, Status.SHIELD);
                        })
                        .wheneverIn(Zone.GRAVEYARD, Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side()) {
                                ctx.give(unit, Status.SHIELD);
                                ctx.banish(ctx.self());
                            }
                        })),
                // Damage an enemy unit by 1. Deathblow: Play a bronze card from your hand, then move Sihil back to
                // your hand. Initiative: Also increase the damage by 1 for the rest of the game. If the damage was
                // 3, transform into Masterful Sihil instead. (The increase is kept in the counter; Sihil returns
                // only after playing a bronze card.)
                card(SIHIL, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1, 1 + ctx.counter()))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, ctx.memo());
                            if (Conditions.initiative(ctx)) {
                                if (ctx.memo() >= MASTERFUL_DAMAGE) {
                                    ctx.transform(ctx.self(), MASTERFUL_SIHIL);
                                } else {
                                    ctx.addCounter(ctx.self(), 1);
                                }
                            }
                        })
                        .deathblow((ctx, _) -> ctx.choose(2))
                        .choice(2, NeutralBaseSetCards::bronzeHandCards, NeutralBaseSetCards::playAndReturn)),
                // Damage an enemy unit by 3, then play a bronze card from your hand, then move Masterful Sihil back
                // to your hand. (It returns only after playing a bronze card, ADR 0021.)
                card(MASTERFUL_SIHIL, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.then(2);
                        })
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, MASTERFUL_DAMAGE))
                        .step(2, ctx -> ctx.choose(3))
                        .choice(3, NeutralBaseSetCards::bronzeHandCards, NeutralBaseSetCards::playAndReturn)),
                // The next time an enemy receives a boost, destroy that unit and self.
                card(BLACK_BLOOD, CardScript.builder()
                        .whenever(Reaction.BOOSTED, (ctx, player, unit, _) -> {
                            if (player == ctx.enemy()) {
                                ctx.destroy(unit);
                                ctx.destroy(ctx.self());
                            }
                        })),
                // Deploy: Spawn and play Biting Frost, Impenetrable Fog, or Torrential Rain. Order: Increase the
                // row effect duration on an enemy row by 1 turn.
                card(SCEPTER_OF_STORMS, CardScript.builder()
                        .deploy(ctx -> ctx.chooseCard(1))
                        .creation(1, Sources.cards(BITING_FROST, IMPENETRABLE_FOG, TORRENTIAL_RAIN),
                                EffectContext::createAndPlay)
                        .order(OrderSpec.once(), ctx -> ctx.chooseRow(2))
                        .choice(2, ctx -> ctx.rows(ctx.enemy()).stream()
                                        .filter(code -> {
                                            var ref = RowRef.of(code);
                                            return ctx.state().rowEffect(ref.side(), ref.row()).isPresent();
                                        }).toList(),
                                (ctx, code) -> ctx.changeRowEffect(code, 1))),
                // Damage all enemy units by 1.
                card(STAMMELFORDS_TREMORS, CardScript.builder()
                        .deploy(ctx -> ctx.enemyUnits().forEach(id -> ctx.damage(id, 1)))),
                // Damage a unit by 5.
                card(ALZURS_THUNDER, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> ctx.damage(target, 5))),
                // Boost a unit by 6.
                card(SWALLOW, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> ctx.boost(target, 6))),
                // Lock a unit and damage it by 3.
                card(DIMERITIUM_SHACKLES, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> {
                            ctx.give(target, Status.LOCK);
                            ctx.damage(target, 3);
                        })),
                // Set an enemy unit's power to 1.
                card(WOLFSBANE, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> ctx.setPower(target, 1))),
                // Boost all allied units by 1.
                card(BONE_TALISMAN, CardScript.builder()
                        .deploy(ctx -> ctx.allyUnits().forEach(id -> ctx.boost(id, 1)))),
                // Damage a unit by 8.
                card(BEKKERS_ROCKSLIDE, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> ctx.damage(target, 8))),
                // Reset the power of a unit.
                card(SPORES, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> ctx.reset(target))),
                // Damage 5 enemy units by 2.
                card(MERIGOLDS_HAILSTORM, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(1, 5))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))),
                // Damage a unit by 4 and give it Veil.
                card(DIMERITIUM_BOMB, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> {
                            ctx.damage(target, 4);
                            ctx.give(target, Status.VEIL);
                        })),
                // Damage 3 enemy units by 3.
                card(MANTICORE_VENOM, CardScript.builder()
                        .deploy(ctx -> ctx.chooseUpTo(1, 3))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 3))),
                // Lock a unit and reset its power.
                card(ARTEFACT_COMPRESSION, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> {
                            ctx.give(target, Status.LOCK);
                            ctx.reset(target);
                        })),
                // Purify an allied unit and boost it by 4.
                card(CROWS_EYE, CardScript.builder()
                        .deployTarget(Targets::alliedUnit, (ctx, target) -> {
                            ctx.purify(target);
                            ctx.boost(target, 4);
                        })),
                // Boost a unit by 5 and remove its Lock.
                card(MAHAKAM_ALE, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> {
                            ctx.boost(target, 5);
                            ctx.remove(target, Status.LOCK);
                        })),
                // Boost 3 adjacent units by 2.
                card(GOLDEN_FROTH, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> {
                            ctx.boost(target, 2);
                            Board.adjacent(ctx.state(), target).forEach(id -> ctx.boost(id, 2));
                        })),
                // Play the highest-power unit from your deck.
                card(ALZURS_DOUBLE_CROSS, CardScript.builder()
                        .deploy(ctx -> ctx.highestOne(Targets.deckUnits(ctx))
                                .ifPresent(ctx::playFromDeck))),
                // Play the lowest-power unit from your deck.
                card(MARCHING_ORDERS, CardScript.builder()
                        .deploy(ctx -> ctx.lowestOne(Targets.deckUnits(ctx))
                                .ifPresent(ctx::playFromDeck))),
                // Play a unit from your deck.
                card(ROYAL_DECREE, CardScript.builder()
                        .deployTarget(Targets::deckUnits, (ctx, target) -> ctx.playFromDeck(target))),
                // Damage a unit by 3. Deathblow: Also damage adjacent units by 3.
                card(ARACHAS_VENOM, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> ctx.damage(target, 3))
                        .deathblow((ctx, kill) -> kill.adjacent().forEach(id -> ctx.damage(id, 3)))),
                // Lock an enemy unit with 6 or less power and Seize it.
                card(VIGOS_MUZZLE, CardScript.builder()
                        .deployTarget(Targets.where(Targets::enemyUnit, (s, id) -> s.power(id) <= 6), (ctx, target) -> {
                            ctx.give(target, Status.LOCK);
                            ctx.seize(target);
                        })),
                // Create and play a gold unit from any faction.
                card(UMAS_CURSE, CardScript.builder()
                        .deploy(ctx -> ctx.create(1))
                        .creation(1, Sources.catalog(Sources.gold().and(Sources.unit())), EffectContext::createAndPlay)),
                // Boost all units on an allied row by 1.
                card(CLEAR_SKIES, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.side()), (ctx, row) -> ctx.unitsOn(row).forEach(id -> ctx.boost(id, 1)))),
                // Boost an allied unit by 8 if there are no other units on that row.
                card(ADRENALINE_RUSH, CardScript.builder()
                        .deployTarget(Targets::alliedUnit, (ctx, target) -> {
                            var row = Board.rowOf(ctx.state(), target).orElseThrow();
                            if (Board.row(ctx.state(), ctx.state().sideOf(target), row).size() == 1) {
                                ctx.boost(target, 8);
                            }
                        })),
                // Destroy a 4-provision cost unit.
                card(EPIDEMIC, CardScript.builder()
                        .deployTarget(Targets.where(Targets::anyUnit, (s, id) -> s.def(id).provision() == 4),
                                (ctx, target) -> ctx.destroy(target))),
                // Damage all units on a row by 2.
                card(LACERATE, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, EffectContext::allRows, (ctx, row) -> ctx.unitsOn(row).forEach(id -> ctx.damage(id, 2)))),
                // Damage an enemy unit by 4 and move it to the other row.
                card(ROCK_BARRAGE, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, target) -> {
                            var row = Board.rowOf(ctx.state(), target).orElseThrow();
                            ctx.damage(target, 4);
                            ctx.move(target, row.other());
                        })),
                // Doomed. Boost all units on a row by 1.
                card(DUDA_COMPANION, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, EffectContext::allRows, (ctx, row) -> ctx.unitsOn(row).forEach(id -> ctx.boost(id, 1)))),
                // Doomed. Damage all units on a row by 1.
                card(DUDA_AGITATOR, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, EffectContext::allRows, (ctx, row) -> ctx.unitsOn(row).forEach(id -> ctx.damage(id, 1)))),
                // Banish a unit or an artifact.
                card(KORATHI_HEATWAVE, CardScript.builder()
                        .deployTarget(ctx -> {
                            var cards = new ArrayList<>(Board.cards(ctx.state(), 0));
                            cards.addAll(Board.cards(ctx.state(), 1));
                            return cards.stream().filter(id -> ctx.state().def(id).type() == CardType.UNIT
                                    || ctx.state().def(id).type() == CardType.ARTIFACT).toList();
                        }, (ctx, target) -> ctx.banish(target))),
                // Deploy: Boost an allied unit by 3. Order: Boost an allied unit by 3.
                card(THUNDERBOLT, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 3))),
                // Deploy: Boost an allied unit by 3. Order: Give an allied unit Zeal.
                card(PETRIS_PHILTER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 3))
                        .choice(2, Targets::alliedUnit, (ctx, target) -> ctx.give(target, Status.ZEAL))),
                // Resilience. Deploy: Spawn and play a base copy of a bronze Soldier from your starting deck.
                // Order: Boost an allied Soldier and all its copies by 1 and give them 1 Armor.
                card(GARRISON, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> ctx.chooseCard(1))
                        .creation(1, Sources.startingDeck(false, Sources.bronze().and(Sources.unit())
                                .and(Sources.category("Soldier"))), EffectContext::createAndPlay)
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, Targets.where(Targets::alliedUnit, Targets.category("Soldier")),
                                (ctx, target) -> ctx.allyUnits().stream()
                                        .filter(id -> ctx.state().def(id).id() == ctx.state().def(target).id())
                                        .forEach(id -> {
                                            ctx.boost(id, 1);
                                            ctx.gainArmor(id, 1);
                                        }))),
                // Reset a unit.
                card(MANDRAKE, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> ctx.reset(target))),
                // Destroy the unit with the highest base power.
                card(GLORIOUS_HUNT, CardScript.builder()
                        .deploy(ctx -> ctx.allUnits().stream()
                                .max(Comparator.comparingInt(id -> ctx.state().def(id).power()))
                                .ifPresent(ctx::destroy))),
                // Destroy the highest-power unit. Initiative: Destroy all highest-power units instead.
                card(SCORCH, CardScript.builder()
                        .deploy(ctx -> extremes(ctx, Board.highestPower(ctx.state(), ctx.allUnits())))),
                // Destroy the lowest-power unit. Initiative: Destroy all lowest-power units instead.
                card(BLIZZARD, CardScript.builder()
                        .deploy(ctx -> extremes(ctx, Board.lowestPower(ctx.state(), ctx.allUnits())))),
                // Play a bronze unit from your graveyard and give it Doomed.
                card(NECROMANCY, CardScript.builder()
                        .deployTarget(ctx -> Targets.graveyard(ctx, ctx.side(),
                                        (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id)),
                                NeutralBaseSetCards::playDoomed)),
                // Play a unit from your graveyard with a provision cost of 9 or less and give it Doomed.
                card(RENEW, CardScript.builder()
                        .deployTarget(ctx -> Targets.graveyard(ctx, ctx.side(),
                                (s, id) -> Targets.unit(s, id) && s.def(id).provision() <= 9),
                                NeutralBaseSetCards::playDoomed)),
                // Play a unit from your opponent's graveyard with a provision cost of 9 or less and give it Doomed.
                card(HANMARVYNS_BLUE_DREAM, CardScript.builder()
                        .deployTarget(ctx -> Targets.graveyard(ctx, ctx.enemy(),
                                (s, id) -> Targets.unit(s, id) && s.def(id).provision() <= 9),
                                NeutralBaseSetCards::playDoomed)),
                // Doomed. Scenario: Progress whenever you play a gold unit. Prologue: Spawn Cataclysm on both
                // enemy rows for 2 turns. Chapter 1: Damage an enemy unit by 5. Chapter 2: Spawn and play Clear
                // Skies.
                card(RAGH_NAR_ROOG, Scenarios.scenario(
                                (ctx, unit) -> ctx.state().def(unit).color() == CardColor.GOLD,
                                ctx -> ctx.rows(ctx.enemy()).forEach(row -> ctx.spawnRowEffect(row, RowEffect.CATACLYSM, 2)),
                                ctx -> ctx.choose(1),
                                ctx -> ctx.createAndPlay(CLEAR_SKIES))
                        .statuses(Status.DOOMED)
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 5))),
                // Set a unit's power to 13. If it's not a Witcher, damage it by 6 and Infuse it with the Witcher
                // category first.
                card(TRIAL_OF_THE_GRASSES, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> {
                            if (!ctx.state().hasCategory(target, WITCHER)) {
                                ctx.infuseCategory(target, WITCHER);
                                ctx.damage(target, 6);
                            }
                            ctx.setPower(target, 13);
                        })),
                // Zeal. Order: Damage an enemy unit by 2 and Infuse it with "Whenever this unit receives a
                // boost, damage self by 1".
                card(TAINTED_ALE, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .orderTarget(OrderSpec.once(), Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, 2);
                            ctx.infuse(target, Infusions.BOOST_PAIN);
                        })));
    }

    /// One pass of Regis: 1 damage to every unit on the row; with Initiative, a continuation checks
    /// whether any was destroyed and repeats.
    private static void regisPass(EffectContext ctx, int code, boolean repeat) {
        var units = ctx.unitsOn(code);
        units.forEach(id -> ctx.damage(id, 1));
        if (repeat && !units.isEmpty()) {
            ctx.then(2, code << COUNT_BITS | Math.min(units.size(), COUNT_MASK));
        }
    }

    /// "Play a bronze card from your hand, then move this card back to your hand": the return
    /// follows the play, and without a bronze card to play there is no return (ADR 0021).
    private static void playAndReturn(EffectContext ctx, int card) {
        ctx.playFromHand(card);
        ctx.returnToHand(ctx.self());
    }

    private static int rowTotal(EffectContext ctx, int code) {
        var ref = RowRef.of(code);
        return ctx.state().rowScore(ref.side(), ref.row());
    }

    /// A card's primary category: the first of its definition, if it has any.
    private static Optional<String> primaryCategory(GameView state, int id) {
        var categories = state.def(id).categories();
        return categories.isEmpty() ? Optional.empty() : Optional.of(categories.getFirst());
    }

    private static List<Integer> handUnits(EffectContext ctx) {
        return Targets.hand(ctx, Targets::unit);
    }

    /// Units next to a board card (an artifact too: `Board.adjacent` only sees units' rows).
    private static int adjacentUnits(GameView state, int id) {
        var cards = state.cards(state.sideOf(id), state.zoneOf(id));
        int count = 0;
        for (int i = 0; i < cards.length; i++) {
            if (cards[i] == id) {
                count += (i > 0 && Targets.unit(state, cards[i - 1]) ? 1 : 0)
                        + (i + 1 < cards.length && Targets.unit(state, cards[i + 1]) ? 1 : 0);
            }
        }
        return count;
    }

    private static List<Integer> bronzeHandCards(EffectContext ctx) {
        return Targets.hand(ctx, Targets::bronze);
    }

    /// Units in `player`'s deck, top first (a tie of the highest or lowest goes to the topmost).
    private static List<Integer> deckUnitsTopFirst(GameView state, int player) {
        var cards = state.cards(player, Zone.DECK);
        var units = new ArrayList<Integer>();
        for (int i = cards.length - 1; i >= 0; i--) {
            if (Targets.unit(state, cards[i])) {
                units.add(cards[i]);
            }
        }
        return units;
    }

    /// Constructs the controller played this game, other than the card itself: their Construct units
    /// now on the board, in the graveyard or banished (as for Patience units, ADR 0018).
    private static int constructsPlayed(EffectContext ctx) {
        var state = ctx.state();
        int count = 0;
        for (int id = 0; id < state.instanceCount(); id++) {
            var zone = state.zoneOf(id);
            if (id != ctx.self() && state.owner(id) == ctx.side() && Targets.unit(state, id)
                    && state.def(id).categories().contains(CONSTRUCT)
                    && (zone.isRow() || zone == Zone.GRAVEYARD || zone == Zone.BANISHED)) {
                count++;
            }
        }
        return count;
    }

    /// The last in-scope cards (ADR 0034).
    private static List<ScriptedCard> lastCards() {
        return List.of(
                // Resilience. Deploy: Look at the units in your deck in order from top to bottom, then choose a unit
                // from your deck and set the Counter equal to that unit's provision cost. Before the end of your
                // turn, remove a Counter from self for each adjacent unit. When the Counter reaches 0, Summon the
                // chosen unit from your deck to this row and destroy self. (The Circle remembers the unit.)
                card(SUMMONING_CIRCLE, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> ctx.choose(CIRCLE_CHOICE))
                        .choice(CIRCLE_CHOICE, ctx -> Targets.deckUnits(ctx).reversed(), (ctx, unit) -> {
                            ctx.remember(unit);
                            ctx.addCounter(ctx.self(), ctx.state().def(unit).provision() - ctx.counter());
                        })
                        .turnEnd(ctx -> {
                            if (ctx.state().remembered(ctx.self()).isEmpty()) {
                                return;
                            }
                            int adjacent = adjacentUnits(ctx.state(), ctx.self());
                            ctx.addCounter(ctx.self(), -adjacent);
                            ctx.then(CIRCLE_SUMMON);
                        })
                        .step(CIRCLE_SUMMON, ctx -> {
                            var chosen = ctx.state().remembered(ctx.self());
                            if (ctx.counter() > 0 || chosen.isEmpty() || !ctx.state().zoneOf(ctx.self()).isRow()) {
                                return;
                            }
                            int unit = chosen.getFirst();
                            if (ctx.state().zoneOf(unit) == Zone.DECK && ctx.state().sideOf(unit) == ctx.side()) {
                                ctx.summon(unit, Board.rowOf(ctx.state(), ctx.self()).orElseThrow());
                            }
                            ctx.destroy(ctx.self());
                        })),
                // Resilience. Zeal. Order: Boost a unit by 3 and Infuse it with "Whenever this unit is targeted by
                // Mahakam Ale or Golden Froth, boost self by 2". Cooldown: 2
                card(ALE_OF_THE_ANCESTORS, CardScript.builder()
                        .statuses(Status.RESILIENCE, Status.ZEAL)
                        .order(OrderSpec.cooldown(ALE_COOLDOWN), ctx -> ctx.choose(ALE_CHOICE))
                        .choice(ALE_CHOICE, Targets::anyUnit, (ctx, unit) -> {
                            ctx.boost(unit, ALE_BOOST);
                            ctx.infuse(unit, Infusions.ANCESTRAL_ALE);
                        })));
    }

    /// `Deploy (Adrenaline 4): Summon … from your deck` to this unit's row.
    private static Ability summonWitchers(int first, int second) {
        return ctx -> {
            if (!Conditions.adrenaline(ctx, 4)) {
                return;
            }
            Optional<Row> row = ctx.row();
            for (int cardId : List.of(first, second)) {
                deckCopy(ctx, cardId).ifPresent(id -> row.ifPresent(r -> ctx.summon(id, r)));
            }
        };
    }

    private static Optional<Integer> deckCopy(EffectContext ctx, int cardId) {
        return ctx.deck().stream().filter(id -> ctx.state().def(id).id() == cardId).findFirst();
    }

    /// Scorch and Blizzard: the first of `units` (board order), or all of them with Initiative.
    private static void extremes(EffectContext ctx, List<Integer> units) {
        if (Conditions.initiative(ctx)) {
            units.forEach(ctx::destroy);
        } else if (!units.isEmpty()) {
            ctx.destroy(units.getFirst());
        }
    }

    private static void playDoomed(EffectContext ctx, int target) {
        ctx.playFromGraveyard(target);
        ctx.give(target, Status.DOOMED);
    }

    /// Unicorn and Chironex: their own choice, then the partner from the hand and a draw.
    private static void pair(EffectContext ctx, int partner) {
        ctx.choose(1);
        ctx.hand().stream().filter(id -> ctx.state().def(id).id() == partner).findFirst().ifPresent(id -> {
            ctx.playFromHand(id);
            ctx.draw(ctx.side());
        });
    }

    /// Cards an ability may play: units, specials and artifacts. Deck cards are implemented (the
    /// coverage gate), so their specials and artifacts have scripts.
    static boolean playable(GameView state, int id) {
        return state.def(id).type() == CardType.UNIT || state.def(id).type() == CardType.SPECIAL
                || state.def(id).type() == CardType.ARTIFACT;
    }
}
