package io.github.digitalsmile.tavern.app.match;

import io.github.digitalsmile.tavern.app.card.CardLooks;
import io.github.digitalsmile.tavern.app.character.SeatedCharacter;
import io.github.digitalsmile.tavern.app.i18n.Lexicon;
import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.i18n.Phrase;
import io.github.digitalsmile.tavern.app.match.browse.Browse;
import io.github.digitalsmile.tavern.app.match.browse.Browser;
import io.github.digitalsmile.tavern.app.match.browse.CardFilter;
import io.github.digitalsmile.tavern.app.match.history.HistoryCard;
import io.github.digitalsmile.tavern.app.match.history.PlayHistory;
import io.github.digitalsmile.tavern.app.match.history.Played;
import io.github.digitalsmile.tavern.app.match.hud.EventLines;
import io.github.digitalsmile.tavern.app.match.hud.MatchStatus;
import io.github.digitalsmile.tavern.app.match.hud.MatchStatusBuilder;
import io.github.digitalsmile.tavern.app.match.input.BoardInput;
import io.github.digitalsmile.tavern.app.match.input.ClickMeaning;
import io.github.digitalsmile.tavern.app.match.input.Target;
import io.github.digitalsmile.tavern.app.match.inspect.CardDetails;
import io.github.digitalsmile.tavern.app.match.inspect.Inspector;
import io.github.digitalsmile.tavern.app.match.pick.Pick;
import io.github.digitalsmile.tavern.app.match.pick.Picks;
import io.github.digitalsmile.tavern.app.match.table.MatchBoards;
import io.github.digitalsmile.tavern.app.match.view.MatchProjection;
import io.github.digitalsmile.tavern.app.match.view.TableSide;
import io.github.digitalsmile.tavern.host.view.Question;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.board.art.TableBoards;
import io.github.digitalsmile.tavern.render.card.CardLook;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.engine.IllegalActionException;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Set;
import java.util.function.Function;

/// The match screen's logic without a window (ADR 0043): the session, what the human has picked up
/// and points at, the log, and the AI hand-off. The widget turns the pointer into [Target]s and
/// draws what this says; everything here runs on the UI thread.
public final class MatchController {

    private final MatchSession session;
    private CardLooks looks;
    private Lexicon lexicon;
    private final List<Phrase> log = new ArrayList<>();
    private final List<Played> played = new ArrayList<>();
    private MatchProjection.Table table;
    private List<Action> legal;
    private OptionalInt selected = OptionalInt.empty();
    private OptionalInt hovered = OptionalInt.empty();
    private OptionalInt inspected = OptionalInt.empty();
    private Optional<Phrase> message = Optional.empty();
    private OptionalLong aiPending = OptionalLong.empty();
    private Optional<Change> change = Optional.empty();
    private final Change opening;
    /// What the match's end books, asked once when it is over (ADR 0101), and what it said.
    private Optional<Function<Replay, List<String>>> ending = Optional.empty();
    private Optional<List<String>> notes = Optional.empty();
    /// The Character across the table, for the HUD (ADR 0136); none against a plain AI.
    private Optional<SeatedCharacter> opponent = Optional.empty();

    /// What the last action changed: the table before and after it and its events, for the presenter.
    public record Change(MatchProjection.Table before, MatchProjection.Table after, List<Event> events) {

        public Change {
            events = List.copyOf(events);
        }
    }

    public MatchController(MatchSession session, CardLooks looks, Lexicon lexicon) {
        this.session = Objects.requireNonNull(session, "session");
        this.looks = Objects.requireNonNull(looks, "looks");
        this.lexicon = Objects.requireNonNull(lexicon, "lexicon");
        record(session.events());
        refresh();
        // A resumed match shows its table as it stands, not its history (ADR 0102).
        opening = new Change(MatchProjection.Table.EMPTY, table, session.resumed() ? List.of() : session.events());
    }

    /// How the match began, for the presenter (ADR 0046): from an empty table to the dealt one, with
    /// the coin toss, the stratagem and the opening draws.
    public Change opening() {
        return opening;
    }

