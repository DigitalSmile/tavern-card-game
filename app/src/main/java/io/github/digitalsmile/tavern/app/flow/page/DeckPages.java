package io.github.digitalsmile.tavern.app.flow.page;

import dev.goldberry.widget.Widget;
import io.github.digitalsmile.tavern.app.deck.DeckLibraryView;
import io.github.digitalsmile.tavern.app.deck.DeckTexts;
import io.github.digitalsmile.tavern.app.deck.NewDeckView;
import io.github.digitalsmile.tavern.app.flow.DeckRow;
import io.github.digitalsmile.tavern.app.flow.Flow;
import io.github.digitalsmile.tavern.app.i18n.DecksMsg;
import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// The deck library ([DeckLibraryView], ADR 0190) and a new deck's faction and leader ([NewDeckView]), which
/// open the [BuilderPage].
public final class DeckPages extends Page {

    private final BuilderPage builder;
    private final FreePlayPage freePlay;
    /// The deck library's faction, if it shows one; a new deck's faction (ADR 0190).
    private Optional<Faction> deckFilter = Optional.empty();
    private Optional<Faction> newDeckFaction = Optional.empty();

    /// The pages on `host`, opening `builder`; a deleted deck makes `freePlay` choose the opponent's deck anew.
    public DeckPages(PageHost host, BuilderPage builder, FreePlayPage freePlay) {
        super(host);
        this.builder = Objects.requireNonNull(builder, "builder");
        this.freePlay = Objects.requireNonNull(freePlay, "freePlay");
    }

    /// A new deck (ADR 0190): the faction by its crest, then its leaders as tiles over their art; choosing
    /// one opens the builder on the new deck.
    public List<Widget> newDeck() {
        var lines = new ArrayList<Widget>();
        lines.add(title(DecksMsg.DECKS_NEW));
        var deckBuilder = flow().builder();
        var factions = deckBuilder.factions();
        var chosen = newDeckFaction.filter(factions::contains).orElse(factions.getFirst());
        lines.addAll(NewDeckView.of(factions, chosen, deckBuilder.leaders(chosen), texts(), this::faction, this::name,
                screen().art(), faction -> setState(() -> newDeckFaction = Optional.of(faction)),
                leader -> setState(() -> builder.open(Optional.of(flow().create(texts().get(DecksMsg.DECK_NEW_NAME,
                        faction(chosen)), leader))))));
        lines.add(backButton());
        return lines;
    }

    /// The deck library (ADR 0190): the free-play decks as tiles over their covers' art, a new one first.
    public List<Widget> library() {
        var lines = new ArrayList<Widget>();
        lines.add(title(DecksMsg.DECKS_TITLE));
        var tiles = new ArrayList<DeckLibraryView.Tile>();
        for (var row : flow().decks()) {
            var list = row.deck().list();
            var counts = row.summary().map(summary -> texts().get(DecksMsg.DECKS_COUNTS, summary.cards(),
                    summary.provisions(), summary.limit())).orElse("");
            tiles.add(new DeckLibraryView.Tile(row.index(), row.deck().name(), row.faction(),
                    screen().art().cover(list.leaderId(), list.cardIds()), status(row), row.playable(),
                    row.opened().isPresent(), counts));
        }
        lines.addAll(DeckLibraryView.of(tiles, deckFilter, flow().builder().factions(), texts(), this::faction,
                screen().art(), new DeckLibraryView.Actions(
                        faction -> setState(() -> deckFilter = faction),
                        () -> go(new Flow.NewDeck()),
                        index -> setState(() -> builder.open(flow().edit(index))),
                        index -> setState(() -> {
                            flow().delete(index);
                            freePlay.forgetOpponentDeck();
                        }))));
        lines.add(backButton());
        problem().ifPresent(lines::add);
        return lines;
    }

    /// The deck's validation line: ready, the first thing in the way, or a leader that is gone;
    /// cards left out on opening are said after it.
    private String status(DeckRow row) {
        if (row.summary().isEmpty()) {
            return texts().get(DecksMsg.DECK_GONE);
        }
        var summary = row.summary().get();
        var line = summary.legal() ? texts().get(DecksMsg.DECK_LEGAL)
                : DeckTexts.violation(summary.violations().getFirst(), texts(), this::name);
        var dropped = row.opened().map(opened -> opened.dropped().size()).orElse(0);
        return dropped == 0 ? line : line + " · " + texts().get(DecksMsg.DECK_DROPPED, dropped);
    }
}
