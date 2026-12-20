package io.github.digitalsmile.tavern.cards.script.skellige;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Scenarios;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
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

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeStarterCards.MARDROEME;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.CROW;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.GIGASCORPION_DECOCTION_CONDENSE;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.GIGASCORPION_DECOCTION_SPREAD;

/// The Merchants of Ofir set's Skellige cards: the Crow Clan's druids, their Crows and Alchemy,
/// and Mask of Uroboros, the Skellige stratagem. The Crow and Gigascorpion Decoction's two modes are in
/// [SkelligeTokenCards]. Each entry quotes the card text it implements.
public final class SkelligeMerchantsOfOfirCards {

    // stratagem, artifact and specials
    public static final int MASK_OF_UROBOROS = 202512;
    public static final int IN_GEDYNEITHS_SHADOW = 202513;
    public static final int GIGASCORPION_DECOCTION = 202515;
    public static final int CROWS_EYE_RHIZOME = 202520;
    // bronzes
    public static final int CROW_CLAN_DRUID = 202517;
    public static final int CROW_CLAN_PREACHER = 202518;
    public static final int CROW_MESSENGER = 202521;
    // golds
    public static final int CROWMOTHER = 202514;
    public static final int AXEL_THREE_EYES = 202516;

    private static final String ALCHEMY = "Alchemy";
    private static final String DRUID = "Druid";

    private static final int MASK_CROWS = 2;
    private static final int CROWMOTHER_CROWS = 2;
    private static final int RHIZOME_CROWS = 2;
    private static final int RHIZOME_DRUID_CROWS = 3;
    private static final int DRUID_ALCHEMY_PROVISION = 4;
    private static final int PREACHER_BONDED_BOOST = 2;

    private SkelligeMerchantsOfOfirCards() {
    }

