package io.github.digitalsmile.tavern.app.tournament;

import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.random.RandomGameBooking;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.profile.record.Booking.Booked;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.tournament.run.MatchPlan;
import io.github.digitalsmile.tavern.tournament.run.RunSession;

import java.util.List;
import java.util.Objects;

/// The player's Match of a Tournament as the menus start it (ADR 0169): its plan, and the Run's session
/// that books it when it ends and keeps it on Save and exit.
///
/// @param plan    the seed, the decks and the Character
/// @param session the Run
public record TournamentMatch(MatchPlan plan, RunSession session) {

    public TournamentMatch {
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(session, "session");
    }

    /// The result banner's lines: the Match's Score against whom, and the Rating of the Run's `mode` moving.
    public static List<String> lines(Booked booked, CharacterProfile opponent, Mode mode, Texts texts) {
        var code = texts.language().code();
        return List.of(texts.get(MatchMsg.RESULT_SCORE, booked.score().points(), opponent.name().in(code),
                        opponent.tier().number()),
                RandomGameBooking.rating(booked, mode, texts));
    }
}
