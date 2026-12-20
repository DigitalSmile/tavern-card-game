package io.github.digitalsmile.tavern.net.lobby.server;

import io.github.digitalsmile.tavern.net.server.Peer;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.tournament.stake.Stake;

import java.util.Optional;

/// What a lobby plays once every Lineup is in (ADR 0202): one Series between its two people ([SeriesHost]), or
/// a Cup ([CupHost]). The lobby hands it its people's messages, on its thread.
interface Game {

    /// `entrant` stakes `stake` on their Series of a `run`, or declines when empty (ADR 0231).
    void stake(Member entrant, Optional<Stake> stake);

    /// `entrant` bans `deck` of their opponent's Lineup.
    void ban(Member entrant, String deck);

    /// `entrant` plays `deck` in their next Match.
    void pick(Member entrant, String deck);

    /// `entrant` came back, or opened a newer connection.
    void connected(Member entrant);

    /// `peer` left: a person's Seat waits for the grace, a spectator stops watching.
    void left(Peer peer);

    /// Whether `peer` plays a Match under way.
    boolean seats(Peer peer);

    void act(Peer peer, int sequence, Action action);

    void concede(Peer peer);

    /// The lobby closed or broke: everything ends where it is.
    void abandon(Throwable why);
}
