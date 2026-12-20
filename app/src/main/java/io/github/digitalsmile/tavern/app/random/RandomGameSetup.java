package io.github.digitalsmile.tavern.app.random;

import io.github.digitalsmile.tavern.profile.random.RandomFilters;
import io.github.digitalsmile.tavern.profile.random.Roll;
import io.github.digitalsmile.tavern.profile.random.Roller;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.profile.record.Record;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/// The Random game page's choices (game-flow 7.4 steps 1–3, ADR 0101), without widgets: the Mode (ADR 0182),
/// the filters, the roll, and the deck the player adjusted it to. Changing the Mode or a filter rolls anew.
public final class RandomGameSetup {

    private final Roller roller;
    private final Supplier<Record> record;
    private final RandomGenerator random;
    private RandomFilters filters = RandomFilters.ANY;
    private Mode mode = Mode.CLASSIC;
    private Optional<Roll> roll;

    /// @param record the player's Record as it is now: the roll reads its Rating and recent opponents
    public RandomGameSetup(Roller roller, Supplier<Record> record, RandomGenerator random) {
        this.roller = Objects.requireNonNull(roller, "roller");
        this.record = Objects.requireNonNull(record, "record");
        this.random = Objects.requireNonNull(random, "random");
        this.roll = roller.roll(record.get(), filters, random, mode);
    }

    public RandomFilters filters() {
        return filters;
    }

    public Mode mode() {
        return mode;
    }

    /// Plays `value` from now on: its Rating draws the roll.
    public void mode(Mode value) {
        mode = Objects.requireNonNull(value, "value");
        reroll();
    }

    /// The roll; none when no Character passes the filters.
    public Optional<Roll> roll() {
        return roll;
    }

    public Record record() {
        return record.get();
    }

    /// Rolls the opponent and the deck anew.
    public void reroll() {
        roll = roller.roll(record.get(), filters, random, mode);
    }

    public void tier(Optional<StrengthTier> tier) {
        filters = filters.withTier(tier);
        reroll();
    }

    public void faction(Optional<Faction> faction) {
        filters = filters.withFaction(faction);
        reroll();
    }

    /// Puts `deck` in the player's hands instead of the rolled one (step 3: adjust).
    public void adjust(PredefinedDeck deck) {
        roll = roll.map(found -> found.withDeck(deck));
    }

    /// The game to start, if there is a roll.
    public Optional<RandomGameStart> start() {
        return roll.map(found -> new RandomGameStart(found, filters, mode, Optional.empty()));
    }
}
