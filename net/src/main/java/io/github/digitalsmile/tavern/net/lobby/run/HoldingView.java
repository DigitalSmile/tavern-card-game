package io.github.digitalsmile.tavern.net.lobby.run;

import io.github.digitalsmile.tavern.tournament.collection.CardCollection;

import java.util.List;
import java.util.Objects;

/// What a person holds in a multiplayer `run`, as the host tells only them (game-flow 7.5: "Collections, Stakes in
/// escrow, the Pot and allowances are host state"; ADR 0231): their Collection, their Provision allowance and
/// their Lineup's decks as they stand. Sent when the Cup starts and whenever one of them changes.
///
/// @param collection the cards they own: Bound and Unbound
/// @param allowance  their Provision allowance, before the leader bonus
/// @param decks      their Lineup's decks
public record HoldingView(CardCollection collection, int allowance, List<RunDeck> decks) {

    public HoldingView {
        Objects.requireNonNull(collection, "collection");
        decks = List.copyOf(decks);
    }
}