    public MatchSession session() {
        return session;
    }

    /// What the match says, and in which language.
    public Lexicon lexicon() {
        return lexicon;
    }

    /// Speaks `lexicon` from now on (ADR 0048): the status, the log and the cards' views.
    public void lexicon(Lexicon lexicon) {
        this.lexicon = Objects.requireNonNull(lexicon, "lexicon");
        refresh();
    }

    public CardLooks looks() {
        return looks;
    }

    /// Draws the cards with `looks` from now on (ADR 0049): another card style or language of the
    /// composed faces.
    public void looks(CardLooks looks) {
        this.looks = Objects.requireNonNull(looks, "looks");
        refresh();
    }

    /// The boards this match is drawn on (ADR 0117): the human's deck's half near.
    public TableBoards boards() {
        return MatchBoards.of(session.snapshot(), MatchSession.HUMAN);
    }

    /// The composed faces this match can show, the soonest needed first: both sides' backs, the
    /// human's hand, then their deck and every other card they can see (ADR 0049); the opponent's
    /// other cards are made when they show (ADR 0094).
    public Set<Long> faceKeys() {
        var state = session.snapshot();
        var keys = new LinkedHashSet<Long>();
        for (int side = 0; side < 2; side++) {
            keys.add(looks.back(MatchProjection.faction(state, side)).back());
        }
        for (int id : state.cards(MatchSession.HUMAN, Zone.HAND)) {
            keys.add(looks.look(state.def(id), 0).face());
        }
        for (var def : session.deck().cards()) {
            keys.add(looks.look(def, 0).face());
        }
        for (int id : state.instances()) {
            state.find(id).ifPresent(def -> keys.add(looks.look(def, 0).face()));
        }
        keys.remove(CardLook.NO_FACE);
        return keys;
    }

    /// The cards on the table and their views.
    public MatchProjection.Table table() {
        return table;
    }

    public OptionalInt selected() {
        return selected;
    }

    /// The cards a click can act on now; none unless the human is to act (not with a stand-in).
    public Set<Integer> marks() {
        if (!session.humanToAct()) {
            return Set.of();
        }
        return BoardInput.marks(session.snapshot(), MatchSession.HUMAN, legal, selected);
    }

    /// The rows a click answers the pending row question with (ADR 0125); none unless the human is to
    /// act.
    public Set<Lane> rows() {
        if (!session.humanToAct()) {
            return Set.of();
        }
        return BoardInput.rows(session.snapshot(), MatchSession.HUMAN, legal);
    }

    public MatchStatus status() {
        var status = MatchStatusBuilder.of(session.snapshot(), MatchSession.HUMAN, legal, lexicon, selected, log,
                message, session.watching());
        return notes.map(status::withNotes).orElse(status);
    }

    /// Books the match when it ends (ADR 0101): `book` gets its replay once, and the lines it returns
    /// go under the result. A match that is already over books at once.
    public MatchController onEnd(Function<Replay, List<String>> book) {
        ending = Optional.of(Objects.requireNonNull(book, "book"));
        ended();
        return this;
    }

    /// Shows `seated` as the opponent on the HUD (ADR 0136).
    public MatchController seated(SeatedCharacter seated) {
        opponent = Optional.of(Objects.requireNonNull(seated, "seated"));
        return this;
    }

    /// The Character across the table, if one sits there.
    public Optional<SeatedCharacter> opponent() {
        return opponent;
    }

    private void ended() {
        if (session.isOver() && notes.isEmpty() && ending.isPresent()) {
            notes = Optional.of(List.copyOf(ending.get().apply(session.replay())));
        }
    }

    /// The history strip's cards (ADR 0058): the last ones played, oldest first.
    public List<HistoryCard> history() {
        return PlayHistory.strip(played, MatchSession.HUMAN, lexicon);
    }

    /// `seat`'s graveyard in the browser (ADR 0058), through `filter`.
    public Browse graveyard(TableSide seat, CardFilter filter) {
        return Browser.graveyard(session.snapshot(), MatchSession.HUMAN, seat, filter, lexicon);
    }

