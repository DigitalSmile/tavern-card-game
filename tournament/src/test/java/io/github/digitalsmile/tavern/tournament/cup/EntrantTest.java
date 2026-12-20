package io.github.digitalsmile.tavern.tournament.cup;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// A person's id read back (ADR 0232: a saved multiplayer Cup names its entrants by their ids).
class EntrantTest {

    @Test
    void aPersonsIdNamesTheirPlaceAndNothingElseIsAPerson() {
        assertEquals("person-3", new Entrant.Person(3).id());
        assertEquals(Optional.of(new Entrant.Person(3)), Entrant.Person.parse("person-3"));
        assertEquals(Optional.of(new Entrant.Person(0)), Entrant.Person.parse(new Entrant.Person(0).id()));
        for (var other : new String[]{"person-", "person--1", "person-x", "josta", "player", "bye"}) {
            assertEquals(Optional.empty(), Entrant.Person.parse(other), other);
        }
    }
}
