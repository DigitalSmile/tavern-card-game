package io.github.digitalsmile.gwent.rules.script;

import io.github.digitalsmile.gwent.rules.effect.Trigger;
import io.github.digitalsmile.gwent.rules.state.Zone;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/// The engine's index of [CardScripts], keyed by the primitive card id, built once and read-only
/// afterwards, so engines shared by parallel matches read it without locks (ADR 0014).
///
/// The engine looks a script up for every board card after every effect (Graces, reactions, turn
/// end), so a lookup must neither box the id nor allocate: [#find] hands out one `Optional` per
/// card, created with the table. [#has], [#reactsTo] and [#reactsIn] answer from bit masks computed
/// here, without touching the script, and [#heardIn] lets the engine skip a zone nobody listens from
/// (ADR 0103: the hands and decks were walked through two map lookups per card after every event).
///
/// Layout: card ids are six-digit numbers within a span of about 100,000, so the table is
/// normally **dense**, an array indexed by `cardId - base`. Ids spread wider than
/// [#MAX_DENSE_SPAN] fall back to a **probed** open-addressing table.
public final class ScriptTable {

    /// Widest id span stored densely (a 1 MiB array of references at most).
    public static final int MAX_DENSE_SPAN = 1 << 18;

    /// The most reactions the masks hold (a `long` each) and the most triggers (an `int`).
    static final int MAX_REACTIONS = Long.SIZE;
    static final int MAX_TRIGGERS = Integer.SIZE;

    private final boolean dense;
    private final int base;
    private final int mask;
    private final int[] keys;
    private final CardScript[] scripts;
    private final Optional<CardScript>[] found;
    private final int[] triggers;
    private final long[] reactions;
    private final long[][] zoneReactions;
    private final long[] heardIn;
    private final int size;
    private final Set<Zone> reactionZones;
    private final long heard;
    private final boolean boostBlocks;

    private ScriptTable(CardScripts source) {
        if (Reaction.values().length > MAX_REACTIONS || Trigger.values().length > MAX_TRIGGERS) {
            throw new IllegalStateException("the script table's masks are too narrow for the reactions or triggers");
        }
        Map<Integer, CardScript> byId = source.byCardId();
        int min = byId.keySet().stream().mapToInt(Integer::intValue).min().orElse(0);
        int max = byId.keySet().stream().mapToInt(Integer::intValue).max().orElse(-1);
        long span = (long) max - min + 1;
        dense = span <= MAX_DENSE_SPAN;
        base = min;
        int capacity = dense ? (int) span : Integer.highestOneBit(byId.size() * 2 - 1) << 1;
        mask = capacity - 1;
        keys = dense ? new int[0] : new int[capacity];
        scripts = new CardScript[capacity];
        found = emptyOptionals(capacity);
        triggers = new int[capacity];
        reactions = new long[capacity];
        zoneReactions = new long[Zone.values().length][];
        heardIn = new long[Zone.values().length];
        for (var zone : CardScript.REACTION_ZONES) {
            zoneReactions[zone.ordinal()] = new long[capacity];
        }
        byId.forEach((cardId, script) -> {
            int slot = dense ? cardId - base : probe(cardId);
            if (!dense) {
                keys[slot] = cardId;
            }
            scripts[slot] = script;
            found[slot] = Optional.of(script);
            triggers[slot] = triggerMask(script);
            reactions[slot] = reactionMask(script);
            script.zoneReactions().forEach((zone, byReaction) -> {
                long zoneMask = mask(byReaction.keySet());
                zoneReactions[zone.ordinal()][slot] = zoneMask;
                heardIn[zone.ordinal()] |= zoneMask;
            });
        });
        size = byId.size();
        reactionZones = source.reactionZones();
        long any = 0;
        for (var script : byId.values()) {
            any |= heardMask(script);
        }
        for (var script : source.infusions().values()) {
            any |= heardMask(script);
        }
        heard = any;
        boostBlocks = byId.values().stream().anyMatch(script -> script.boostBlock().isPresent());
    }

    /// Indexes `scripts` as they are now.
    public static ScriptTable of(CardScripts scripts) {
        return new ScriptTable(scripts);
    }

    /// The script of a card, if it has one; the same `Optional` instance on every call.
    public Optional<CardScript> find(int cardId) {
        int slot = slot(cardId);
        return slot < 0 ? Optional.empty() : found[slot];
    }

    /// The script of a card, or `null` without one; for the engine's tight loops.
    public CardScript get(int cardId) {
        int slot = slot(cardId);
        return slot < 0 ? null : scripts[slot];
    }

