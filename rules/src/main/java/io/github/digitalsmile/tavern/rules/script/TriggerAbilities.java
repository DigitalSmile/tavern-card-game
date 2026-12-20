package io.github.digitalsmile.tavern.rules.script;

import io.github.digitalsmile.tavern.rules.effect.Trigger;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/// A card script's abilities that run with a context alone, at most one per trigger of [#TRIGGERS].
/// Order, Timer, Deathblow and Grace carry more than an ability and are components of [CardScript] of
/// their own.
///
/// Immutable. The abilities are an `EnumMap`, so [#asMap] iterates them in the triggers' order. A lookup
/// neither allocates nor goes through the map: [#get] hands out one `Optional` per trigger, created with
/// the abilities (as [ScriptTable#find] does per card), and [#has] reads a bit mask of the triggers.
public final class TriggerAbilities {

    /// The triggers with an ability of their own: every trigger but Order, Timer, Deathblow and Grace.
    public static final Set<Trigger> TRIGGERS = Collections.unmodifiableSet(EnumSet.of(Trigger.DEPLOY,
            Trigger.DEATHWISH, Trigger.TURN_END, Trigger.SUMMONED, Trigger.EXPOSED, Trigger.TURN_START,
            Trigger.ROUND_START, Trigger.GAME_START, Trigger.TOP_OF_DECK, Trigger.ROUND_END, Trigger.START_PLACEMENT));

    /// No abilities.
    public static final TriggerAbilities NONE = of(Map.of());

    private final Map<Trigger, Ability> byTrigger;
    private final Optional<Ability>[] found;
    private final int triggers;

    private TriggerAbilities(Map<Trigger, Ability> byTrigger, Optional<Ability>[] found, int triggers) {
        this.byTrigger = byTrigger;
        this.found = found;
        this.triggers = triggers;
    }

    /// The abilities of `abilities`, whose keys must be of [#TRIGGERS].
    public static TriggerAbilities of(Map<Trigger, Ability> abilities) {
        var byTrigger = new EnumMap<Trigger, Ability>(Trigger.class);
        abilities.forEach((trigger, ability) -> {
            if (!TRIGGERS.contains(trigger)) {
                throw new IllegalArgumentException(trigger + " takes more than an ability");
            }
            byTrigger.put(trigger, Objects.requireNonNull(ability, "ability"));
        });
        Optional<Ability>[] found = emptyOptionals(Trigger.values().length);
        Arrays.fill(found, Optional.empty());
        int triggers = 0;
        for (var entry : byTrigger.entrySet()) {
            found[entry.getKey().ordinal()] = Optional.of(entry.getValue());
            triggers |= 1 << entry.getKey().ordinal();
        }
        return new TriggerAbilities(Collections.unmodifiableMap(byTrigger), found, triggers);
    }

    /// The ability of `trigger`; the same `Optional` instance on every call, empty for a trigger not of
    /// [#TRIGGERS].
    public Optional<Ability> get(Trigger trigger) {
        return found[trigger.ordinal()];
    }

    /// Whether there is an ability for `trigger`.
    public boolean has(Trigger trigger) {
        return (triggers & 1 << trigger.ordinal()) != 0;
    }

    /// The abilities by trigger, unmodifiable, in the triggers' order.
    public Map<Trigger, Ability> asMap() {
        return byTrigger;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof TriggerAbilities abilities && byTrigger.equals(abilities.byTrigger);
    }

    @Override
    public int hashCode() {
        return byTrigger.hashCode();
    }

    @Override
    public String toString() {
        return byTrigger.toString();
    }

    @SuppressWarnings("unchecked")
    private static Optional<Ability>[] emptyOptionals(int size) {
        return (Optional<Ability>[]) new Optional<?>[size];
    }
}
