package io.github.digitalsmile.tavern.profile.deck;

import io.github.digitalsmile.tavern.cards.pool.CardPool;
import io.github.digitalsmile.tavern.cards.pool.PoolEntry;
import io.github.digitalsmile.tavern.cards.script.neutral.NeutralLeaderCards;
import io.github.digitalsmile.tavern.profile.browse.CardOrder;
import io.github.digitalsmile.tavern.profile.browse.CardQuery;
import io.github.digitalsmile.tavern.profile.collection.CardCollection;
import io.github.digitalsmile.tavern.profile.deck.Edit.Done;
import io.github.digitalsmile.tavern.profile.deck.Edit.Refused;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.DeckRules;
import io.github.digitalsmile.tavern.rules.deck.DeckValidator;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.stream.Stream;

/// The deck builder's rules (plan section 6, design system 9.3, ADR 0075): which cards a draft may
/// take from a collection, the counters and the validation line.
///
/// A draft is built inside its faction: the leader is chosen first and fixes it, as in the original.
/// Main cards come from the deck's faction and Neutral, at most the rule's copies (bronze ×2,
/// gold ×1) and never more than owned; a card that would overspend the provisions or go past
/// [#MAX_CARDS] is refused. Leader abilities and stratagems are not collected: every implemented one
/// may be chosen, also one the dump calls non-ownable. A draft may be kept while it is not legal yet; only a legal deck is played.
///
/// Under Modern's deck rules (ADR 0184) the leader ability still fixes the Home faction, but the cards may come
/// from any faction as `off-faction` allows: `free` any, `limited` at most six Off-faction cards at one provision
/// more each, `none` as above. The provision limit is the entrant's allowance plus the leader's bonus.
public final class DeckBuilder {

    /// The most main cards a deck may hold (the original's builder stops at 40).
    public static final int MAX_CARDS = 40;

    private static final Set<CardType> MAIN = Set.of(CardType.UNIT, CardType.SPECIAL, CardType.ARTIFACT);
    private static final Set<CardType> SLOTS = Set.of(CardType.LEADER_ABILITY, CardType.STRATAGEM);

    private final RuleSet rules;
    private final CardPool pool;
    private final CardCollection collection;
    private final DeckRules deckRules;
    private final DeckValidator validator;

    /// A builder under Classic's deck rules.
    public DeckBuilder(RuleSet rules, CardPool pool, CardCollection collection) {
        this(rules, pool, collection, DeckRules.classic(rules));
    }

    /// A builder under `deckRules`: a Modern Run's `off-faction` value and the entrant's allowance (ADR 0184).
    public DeckBuilder(RuleSet rules, CardPool pool, CardCollection collection, DeckRules deckRules) {
        this.rules = Objects.requireNonNull(rules, "rules");
        this.pool = Objects.requireNonNull(pool, "pool");
        this.collection = Objects.requireNonNull(collection, "collection");
        this.deckRules = Objects.requireNonNull(deckRules, "deckRules");
        this.validator = new DeckValidator(rules);
    }

    /// The deck rules drafts are built and checked under.
    public DeckRules deckRules() {
        return deckRules;
    }

    public CardCollection collection() {
        return collection;
    }

    /// The rules decks are built and checked by.
    public RuleSet rules() {
        return rules;
    }

    /// The factions a deck can be built for: those with an implemented leader ability, in order.
    public List<Faction> factions() {
        return usable().filter(card -> card.type() == CardType.LEADER_ABILITY && card.faction() != Faction.NEUTRAL)
                .map(CardDef::faction).distinct().sorted().toList();
    }

    /// The implemented leader abilities of `faction`, by id.
    public List<CardDef> leaders(Faction faction) {
        return usable().filter(card -> card.type() == CardType.LEADER_ABILITY && card.faction() == faction)
                .sorted(Comparator.comparingInt(CardDef::id)).toList();
    }

    /// The implemented stratagems a deck of `faction` may take (its own and Neutral, any under `free` or
    /// `limited`), by id.
    public List<CardDef> stratagems(Faction faction) {
        return usable().filter(card -> card.type() == CardType.STRATAGEM && fits(card, faction))
                .sorted(Comparator.comparingInt(CardDef::id)).toList();
    }