    /// Whether the card's script has an ability for `trigger` ([CardScript#has]); false without a script.
    public boolean has(int cardId, Trigger trigger) {
        int slot = slot(cardId);
        return slot >= 0 && (triggers[slot] & (1 << trigger.ordinal())) != 0;
    }

    /// Whether the card's script reacts to `reaction` on the board ([CardScript#reactions]).
    public boolean reactsTo(int cardId, Reaction reaction) {
        int slot = slot(cardId);
        return slot >= 0 && (reactions[slot] & bit(reaction)) != 0;
    }

    /// Whether the card's script reacts to `reaction` from `zone`, one of [CardScript#REACTION_ZONES]
    /// ([CardScript#zoneReactions]); false for a row.
    public boolean reactsIn(int cardId, Zone zone, Reaction reaction) {
        long[] masks = zoneReactions[zone.ordinal()];
        if (masks == null) {
            return false;
        }
        int slot = slot(cardId);
        return slot >= 0 && (masks[slot] & bit(reaction)) != 0;
    }

    /// The reactions the card's script hears from `zone` as a mask of [#bit]s; 0 without a script, or
    /// for a zone not of [CardScript#REACTION_ZONES].
    public long zoneReactions(int cardId, Zone zone) {
        long[] masks = zoneReactions[zone.ordinal()];
        if (masks == null) {
            return 0;
        }
        int slot = slot(cardId);
        return slot < 0 ? 0 : masks[slot];
    }

    /// Whether any script reacts to `reaction` from `zone` (infusions not counted).
    public boolean heardIn(Zone zone, Reaction reaction) {
        return (heardIn[zone.ordinal()] & bit(reaction)) != 0;
    }

    /// Whether any script or infusion reacts to `reaction`, on the board or elsewhere; the engine
    /// skips looking for listeners of an event nobody hears.
    public boolean heard(Reaction reaction) {
        return (heard & bit(reaction)) != 0;
    }

    /// Whether any script keeps units from being boosted ([CardScript#boostBlock]); the engine skips
    /// looking for one otherwise.
    public boolean blocksBoosts() {
        return boostBlocks;
    }

    /// The zones outside the board some script reacts from ([CardScripts#reactionZones()]).
    public Set<Zone> reactionZones() {
        return reactionZones;
    }

    /// Number of scripted cards.
    public int size() {
        return size;
    }

    /// Whether the ids are stored in a plain array (see the class documentation).
    public boolean dense() {
        return dense;
    }

    /// The slot of `cardId`'s script, or -1.
    private int slot(int cardId) {
        if (dense) {
            int slot = cardId - base;
            return Integer.compareUnsigned(slot, scripts.length) < 0 && scripts[slot] != null ? slot : -1;
        }
        int slot = probe(cardId);
        return scripts[slot] == null ? -1 : slot;
    }

    /// The probed slot holding `cardId`, or the empty slot where it would go (linear probing; the
    /// table is at most half full, so a free slot always exists).
    private int probe(int cardId) {
        int slot = mix(cardId) & mask;
        while (scripts[slot] != null && keys[slot] != cardId) {
            slot = (slot + 1) & mask;
        }
        return slot;
    }

    private static int triggerMask(CardScript script) {
        int mask = 0;
        for (var trigger : Trigger.values()) {
            if (script.has(trigger)) {
                mask |= 1 << trigger.ordinal();
            }
        }
        return mask;
    }

    private static long reactionMask(CardScript script) {
        return mask(script.reactions().keySet());
    }

    private static long mask(Set<Reaction> reactions) {
        long mask = 0;
        for (var reaction : reactions) {
            mask |= bit(reaction);
        }
        return mask;
    }

    /// A reaction's bit in a `long` mask (ADR 0113: more than 32 reactions).
    public static long bit(Reaction reaction) {
        return 1L << reaction.ordinal();
    }

    /// The reactions of a script on the board and in every other zone.
    private static long heardMask(CardScript script) {
        long mask = reactionMask(script);
        for (var byReaction : script.zoneReactions().values()) {
            for (var reaction : byReaction.keySet()) {
                mask |= bit(reaction);
            }
        }
        return mask;
    }

    /// Spreads card ids, which are dense in their low digits, over the table (Murmur3 finalizer).
    private static int mix(int key) {
        int h = key;
        h ^= h >>> 16;
        h *= 0x85ebca6b;
        h ^= h >>> 13;
        h *= 0xc2b2ae35;
        return h ^ (h >>> 16);
    }

    @SuppressWarnings("unchecked")
    private static Optional<CardScript>[] emptyOptionals(int capacity) {
        return (Optional<CardScript>[]) new Optional<?>[capacity];
    }
}
