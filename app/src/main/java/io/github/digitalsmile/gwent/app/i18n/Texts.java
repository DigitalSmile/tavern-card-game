package io.github.digitalsmile.gwent.app.i18n;

import io.github.digitalsmile.gwent.roster.dossier.MemoryKey;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.card.Rarity;
import io.github.digitalsmile.gwent.rules.event.PowerChangeCause;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntFunction;

/// The game's texts in one [Language] (ADR 0048): a pattern per [Msg] from the language's bundle,
/// `texts_<code>.properties` (UTF-8) beside this class. Patterns are [String#format] patterns with
/// numbered arguments (`%1$s`), so a translation may reorder them.
public final class Texts {

    private static final Map<Language, Texts> LOADED = new ConcurrentHashMap<>();

    private final Language language;
    private final Map<Msg, String> patterns;

    Texts(Language language, Map<Msg, String> patterns) {
        this.language = Objects.requireNonNull(language, "language");
        var copy = new EnumMap<Msg, String>(Msg.class);
        copy.putAll(patterns);
        for (var key : Msg.values()) {
            if (!copy.containsKey(key)) {
                throw new IllegalArgumentException(language.code() + " has no text for " + key);
            }
        }
        this.patterns = copy;
    }

    /// The texts of `language`, read once.
    ///
    /// @throws IllegalStateException when its bundle lacks a key or has one that is not a [Msg]
    public static Texts of(Language language) {
        return LOADED.computeIfAbsent(language, Texts::load);
    }

    public static Texts english() {
        return of(Language.ENGLISH);
    }

    public Language language() {
        return language;
    }

    /// The pattern of `key`, as the bundle has it.
    public String pattern(Msg key) {
        return patterns.get(key);
    }

    /// The text of `key` with `args`.
    public String get(Msg key, Object... args) {
        return String.format(Locale.ROOT, patterns.get(key), args);
    }

    /// `phrase` said now: card names through `names`, nested phrases said first.
    public String say(Phrase phrase, IntFunction<String> names) {
        var args = new ArrayList<Object>(phrase.args().size());
        for (var arg : phrase.args()) {
            args.add(switch (arg) {
                case Phrase.CardName(int cardId) -> names.apply(cardId);
                case Phrase nested -> say(nested, names);
                default -> arg;
            });
        }
        return get(phrase.key(), args.toArray());
    }

    /// The name of a status, lower case in English (`shield`).
    public static Msg status(Status status) {
        return switch (status) {
            case SHIELD -> Msg.STATUS_SHIELD;
            case LOCK -> Msg.STATUS_LOCK;
            case DOOMED -> Msg.STATUS_DOOMED;
            case ZEAL -> Msg.STATUS_ZEAL;
            case VEIL -> Msg.STATUS_VEIL;
            case RESILIENCE -> Msg.STATUS_RESILIENCE;
            case SPYING -> Msg.STATUS_SPYING;
            case POISON -> Msg.STATUS_POISON;
            case IMMUNITY -> Msg.STATUS_IMMUNITY;
            case DEFENDER -> Msg.STATUS_DEFENDER;
            case RUPTURE -> Msg.STATUS_RUPTURE;
        };
    }

    /// The name of a card type, lower case in English (`unit`).
    public static Msg type(CardType type) {
        return switch (type) {
            case UNIT -> Msg.TYPE_UNIT;
            case SPECIAL -> Msg.TYPE_SPECIAL;
            case ARTIFACT -> Msg.TYPE_ARTIFACT;
            case STRATAGEM -> Msg.TYPE_STRATAGEM;
            case LEADER_ABILITY -> Msg.TYPE_LEADER_ABILITY;
        };
    }

    /// The name of a zone, lower case in English (`graveyard`).
    public static Msg zone(Zone zone) {
        return switch (zone) {
            case DECK -> Msg.ZONE_DECK;
            case HAND -> Msg.ZONE_HAND;
            case MELEE -> Msg.ZONE_MELEE;
            case RANGED -> Msg.ZONE_RANGED;
            case GRAVEYARD -> Msg.ZONE_GRAVEYARD;
            case BANISHED -> Msg.ZONE_BANISHED;
            case COMMAND -> Msg.ZONE_COMMAND;
        };
    }

    /// A card colour's name (`Gold`).
    public static Msg color(CardColor color) {
        return switch (color) {
            case BRONZE -> Msg.COLOR_BRONZE;
            case GOLD -> Msg.COLOR_GOLD;
            case LEADER -> Msg.COLOR_LEADER;
        };
    }

    /// A faction's name (`Northern Realms`).
    public static Msg faction(Faction faction) {
        return switch (faction) {
            case NORTHERN_REALMS -> Msg.FACTION_NORTHERN_REALMS;
            case NILFGAARD -> Msg.FACTION_NILFGAARD;
            case MONSTERS -> Msg.FACTION_MONSTERS;
            case SKELLIGE -> Msg.FACTION_SKELLIGE;
            case SCOIATAEL -> Msg.FACTION_SCOIATAEL;
            case NEUTRAL -> Msg.FACTION_NEUTRAL;
        };
    }

    /// What a Dossier key records, as a Character remembers it (ADR 0100).
    public static Msg memory(MemoryKey key) {
        return switch (key) {
            case DECKLIST -> Msg.MEMORY_DECKLIST;
            case PASS_POINT -> Msg.MEMORY_PASS_POINT;
            case BLEED_RATE -> Msg.MEMORY_BLEED_RATE;
            case MAX_BURST -> Msg.MEMORY_MAX_BURST;
            case ROW_PREFERENCE -> Msg.MEMORY_ROW_PREFERENCE;
            case ENGINE_LIST -> Msg.MEMORY_ENGINE_LIST;
            case ANSWER_KEPT -> Msg.MEMORY_ANSWER_KEPT;
            case MULLIGAN_PATTERN -> Msg.MEMORY_MULLIGAN_PATTERN;
            case TRAP_TRIGGERS -> Msg.MEMORY_TRAP_TRIGGERS;
        };
    }

    /// A rarity's name, lower case in English (`legendary`).
    public static Msg rarity(Rarity rarity) {
        return switch (rarity) {
            case COMMON -> Msg.RARITY_COMMON;
            case RARE -> Msg.RARITY_RARE;
            case EPIC -> Msg.RARITY_EPIC;
            case LEGENDARY -> Msg.RARITY_LEGENDARY;
        };
    }

    /// What the log calls a power change's cause (`damage`).
    public static Msg cause(PowerChangeCause cause) {
        return switch (cause) {
            case RESET -> Msg.CAUSE_RESET;
            case DAMAGE -> Msg.CAUSE_DAMAGE;
            case BOOST -> Msg.CAUSE_BOOST;
            case SET -> Msg.CAUSE_SET;
            case HEAL -> Msg.CAUSE_HEAL;
        };
    }

    private static Texts load(Language language) {
        var name = "texts_" + language.code() + ".properties";
        try (var in = Texts.class.getResourceAsStream(name)) {
            if (in == null) {
                throw new IllegalStateException("no text bundle " + name);
            }
            var properties = new Properties();
            properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            var patterns = new EnumMap<Msg, String>(Msg.class);
            for (var key : properties.stringPropertyNames()) {
                try {
                    patterns.put(Msg.valueOf(key), properties.getProperty(key));
                } catch (IllegalArgumentException e) {
                    throw new IllegalStateException(name + " has an unknown key " + key, e);
                }
            }
            return new Texts(language, patterns);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read " + name, e);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }
}