    /// The stratagem a new deck of `faction` starts with: Tactical Advantage, else the first one.
    ///
    /// @throws IllegalStateException when the faction has no implemented stratagem
    public CardDef defaultStratagem(Faction faction) {
        var all = stratagems(faction);
        return all.stream().filter(card -> card.id() == NeutralLeaderCards.TACTICAL_ADVANTAGE).findFirst()
                .or(() -> all.stream().findFirst())
                .orElseThrow(() -> new IllegalStateException("no implemented stratagem for " + faction));
    }

    /// An empty draft called `name` with `leader` and the faction's default stratagem.
    ///
    /// @throws IllegalArgumentException when `leader` is not an implemented faction leader ability
    public DeckDraft start(String name, CardDef leader) {
        if (!collectible(leader) || leader.type() != CardType.LEADER_ABILITY || leader.faction() == Faction.NEUTRAL) {
            throw new IllegalArgumentException("card " + leader.id() + " cannot lead a deck");
        }
        return new DeckDraft(name, leader, defaultStratagem(leader.faction()), List.of());
    }

    /// `saved` as a draft. Cards the pool, the faction or the collection no longer allows are left
    /// out; a stratagem that is gone is replaced by the default. Provisions and the deck's size are
    /// not checked here: the summary reports them.
    ///
    /// @return empty when the saved leader can no longer lead a deck
    public Optional<Opened> open(SavedDeck saved) {
        var list = saved.list();
        var leader = pool.find(list.leaderId())
                .filter(card -> collectible(card) && card.type() == CardType.LEADER_ABILITY
                        && card.faction() != Faction.NEUTRAL);
        if (leader.isEmpty()) {
            return Optional.empty();
        }
        var draft = start(saved.name(), leader.get());
        var dropped = new ArrayList<Integer>();
        var stratagem = pool.find(list.stratagemId());
        if (stratagem.isPresent() && stratagem(draft, stratagem.get()) instanceof Done(var withStratagem)) {
            draft = withStratagem;
        } else {
            dropped.add(list.stratagemId());
        }
        for (int id : list.cardIds()) {
            var card = pool.find(id);
            if (card.isPresent() && keepable(draft, card.get()).isEmpty()) {
                draft = draft.plus(card.get());
            } else {
                dropped.add(id);
            }
        }
        return Optional.of(new Opened(draft, dropped));
    }

    /// Why `card` cannot be added to `draft` now; empty when it can.
    public Optional<Refusal> refusal(DeckDraft draft, CardDef card) {
        var kept = keepable(draft, card);
        if (kept.isPresent()) {
            return kept;
        }
        if (draft.cards().size() >= MAX_CARDS) {
            return Optional.of(Refusal.DECK_FULL);
        }
        if (limited() && offFaction(card, draft.faction()) && offFaction(draft) >= OffFaction.LIMIT) {
            return Optional.of(Refusal.TOO_MANY_OFF_FACTION);
        }
        if (summary(draft).provisionsLeft() < cost(card, draft.faction())) {
            return Optional.of(Refusal.NO_PROVISIONS);
        }
        return Optional.empty();
    }

    /// `draft` with one more copy of `card`, unless refused.
    public Edit add(DeckDraft draft, CardDef card) {
        return refusal(draft, card).<Edit>map(Refused::new).orElseGet(() -> new Done(draft.plus(card)));
    }

    /// `draft` led by `leader` of the same faction; the cards stay, so the provision limit may move
    /// under them.
    public Edit leader(DeckDraft draft, CardDef leader) {
        if (!collectible(leader)) {
            return new Refused(Refusal.NOT_COLLECTIBLE);
        }
        if (leader.type() != CardType.LEADER_ABILITY) {
            return new Refused(Refusal.WRONG_SLOT);
        }
        if (leader.faction() != draft.faction()) {
            return new Refused(Refusal.OTHER_FACTION);
        }
        return new Done(draft.withLeader(leader));
    }

