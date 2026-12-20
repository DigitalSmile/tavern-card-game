package io.github.digitalsmile.tavern.tournament.run;

import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.roster.dossier.Dossier;
import io.github.digitalsmile.tavern.roster.dossier.MatchRead;
import io.github.digitalsmile.tavern.roster.dossier.MemoryKey;
import io.github.digitalsmile.tavern.roster.dossier.Observation;
import io.github.digitalsmile.tavern.rules.state.Outcome;
import io.github.digitalsmile.tavern.tournament.control.Cup;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.cup.CupRules;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.cup.FieldRule;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterChoices;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterLineups;
import io.github.digitalsmile.tavern.tournament.lineup.DeckStrengths;
import io.github.digitalsmile.tavern.tournament.lineup.DossierDecks;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// The Character across the player bans by its Dossier (game-flow 7.3, ADR 0178).
@Tag("data")
class PlayerSeriesTest {

    private static PredefinedDeck deck(String id) {
        return RunFixtures.decks().find(id).orElseThrow();
    }

    @Test
    void theCharacterBansThePlayersDeckWithTheBestRecordInItsDossier() {
        // given: a best of five with one Ban against three hand-picked Characters
        var rules = new CupRules(4, new FieldRule.HandPicked(List.of(RunFixtures.character("velerad"),
                RunFixtures.character("zyvik"), RunFixtures.character("dodger"))), BracketKind.KNOCKOUT,
                SeriesFormat.BO5);
        var cup = Cup.create(rules, Roster.standard(), Calibration.standard(), 3);
        var fixture = cup.bracket().pending().stream().filter(found -> found.has(Entrant.PLAYER)).findFirst()
                .orElseThrow();
        var lineup = new Lineup(List.of(deck("nr-siege"), deck("ng-knights"), deck("mo-starter"), deck("sk-starter")));
        var dossiers = new DossierDecks(RunFixtures.DATA.pool(), RunFixtures.decks());
        var series = new PlayerSeries(new CharacterLineups(RunFixtures.decks(), DeckStrengths.standard()),
                new CharacterChoices(DeckStrengths.standard()), dossiers);
        var mine = PlayerSeries.side(fixture);
        // when: the Dossier holds a win with the Monsters starter
        var won = Dossier.EMPTY.record(new MatchRead(0, Outcome.PLAYER_0_WINS, 2, 0, 9, new Observation(
                dossiers.list(deck("mo-starter")), Map.of(), OptionalInt.empty(), 0, Map.of(), List.of())),
                List.of(MemoryKey.DECKLIST));
        // then: that deck is banned; with an empty Dossier, the strongest
        assertEquals(List.of("mo-starter"), series.begin(cup, fixture, lineup, won).banned(mine));
        var strongest = new CharacterChoices(DeckStrengths.standard()).ban(lineup).id();
        assertEquals(List.of(strongest), series.begin(cup, fixture, lineup, Dossier.EMPTY).banned(mine));
    }
}
