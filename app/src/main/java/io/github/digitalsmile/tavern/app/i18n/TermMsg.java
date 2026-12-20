package io.github.digitalsmile.tavern.app.i18n;

/// The names of the rules' terms, which [Texts] maps the rules' enums to: power changes' causes, as the
/// log names them, statuses, zones, card types, colours, factions and rarities.
public enum TermMsg implements Msg {

    // Power changes' causes.
    CAUSE_RESET,
    CAUSE_DAMAGE,
    CAUSE_BOOST,
    CAUSE_SET,
    CAUSE_HEAL,

    // Statuses.
    STATUS_SHIELD,
    STATUS_LOCK,
    STATUS_DOOMED,
    STATUS_ZEAL,
    STATUS_VEIL,
    STATUS_RESILIENCE,
    STATUS_SPYING,
    STATUS_POISON,
    STATUS_IMMUNITY,
    STATUS_DEFENDER,
    STATUS_RUPTURE,

    // Zones.
    ZONE_DECK,
    ZONE_HAND,
    ZONE_MELEE,
    ZONE_RANGED,
    ZONE_GRAVEYARD,
    ZONE_BANISHED,
    ZONE_COMMAND,

    // Card types, colours, factions and rarities (the inspect view).
    TYPE_UNIT,
    TYPE_SPECIAL,
    TYPE_ARTIFACT,
    TYPE_STRATAGEM,
    TYPE_LEADER_ABILITY,
    COLOR_BRONZE,
    COLOR_GOLD,
    COLOR_LEADER,
    FACTION_NORTHERN_REALMS,
    FACTION_NILFGAARD,
    FACTION_MONSTERS,
    FACTION_SKELLIGE,
    FACTION_SCOIATAEL,
    FACTION_NEUTRAL,
    RARITY_COMMON,
    RARITY_RARE,
    RARITY_EPIC,
    RARITY_LEGENDARY
}
