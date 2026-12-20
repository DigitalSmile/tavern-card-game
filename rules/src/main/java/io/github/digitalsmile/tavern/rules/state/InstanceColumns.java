package io.github.digitalsmile.tavern.rules.state;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.hash.Hash64;
import io.github.digitalsmile.tavern.rules.script.MatchScripts;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// The card instances of one [GameState], column-wise: instance `i`'s definition, owner, power, location
/// (side + zone ordinal) and the rest are at index `i` of parallel arrays, which grow together.
///
/// It also keeps the added category names (interned per match, a bit of [#addedCategories] each), how many
/// instances the starting decks' main cards were, and the definitions memo (ADR 0176), which an added
/// instance or a replaced definition drops. A [#copy()] clones every column and list and shares the
/// immutable [CardDef]s and the memo.
final class InstanceColumns {

    private static final Zone[] ZONE_VALUES = Zone.values();

    int count;
    int startingCards;
    CardDef[] defs;
    int[] owner;
    int[] power;
    int[] basePower;
    int[] armor;
    byte[] side;
    byte[] zone;
    int[] statuses;
    int[] charges;
    int[] cooldown;
    int[] enteredTurn;
    int[] timer;
    int[] vitality;
    int[] marks;
    byte[] playedFrom;
    boolean[] faceDown;
    boolean[] doomedOffBoard;
    int[] counter;
    int[] infusions;
    int[] addedCategories;
    int[] bankedCharges;
    int[] pendingStatuses;
    IntList[] remembered;
    final List<String> categoryNames;
    /// What the scripts of the match's cards do, worked out from the instances' definitions alone
    /// ([MatchScripts], ADR 0176), until an instance is added or a definition replaced; copies share it
    /// (it never changes).
    MatchScripts definitionsMemo;

    InstanceColumns(int capacity) {
        defs = new CardDef[capacity];
        owner = new int[capacity];
        power = new int[capacity];
        basePower = new int[capacity];
        armor = new int[capacity];
        side = new byte[capacity];
        zone = new byte[capacity];
        statuses = new int[capacity];
        charges = new int[capacity];
        cooldown = new int[capacity];
        enteredTurn = new int[capacity];
        timer = new int[capacity];
        vitality = new int[capacity];
        marks = new int[capacity];
        playedFrom = new byte[capacity];
        faceDown = new boolean[capacity];
        doomedOffBoard = new boolean[capacity];
        counter = new int[capacity];
        infusions = new int[capacity];
        addedCategories = new int[capacity];
        bankedCharges = new int[capacity];
        pendingStatuses = new int[capacity];
        remembered = new IntList[capacity];
        categoryNames = new ArrayList<>();
    }

    private InstanceColumns(InstanceColumns other) {
        count = other.count;
        defs = other.defs.clone();
        definitionsMemo = other.definitionsMemo;
        owner = other.owner.clone();
        power = other.power.clone();
        basePower = other.basePower.clone();
        armor = other.armor.clone();
        side = other.side.clone();
        zone = other.zone.clone();
        statuses = other.statuses.clone();
        charges = other.charges.clone();
        cooldown = other.cooldown.clone();
        enteredTurn = other.enteredTurn.clone();
        timer = other.timer.clone();
        vitality = other.vitality.clone();
        marks = other.marks.clone();
        playedFrom = other.playedFrom.clone();
        faceDown = other.faceDown.clone();
        doomedOffBoard = other.doomedOffBoard.clone();
        counter = other.counter.clone();
        infusions = other.infusions.clone();
        addedCategories = other.addedCategories.clone();
        bankedCharges = other.bankedCharges.clone();
        pendingStatuses = other.pendingStatuses.clone();
        remembered = other.remembered.clone();
        for (int i = 0; i < remembered.length; i++) {
            if (remembered[i] != null) {
                remembered[i] = new IntList(remembered[i]);
            }
        }
        categoryNames = new ArrayList<>(other.categoryNames);
        startingCards = other.startingCards;
    }

    /// Deep copy: see the class documentation.
    InstanceColumns copy() {
        return new InstanceColumns(this);
    }

    /// Appends an instance of `def` (base power and armor from the definition) owned by `owner` and lying in
    /// `zone` of their side, growing every column when full, and returns its id. The zone's list is the
    /// caller's.
    int add(CardDef def, int owner, Zone zone) {
        if (count == defs.length) {
            int capacity = Math.max(8, defs.length * 2);
            defs = Arrays.copyOf(defs, capacity);
            this.owner = Arrays.copyOf(this.owner, capacity);
            power = Arrays.copyOf(power, capacity);
            basePower = Arrays.copyOf(basePower, capacity);
            armor = Arrays.copyOf(armor, capacity);
            side = Arrays.copyOf(side, capacity);
            this.zone = Arrays.copyOf(this.zone, capacity);
            statuses = Arrays.copyOf(statuses, capacity);
            charges = Arrays.copyOf(charges, capacity);
            cooldown = Arrays.copyOf(cooldown, capacity);
            enteredTurn = Arrays.copyOf(enteredTurn, capacity);
            timer = Arrays.copyOf(timer, capacity);
            vitality = Arrays.copyOf(vitality, capacity);
            marks = Arrays.copyOf(marks, capacity);
            playedFrom = Arrays.copyOf(playedFrom, capacity);
            faceDown = Arrays.copyOf(faceDown, capacity);
            doomedOffBoard = Arrays.copyOf(doomedOffBoard, capacity);
            counter = Arrays.copyOf(counter, capacity);
            infusions = Arrays.copyOf(infusions, capacity);
            addedCategories = Arrays.copyOf(addedCategories, capacity);
            bankedCharges = Arrays.copyOf(bankedCharges, capacity);
            pendingStatuses = Arrays.copyOf(pendingStatuses, capacity);
            remembered = Arrays.copyOf(remembered, capacity);
        }
        int id = count++;
        defs[id] = def;
        definitionsMemo = null;
        this.owner[id] = owner;
        power[id] = def.power();
        basePower[id] = def.power();
        armor[id] = def.armor();
        side[id] = (byte) owner;
        this.zone[id] = (byte) zone.ordinal();
        return id;
    }

