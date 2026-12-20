package io.github.digitalsmile.tavern.app.flow.page;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.form.textinput.TextFilter;
import dev.goldberry.widgets.form.textinput.TextInput;
import io.github.digitalsmile.tavern.ai.agent.Tier;
import io.github.digitalsmile.tavern.app.character.AvatarView;
import io.github.digitalsmile.tavern.app.control.ChoiceBar;
import io.github.digitalsmile.tavern.app.control.CrestPicker;
import io.github.digitalsmile.tavern.app.control.FactionCrests;
import io.github.digitalsmile.tavern.app.deck.DeckCarousel;
import io.github.digitalsmile.tavern.app.flow.DeckChoice;
import io.github.digitalsmile.tavern.app.flow.Flow;
import io.github.digitalsmile.tavern.app.flow.FlowController;
import io.github.digitalsmile.tavern.app.flow.FlowIds;
import io.github.digitalsmile.tavern.app.flow.MatchDecks;
import io.github.digitalsmile.tavern.app.flow.MatchKind;
import io.github.digitalsmile.tavern.app.flow.MatchStart;
import io.github.digitalsmile.tavern.app.i18n.FreePlayMsg;
import io.github.digitalsmile.tavern.app.match.Opponent;
import io.github.digitalsmile.tavern.app.panel.Versus;
import io.github.digitalsmile.tavern.app.widget.Css;
import io.github.digitalsmile.tavern.app.widget.Ui;
import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.rules.card.CardDef;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.IntConsumer;

/// Free play (ADR 0078): both decks, the AI or a Character (ADR 0099) and the seed, Play, and the way to the
/// deck library, where the free-play decks are made (ADR 0190). The decks and who plays the opponent stand on
/// the two sides, the player's and the opponent's (ADR 0137). The choices last while the screen does.
public final class FreePlayPage extends Page {

    /// The decks by their place in [FlowController#freePlayChoices], the opponent, and the seed as typed.
    private int yours;
    private int theirs = -1;
    private Opponent opponent = Opponent.of(Tier.LOOKAHEAD);
    /// The Character the stepper shows, by its place in the roster.
    private int browsed;
    private String seed = "";

    public FreePlayPage(PageHost host) {
        super(host);
    }

    /// The opponent's deck is chosen anew on the next visit: a deck was deleted.
    void forgetOpponentDeck() {
        theirs = -1;
    }

    /// The page.
    public List<Widget> lines() {
        var lines = new ArrayList<Widget>();
        lines.add(title(FreePlayMsg.FREE_TITLE));
        lines.add(Ui.label(texts().get(FreePlayMsg.FREE_PROMPT)));
        var choices = flow().freePlayChoices(settings().language().code());
        yours = Math.clamp(yours, 0, choices.size() - 1);
        if (theirs < 0 || theirs >= choices.size()) {
            theirs = FlowController.opponent(choices, yours);
        }
        // The two sides apart (ADR 0137): the player's deck at the left in blue, the opponent's
        // deck and who plays it at the right in red. Each deck is chosen by its faction's crest and on a
        // carousel of that faction's decks (ADR 0189).
        // The seed under the player's deck (ADR 0189), where the side has room.
        var mine = List.of(
                Ui.label(texts().get(FreePlayMsg.FREE_YOURS)),
                deckPicker("yours", choices, yours, index -> yours = index),
                Ui.field(texts().get(FreePlayMsg.FREE_SEED),
                        new TextInput(seed, typed -> seed = typed).filter(TextFilter.DIGITS).maxLength(18)
                                .placeholder(texts().get(FreePlayMsg.FREE_SEED_HINT))
                                .withAttributes(Attributes.NONE.id(FlowIds.FREE_SEED).classes("home-seed"))));
        var other = new ArrayList<Widget>();
        other.add(Ui.label(texts().get(FreePlayMsg.FREE_OPPONENT)));
        other.add(deckPicker("theirs", choices, theirs, index -> theirs = index));
        // Who plays it: the AI's bar, then the Character stepper and its note, the shown Character's
        // avatar (ADR 0136) beside them all.
        other.add(Ui.label(texts().get(FreePlayMsg.FREE_AI)));
        var played = new ArrayList<Widget>();
        var tiers = ChoiceBar.choices(List.of(Tier.values()), FlowIds::tierId, option -> texts().get(switch (option) {
            case RANDOM -> FreePlayMsg.FREE_AI_RANDOM_SHORT;
            case LOOKAHEAD -> FreePlayMsg.FREE_AI_LOOKAHEAD_SHORT;
            case SEARCH -> FreePlayMsg.FREE_AI_SEARCH_SHORT;
        }));
        var tier = opponent instanceof Opponent.OfTier(var chosenTier) ? chosenTier : null;
        other.add(ChoiceBar.of(FlowIds.FREE_AI, tiers, tier, option -> setState(() -> opponent = Opponent.of(option))));
        if (tier != null) {
            other.add(Ui.note(texts().get(switch (tier) {
                case RANDOM -> FreePlayMsg.FREE_AI_RANDOM;
                case LOOKAHEAD -> FreePlayMsg.FREE_AI_LOOKAHEAD;
                case SEARCH -> FreePlayMsg.FREE_AI_SEARCH;
            }), FlowIds.FREE_AI + "-note"));
        }
        // The Characters' names are long (Barnabas-Basil Foulty): beside the tiers they overran
        // the row, so the stepper has one of its own.
        played.add(Ui.row(characterStepper(choices), "home-stepper"));
        characterNote().ifPresent(played::add);
        var shown = flow().characters().get(browsed);
        var avatar = screen().avatars().of(shown);
        if (avatar.isEmpty()) {
            other.addAll(played);
        } else {
            other.add(Ui.withAvatar(AvatarView.of(avatar.get(), shown.name().in(settings().language().code()),
                    FlowIds.FREE_CHARACTER_AVATAR, "home-avatar-stepper"), played));
        }
        lines.add(Versus.of(Versus.side(Versus.Side.YOURS, FlowIds.FREE_YOURS, texts(), mine),
                Versus.side(Versus.Side.THEIRS, FlowIds.FREE_THEIRS, texts(), other), texts()));
        lines.add(Ui.primary(texts().get(FreePlayMsg.FREE_PLAY), () -> setState(() -> start(choices)),
                FlowIds.FREE_START, Css.HOME_WIDE));
        // The free-play decks are made in the deck library on the main menu (ADR 0190).
        lines.add(Ui.row(List.of(
                Ui.outlined(texts().get(FreePlayMsg.FREE_DECK_BUILDER), () -> go(new Flow.Decks()), FlowIds.FREE_DECKS),
                backButton())));
        problem().ifPresent(lines::add);
        return lines;
    }

