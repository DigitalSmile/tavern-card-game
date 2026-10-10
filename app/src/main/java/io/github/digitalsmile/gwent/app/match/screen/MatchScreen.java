package io.github.digitalsmile.gwent.app.match.screen;

import dev.goldberry.Host;
import dev.goldberry.gpu.view.Canvas3d;
import dev.goldberry.media.MediaPlayer;
import dev.goldberry.image.Image;
import dev.goldberry.input.event.KeyEvent;
import dev.goldberry.input.event.PointerEvent;
import dev.goldberry.input.key.Key;
import dev.goldberry.motion.Clock;
import dev.goldberry.render.event.EventLoop;
import dev.goldberry.widget.BuildContext;
import dev.goldberry.widget.State;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Stack;
import dev.goldberry.widgets.core.canvas.Canvas;
import io.github.digitalsmile.gwent.app.board.SceneInput;
import io.github.digitalsmile.gwent.app.board.ScenePoint;
import io.github.digitalsmile.gwent.app.board.ScenePointer;
import io.github.digitalsmile.gwent.app.card.face.CardFaces;
import io.github.digitalsmile.gwent.app.card.face.CardStyle;
import io.github.digitalsmile.gwent.app.card.face.PortraitMarks;
import io.github.digitalsmile.gwent.app.character.banter.Banter;
import io.github.digitalsmile.gwent.app.character.banter.BanterBook;
import io.github.digitalsmile.gwent.app.character.banter.Situation;
import io.github.digitalsmile.gwent.app.character.banter.Spoken;
import io.github.digitalsmile.gwent.app.i18n.CardNames;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.i18n.Lexicon;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.keys.Control;
import io.github.digitalsmile.gwent.app.keys.KeyBindings;
import io.github.digitalsmile.gwent.app.match.MatchController;
import io.github.digitalsmile.gwent.app.match.MatchSession;
import io.github.digitalsmile.gwent.app.match.browse.CardFilter;
import io.github.digitalsmile.gwent.app.match.hold.PassHold;
import io.github.digitalsmile.gwent.app.match.hud.Command;
import io.github.digitalsmile.gwent.app.match.hud.MatchStatus;
import io.github.digitalsmile.gwent.app.match.hud.TurnCoin;
import io.github.digitalsmile.gwent.app.match.input.Target;
import io.github.digitalsmile.gwent.app.match.menu.MatchMenu;
import io.github.digitalsmile.gwent.app.match.overlay.Announcements;
import io.github.digitalsmile.gwent.app.match.overlay.OverlayInks;
import io.github.digitalsmile.gwent.app.match.overlay.SignModel;
import io.github.digitalsmile.gwent.app.match.overlay.SignPainter;
import io.github.digitalsmile.gwent.app.match.pick.PickCard;
import io.github.digitalsmile.gwent.app.match.present.Cue;
import io.github.digitalsmile.gwent.app.match.present.Keyframe;
import io.github.digitalsmile.gwent.app.match.present.Presenter;
import io.github.digitalsmile.gwent.app.match.speech.SpeechCue;
import io.github.digitalsmile.gwent.app.match.view.CardView;
import io.github.digitalsmile.gwent.app.match.view.Marking;
import io.github.digitalsmile.gwent.app.match.view.PileView;
import io.github.digitalsmile.gwent.app.match.view.Scoreboard;
import io.github.digitalsmile.gwent.app.match.view.TableSide;
import io.github.digitalsmile.gwent.app.match.view.Tally;
import io.github.digitalsmile.gwent.app.premium.PremiumCards;
import io.github.digitalsmile.gwent.app.premium.PremiumPolicy;
import io.github.digitalsmile.gwent.app.settings.Settings;
import io.github.digitalsmile.gwent.app.settings.SettingsStore;
import io.github.digitalsmile.gwent.render.board.BoardLayout;
import io.github.digitalsmile.gwent.render.board.art.BoardArtProvider;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.board.Pile;
import io.github.digitalsmile.gwent.render.gpu.BoardRenderer;
import io.github.digitalsmile.gwent.render.math.Vec3;
import io.github.digitalsmile.gwent.render.motion.MotionTokens;
import io.github.digitalsmile.gwent.render.quality.Quality;
import io.github.digitalsmile.gwent.render.scene.BoardScene;
import io.github.digitalsmile.gwent.render.scene.Gap;
import io.github.digitalsmile.gwent.render.scene.Motion;
import io.github.digitalsmile.gwent.render.scene.PileStack;
import io.github.digitalsmile.gwent.render.scene.Placement;
import io.github.digitalsmile.gwent.render.sign.SignArrangement;
import io.github.digitalsmile.gwent.render.video.VideoProvider;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.UseLeader;
import io.github.digitalsmile.gwent.rules.replay.Replay;
import io.github.digitalsmile.gwent.rules.state.Phase;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/// The match on the board (M3 slices 1 to 4, ADR 0043 to ADR 0046): the [BoardScene] of the
/// [MatchController]'s table in a continuous `canvas3d`, the card numbers ([CardLabels]), the board's
/// signs ([SignPainter]: scores, crowns, the coin, counts, plaques, banners) and the HUD
/// ([MatchHud]) over it, and a [SceneInput] around all of them that turns the pointer the widgets
/// leave alone into clicks on cards and rows.
///
/// There is no command panel (ADR 0125): a row question is answered by clicking a row, the ones it
/// accepts outlined ([RowMarks]); the coin is the turn button ([TurnCoin], its caption
/// [CoinCaption]): a click submits Done, End turn or Skip, as Enter does, and a press held on it
/// passes, as Space held does.
///
/// Every action is played as its [Presenter] timeline: each keyframe at its time (the host's
/// timers, on the UI thread), the input locked until the timeline's blocking time, the HUD and the
/// marks of the new state shown when it ends. The AI may think during the human's animation; its
/// answer waits for the animation to end. A match begins with its opening played the same way: the
/// coin, the deal (ADR 0046). Each keyframe sets the piles and the scoreboard and fires its cues; the
/// result screen waits for the last action to be shown.
///
/// A playable hand card can also be dragged (ADR 0045): pressed and moved [#DRAG_THRESHOLD] pixels
/// it is picked up and floats under the pointer, the row under it opens a gap where it would land,
/// and letting go on a row plays it there; a special plays when let go anywhere on the board;
/// anywhere else it goes back to the hand. The click that ends a drag is ignored. A unit picked up
/// by a click opens the same gap in the row under the pointer, and a click there plays it into the
/// gap, between the cards it falls between (ADR 0122). A right click or Esc puts a card held either
/// way back in the hand before it reaches the table.
///
/// A right click on a visible card, or a click on one that would do nothing, shows it whole (the
/// inspect view, ADR 0050): its artwork face at twice the board's size, made off the UI thread, and
/// its texts and effects; the view follows the card until it leaves the table or is closed.
///
/// While the picker, the browser or the inspect view covers the board, the board goes out of focus
/// behind it: blurred and dimmed by the post chain, its card labels left out (ADR 0067).
///
/// The menu (ADR 0048) switches the language at once: the HUD, the log, the banners and the cards'
/// names follow; the choice is kept by the [SettingsStore]. It also switches the card style (ADR 0049):
/// the cards' composed faces come from [CardFaces], made ahead for the whole match when it starts.
///
/// @param newMatch  makes a fresh controller with the settings: at start, from the result panel and
///                  from the menu
/// @param ai        works out the opponent's moves
/// @param inks      the colours of the card numbers
/// @param signs     the colours of the board's signs
/// @param motion    the motion tokens, at the speed setting
/// @param settings  where the menu's choices are kept
/// @param cardNames the cards' names and abilities in a language
/// @param faces     the cards' composed faces
/// @param quality   the board's render features (ADR 0060): samples per pixel (ADR 0051), the
///                  shadow map, the bloom
/// @param premium   the premium cards' videos (ADR 0072), played by the menu's policy
/// @param boards    the boards' pictures (ADR 0117): each side's faction's half-board, the blockout
///                  until they are decoded or when there are none
/// @param plates    the UI kit's plates for the hovered card's name and ability and the coin's caption
///                  (ADR 0164), or none for plates drawn from colours
/// @param leave     goes back to the main menu (ADR 0076); the menu offers it when present
/// @param exit      quits the game (ADR 0082); the menu offers it when present
/// @param save      keeps an unfinished match's replay (ADR 0102); the menu offers Save and exit while
///                  the match goes on, which then leaves it
/// @param again     whether the result offers another match; a Tournament's offers Continue alone, which
///                  leaves for its Series (ADR 0169)
public record MatchScreen(Function<Settings, MatchController> newMatch, AiRunner ai, LabelInks inks, OverlayInks signs,
                          MotionTokens motion, SettingsStore settings, Function<Language, CardNames> cardNames,
                          CardFaces faces, Quality quality, PremiumCards premium, BoardArtProvider boards,
                          BoardPlates plates, Optional<Runnable> leave, Optional<Runnable> exit,
                          Optional<Consumer<Replay>> save, boolean again)
        implements Widget.Stateful {

    public static final String ROOT = "match";
    public static final String STAGE = "match-stage";
    public static final String CANVAS = "match-canvas";
    public static final String LABELS = "match-labels";
    /// The hovered card's name and ability (ADR 0132: apart from the numbers, in the text face).
    public static final String TAGS = "match-tags";
    public static final String SIGNS = "match-signs";
    /// The outlines of the rows a row question accepts, and the coin's caption (ADR 0125).
    public static final String ROWS = "match-rows";
    public static final String COIN = "match-coin";
    /// How far a press must move, in pixels, before it is a drag rather than a click.
    public static final float DRAG_THRESHOLD = 6;
    /// Half a millisecond, in seconds: the host's timers run on whole milliseconds.
    static final double TIMER_RESOLUTION = 0.0005;
    /// How far in front of the hand a special must be let go to count as dropped on the board.
    static final float BOARD_EDGE_Z = BoardLayout.HAND_Z - 0.6f;

    public MatchScreen {
        Objects.requireNonNull(newMatch, "newMatch");
        Objects.requireNonNull(ai, "ai");
        Objects.requireNonNull(inks, "inks");
        Objects.requireNonNull(signs, "signs");
        Objects.requireNonNull(motion, "motion");
        Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(cardNames, "cardNames");
        Objects.requireNonNull(faces, "faces");
        Objects.requireNonNull(quality, "quality");
        Objects.requireNonNull(premium, "premium");
        Objects.requireNonNull(boards, "boards");
        Objects.requireNonNull(plates, "plates");
        Objects.requireNonNull(leave, "leave");
        Objects.requireNonNull(exit, "exit");
        Objects.requireNonNull(save, "save");
    }

    /// A screen whose result offers another match.
    public MatchScreen(Function<Settings, MatchController> newMatch, AiRunner ai, LabelInks inks, OverlayInks signs,
                       MotionTokens motion, SettingsStore settings, Function<Language, CardNames> cardNames,
                       CardFaces faces, Quality quality, PremiumCards premium, BoardArtProvider boards,
                       BoardPlates plates, Optional<Runnable> leave, Optional<Runnable> exit,
                       Optional<Consumer<Replay>> save) {
        this(newMatch, ai, inks, signs, motion, settings, cardNames, faces, quality, premium, boards, plates, leave, exit,
                save, true);
    }

    /// A screen whose plates are drawn from colours.
    public MatchScreen(Function<Settings, MatchController> newMatch, AiRunner ai, LabelInks inks, OverlayInks signs,
                       MotionTokens motion, SettingsStore settings, Function<Language, CardNames> cardNames,
                       CardFaces faces, Quality quality, PremiumCards premium, BoardArtProvider boards,
                       Optional<Runnable> leave, Optional<Runnable> exit, Optional<Consumer<Replay>> save) {
        this(newMatch, ai, inks, signs, motion, settings, cardNames, faces, quality, premium, boards, BoardPlates.NONE,
                leave, exit, save);
    }

    /// A screen on the blockout board.
    public MatchScreen(Function<Settings, MatchController> newMatch, AiRunner ai, LabelInks inks, OverlayInks signs,
                       MotionTokens motion, SettingsStore settings, Function<Language, CardNames> cardNames,
                       CardFaces faces, Quality quality, PremiumCards premium, Optional<Runnable> leave,
                       Optional<Runnable> exit, Optional<Consumer<Replay>> save) {
        this(newMatch, ai, inks, signs, motion, settings, cardNames, faces, quality, premium, BoardArtProvider.NONE,
                leave, exit, save);
    }

    /// A screen whose matches are not kept.
    public MatchScreen(Function<Settings, MatchController> newMatch, AiRunner ai, LabelInks inks, OverlayInks signs,
                       MotionTokens motion, SettingsStore settings, Function<Language, CardNames> cardNames,
                       CardFaces faces, Quality quality, PremiumCards premium, Optional<Runnable> leave,
                       Optional<Runnable> exit) {
        this(newMatch, ai, inks, signs, motion, settings, cardNames, faces, quality, premium, leave, exit,
                Optional.empty());
    }

    /// A screen with no main menu to go back to.
    public MatchScreen(Function<Settings, MatchController> newMatch, AiRunner ai, LabelInks inks, OverlayInks signs,
                       MotionTokens motion, SettingsStore settings, Function<Language, CardNames> cardNames,
                       CardFaces faces, Quality quality, PremiumCards premium) {
        this(newMatch, ai, inks, signs, motion, settings, cardNames, faces, quality, premium, Optional.empty(),
                Optional.empty());
    }

    /// A screen without premium videos.
    public MatchScreen(Function<Settings, MatchController> newMatch, AiRunner ai, LabelInks inks, OverlayInks signs,
                       MotionTokens motion, SettingsStore settings, Function<Language, CardNames> cardNames,
                       CardFaces faces, Quality quality) {
        this(newMatch, ai, inks, signs, motion, settings, cardNames, faces, quality, PremiumCards.NONE);
    }

    @Override
    public State<?> createState() {
        return new ScreenState();
    }

    static final class ScreenState extends State<MatchScreen> implements ScenePointer {

        private MatchController controller;
        private BoardScene scene;
        private BoardRenderer renderer;
        private Host host;
        /// This screen's answer to the keys while it is mounted (ADR 0087).
        private Optional<KeyBindings.Binding> keys = Optional.empty();
        /// Space held to pass (ADR 0091), and the timer that passes when it has been held long enough.
        private final PassHold hold = new PassHold();
        private Optional<EventLoop.Timer> holdTimer = Optional.empty();
        private Map<Integer, CardView> views = Map.of();
        private Scoreboard board = Scoreboard.EMPTY;
        private Announcements announcements;
        private MatchStatus status;
        private double busyUntil = Double.NEGATIVE_INFINITY;
        private final List<EventLoop.Timer> timers = new ArrayList<>();
        private Optional<Answer> answer = Optional.empty();
        private OptionalInt pressed = OptionalInt.empty();
        private boolean dragging;
        private boolean afterDrag;
        /// The row under the pointer and whether the pointer is on the coin (ADR 0125); whether the
        /// press being held began on the coin.
        private Optional<Lane> rowHovered = Optional.empty();
        private boolean coinHovered;
        /// Whether a graveyard is under the pointer (ADR 0163).
        private boolean graveyardHovered;
        private boolean coinPressed;
        private Settings settings;
        private boolean menuOpen;
        private boolean conceding;
        private Optional<Image> portrait = Optional.empty();
        private Optional<Portrayed> portrayed = Optional.empty();
        /// A premium card shown whole (ADR 0073): the card whose inspect stream plays, its player,
        /// whether it plays yet, and the portrait without the art laid over it.
        private OptionalInt videoCard = OptionalInt.empty();
        private Optional<MediaPlayer> inspectPlayer = Optional.empty();
        private boolean inspectPlaying;
        private Optional<Image> overlay = Optional.empty();
        /// The card picker (ADR 0057): whether it is up (it waits for the animation playing when it
        /// comes) and whether the player hid it to look at the board.
        private boolean pickUp;
        /// The card hovered when the pointer last left the scene, which SceneInput does at the start of
        /// every move: [#moved] keeps it while the pointer is still on it (ADR 0084).
        private OptionalInt hoveredBeforeMove = OptionalInt.empty();
        private boolean pickHidden;
        /// The picker's card its pane reads out (ADR 0151): the last one the pointer was on.
        private int pickReading;
        /// Whether a panel covers the board (the picker, the browser, the inspect view): the board is
        /// out of focus behind it and its card labels are left out (ADR 0067).
        private boolean covered;
        /// The graveyard being browsed and its filter (ADR 0058).
        private Optional<TableSide> browsing = Optional.empty();
        /// What the Character across the table says (ADR 0158), and its latest line while shown.
        private Optional<Banter> banter = Optional.empty();
        private Optional<Spoken> spoken = Optional.empty();
        /// The position of the match whose idle prod is due, so it is asked for once.
        private long idleRevision = -1;
        private CardFilter browseFilter = CardFilter.ALL;
        /// The faces of the cards the picker, the browser and the history strip show, and those asked
        /// for.
        private final Map<Portrayed, Image> cardFaces = new HashMap<>();
        private final Set<Portrayed> facesAsked = new HashSet<>();

        /// Whose portrait is asked for or shown, with which numbers.
        private record Portrayed(int cardId, PortraitMarks marks) {
        }

        /// The AI's move, kept until the animation playing ends.
        private record Answer(MatchController controller, long revision, Action action) {
        }

        @Override
        protected void initState() {
            scene = BoardScene.board(this::seconds);
            scene.tokens(widget().motion());
            announcements = new Announcements(widget().motion());
            renderer = new BoardRenderer(scene, _ -> {
            }, widget().faces(), widget().quality());
            renderer.signs(() -> Optional.of(SignModel.of(board, Tally.of(views, MatchSession.HUMAN),
                    announcements.at(seconds()))));
            settings = widget().settings().load();
            widget().premium().policy(settings.premium());
            renderer.videos(widget().premium());
            renderer.boards(widget().boards(), () -> Optional.ofNullable(controller).map(MatchController::boards));
            // The host's timers play the opening; a state reaches them from initState on.
            host = context().host().orElse(null);
            keys = context().host().map(found -> KeyBindings.of(found).push(this::key));
            focusSoon();
            start(widget().newMatch().apply(settings));
        }

        @Override
        public Widget build(BuildContext context) {
            var pick = controller.pick();
            if (pick.isEmpty()) {
                pickUp = false;
                pickHidden = false;
                pickReading = 0;
            } else if (!busy()) {
                pickUp = true;
            }
            covered = pickUp && !pickHidden || browsing.isPresent() || controller.inspection().isPresent();
            scene.focus(covered);
            // Behind a panel the board is out of focus: its videos rest (ADR 0073).
            renderer.videos(covered ? VideoProvider.NONE : widget().premium());
            if (covered) {
                widget().premium().stop();
            }
            var layers = new ArrayList<Widget>();
            layers.add(new Canvas3d(renderer)
                    .continuous(true)
                    .depth(renderer.canvasDepth())
                    .withAttributes(Attributes.NONE.id(CANVAS)));
            var labels = new CardLabels(() -> scene, () -> covered ? Map.of() : views, widget().inks(), this::numbers);
            var rows = new RowMarks(() -> scene.camera(), () -> covered || busy() ? Set.of() : controller.rows(),
                    () -> rowHovered, widget().inks().target());
            layers.add(new Canvas(rows, null, Attributes.NONE.id(ROWS), _ -> true));
            layers.add(new Canvas(labels, null, Attributes.NONE.id(LABELS), _ -> true));
            layers.add(new Canvas(new CardTags(labels, id -> controller.lexicon().cards().strings().apply(id).abilityHtml(),
                    widget().plates()), null, Attributes.NONE.id(TAGS), _ -> true));
            var signs = new SignPainter(() -> board, () -> announcements.at(seconds()), widget().signs(), this::texts);
            layers.add(new Canvas(signs, null, Attributes.NONE.id(SIGNS), _ -> true));
            var caption = new CoinCaption(() -> scene.camera(),
                    () -> covered || busy() ? List.of() : TurnCoin.caption(status.commands(), texts()),
                    () -> coinHovered, CoinCaption.Inks.DEFAULT, widget().plates().caption());
            layers.add(new Canvas(caption, null, Attributes.NONE.id(COIN), _ -> true));
            layers.addAll(MatchHud.of(status, texts(), this::restart, busy(), pickUp && !pickHidden,
                    controller.opponent(), widget().leave(), widget().again()));
            // Its line beside its avatar, unless a panel covers the board (ADR 0158).
            if (!covered && controller.opponent().isPresent()) {
                spoken.filter(line -> line.shownAt(seconds())).ifPresent(line -> layers.add(MatchHud.speech(line.text())));
            }
            var shown = new ArrayList<PickCard>();
            var history = controller.history();
            history.forEach(entry -> shown.add(entry.card()));
            HistoryView.of(history, this::cardFace, texts(), widget().inks(), this::inspect).ifPresent(layers::add);
            // The special being placed, at the left while it is aimed (ADR 0154).
            if (!covered) {
                controller.focusCard().ifPresent(details -> {
                    var card = new PickCard(details.instanceId(), details, Optional.empty());
                    shown.add(card);
                    layers.add(FocusView.of(details, cardFace(card), widget().inks()));
                });
            }
            if (pickUp && pick.isPresent()) {
                shown.addAll(pick.get().cards());
                layers.add(pickHidden ? PickView.hidden(texts(), () -> setState(() -> pickHidden = false))
                        : PickView.of(pick.get(), this::cardFace, texts(), widget().inks(), busy(), this::command,
                        () -> setState(() -> pickHidden = true), pickReading, this::readPick));
            }
            browsing.ifPresent(seat -> {
                var browse = controller.graveyard(seat, browseFilter);
                shown.addAll(browse.cards());
                layers.add(BrowseView.of(browse, this::cardFace, texts(), widget().inks(),
                        filter -> setState(() -> browseFilter = filter), this::inspect,
                        () -> setState(() -> browsing = Optional.empty())));
            });
            portrayCards(shown);
            var concession = controller.session().isOver() ? Optional.<MatchMenu.Concession>empty()
                    : Optional.of(new MatchMenu.Concession(() -> setState(() -> conceding = true), this::concede,
                    () -> setState(() -> conceding = false), conceding));
            var save = controller.session().isOver() ? Optional.<Runnable>empty()
                    : widget().save().<Runnable>map(keep -> () -> saveAndLeave(keep));
            var menu = new MatchMenu.Actions(this::toggleMenu, this::language, this::cards, this::premium,
                    this::restart, widget().leave(), widget().exit(), concession, save);
            layers.add(MatchMenu.button(texts(), menu));
            controller.inspection().ifPresent(details -> layers.add(
                    InspectView.of(details, portrait, moving(), texts(), widget().inks(), this::closeInspection)));
            if (hold.holding()) {
                layers.add(PassRing.of(() -> hold.progress(seconds()), texts().get(Msg.COMMAND_PASS)));
            }
            if (menuOpen) {
                layers.add(MatchMenu.panel(settings, texts(), menu, widget().faces().hasArtwork(),
                        widget().premium().baked()));
            }
            return new SceneInput(new Stack(layers, Attributes.NONE.id(STAGE).classes(cursor().className())), this,
                    Attributes.NONE.id(ROOT));
        }

        /// The pointer's shape over the board (ADR 0135): what a press would do where it is.
        BoardCursor cursor() {
            var hovered = scene.hovered();
            boolean marked = hovered.isPresent() && scene.marked().contains(hovered.getAsInt());
            boolean inHand = hovered.isPresent() && scene.cards().stream()
                    .anyMatch(card -> card.key() == hovered.getAsInt()
                            && card.placement() instanceof Placement.InLane(var lane) && lane == Lane.PLAYER_HAND);
            return BoardCursor.of(new BoardCursor.Pointer(busy(), dragging || controller.selected().isPresent(),
                    coinHovered || graveyardHovered, rowHovered.map(controller.rows()::contains).orElse(false),
                    marked && inHand, marked && !inHand));
        }

        @Override
        protected void dispose() {
            keys.ifPresent(KeyBindings.Binding::close);
            holdTimer.ifPresent(EventLoop.Timer::cancel);
            cancelTimers();
            widget().premium().stop();
            widget().premium().endInspect();
        }

        /// The inspected card's moving face, once its stream plays and its overlay is composed.
        private Optional<InspectView.Moving> moving() {
            return inspectPlaying && overlay.isPresent()
                    ? inspectPlayer.map(player -> new InspectView.Moving(player, overlay.get())) : Optional.empty();
        }

        /// Plays the inspect stream of `cardId`, shown whole, unless it plays already.
        private void playInspected(int cardId) {
            if (videoCard.equals(OptionalInt.of(cardId))) {
                return;
            }
            endInspected();
            videoCard = OptionalInt.of(cardId);
            inspectPlayer = widget().premium().inspect(cardId, () -> {
                if (isMounted() && videoCard.equals(OptionalInt.of(cardId))) {
                    setState(() -> inspectPlaying = true);
                }
            });
        }

        /// Stops the inspected card's stream: no card is shown whole.
        private void endInspected() {
            if (videoCard.isPresent()) {
                widget().premium().endInspect();
            }
            videoCard = OptionalInt.empty();
            inspectPlayer = Optional.empty();
            inspectPlaying = false;
        }

        /// Whether the inspected card's stream plays (for the tests).
        boolean inspectPlaying() {
            return inspectPlaying && videoCard.isPresent();
        }

        MatchController controller() {
            return controller;
        }

        BoardScene scene() {
            return scene;
        }

        Scoreboard board() {
            return board;
        }

        Announcements announcements() {
            return announcements;
        }

        Settings settings() {
            return settings;
        }

        boolean menuOpen() {
            return menuOpen;
        }

        /// Whether the faces draw the power and armor (ADR 0053): the artwork style with a number
        /// sheet.
        private boolean numbers() {
            return settings.cards() == CardStyle.ARTWORK && widget().faces().numbers().isPresent();
        }

        /// The current language's texts.
        private Texts texts() {
            return controller.lexicon().texts();
        }

        private void toggleMenu() {
            setState(() -> {
                menuOpen = !menuOpen;
                conceding = false;
            });
        }

        /// The human gives the match up (ADR 0095): the menu closes and the result follows.
        private void concede() {
            setState(() -> {
                menuOpen = false;
                conceding = false;
                letGoOfPass();
                controller.concede();
                advance();
            });
        }

        /// What a key does in the match (ADR 0087). With the menu open only Esc does anything; behind
        /// the inspect view or the graveyard browser, nothing is played.
        boolean key(Control control) {
            if (menuOpen && control != Control.BACK) {
                return false;
            }
            boolean panel = controller.inspection().isPresent() || browsing.isPresent();
            return switch (control) {
                case BACK -> back();
                case CONFIRM -> !panel && confirm();
                case LEADER -> !panel && submitCommand(UseLeader.class::isInstance);
                case HIDE_PICKER -> !panel && togglePicker();
                case YOUR_GRAVEYARD -> toggleBrowsing(TableSide.PLAYER);
                case ENEMY_GRAVEYARD -> toggleBrowsing(TableSide.OPPONENT);
            };
        }

        /// The keyboard goes to the scene's input as soon as it is mounted, and back to it whenever it
        /// leaves the screen (a focused button that went away takes it nowhere): it hears Space held
        /// (ADR 0091).
        private void focusSoon() {
            if (host != null) {
                host.after(Duration.ofMillis(1), () -> {
                    if (isMounted()) {
                        host.focus(ROOT, false);
                    }
                });
            }
        }

        @Override
        public void focusWithin(boolean within) {
            if (!within) {
                focusSoon();
            }
        }

        /// Space, down and up, before any widget hears it (ADR 0091): held for [PassHold#SECONDS] it
        /// passes, and the ring fills meanwhile; once a card is played it ends the turn as it goes
        /// down (ADR 0149). Taken whether or not either is offered, so a focused button never takes it
        /// for a press.
        @Override
        public boolean key(KeyEvent event) {
            if (event.key() != Key.SPACE || !event.modifiers().none()) {
                return false;
            }
            if (event.kind() == KeyEvent.Kind.PRESSED && !event.isRepeat()) {
                if (!endTurn()) {
                    holdPass();
                }
            } else if (event.kind() == KeyEvent.Kind.RELEASED) {
                letGoOfPass();
            }
            return true;
        }

        /// Ends the turn when End turn is offered (a card is played: no pass then) and nothing covers
        /// the board; returns whether it did. No hold: ending a turn gives nothing away.
        private boolean endTurn() {
            if (menuOpen || busy() || controller.inspection().isPresent() || browsing.isPresent()) {
                return false;
            }
            return submitCommand(EndTurn.class::isInstance);
        }

        /// Starts the hold, when a pass is offered and nothing covers the board.
        private void holdPass() {
            boolean offered = status.commands().stream().anyMatch(command -> command.action() instanceof Pass);
            if (host == null || hold.holding() || menuOpen || busy() || !offered
                    || controller.inspection().isPresent() || browsing.isPresent()) {
                return;
            }
            setState(() -> hold.press(seconds()));
            holdTimer = Optional.of(host.after(Duration.ofMillis(Math.round(PassHold.SECONDS * 1000)), this::passWhenHeld));
        }

        /// The hold has lasted: the pass, unless the key went up meanwhile.
        private void passWhenHeld() {
            if (!isMounted() || !hold.holding()) {
                return;
            }
            if (!hold.due(seconds())) {
                holdTimer = Optional.of(host.after(Duration.ofMillis(5), this::passWhenHeld));
                return;
            }
            holdTimer = Optional.empty();
            setState(hold::release);
            submitCommand(Pass.class::isInstance);
        }

        /// Space came up: no pass, the ring goes.
        private void letGoOfPass() {
            holdTimer.ifPresent(EventLoop.Timer::cancel);
            holdTimer = Optional.empty();
            if (hold.holding()) {
                setState(hold::release);
            }
        }

        /// Esc: closes the topmost of the menu, the inspect view and the browser; else puts back the
        /// card picked up; else opens the menu.
        private boolean back() {
            if (menuOpen) {
                toggleMenu();
            } else if (controller.inspection().isPresent()) {
                closeInspection();
            } else if (browsing.isPresent()) {
                setState(() -> browsing = Optional.empty());
            } else if (putBackHeld()) {
                return true;
            } else {
                toggleMenu();
            }
            return true;
        }

        /// Enter: a new match on the result screen; else what a click on the coin does: Done, End turn
        /// or Skip, whichever is offered (ADR 0125).
        private boolean confirm() {
            if (!busy() && status.result().isPresent()) {
                if (widget().again() || widget().leave().isEmpty()) {
                    restart();
                } else {
                    widget().leave().get().run();
                }
                return true;
            }
            return submitCommand(TurnCoin::clicks);
        }

        /// Submits the first command offered now, the picker's first, whose action `wanted` accepts;
        /// returns whether there was one.
        private boolean submitCommand(Predicate<Action> wanted) {
            var offered = new ArrayList<Command>();
            if (pickUp && !pickHidden) {
                controller.pick().ifPresent(pick -> offered.addAll(pick.commands()));
            }
            offered.addAll(status.commands());
            var found = offered.stream().map(Command::action).filter(wanted).findFirst();
            found.ifPresent(this::command);
            return found.isPresent();
        }

        /// The pointer is on the picker's card `index`: the pane reads it out.
        private void readPick(int index) {
            if (index != pickReading) {
                setState(() -> pickReading = index);
            }
        }

        /// H: hides the picker, or brings it back, while it is up.
        private boolean togglePicker() {
            if (!pickUp) {
                return false;
            }
            setState(() -> pickHidden = !pickHidden);
            return true;
        }

        /// G and Shift+G: opens `seat`'s graveyard, or closes it when it is the one open.
        private boolean toggleBrowsing(TableSide seat) {
            if (busy() || controller.inspection().isPresent()) {
                return false;
            }
            setState(() -> {
                browsing = browsing.equals(Optional.of(seat)) ? Optional.empty() : Optional.of(seat);
                browseFilter = CardFilter.ALL;
            });
            return true;
        }

        /// Speaks `language` from now on, and keeps the choice.
        private void language(Language language) {
            setState(() -> {
                settings = settings.withLanguage(language);
                widget().settings().save(settings);
                controller.lexicon(lexicon(language));
                restyle();
                portray();
            });
        }

        /// Draws the cards in `style` from now on, and keeps the choice.
        private void cards(CardStyle style) {
            setState(() -> {
                settings = settings.withCards(style);
                widget().settings().save(settings);
                restyle();
            });
        }

        /// Plays the premium cards by `policy` from now on, and keeps the choice (ADR 0072).
        private void premium(PremiumPolicy policy) {
            setState(() -> {
                settings = settings.withPremium(policy);
                widget().settings().save(settings);
                widget().premium().policy(policy);
            });
        }

        /// The cards' looks of the settings, their faces made ahead, and the board shown with them.
        private void restyle() {
            controller.looks(controller.looks().faces(settings.cards()));
            widget().faces().prefetch(controller.faceKeys());
            status = controller.status();
            if (!busy()) {
                settle();
            }
        }

        private Lexicon lexicon(Language language) {
            return new Lexicon(Texts.of(language), widget().cardNames().apply(language));
        }

        /// Whether an action is being played: input waits for it.
        boolean busy() {
            // Within the timers' resolution: the timer that ends a timeline is rounded to whole
            // milliseconds, and start + blocking in doubles may land a hair after it.
            return seconds() < busyUntil - TIMER_RESOLUTION;
        }

        @Override
        public void moved(ScenePoint point) {
            // SceneInput clears the hover in the capture phase of every move, before this: the card
            // hovered before that clear is the one the pick keeps (ADR 0084).
            var kept = hoveredBeforeMove.isPresent() ? hoveredBeforeMove : scene.hovered();
            hoveredBeforeMove = OptionalInt.empty();
            var key = scene.pick(point.fx(), point.fy(), point.aspect(), kept)
                    .map(card -> OptionalInt.of(card.key()))
                    .orElse(OptionalInt.empty());
            if (controller.hover(key)) {
                setState(() -> {
                    scene.hover(key);
                    status = controller.status();
                });
            }
            if (!dragging) {
                scene.gap(heldGap(point));
            }
            var surface = scene.surface(point.fx(), point.fy(), point.aspect());
            boolean onCoin = surface.map(SignArrangement::onCoin).orElse(false);
            var row = key.isPresent() ? lane(key.getAsInt()) : surface.flatMap(BoardLayout::laneAt);
            if (onCoin != coinHovered || !row.equals(rowHovered)) {
                setState(() -> {
                    coinHovered = onCoin;
                    rowHovered = row;
                });
            }
            // A graveyard under the pointer, when no card is, lights up as a card would (ADR 0163).
            var pile = key.isPresent() ? Optional.<Pile>empty()
                    : surface.flatMap(BoardLayout::pileAt).filter(found -> !found.isDeck());
            if (scene.hoverPile(pile)) {
                setState(() -> graveyardHovered = pile.isPresent());
            }
        }

        /// The row card `key` lies on, if it lies on one.
        private Optional<Lane> lane(int key) {
            return scene.cards().stream().filter(card -> card.key() == key).findFirst()
                    .flatMap(card -> card.placement() instanceof Placement.InLane(var lane) && lane.isRow()
                            ? Optional.of(lane) : Optional.empty());
        }

        /// Whether `point` is on the coin, the turn button (ADR 0125).
        private boolean onCoin(ScenePoint point) {
            return scene.surface(point.fx(), point.fy(), point.aspect()).map(SignArrangement::onCoin).orElse(false);
        }

        /// Where the unit picked up by a click would land if the row under `point` were clicked: the
        /// gap the row opens for it (ADR 0122); none for a special, off the rows, or when nothing is held.
        private Optional<Gap> heldGap(ScenePoint point) {
            if (busy() || controller.selected().isEmpty() || controller.holdingSpecial()) {
                return Optional.empty();
            }
            return scene.surface(point.fx(), point.fy(), point.aspect())
                    .map(this::dropTarget)
                    .flatMap(target -> target instanceof Target.OnLane(var lane, int _)
                            ? controller.dropIndex(target).stream().mapToObj(index -> new Gap(lane, index)).findFirst()
                            : Optional.empty());
        }

        /// Puts back the card held, picked up by a click or dragged (a right click or Esc, ADR 0122): it
        /// goes back to the hand and the row closes up. Returns whether one was held.
        private boolean putBackHeld() {
            if (!dragging && controller.selected().isEmpty()) {
                return false;
            }
            // The release of the button that dragged it is not a click.
            afterDrag = dragging;
            dragging = false;
            pressed = OptionalInt.empty();
            scene.drop();
            scene.gap(Optional.empty());
            setState(() -> {
                controller.putBack();
                status = controller.status();
                settle();
            });
            return true;
        }

        @Override
        public void left() {
            if (scene.hovered().isPresent()) {
                hoveredBeforeMove = scene.hovered();
            }
            if (scene.hoverPile(Optional.empty())) {
                setState(() -> graveyardHovered = false);
            }
            if (controller.hover(OptionalInt.empty())) {
                setState(() -> {
                    scene.hover(OptionalInt.empty());
                    status = controller.status();
                });
            }
        }

        @Override
        public void pressed(PointerEvent.Button button, ScenePoint point) {
            afterDrag = false;
            pressed = OptionalInt.empty();
            if (button != PointerEvent.Button.PRIMARY || busy()) {
                return;
            }
            // A press held on the coin passes, as Space held does (ADR 0125).
            if (onCoin(point)) {
                coinPressed = true;
                holdPass();
                return;
            }
            scene.pick(point.fx(), point.fy(), point.aspect())
                    .filter(card -> card.placement().equals(Placement.in(Lane.PLAYER_HAND)))
                    .ifPresent(card -> pressed = OptionalInt.of(card.key()));
        }

        @Override
        public void dragged(ScenePoint point, float dx, float dy) {
            if (pressed.isEmpty() || busy()) {
                return;
            }
            int key = pressed.getAsInt();
            if (!dragging) {
                if (Math.hypot(dx, dy) < DRAG_THRESHOLD) {
                    return;
                }
                if (!controller.pickUp(key)) {
                    pressed = OptionalInt.empty();
                    return;
                }
                dragging = true;
                setState(() -> {
                    scene.marked(Set.of());
            scene.markedPiles(Set.of());
                    status = controller.status();
                });
            }
            var surface = scene.surface(point.fx(), point.fy(), point.aspect());
            if (surface.isEmpty()) {
                return;
            }
            scene.drag(key, surface.get());
            var target = dropTarget(surface.get());
            var index = controller.dropIndex(target);
            scene.gap(target instanceof Target.OnLane(var lane, int _) && index.isPresent()
                    ? Optional.of(new Gap(lane, index.getAsInt())) : Optional.empty());
        }

        @Override
        public void released(PointerEvent.Button button, ScenePoint point) {
            // Goldberry makes clicks of the primary button alone: a right click is its release. A card
            // held is put back (ADR 0122); else the card under the pointer is shown whole.
            if (button == PointerEvent.Button.SECONDARY && putBackHeld()) {
                return;
            }
            if (coinPressed) {
                coinPressed = false;
                letGoOfPass();
            }
            if (button == PointerEvent.Button.SECONDARY && !dragging) {
                var card = scene.pick(point.fx(), point.fy(), point.aspect());
                if (card.isPresent() && controller.inspect(card.get().key())) {
                    setState(this::portray);
                }
                return;
            }
            if (!dragging) {
                pressed = OptionalInt.empty();
                return;
            }
            dragging = false;
            afterDrag = true;
            pressed = OptionalInt.empty();
            var surface = scene.surface(point.fx(), point.fy(), point.aspect());
            scene.drop();
            scene.gap(Optional.empty());
            browsing = Optional.empty();
            setState(() -> {
                var target = surface.map(this::dropTarget).orElse(new Target.Elsewhere());
                boolean onBoard = surface.isPresent() && surface.get().z() < BOARD_EDGE_Z;
                if (target instanceof Target.OnLane || (controller.holdingSpecial() && onBoard)) {
                    controller.click(target);
                    advance();
                } else {
                    controller.putBack();
                    settle();
                }
            });
        }

        /// Where a card let go over `surface` goes: the row under it at the slot under it, else
        /// nowhere in particular.
        private Target dropTarget(Vec3 surface) {
            var lane = BoardLayout.laneAt(surface);
            if (lane.isEmpty()) {
                return new Target.Elsewhere();
            }
            int count = (int) scene.cards().stream()
                    .filter(card -> card.placement() instanceof Placement.InLane(var in) && in == lane.get()
                            && !scene.dragged().equals(OptionalInt.of(card.key())))
                    .count();
            return new Target.OnLane(lane.get(), BoardLayout.insertionIndex(lane.get(), surface.x(), count));
        }

        @Override
        public void clicked(PointerEvent.Button button, ScenePoint point) {
            if (afterDrag) {
                afterDrag = false;
                return;
            }
            if (busy()) {
                return;
            }
            if (button == PointerEvent.Button.PRIMARY && onCoin(point)) {
                submitCommand(TurnCoin::clicks);
                return;
            }
            var graveyard = button == PointerEvent.Button.PRIMARY ? graveyardAt(point) : Optional.<TableSide>empty();
            if (graveyard.isPresent()) {
                setState(() -> {
                    browsing = graveyard;
                    browseFilter = CardFilter.ALL;
                });
                return;
            }
            var target = button == PointerEvent.Button.PRIMARY ? target(point) : new Target.Elsewhere();
            // A unit held over a row goes where its gap is open, between the cards, rather than into
            // the slot of the card the pointer happens to be over (ADR 0122).
            var gap = heldGap(point);
            if (gap.isPresent()) {
                target = new Target.OnLane(gap.get().lane(), gap.get().index());
            }
            scene.gap(Optional.empty());
            var clickedOn = target;
            setState(() -> {
                controller.click(clickedOn);
                advance();
                portray();
            });
        }

        /// Asks for the portrait of the card shown whole, with its numbers now, unless it is the one
        /// asked for already.
        private void portray() {
            var details = controller.inspection();
            if (details.isEmpty()) {
                endInspected();
                return;
            }
            var wanted = new Portrayed(details.get().cardId(), InspectView.marks(details.get().stats(), widget().inks()));
            playInspected(wanted.cardId());
            if (portrayed.equals(Optional.of(wanted))) {
                return;
            }
            portrayed = Optional.of(wanted);
            portrait = Optional.empty();
            overlay = Optional.empty();
            widget().faces().portrait(wanted.cardId(), wanted.marks(), image -> {
                if (isMounted() && portrayed.equals(Optional.of(wanted))) {
                    setState(() -> portrait = image);
                }
            });
            if (videoCard.isPresent() && inspectPlayer.isPresent()) {
                widget().faces().portraitOverlay(wanted.cardId(), wanted.marks(), image -> {
                    if (isMounted() && portrayed.equals(Optional.of(wanted))) {
                        setState(() -> overlay = image);
                    }
                });
            }
        }

        /// The face of a card the picker, the browser or the history strip shows, once composed.
        private Optional<Image> cardFace(PickCard card) {
            return Optional.ofNullable(cardFaces.get(faceKey(card)));
        }

        private Portrayed faceKey(PickCard card) {
            return new Portrayed(card.cardId(), InspectView.marks(card.stats(), widget().inks()));
        }

        /// Asks for the faces of the `shown` cards that are neither there nor on their way, and lets
        /// go of the faces of cards no longer shown.
        private void portrayCards(List<PickCard> shown) {
            var wanted = new HashSet<Portrayed>();
            for (var card : shown) {
                wanted.add(faceKey(card));
            }
            cardFaces.keySet().retainAll(wanted);
            facesAsked.retainAll(wanted);
            for (var key : wanted) {
                if (facesAsked.add(key)) {
                    widget().faces().portrait(key.cardId(), key.marks(), image -> {
                        if (isMounted() && facesAsked.contains(key)) {
                            image.ifPresent(found -> setState(() -> cardFaces.put(key, found)));
                        }
                    });
                }
            }
        }

        /// Shows card instance `key` whole, if the player may see it (ADR 0058: the browser and the
        /// history strip).
        private void inspect(int key) {
            setState(() -> {
                controller.inspect(key);
                portray();
            });
        }

        private void closeInspection() {
            setState(() -> {
                controller.closeInspection();
                portrayed = Optional.empty();
                portrait = Optional.empty();
                overlay = Optional.empty();
                endInspected();
            });
        }

        /// What the pointer at `point` is over: a card, the free surface of a row, or neither.
        Target target(ScenePoint point) {
            var card = scene.pick(point.fx(), point.fy(), point.aspect());
            if (card.isPresent()) {
                return new Target.OnCard(card.get().key());
            }
            var surface = scene.surface(point.fx(), point.fy(), point.aspect());
            if (surface.isPresent()) {
                var lane = BoardLayout.laneAt(surface.get());
                if (lane.isPresent()) {
                    return new Target.OnLane(lane.get(), BoardLayout.insertionIndex(lane.get(), surface.get().x(),
                            count(lane.get())));
                }
            }
            return new Target.Elsewhere();
        }

        /// The seat whose graveyard lies under `point`, when no card does (ADR 0058).
        Optional<TableSide> graveyardAt(ScenePoint point) {
            if (scene.pick(point.fx(), point.fy(), point.aspect()).isPresent()) {
                return Optional.empty();
            }
            return scene.surface(point.fx(), point.fy(), point.aspect()).flatMap(BoardLayout::pileAt)
                    .filter(pile -> !pile.isDeck())
                    .map(pile -> pile.isPlayers() ? TableSide.PLAYER : TableSide.OPPONENT);
        }

        private int count(Lane lane) {
            return (int) scene.cards().stream()
                    .filter(card -> card.placement() instanceof Placement.InLane(var in) && in == lane)
                    .count();
        }

        private void command(Action action) {
            if (busy()) {
                return;
            }
            setState(() -> {
                controller.command(action);
                advance();
            });
        }

        /// Keeps the match as it stands and goes back to the menus (ADR 0102).
        private void saveAndLeave(Consumer<Replay> keep) {
            setState(() -> {
                menuOpen = false;
                keep.accept(controller.session().replay());
            });
            widget().leave().ifPresent(Runnable::run);
        }

        private void restart() {
            setState(() -> {
                menuOpen = false;
                start(widget().newMatch().apply(settings));
            });
        }

        private void start(MatchController next) {
            cancelTimers();
            letGoOfPass();
            controller = next;
            widget().faces().prefetch(controller.faceKeys());
            widget().boards().prefetch(controller.boards());
            answer = Optional.empty();
            busyUntil = Double.NEGATIVE_INFINITY;
            pressed = OptionalInt.empty();
            dragging = false;
            scene.drop();
            scene.gap(Optional.empty());
            announcements.clear();
            scene.cards(List.of());
            scene.piles(Map.of());
            views = Map.of();
            board = Scoreboard.EMPTY;
            status = controller.status();
            spoken = Optional.empty();
            idleRevision = -1;
            banter = controller.opponent().map(seated -> new Banter(BanterBook.standard(), seated.character().id(),
                    new SplittableRandom(controller.session().hash())));
            play(controller.opening());
        }

        /// When the player thinks over a turn for [Banter#IDLE_AFTER] seconds, the Character prods them
        /// (ADR 0162): once per position of the match.
        private void prodWhenIdle() {
            var session = controller.session();
            if (banter.isEmpty() || !session.humanToAct() || session.snapshot().phase() != Phase.PLAYING
                    || session.revision() == idleRevision) {
                return;
            }
            long revision = session.revision();
            idleRevision = revision;
            var current = controller;
            later(Banter.IDLE_AFTER, () -> {
                if (controller == current && current.session().revision() == revision && current.session().humanToAct()
                        && !busy()) {
                    speak(Situation.IDLE);
                }
            });
        }

        /// The Character across the table speaks about `situation`, if it has something to say: the
        /// line shows for [Banter#SHOWN] seconds.
        private void speak(Situation situation) {
            banter.flatMap(found -> found.say(situation, texts().language(), seconds())).ifPresent(line -> {
                setState(() -> spoken = Optional.of(line));
                var current = controller;
                later(Banter.SHOWN, () -> {
                    if (controller == current && spoken.equals(Optional.of(line))) {
                        setState(() -> spoken = Optional.empty());
                    }
                });
            });
        }

        /// After the controller acted: plays its change, or shows what it says now.
        private void advance() {
            var change = controller.takeChange();
            if (change.isEmpty()) {
                settle();
                return;
            }
            SpeechCue.of(change.get(), MatchSession.HUMAN).ifPresent(this::speak);
            play(change.get());
        }

        /// Plays `change` as its timeline.
        private void play(MatchController.Change change) {
            var timeline = Presenter.present(change.before(), change.after(), change.events(),
                    controller.session().snapshot(), MatchSession.HUMAN, widget().motion());
            double start = seconds();
            busyUntil = start + timeline.blocking();
            scene.marked(Set.of());
            scene.markedPiles(Set.of());
            scene.clearSelection();
            status = controller.status();
            portray();
            show(timeline.keyframes().getFirst());
            var current = controller;
            for (var keyframe : timeline.keyframes().subList(1, timeline.keyframes().size())) {
                later(keyframe.at(), () -> {
                    if (controller == current) {
                        show(keyframe);
                    }
                });
            }
            later(timeline.blocking(), () -> {
                if (controller == current) {
                    settle();
                }
            });
            driveAi();
        }

        /// The keyframe's table in the scene, its cards on their way, its piles and scoreboard; its
        /// effects played on its cards (ADR 0063), its rows' weather and strikes (ADR 0069), and its
        /// cues fired.
        private void show(Keyframe keyframe) {
            board = keyframe.board();
            scene.piles(piles(board));
            scene.cards(Marking.of(keyframe.cards(), keyframe.views(), numbers()),
                    new Motion(widget().motion(), keyframe.entrances(), keyframe.exits(), Map.of()));
            views = keyframe.views();
            keyframe.effects().forEach(scene::play);
            scene.weather(board.weather());
            for (var cue : keyframe.cues()) {
                if (cue instanceof Cue.Strike(var lane, var weather)) {
                    scene.strike(lane, weather);
                }
            }
            announcements.fire(keyframe.cues(), seconds(), texts());
        }

        /// The graveyards a click opens: the ones with cards in them (ADR 0163).
        static Set<Pile> graveyards(Scoreboard board) {
            var out = EnumSet.noneOf(Pile.class);
            if (board.player().graveyard().count() > 0) {
                out.add(Pile.PLAYER_GRAVEYARD);
            }
            if (board.opponent().graveyard().count() > 0) {
                out.add(Pile.OPPONENT_GRAVEYARD);
            }
            return out;
        }

        /// The scene's piles of `board`.
        static Map<Pile, PileStack> piles(Scoreboard board) {
            var out = new EnumMap<Pile, PileStack>(Pile.class);
            out.put(Pile.PLAYER_DECK, stack(board.player().deck()));
            out.put(Pile.PLAYER_GRAVEYARD, stack(board.player().graveyard()));
            out.put(Pile.OPPONENT_DECK, stack(board.opponent().deck()));
            out.put(Pile.OPPONENT_GRAVEYARD, stack(board.opponent().graveyard()));
            return out;
        }

        private static PileStack stack(PileView pile) {
            return new PileStack(pile.count(), pile.top());
        }

        /// No animation playing: the state's table, marks, selection and HUD; the AI's waiting answer,
        /// or its next turn.
        private void settle() {
            if (busy()) {
                return;
            }
            // The greeting once the mulligan is over: the picker would cover it before (ADR 0158).
            if (banter.isPresent() && !banter.get().greeted()
                    && controller.session().snapshot().phase() == Phase.PLAYING) {
                speak(Situation.GREETING);
            }
            prodWhenIdle();
            var table = controller.table();
            var cards = Marking.of(table.cards(), table.views(), numbers());
            if (!cards.equals(scene.cards())) {
                scene.cards(cards, Motion.of(widget().motion()));
            }
            views = table.views();
            board = table.board();
            scene.piles(piles(board));
            scene.weather(board.weather());
            scene.marked(controller.marks());
            scene.markedPiles(graveyards(board));
            if (!scene.selected().equals(controller.selected())) {
                scene.clearSelection();
                controller.selected().ifPresent(scene::toggleSelected);
            }
            status = controller.status();
            if (answer.isPresent() && answer.get().controller() == controller) {
                var waiting = answer.get();
                answer = Optional.empty();
                controller.aiAnswered(waiting.revision(), waiting.action());
                advance();
                return;
            }
            driveAi();
        }

        private void driveAi() {
            var current = controller;
            current.aiTurnIfDue().ifPresent(turn -> widget().ai().run(turn, action -> {
                if (isMounted() && controller == current) {
                    setState(() -> {
                        answer = Optional.of(new Answer(current, turn.revision(), action));
                        settle();
                    });
                }
            }));
        }

        /// Runs `action` `delay` seconds from now on the UI thread, as a state change; at once
        /// without a host.
        private void later(double delay, Runnable action) {
            if (host == null) {
                action.run();
                return;
            }
            var millis = Math.max(1, Math.round(delay * 1000));
            timers.add(host.after(Duration.ofMillis(millis), () -> {
                if (isMounted()) {
                    setState(action);
                }
            }));
        }

        private void cancelTimers() {
            timers.forEach(EventLoop.Timer::cancel);
            timers.clear();
        }

        /// The scene's time: the host's clock once there is a host.
        private double seconds() {
            return (host != null ? host.clock() : Clock.system()).nowMillis() / 1000.0;
        }
    }
}
