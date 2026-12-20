package io.github.digitalsmile.tavern.cards.script.skellige;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.Row;

import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;

/// The Thronebreaker set's Skellige cards (ADR 0112). Patricidal Fury, the set's leader ability, is in
/// [SkelligeLeaderCards]; Arnjolf the Patricide, whom it plays, in [SkelligeTokenCards]. Each entry
/// quotes the card text it implements.
public final class SkelligeThronebreakerCards {

    public static final int LIPPY_GUDMUND = 202109;
    public static final int DAGUR_TWO_BLADES = 202110;

    private SkelligeThronebreakerCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Deploy (Ranged): Swap your graveyard with your deck. (The graveyard's cards are shuffled into the
                // deck, the deck's cards go to the graveyard in deck order, bottom first.)
                card(LIPPY_GUDMUND, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> {
                            var deck = ctx.deck();
                            Targets.graveyard(ctx, ctx.side(), (_, _) -> true).forEach(ctx::shuffleIntoDeck);
                            deck.forEach(ctx::moveToGraveyard);
                        }))),
                // Melee: Whenever an enemy unit takes damage, boost self by 1.
                card(DAGUR_TWO_BLADES, CardScript.builder()
                        .whenever(Reaction.UNIT_DAMAGED, (ctx, side, _, _) -> {
                            if (side == ctx.enemy() && ctx.row().equals(Optional.of(Row.MELEE))) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })));
    }
}
