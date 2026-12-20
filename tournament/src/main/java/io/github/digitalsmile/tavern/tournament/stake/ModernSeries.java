package io.github.digitalsmile.tavern.tournament.stake;

import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.roster.build.CharacterDecks;
import io.github.digitalsmile.tavern.roster.build.DeckBuilding;
import io.github.digitalsmile.tavern.roster.build.search.DeckSearch;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.tournament.bracket.Fixture;
import io.github.digitalsmile.tavern.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.tavern.tournament.collection.Holdings;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterLineups;
import io.github.digitalsmile.tavern.tournament.lineup.ModernLineups;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import io.github.digitalsmile.tavern.tournament.series.Side;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// A Series of a Modern Cup (game-flow 4.3 and 7.3, ADR 0185): the Lineups the Characters rebuild from what they
/// hold when it begins ("a new deck takes effect only between Series"), its Stakes, and what its end moves.
///
/// Characters never decline a Stake. A Character whose Tier does not build (T1) never puts its Unbound cards in a
/// deck, so it stakes out of all of them (ADR 0186): else its Signature card, "the first thing to win in that
/// band", could never be won.
/// A Series between two Characters is staked at the highest band both cover,
/// each Character choosing by its staking order ([StakeChoices#character]). Its winner keeps its own Stake,
/// takes the other and gains a Series of allowance. Series end with a winner (a drawn Match is played again),
/// so no Stake is ever returned.
///
/// @param classic    the Characters' Classic Lineups, whose decks are rebuilt
/// @param decks      how Characters build and value cards
/// @param offFaction the Cup's `off-faction` value
/// @param stakes     the Cup's Stakes
/// @param search     the Deck builder's search pass and tech slots, when the Characters search (ADR 0187)
public record ModernSeries(CharacterLineups classic, CharacterDecks decks, OffFaction offFaction, StakeRules stakes,
                           Optional<DeckSearch> search) {

    public ModernSeries {
        Objects.requireNonNull(classic, "classic");
        Objects.requireNonNull(decks, "decks");
        Objects.requireNonNull(offFaction, "offFaction");
        Objects.requireNonNull(stakes, "stakes");
        Objects.requireNonNull(search, "search");
    }

    /// A Series between two Characters, ready to play: both Lineups and what it is played for.
    public record Prepared(Lineup a, Lineup b, Escrow escrow) {

        public Prepared {
            Objects.requireNonNull(a, "a");
            Objects.requireNonNull(b, "b");
            Objects.requireNonNull(escrow, "escrow");
        }
    }

    /// What the player may stake against a Character: the bands both cover, the highest first, and the cards
    /// the player may stake.
    public record Offer(List<Band> bands, CardStock offered) {

        public Offer {
            bands = List.copyOf(bands);
            Objects.requireNonNull(offered, "offered");
            if (bands.isEmpty()) {
                throw new IllegalArgumentException("an Offer has a band");
            }
        }
    }

    /// The choices of Stakes.
    public StakeChoices choices() {
        return new StakeChoices(decks);
    }

    /// The Characters' Lineups out of `holdings`.
    public ModernLineups lineups(Holdings holdings) {
        return new ModernLineups(classic, decks, holdings, offFaction, search);
    }

    /// The Series between `a` and `b`, Lineups of `size`, as `holdings` stand.
    public Prepared prepare(Holdings holdings, CharacterProfile a, CharacterProfile b, int size) {
        var lineups = lineups(holdings);
        var lineupA = lineups.of(a, size);
        var lineupB = lineups.of(b, size);
        if (!stakes.on()) {
            return new Prepared(lineupA, lineupB, new Escrow.Unstaked(Escrow.Why.STAKES_OFF));
        }
        var choices = choices();
        var offeredA = offered(holdings, a, lineupA);
        var offeredB = offered(holdings, b, lineupB);
        var bands = choices.bands(offeredA, offeredB);
        if (bands.isEmpty()) {
            return new Prepared(lineupA, lineupB, new Escrow.Unstaked(Escrow.Why.NO_SHARED_BAND));
        }
        var band = bands.getFirst();
        var stakeA = choices.character(a, band, offeredA, holdings.wonFrom(a.id(), b.id())).orElseThrow();
        var stakeB = choices.character(b, band, offeredB, holdings.wonFrom(b.id(), a.id())).orElseThrow();
        return new Prepared(lineupA, lineupB, new Escrow.Held(band, stakeA, stakeB));
    }

    /// What the player with `lineup` may stake against `opponent` with `theirs`, as `holdings` stand; empty when
    /// the Stakes are off or the two share no band.
    public Optional<Offer> offer(Holdings holdings, Lineup lineup, CharacterProfile opponent, Lineup theirs) {
        if (!stakes.on()) {
            return Optional.empty();
        }
        var choices = choices();
        var mine = offered(holdings, Entrant.PLAYER, lineup);
        var bands = choices.bands(mine, offered(holdings, opponent, theirs));
        return bands.isEmpty() ? Optional.empty() : Optional.of(new Offer(bands, mine));
    }

    /// The Stake `opponent` puts against the player on a Series of `band`, with `theirs`.
    ///
    /// @throws IllegalStateException when it covers no Stake of the band
    public Stake opponentStake(Holdings holdings, CharacterProfile opponent, Lineup theirs, Band band) {
        return stake(holdings, opponent, theirs, Entrant.PLAYER, band);
    }

    /// The Stake `character` with `lineup` puts against `opponent` on a Series of `band` (ADR 0231: against any
    /// entrant), a card it won from that opponent first.
    ///
    /// @throws IllegalStateException when it covers no Stake of the band
    public Stake stake(Holdings holdings, CharacterProfile character, Lineup lineup, Entrant opponent, Band band) {
        return choices().character(character, band, offered(holdings, character, lineup),
                        holdings.wonFrom(character.id(), opponent.id()))
                .orElseThrow(() -> new IllegalStateException(character.id() + " covers no Stake of band " + band));
    }

    /// What `entrant` may stake with `lineup`, as `holdings` stand (ADR 0231): a person's Unbound cards the Lineup
    /// holds, the player's or those of a person of a multiplayer `run`; a Character's as
    /// [#offered(Holdings, CharacterProfile, Lineup)].
    ///
    /// @throws IllegalArgumentException for the bye
    public CardStock offered(Holdings holdings, Entrant entrant, Lineup lineup) {
        return switch (entrant) {
            case Entrant.Seated(var character) -> offered(holdings, character, lineup);
            case Entrant.Player(), Entrant.Person _ -> choices().offered(holdings.of(entrant).collection(), lineup);
            case Entrant.Bye() -> throw new IllegalArgumentException("the bye stakes nothing");
        };
    }

    /// What `character` may stake with `lineup`: its Unbound cards the Lineup holds, or all of them when its Tier
    /// does not build.
    public CardStock offered(Holdings holdings, CharacterProfile character, Lineup lineup) {
        var collection = holdings.of(character.id()).collection();
        return DeckBuilding.of(character.tier()).builds() ? choices().offered(collection, lineup) : collection.unbound();
    }

    /// `holdings` once `fixture` ended as `outcome`, played for `escrow`: the loser's Stake to the winner, and
    /// the winner's allowance grown by a Series.
    public Holdings settle(Holdings holdings, Fixture fixture, Escrow escrow, SeriesOutcome outcome) {
        var winner = fixture.entrant(outcome.winner());
        var loser = fixture.entrant(outcome.winner().other());
        var transfers = new ArrayList<Transfer>();
        if (escrow instanceof Escrow.Held held) {
            var lost = outcome.winner() == Side.A ? held.b() : held.a();
            lost.cards().forEach(card -> transfers.add(new Transfer(card, loser.id(), winner.id())));
        }
        return holdings.move(transfers).afterSeries(winner);
    }
}