    public static List<ScriptedCard> all() {
        // Crowmother hears an Alchemy special or artifact from her graveyard.
        ReactionAbility crowmother = (ctx, player, card, _) -> {
            if (player == ctx.side() && ctx.state().hasCategory(card, ALCHEMY)) {
                ctx.summonFrom(ctx.self(), Zone.GRAVEYARD, Targets.randomRow(ctx), -1);
            }
        };
        // Crow Clan Preacher grows on an Alchemy special or artifact.
        ReactionAbility preacher = (ctx, player, card, _) -> {
            if (player == ctx.side() && ctx.state().hasCategory(card, ALCHEMY)) {
                ctx.boost(ctx.self(), Conditions.bonded(ctx) ? PREACHER_BONDED_BOOST : 1);
            }
        };
        return List.of(
                // Order: Draw a card, then Discard a card and Spawn 2 Crows on your Melee row. (The Crows come
                // with an empty hand too.)
                card(MASK_OF_UROBOROS, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> {
                            ctx.draw(ctx.side());
                            ctx.then(1);
                        })
                        .step(1, ctx -> {
                            ctx.choose(2);
                            spawnCrows(ctx, Row.MELEE, MASK_CROWS);
                        })
                        .choice(2, EffectContext::hand, (ctx, card) -> ctx.discard(card))),
                // Doomed. Scenario: Progress whenever you play a Druid. Prologue: Spawn a Crow Clan Preacher on this
                // row. Chapter 1: Spawn and play Crow's-eye Rhizome. Chapter 2: Spawn and play Mardroeme.
                card(IN_GEDYNEITHS_SHADOW, Scenarios.scenario(
                                (ctx, unit) -> ctx.state().hasCategory(unit, DRUID),
                                ctx -> ctx.spawn(CROW_CLAN_PREACHER, ctx.side(), ctx.row().orElseThrow()),
                                ctx -> ctx.createAndPlay(CROWS_EYE_RHIZOME),
                                ctx -> ctx.createAndPlay(MARDROEME))
                        .statuses(Status.DOOMED)),
                // Damage a unit by 1 six times or split 6 damage randomly between all units on an enemy row. (A mode
                // is picked among the two Gigascorpion Decoction cards and runs here; neither is played.)
                card(GIGASCORPION_DECOCTION, SkelligeTokenCards.gigascorpionModes(CardScript.builder()
                        .deploy(ctx -> ctx.chooseCard(1))
                        .creation(1, Sources.cards(GIGASCORPION_DECOCTION_CONDENSE, GIGASCORPION_DECOCTION_SPREAD),
                                (ctx, mode) -> SkelligeTokenCards.gigascorpion(ctx, mode)))),
                // Spawn 2 Crows on an allied row. If you control a Druid, Spawn 3 Crows instead.
                card(CROWS_EYE_RHIZOME, CardScript.builder()
                        .deploy(ctx -> ctx.chooseRow(1))
                        .choice(1, ctx -> ctx.rows(ctx.side()), (ctx, row) -> {
                            boolean druid = ctx.allyUnits().stream().anyMatch(id -> ctx.state().hasCategory(id, DRUID));
                            spawnCrows(ctx, RowRef.of(row).row(), druid ? RHIZOME_DRUID_CROWS : RHIZOME_CROWS);
                        })),
                // Zeal. Order: Banish an allied Crow, then play a 4-provision Alchemy card from your graveyard and give
                // it Doomed.
                card(CROW_CLAN_DRUID, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .orderTarget(OrderSpec.once(),
                                Targets.where(Targets::alliedUnit, (s, id) -> s.def(id).id() == CROW), (ctx, crow) -> {
                                    ctx.banish(crow);
                                    ctx.choose(2);
                                })
                        .choice(2, ctx -> Targets.graveyard(ctx, ctx.side(), SkelligeMerchantsOfOfirCards::druidAlchemy),
                                (ctx, alchemy) -> {
                                    ctx.give(alchemy, Status.DOOMED);
                                    ctx.playFromGraveyard(alchemy);
                                })),
                // Whenever you play an Alchemy card, boost self by 1. Bonded: Boost by 2 instead.
                card(CROW_CLAN_PREACHER, CardScript.builder()
                        .whenever(Reaction.SPECIAL_PLAYED, preacher)
                        .whenever(Reaction.ARTIFACT_PLAYED, preacher)),
                // Deploy: Summon all copies of self from your graveyard to this row. If you have an Alchemy card in
                // your hand, also Summon all copies from your deck.
                card(CROW_MESSENGER, CardScript.builder()
                        .deploy(ctx -> {
                            var row = ctx.row().orElseThrow();
                            Targets.graveyard(ctx, ctx.side(), (s, id) -> s.def(id).id() == CROW_MESSENGER)
                                    .forEach(copy -> ctx.summonFrom(copy, Zone.GRAVEYARD, row, -1));
                            if (Conditions.inHand(ctx, ALCHEMY)) {
                                Targets.deck(ctx, (s, id) -> s.def(id).id() == CROW_MESSENGER)
                                        .forEach(copy -> ctx.summon(copy, row));
                            }
                        })),
                // Deploy: Spawn 2 Crows on this row. Whenever you play an Alchemy card, Summon Crowmother from your
                // graveyard to a random allied row.
                card(CROWMOTHER, CardScript.builder()
                        .deploy(ctx -> spawnCrows(ctx, ctx.row().orElseThrow(), CROWMOTHER_CROWS))
                        .wheneverIn(Zone.GRAVEYARD, Reaction.SPECIAL_PLAYED, crowmother)
                        .wheneverIn(Zone.GRAVEYARD, Reaction.ARTIFACT_PLAYED, crowmother)),
                // Deploy (Melee): Spawn and play Crow's-eye Rhizome. Deploy (Ranged): Transform adjacent Crows into
                // Crow Messengers.
                card(AXEL_THREE_EYES, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.row().orElseThrow() == Row.MELEE) {
                                ctx.createAndPlay(CROWS_EYE_RHIZOME);
                            } else {
                                ctx.adjacent().stream().filter(id -> ctx.state().def(id).id() == CROW)
                                        .forEach(crow -> ctx.transform(crow, CROW_MESSENGER));
                            }
                        })));
    }

    /// Spawns `count` Crows on the controller's `row`.
    private static void spawnCrows(EffectContext ctx, Row row, int count) {
        for (int i = 0; i < count; i++) {
            ctx.spawn(CROW, ctx.side(), row);
        }
    }

    /// Crow Clan Druid's pick: an Alchemy card of 4 printed provisions.
    private static boolean druidAlchemy(GameView state, int id) {
        return state.hasCategory(id, ALCHEMY) && state.def(id).provision() == DRUID_ALCHEMY_PROVISION;
    }
}