    /// The card picker, while the human has a mulligan or a choice of cards off the table (ADR 0057).
    public Optional<Pick> pick() {
        return session.humanToAct() ? Picks.of(session.snapshot(), MatchSession.HUMAN, legal, lexicon, session.catalog())
                : Optional.empty();
    }

    /// The pointer is over the card with `key`, or over none. Returns whether that changed.
    public boolean hover(OptionalInt key) {
        if (key.equals(hovered)) {
            return false;
        }
        hovered = key;
        return true;
    }

    /// A click on the board. A click on a visible card that would do nothing shows the card whole
    /// instead (ADR 0050).
    /// A left click never shows a card whole: only the right click does (ADR 0161).
    public void click(Target target) {
        if (!session.humanToAct()) {
            if (!session.watching()) {
                message = Optional.of(Phrase.of(MatchMsg.WAIT_FOR_OPPONENT));
            }
            return;
        }
        var meaning = BoardInput.click(session.snapshot(), MatchSession.HUMAN, legal, selected, target);
        switch (meaning) {
            case ClickMeaning.Submit(var action) -> submit(action);
            case ClickMeaning.Select(int key) -> {
                selected = OptionalInt.of(key);
                message = Optional.empty();
            }
            case ClickMeaning.Clear() -> {
                selected = OptionalInt.empty();
                message = Optional.empty();
            }
            case ClickMeaning.Nothing(var reason) -> message = Optional.of(Phrase.of(reason));
        }
    }

    /// Shows the card `key` whole (ADR 0050), if the human can see it; returns whether it does.
    public boolean inspect(int key) {
        if (!visible(key)) {
            return false;
        }
        inspected = OptionalInt.of(key);
        message = Optional.empty();
        return true;
    }

    /// Whether the human may see card `key` whole: face up on the table, or in a graveyard, which is
    /// open to both players (ADR 0058).
    boolean visible(int key) {
        var view = table.view(key);
        if (view.isPresent()) {
            return !view.get().hidden();
        }
        var state = session.snapshot();
        return state.has(key) && state.zoneOf(key) == Zone.GRAVEYARD;
    }

    /// Closes the inspect view.
    public void closeInspection() {
        inspected = OptionalInt.empty();
    }

    /// The card shown whole, in the current language.
    public Optional<CardDetails> inspection() {
        return inspected.isPresent()
                ? Optional.of(Inspector.of(session.snapshot(), inspected.getAsInt(), MatchSession.HUMAN, lexicon))
                : Optional.empty();
    }

    /// The special card the human is placing now (ADR 0154), which the screen shows at its left: the
    /// one picked up, or the one whose question (its targets, its row) is being answered. Empty
    /// otherwise, and for units, which are on the board while they ask.
    public Optional<CardDetails> focusCard() {
        if (!session.humanToAct()) {
            return Optional.empty();
        }
        var state = session.snapshot();
        var card = holdingSpecial() ? selected
                : state.pendingChoice().stream().mapToInt(Question::source)
                .filter(source -> source >= 0 && state.has(source) && state.def(source).type() == CardType.SPECIAL)
                .findFirst();
        return card.isPresent()
                ? Optional.of(Inspector.of(state, card.getAsInt(), MatchSession.HUMAN, lexicon))
                : Optional.empty();
    }

    /// Picks up `key` for a drag, when a click on it would; returns whether it did.
    public boolean pickUp(int key) {
        if (!session.humanToAct()) {
            return false;
        }
        var meaning = BoardInput.click(session.snapshot(), MatchSession.HUMAN, legal, OptionalInt.empty(), new Target.OnCard(key));
        if (meaning instanceof ClickMeaning.Select(int picked) && picked == key) {
            selected = OptionalInt.of(key);
            message = Optional.empty();
            return true;
        }
        return false;
    }

    /// Puts the picked-up card back: a drag let go off the rows.
    public void putBack() {
        selected = OptionalInt.empty();
    }