    /// The zone holding instance `id`.
    Zone zoneOf(int id) {
        checkId(id);
        return ZONE_VALUES[zone[id]];
    }

    /// The zone board unit `id` was played from (stored as ordinal + 1, 0 for none).
    Optional<Zone> playedFrom(int id) {
        checkId(id);
        return playedFrom[id] == 0 ? Optional.empty() : Optional.of(ZONE_VALUES[playedFrom[id] - 1]);
    }

    /// Replaces the definition of `id` and its base power with the new definition's (Transform).
    void setDef(int id, CardDef def) {
        checkId(id);
        defs[id] = Objects.requireNonNull(def, "def");
        basePower[id] = def.power();
        definitionsMemo = null;
    }

    /// Whether `id` has `category`, printed on it or added by an infusion.
    boolean hasCategory(int id, String category) {
        checkId(id);
        if (defs[id].categories().contains(category)) {
            return true;
        }
        int index = categoryNames.indexOf(category);
        return index >= 0 && (addedCategories[id] & (1 << index)) != 0;
    }

    /// The categories infusions added to `id`, in the order they were first added in the match.
    List<String> addedCategories(int id) {
        checkId(id);
        var names = new ArrayList<String>();
        for (int i = 0; i < categoryNames.size(); i++) {
            if ((addedCategories[id] & (1 << i)) != 0) {
                names.add(categoryNames.get(i));
            }
        }
        return names;
    }

    /// Adds `category` to `id`, interning the name.
    ///
    /// @throws IllegalStateException if a match adds more than 32 different category names
    void addCategory(int id, String category) {
        checkId(id);
        Objects.requireNonNull(category, "category");
        int index = categoryNames.indexOf(category);
        if (index < 0) {
            if (categoryNames.size() == Integer.SIZE) {
                throw new IllegalStateException("more than " + Integer.SIZE + " added category names");
            }
            categoryNames.add(category);
            index = categoryNames.size() - 1;
        }
        addedCategories[id] |= 1 << index;
    }

    /// The cards `id` remembers, in order (a copy).
    List<Integer> remembered(int id) {
        checkId(id);
        var list = remembered[id];
        var ids = new ArrayList<Integer>(list == null ? 0 : list.size());
        for (int i = 0; list != null && i < list.size(); i++) {
            ids.add(list.get(i));
        }
        return ids;
    }

    /// `holder` remembers `card` (once).
    void remember(int holder, int card) {
        checkId(holder);
        checkId(card);
        if (remembered[holder] == null) {
            remembered[holder] = new IntList(4);
        }
        if (!remembered[holder].contains(card)) {
            remembered[holder].add(card);
        }
    }

    /// `holder` forgets `card`.
    void forget(int holder, int card) {
        checkId(holder);
        var list = remembered[holder];
        int index = list == null ? -1 : list.indexOf(card);
        if (index >= 0) {
            list.removeAt(index);
        }
    }

    /// Clears what `id` loses when it leaves the board.
    void clearBoardData(int id) {
        checkId(id);
        statuses[id] = 0;
        charges[id] = 0;
        cooldown[id] = 0;
        enteredTurn[id] = 0;
        timer[id] = 0;
        vitality[id] = 0;
        marks[id] = 0;
        playedFrom[id] = 0;
        faceDown[id] = false;
    }

    /// Whether `id` carries any board data.
    boolean hasBoardData(int id) {
        checkId(id);
        return statuses[id] != 0 || charges[id] != 0 || cooldown[id] != 0 || enteredTurn[id] != 0
                || timer[id] != 0 || vitality[id] != 0 || marks[id] != 0 || playedFrom[id] != 0 || faceDown[id];
    }

    /// Hashes the instances, the first part of the state's hash that is theirs: the count, the starting cards,
    /// every definition's id, the columns array by array and the remembered lists.
    void hashColumns(Hash64 h) {
        h.putInt(count).putInt(startingCards);
        for (int id = 0; id < count; id++) {
            h.putInt(defs[id].id());
        }
        // instance data array by array: a sink loops over each with its state in locals
        int n = count;
        h.putInts(owner, n).putInts(power, n).putInts(armor, n).putBytes(side, n).putBytes(zone, n)
                .putInts(statuses, n).putInts(charges, n).putInts(cooldown, n).putInts(enteredTurn, n)
                .putInts(timer, n).putInts(vitality, n).putInts(marks, n).putBytes(playedFrom, n)
                .putBooleans(doomedOffBoard, n).putBooleans(faceDown, n)
                .putInts(counter, n).putInts(infusions, n).putInts(addedCategories, n)
                .putInts(bankedCharges, n).putInts(pendingStatuses, n).putInts(basePower, n);
        for (int id = 0; id < n; id++) {
            if (remembered[id] != null && remembered[id].size() > 0) {
                h.putInt(id);
                remembered[id].putInto(h);
            }
        }
    }

    /// Hashes the added category names, char by char: the second part of the state's hash that is theirs.
    void hashCategoryNames(Hash64 h) {
        h.putInt(categoryNames.size());
        for (var name : categoryNames) {
            h.putInt(name.length());
            for (int i = 0; i < name.length(); i++) {
                h.putInt(name.charAt(i));
            }
        }
    }

    void checkId(int id) {
        if (id < 0 || id >= count) {
            throw new IllegalArgumentException("no card instance " + id);
        }
    }
}
