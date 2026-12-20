package io.github.digitalsmile.tavern.tournament.cup;

import io.github.digitalsmile.tavern.roster.character.CharacterProfile;

import java.util.Objects;
import java.util.Optional;

/// A person or a Character taking part in a Cup (game-flow glossary): the player of a single-player Cup, a
/// person of a multiplayer one, a Character, or a bye (ADR 0202).
public sealed interface Entrant {

    /// The player.
    Player PLAYER = new Player();
    /// Nobody.
    Bye BYE = new Bye();

    /// What a Cup's record calls it: `player`, or the Character's id.
    String id();

    /// The person at the keyboard.
    record Player() implements Entrant {

        @Override
        public String id() {
            return "player";
        }
    }

    /// A Character of the roster.
    record Seated(CharacterProfile character) implements Entrant {

        public Seated {
            Objects.requireNonNull(character, "character");
        }

        @Override
        public String id() {
            return character.id();
        }

        /// Two entrants are the same Character when their ids are.
        @Override
        public boolean equals(Object other) {
            return other instanceof Seated(var them) && them.id().equals(character.id());
        }

        @Override
        public int hashCode() {
            return character.id().hashCode();
        }
    }

    /// A person of a multiplayer game (game-flow 7.5, ADR 0202), by their place in its lobby. The place and not
    /// their identity: a Cup's record goes to every client, and an identity's id takes a Seat (ADR 0198).
    ///
    /// @param place their place in the lobby, from 0
    record Person(int place) implements Entrant {

        /// How a person's id begins, before their place.
        private static final String PREFIX = "person-";

        public Person {
            if (place < 0) {
                throw new IllegalArgumentException("a place of " + place);
            }
        }

        @Override
        public String id() {
            return PREFIX + place;
        }

        /// The person whose id is `id`; empty when it names none.
        public static Optional<Person> parse(String id) {
            if (!id.startsWith(PREFIX)) {
                return Optional.empty();
            }
            try {
                return Optional.of(new Person(Integer.parseInt(id.substring(PREFIX.length()))));
            } catch (IllegalArgumentException _) {
                return Optional.empty();
            }
        }
    }

    /// Nobody (ADR 0202): an empty slot of a knockout, or the rest of a league of an odd field. Whoever meets it
    /// goes through without a Series.
    record Bye() implements Entrant {

        @Override
        public String id() {
            return "bye";
        }
    }
}