    /// The slot a click on `target` would play the picked-up unit into, if it would play it.
    public OptionalInt dropIndex(Target target) {
        if (!session.humanToAct() || selected.isEmpty()) {
            return OptionalInt.empty();
        }
        return switch (BoardInput.click(session.snapshot(), MatchSession.HUMAN, legal, selected, target)) {
            case ClickMeaning.Submit(Action.PlayCard(int _, var _, int index)) -> OptionalInt.of(index);
            default -> OptionalInt.empty();
        };
    }

    /// Whether the picked-up card is a special: it plays when dropped anywhere on the board.
    public boolean holdingSpecial() {
        return selected.isPresent() && legal.contains(new Action.PlaySpecial(selected.getAsInt()));
    }

    /// Submits a command (a key, the coin or a picker's button) when its action is legal and the
    /// human is to act.
    public void command(Action action) {
        if (session.humanToAct() && legal.contains(action)) {
            submit(action);
        }
    }

    /// Clears the player's controls and lets an agent finish the match from the current table.
    public boolean enableAutoplay() {
        if (!session.enableAutoplay()) {
            return false;
        }
        selected = OptionalInt.empty();
        message = Optional.empty();
        refresh();
        return true;
    }

    /// The human gives the match up (ADR 0095): the change ends it, and an answer the AI is still
    /// working out is dropped.
    public void concede() {
        if (session.isOver()) {
            return;
        }
        selected = OptionalInt.empty();
        message = Optional.empty();
        aiPending = OptionalLong.empty();
        var before = table;
        changed(before, session.concede());
    }

    /// The AI's turn to work out, when it is due and not being worked out already. The answer goes
    /// to [#aiAnswered].
    public Optional<AiTurn> aiTurnIfDue() {
        if (!session.aiToAct() || aiPending.isPresent()) {
            return Optional.empty();
        }
        var turn = session.aiTurn();
        aiPending = OptionalLong.of(turn.revision());
        return Optional.of(turn);
    }

    /// The AI chose `action` for the turn taken at `revision`. A stale answer is dropped.
    public void aiAnswered(long revision, Action action) {
        if (aiPending.isEmpty() || aiPending.getAsLong() != revision || session.revision() != revision) {
            return;
        }
        aiPending = OptionalLong.empty();
        var before = table;
        changed(before, session.answer(revision, action));
    }

    /// Whether the AI's answer is awaited.
    boolean aiThinking() {
        return aiPending.isPresent();
    }

    /// Every log line so far, in the current language.
    public List<String> log() {
        return log.stream().map(lexicon::say).toList();
    }

    private void submit(Action action) {
        selected = OptionalInt.empty();
        message = Optional.empty();
        try {
            apply(action);
        } catch (IllegalActionException e) {
            message = Optional.of(Phrase.of(MatchMsg.NOT_ALLOWED, e.reason()));
            refresh();
        }
    }

    private void apply(Action action) {
        var before = table;
        changed(before, session.play(action));
    }

    private void changed(MatchProjection.Table before, List<Event> events) {
        record(events);
        refresh();
        ended();
        change = Optional.of(new Change(before, table, events));
    }

    /// The change of the last action, once: the screen presents it.
    public Optional<Change> takeChange() {
        var taken = change;
        change = Optional.empty();
        return taken;
    }

    private void record(List<Event> events) {
        log.addAll(EventLines.of(events, session.snapshot(), MatchSession.HUMAN));
        played.addAll(PlayHistory.of(events, session.snapshot(), session.catalog()));
    }

    private void refresh() {
        legal = session.legalActions();
        table = MatchProjection.of(session.snapshot(), MatchSession.HUMAN, looks, lexicon.cards().name(),
                lexicon.cards().ability());
        if (selected.isPresent() && table.view(selected.getAsInt()).isEmpty()) {
            selected = OptionalInt.empty();
        }
        if (hovered.isPresent() && table.view(hovered.getAsInt()).isEmpty()) {
            hovered = OptionalInt.empty();
        }
        if (inspected.isPresent() && !visible(inspected.getAsInt())) {
            inspected = OptionalInt.empty();
        }
    }
}