    /// The Character free play may seat (ADR 0099), stepped through the roster with ◀ ▶: pressing
    /// the name, or stepping, seats it and puts its deck on the opponent's side.
    private List<Widget> characterStepper(List<DeckChoice> choices) {
        var characters = flow().characters();
        browsed = Math.floorMod(browsed, characters.size());
        var shown = characters.get(browsed);
        boolean seated = opponent.equals(Opponent.of(shown));
        return List.of(
                Ui.arrow("◀", () -> setState(() -> step(choices, -1)), FlowIds.FREE_CHARACTER_PREVIOUS),
                Ui.choice(shown.name().in(settings().language().code()), () -> setState(() -> seat(choices, shown)),
                        FlowIds.FREE_CHARACTER_SEAT, seated, Css.HOME_GROW),
                Ui.arrow("▶", () -> setState(() -> step(choices, 1)), FlowIds.FREE_CHARACTER_NEXT));
    }

    /// Who the seated Character is, if one is.
    private Optional<Widget> characterNote() {
        var code = settings().language().code();
        return opponent instanceof Opponent.OfCharacter(var character, var _, var _)
                ? Optional.of(Ui.note(texts().get(FreePlayMsg.FREE_CHARACTER_NOTE, character.name().in(code),
                        character.title().in(code), character.tier().number(), character.deck().name(code)),
                        FlowIds.FREE_CHARACTER))
                : Optional.empty();
    }

    /// Seats the Character `by` steps along the roster.
    private void step(List<DeckChoice> choices, int by) {
        var characters = flow().characters();
        browsed = Math.floorMod(browsed + by, characters.size());
        seat(choices, characters.get(browsed));
    }

    /// Seats `character` and puts its deck on the opponent's side.
    private void seat(List<DeckChoice> choices, CharacterProfile character) {
        opponent = Opponent.of(character);
        FlowController.deckOf(choices, character).ifPresent(index -> theirs = index);
    }

    /// The deck for `side` (ADR 0189): the crests of the factions with decks, a crest putting its
    /// faction's first deck on that side, and the chosen deck's faction's decks on a carousel, a
    /// Predefined deck with its strength, a deck of the player's with where it comes from.
    private Widget deckPicker(String side, List<DeckChoice> choices, int chosen, IntConsumer choose) {
        var factions = choices.stream().map(DeckChoice::faction).distinct().toList();
        var firsts = choices.stream().map(DeckChoice::faction).toList();
        var current = choices.get(chosen).faction();
        var crests = CrestPicker.of(FactionCrests.of(factions, faction -> FlowIds.factionId(side, faction),
                this::faction, screen().art()), current, faction -> setState(() -> choose.accept(firsts.indexOf(faction))));
        var indices = new ArrayList<Integer>();
        var slides = new ArrayList<DeckCarousel.Slide>();
        for (int i = 0; i < choices.size(); i++) {
            var choice = choices.get(i);
            if (choice.faction() != current) {
                continue;
            }
            indices.add(i);
            int leader = choice.deck().leader().id();
            var strength = choice.poolId().flatMap(id -> {
                var measured = Calibration.standard().deck(id);
                return measured.isPresent() ? Optional.of(Integer.toString(measured.getAsInt())) : Optional.empty();
            });
            var note = switch (choice.origin()) {
                case PREDEFINED -> Optional.<String>empty();
                case FREE_PLAY -> Optional.of(texts().get(FreePlayMsg.FREE_FROM_FREE_PLAY));
                case COLLECTION -> Optional.of(texts().get(FreePlayMsg.FREE_FROM_COLLECTION));
            };
            int cover = screen().art().cover(leader, choice.deck().cards().stream().map(CardDef::id).toList());
            slides.add(new DeckCarousel.Slide(FlowIds.choiceId(side, i), choice.name(), cover, name(leader), strength,
                    note));
        }
        return new Column(List.of(crests, DeckCarousel.of(FlowIds.decksId(side), slides, indices.indexOf(chosen),
                index -> setState(() -> choose.accept(indices.get(index))), screen().art())),
                Attributes.NONE.classes("home-deck-picker"));
    }

    /// Starts free play's match with the chosen decks, opponent and seed.
    private void start(List<DeckChoice> choices) {
        var mine = choices.get(yours);
        var other = choices.get(theirs);
        var decks = new MatchDecks(mine.deck(), mine.name(), other.deck(), other.name());
        var chosen = seed.isBlank() ? OptionalLong.empty() : OptionalLong.of(Long.parseLong(seed.strip()));
        host.play(new Flow.FreePlay(), new MatchStart(decks, host::leave, new MatchKind.Free(opponent, chosen)));
    }
}
