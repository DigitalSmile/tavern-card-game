package io.github.digitalsmile.gwent.tournament.cup;

import io.github.digitalsmile.gwent.roster.character.CharacterProfile;

import java.util.Objects;

/// A person or a Character taking part in a Cup (game-flow glossary).
public sealed interface Entrant {

    /// The player.
    Player PLAYER = new Player();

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
}