    /// `draft` with `stratagem`, one of [#stratagems] for its faction.
    public Edit stratagem(DeckDraft draft, CardDef stratagem) {
        if (!collectible(stratagem)) {
            return new Refused(Refusal.NOT_COLLECTIBLE);
        }
        if (stratagem.type() != CardType.STRATAGEM) {
            return new Refused(Refusal.WRONG_SLOT);
        }
        if (!fits(stratagem, draft.faction())) {
            return new Refused(Refusal.OTHER_FACTION);
        }
        return new Done(draft.withStratagem(stratagem));
    }

    /// The counters and the validation line of `draft`: under `limited` an Off-faction card costs its extra
    /// provision.
    public DeckSummary summary(DeckDraft draft) {
        int units = (int) draft.cards().stream().filter(card -> card.type() == CardType.UNIT).count();
        var faction = draft.faction();
        int provisions = cost(draft.stratagem(), faction) + draft.cards().stream()
                .mapToInt(card -> cost(card, faction)).sum();
        int limit = deckRules.allowance() + draft.leader().provision();
        return new DeckSummary(draft.cards().size(), units, provisions, limit,
                validator.validate(draft.deck(), deckRules));
    }

    /// What `card` costs in a deck of `faction`: its provisions, and one more for an Off-faction card under
    /// `limited`.
    public int cost(CardDef card, Faction faction) {
        return card.provision() + (limited() && offFaction(card, faction) ? OffFaction.COST : 0);
    }

    /// Copies of `card` a deck may hold: the owned ones, at most the rule's limit for its color.
    public int allowed(CardDef card) {
        return Math.min(collection.copies(card.id()), rules.maxCopies(card.color()));
    }

    /// The grid beside `draft`: the owned main cards of its faction and Neutral that pass `query`,
    /// dearest first, named by `names`.
    public List<ShelfCard> shelf(DeckDraft draft, CardQuery query, IntFunction<String> names) {
        return usable().filter(card -> MAIN.contains(card.type()) && fits(card, draft.faction())
                        && collection.owns(card.id()) && query.matches(card, names.apply(card.id())))
                .sorted(CardOrder.byCost(names))
                .map(card -> new ShelfCard(card, allowed(card), draft.copies(card.id()), refusal(draft, card)))
                .toList();
    }

    /// The checks a saved card must pass to be opened: everything but provisions and size.
    private Optional<Refusal> keepable(DeckDraft draft, CardDef card) {
        if (!collectible(card)) {
            return Optional.of(Refusal.NOT_COLLECTIBLE);
        }
        if (!MAIN.contains(card.type())) {
            return Optional.of(Refusal.WRONG_SLOT);
        }
        if (!fits(card, draft.faction())) {
            return Optional.of(Refusal.OTHER_FACTION);
        }
        if (!collection.owns(card.id())) {
            return Optional.of(Refusal.NOT_OWNED);
        }
        if (draft.copies(card.id()) >= allowed(card)) {
            return Optional.of(Refusal.NO_COPIES_LEFT);
        }
        return Optional.empty();
    }

    /// Every card a deck may hold in some slot.
    private Stream<CardDef> usable() {
        return pool.entries().filter(DeckBuilder::usable).map(PoolEntry::def);
    }

    private boolean collectible(CardDef card) {
        return pool.entry(card.id()).filter(DeckBuilder::usable).isPresent();
    }

    /// A collectible card; or an implemented leader ability or stratagem, which the dump may file
    /// among the non-ownable cards (Tactical Advantage, everyone's default stratagem).
    private static boolean usable(PoolEntry entry) {
        return entry.collectible() || (SLOTS.contains(entry.def().type()) && entry.def().implemented());
    }

    /// Whether a deck of `faction` may take `card` at all: of its faction or Neutral, any card unless
    /// `off-faction` is `none`.
    private boolean fits(CardDef card, Faction faction) {
        return deckRules.offFaction() != OffFaction.NONE || !offFaction(card, faction);
    }

    private boolean limited() {
        return deckRules.offFaction() == OffFaction.LIMITED;
    }

    private static boolean offFaction(CardDef card, Faction faction) {
        return card.faction() != faction && card.faction() != Faction.NEUTRAL;
    }

    /// The Off-faction main cards `draft` holds.
    private static int offFaction(DeckDraft draft) {
        return (int) draft.cards().stream().filter(card -> offFaction(card, draft.faction())).count();
    }
}
