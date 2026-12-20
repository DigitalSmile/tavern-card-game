package io.github.digitalsmile.tavern.app.i18n;

import io.github.digitalsmile.tavern.roster.dossier.MemoryKey;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.card.Rarity;
import io.github.digitalsmile.tavern.rules.event.PowerChangeCause;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

/// The game's texts in one [Language] (ADR 0048): a pattern per [Msg] of every area from the
/// language's bundle, `texts_<code>.properties` (UTF-8) beside this class, where a key is the [Msg]'s
/// name. Patterns are [String#format] patterns with numbered arguments (`%1$s`), so a translation may
/// reorder them.
public final class Texts {

    private static final Map<Language, Texts> LOADED = new ConcurrentHashMap<>();

    /// Every [Msg] by its name; building it fails when two areas share a name.
    private static final Map<String, Msg> KEYS = Msg.all().stream()
            .collect(Collectors.toUnmodifiableMap(Msg::name, Function.identity()));

    private final Language language;
    private final Map<Msg, String> patterns;

    Texts(Language language, Map<Msg, String> patterns) {
        this.language = Objects.requireNonNull(language, "language");
        for (var key : KEYS.values()) {
            if (!patterns.containsKey(key)) {
                throw new IllegalArgumentException(language.code() + " has no text for " + key);
            }
        }
        this.patterns = Map.copyOf(patterns);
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
    public static TermMsg status(Status status) {
        return switch (status) {
            case SHIELD -> TermMsg.STATUS_SHIELD;
            case LOCK -> TermMsg.STATUS_LOCK;
            case DOOMED -> TermMsg.STATUS_DOOMED;
            case ZEAL -> TermMsg.STATUS_ZEAL;
            case VEIL -> TermMsg.STATUS_VEIL;
            case RESILIENCE -> TermMsg.STATUS_RESILIENCE;
            case SPYING -> TermMsg.STATUS_SPYING;
            case POISON -> TermMsg.STATUS_POISON;
            case IMMUNITY -> TermMsg.STATUS_IMMUNITY;
            case DEFENDER -> TermMsg.STATUS_DEFENDER;
            case RUPTURE -> TermMsg.STATUS_RUPTURE;
        };
    }

    /// The name of a card type, lower case in English (`unit`).
    public static TermMsg type(CardType type) {
        return switch (type) {
            case UNIT -> TermMsg.TYPE_UNIT;
            case SPECIAL -> TermMsg.TYPE_SPECIAL;
            case ARTIFACT -> TermMsg.TYPE_ARTIFACT;
            case STRATAGEM -> TermMsg.TYPE_STRATAGEM;
            case LEADER_ABILITY -> TermMsg.TYPE_LEADER_ABILITY;
        };
    }

    /// The name of a zone, lower case in English (`graveyard`).
    public static TermMsg zone(Zone zone) {
        return switch (zone) {
            case DECK -> TermMsg.ZONE_DECK;
            case HAND -> TermMsg.ZONE_HAND;
            case MELEE -> TermMsg.ZONE_MELEE;
            case RANGED -> TermMsg.ZONE_RANGED;
            case GRAVEYARD -> TermMsg.ZONE_GRAVEYARD;
            case BANISHED -> TermMsg.ZONE_BANISHED;
            case COMMAND -> TermMsg.ZONE_COMMAND;
        };
    }

    /// A card colour's name (`Gold`).
    public static TermMsg color(CardColor color) {
        return switch (color) {
            case BRONZE -> TermMsg.COLOR_BRONZE;
            case GOLD -> TermMsg.COLOR_GOLD;
            case LEADER -> TermMsg.COLOR_LEADER;
        };
    }

    /// A faction's name (`Northern Realms`).
    public static TermMsg faction(Faction faction) {
        return switch (faction) {
            case NORTHERN_REALMS -> TermMsg.FACTION_NORTHERN_REALMS;
            case NILFGAARD -> TermMsg.FACTION_NILFGAARD;
            case MONSTERS -> TermMsg.FACTION_MONSTERS;
            case SKELLIGE -> TermMsg.FACTION_SKELLIGE;
            case SCOIATAEL -> TermMsg.FACTION_SCOIATAEL;
            case NEUTRAL -> TermMsg.FACTION_NEUTRAL;
        };
    }

    /// What a Dossier key records, as a Character remembers it (ADR 0100).
    public static RecordsMsg memory(MemoryKey key) {
        return switch (key) {
            case DECKLIST -> RecordsMsg.MEMORY_DECKLIST;
            case PASS_POINT -> RecordsMsg.MEMORY_PASS_POINT;
            case BLEED_RATE -> RecordsMsg.MEMORY_BLEED_RATE;
            case MAX_BURST -> RecordsMsg.MEMORY_MAX_BURST;
            case ROW_PREFERENCE -> RecordsMsg.MEMORY_ROW_PREFERENCE;
            case ENGINE_LIST -> RecordsMsg.MEMORY_ENGINE_LIST;
            case ANSWER_KEPT -> RecordsMsg.MEMORY_ANSWER_KEPT;
            case MULLIGAN_PATTERN -> RecordsMsg.MEMORY_MULLIGAN_PATTERN;
            case TRAP_TRIGGERS -> RecordsMsg.MEMORY_TRAP_TRIGGERS;
        };
    }

    /// A rarity's name, lower case in English (`legendary`).
    public static TermMsg rarity(Rarity rarity) {
        return switch (rarity) {
            case COMMON -> TermMsg.RARITY_COMMON;
            case RARE -> TermMsg.RARITY_RARE;
            case EPIC -> TermMsg.RARITY_EPIC;
            case LEGENDARY -> TermMsg.RARITY_LEGENDARY;
        };
    }

    /// What the log calls a power change's cause (`damage`).
    public static TermMsg cause(PowerChangeCause cause) {
        return switch (cause) {
            case RESET -> TermMsg.CAUSE_RESET;
            case DAMAGE -> TermMsg.CAUSE_DAMAGE;
            case BOOST -> TermMsg.CAUSE_BOOST;
            case SET -> TermMsg.CAUSE_SET;
            case HEAL -> TermMsg.CAUSE_HEAL;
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
            var patterns = new HashMap<Msg, String>();
            for (var key : properties.stringPropertyNames()) {
                var msg = KEYS.get(key);
                if (msg == null) {
                    throw new IllegalStateException(name + " has an unknown key " + key);
                }
                patterns.put(msg, properties.getProperty(key));
            }
            return new Texts(language, patterns);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read " + name, e);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(e.getMessage(), e);
        }
    }
}
