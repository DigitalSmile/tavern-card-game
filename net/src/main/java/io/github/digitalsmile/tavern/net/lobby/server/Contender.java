package io.github.digitalsmile.tavern.net.lobby.server;

import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.tournament.series.Lineup;

import java.util.Objects;

/// One side of a Series a lobby hosts (ADR 0202): a person over their connection, or a Character of a Cup,
/// which the host plays.
sealed interface Contender {

    /// The Lineup it plays the Series with.
    Lineup lineup();

    /// A person of the lobby.
    record Person(Member member) implements Contender {

        public Person {
            Objects.requireNonNull(member, "member");
        }

        @Override
        public Lineup lineup() {
            return member.lineup().orElseThrow();
        }
    }

    /// A Character the host added to the Cup, on its Lineup.
    record Character(CharacterProfile character, Lineup lineup) implements Contender {

        public Character {
            Objects.requireNonNull(character, "character");
            Objects.requireNonNull(lineup, "lineup");
        }
    }
}
