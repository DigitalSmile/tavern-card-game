package io.github.digitalsmile.gwent.app.flow.page;

import dev.goldberry.widget.Widget;
import io.github.digitalsmile.gwent.app.flow.Flow;
import io.github.digitalsmile.gwent.app.flow.FlowScreen.MatchStart;
import io.github.digitalsmile.gwent.app.flow.MatchDecks;
import io.github.digitalsmile.gwent.app.match.Opponent;
import io.github.digitalsmile.gwent.app.random.RandomGameSetup;
import io.github.digitalsmile.gwent.app.random.RandomGameStart;
import io.github.digitalsmile.gwent.app.random.RandomGameView;
import io.github.digitalsmile.gwent.roster.calibration.Calibration;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.random.RandomGenerator;

/// New game → Random game (ADR 0101): the setup rolled once on the first visit, and rolled anew when a match
/// comes back, which may have booked into the Record.
public final class RandomGamePage extends Page {

    /// The page's setup, once visited.
    private Optional<RandomGameSetup> random = Optional.empty();

    public RandomGamePage(PageHost host) {
        super(host);
    }

    /// Rolls the setup anew, if the page was visited.
    public void reroll() {
        random.ifPresent(RandomGameSetup::reroll);
    }

    /// The page.
    public List<Widget> lines() {
        var setup = random.orElseGet(() -> {
            var made = flow().randomGame(RandomGenerator.getDefault());
            random = Optional.of(made);
            return made;
        });
        var actions = new RandomGameView.Actions(
                mode -> setState(() -> setup.mode(mode)),
                tier -> setState(() -> setup.tier(tier)),
                faction -> setState(() -> setup.faction(faction)),
                deck -> setState(() -> setup.adjust(deck)),
                () -> setState(setup::reroll),
                () -> setState(() -> setup.start().ifPresent(start -> start(start, new Flow.RandomGame()))));
        var lines = new ArrayList<>(RandomGameView.of(setup, Roster.standard(), DeckPool.standard(),
                Calibration.standard(), texts(), this::faction, this::name, screen().avatars(), screen().art(),
                actions));
        lines.add(backButton());
        return lines;
    }

    /// Starts the Random game's match against the rolled Character, which knows its Dossier; leaving
    /// it goes back to `back`.
    void start(RandomGameStart start, Flow back) {
        var code = settings().language().code();
        var roll = start.roll();
        var opponent = roll.opponent();
        var decks = new MatchDecks(flow().deck(roll.deck()), roll.deck().name(code), flow().deck(opponent.deck()),
                opponent.deck().name(code));
        host.play(back, new MatchStart(decks, host::leave,
                Optional.of(Opponent.of(opponent, flow().record().dossier(opponent.id()))), OptionalLong.empty(),
                Optional.of(start)));
    }
}
