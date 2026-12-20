package io.github.digitalsmile.tavern.rules.script;

/// Game events a board card can react to ("Whenever …"). Not hashed by ordinal alone; append only.
public enum Reaction {
    /// A player played a unit (from the hand or the deck). Subject: the unit. Not for the unit itself.
    UNIT_PLAYED,
    /// A player played a special card. Subject: the card.
    SPECIAL_PLAYED,
    /// A player used an Order or their leader ability. Subject: the card whose order it was.
    ORDER_USED,
    /// A unit was boosted. Subject: the unit; amount: the boost.
    BOOSTED,
    /// A unit gained a status. Subject: the unit; amount: the `Status` ordinal, `-1` for Bleeding,
    /// `-2` for Vitality.
    STATUS_GAINED,
    /// A unit lost its Shield (to damage or otherwise). Subject: the unit.
    SHIELD_LOST,
    /// A player drew a card through an effect. Subject: the card.
    CARD_DRAWN,
    /// A player played an artifact onto a row. Subject: the artifact. Not for the artifact itself.
    ARTIFACT_PLAYED,
    /// The cooldown of a board card's Order went down, by an effect or at the start of its owner's
    /// turn. Subject: the card; amount: by how much.
    COOLDOWN_REDUCED,
    /// A unit's Patience triggered at the end of its controller's turn. Subject: the unit; amount:
    /// its new value.
    PATIENCE_TRIGGERED,
    /// A unit triggered one of its Grace abilities. Subject: the unit.
    GRACE_TRIGGERED,
    /// A player passed (by choice or automatically). Player: who passed; subject: -1.
    PLAYER_PASSED,
    /// A card entered or left a deck (drawn by an effect, shuffled or put in, created into it,
    /// summoned or moved out of it). Player: the deck's owner; subject: the card. Unlike the other
    /// reactions, a card in a deck also sees its own arrival ("When moved to the deck", ADR 0024).
    DECK_CHANGED,
    /// A player's turn is ending, before the turn-end effects of their board (ADR 0021). Player: whose
    /// turn it is; subject: -1.
    TURN_ENDED,
    /// A board card was destroyed (by damage, `Destroy`, a second Poison, Bleeding, power 0). Player:
    /// the side it was on; subject: the card, already in the graveyard or banished.
    UNIT_DESTROYED,
    /// A board card was Banished by an effect (not destroyed). Player: the side it was on; subject:
    /// the card.
    UNIT_BANISHED,
    /// A player's turn started, before the board's turn-start abilities (ADR 0024). Player: whose
    /// turn it is; subject: -1.
    TURN_STARTED,
    /// A Spawn effect put a new card on a row (not "Spawn and play", which is a play; ADR 0027).
    /// Player: the side it was spawned on; subject: the new card, which sees its own spawn too.
    UNIT_SPAWNED,
    /// A card on the board, in a hand or in a deck received a boost from an ability of another card
    /// ("a boost from other abilities", ADR 0031): not from its own abilities (or infusions), but from
    /// Vitality. Player: the side it is on; subject: the card, which sees its own boost too, also from
    /// its hand or deck; amount: the boost.
    BOOSTED_BY_OTHER,
    /// A board unit lost power to damage (armor that absorbed all of it doesn't count; ADR 0031).
    /// Player: the side it is on; subject: the unit, which sees its own damage too (unless the damage
    /// destroyed it); amount: the power lost.
    UNIT_DAMAGED,
    /// A player chose a card as the target of an ability (ADR 0034). Player: who chose; subject: the
    /// chosen card; amount: the instance whose ability asked ("targeted by Mahakam Ale").
    TARGETED,
    /// A board unit moved to another row: the other row of its side (`Move`), the opposite row
    /// (`MoveAcross`) or the same row on the other side (`Seize`). Player: the side the unit is on
    /// after the move; subject: the unit, which sees its own move too ("Whenever moved").
    UNIT_MOVED,
    /// A card was Discarded: an effect moved it from a hand to its owner's graveyard (banished when
    /// Doomed); a mulligan is no Discard. Player: the card's owner; subject: the card, which sees its
    /// own discard from the graveyard ("When this unit is Discarded").
    CARD_DISCARDED,
    /// A row effect was put on a row by a card's ability ("Whenever you apply a row effect"). Player:
    /// the side of the card whose ability did it; subject: that card; amount: the turns.
    ROW_EFFECT_APPLIED,
    /// A face-down card turned face up: its Ambush or Spring triggered ("whenever an allied Trap is
    /// triggered", ADR 0111). Player: the side it is on; subject: the card.
    CARD_FLIPPED,
    /// Damage destroyed a board unit with damage to spare ("whenever excess damage is dealt", ADR 0111).
    /// Player: the side it was on; subject: the unit, already gone; amount: the excess.
    EXCESS_DAMAGE,
    /// Bleeding was applied to a board unit that bleeds afterwards ("whenever Bleeding is applied to an
    /// enemy unit", ADR 0112): a Vitality that cancels all of it is no Bleeding applied. Player: the side
    /// it is on; subject: the unit; amount: the Bleeding turns applied.
    BLEEDING_APPLIED,
    /// A board unit lost armor: damage it absorbed or an effect that removed it, not a reset when the
    /// card leaves the board ("whenever this unit loses Armor", Dracoturtle). Player: the side it is on;
    /// subject: the unit, which sees its own loss too; amount: the armor lost.
    ARMOR_LOST,
    /// A Heal restored power to a board unit ("the first time you Heal an allied unit", Havfrue Singer). A Heal
    /// of an undamaged unit restores nothing and does not count. Player: the side of the card whose ability
    /// healed (the unit's side when nobody did); subject: the unit; amount: the power restored.
    HEALED,
    /// A row effect's damage took armor or power from a board unit ("whenever Rain or Storm damages enemy
    /// units", Messenger of the Sea); a Shield that blocked it does not count, nor does Cataclysm's random
    /// split. Player: the side the unit is on; subject: the unit (gone if destroyed); amount: the effect and
    /// the damage dealt, packed (`Effect.RowEffectHit.effect(amount)`, `Effect.RowEffectHit.dealt(amount)`).
    ROW_EFFECT_DAMAGED,
    /// A card's ability damaged a board unit: the damage took armor or power ("whenever an enemy unit takes damage
    /// from your Warriors", Ulula; "whenever this unit takes damage from other abilities", Bjorn's Drakkar). Damage
    /// from nobody (Bleeding, row effects, Rupture) does not count, nor does a Shield's block. Player: the side the
    /// unit is on; subject: the unit (gone if destroyed); amount: the damaging instance and the damage dealt,
    /// packed (`Effect.Damage.sourceOf(amount)`, `Effect.Damage.dealtOf(amount)`).
    DAMAGED_BY_CARD,
    /// A board card was transformed into another card ("whenever a Bear Abomination enters your side", Svalblod).
    /// Player: the side it is on; subject: the card, now the new one, which sees its own transform too.
    UNIT_TRANSFORMED,
    /// A card entered or left a graveyard: destroyed, discarded, milled, sent or created there, a special played;
    /// played, Summoned, returned or put back from it ("whenever a card enters either graveyard", Funeral Boat;
    /// "the first time a bronze unit leaves your graveyard", Tyr). A card shuffled from a graveyard into a deck
    /// is not seen leaving. Player: the graveyard's side; subject: the card; amount: 1 when it entered, -1 when it
    /// left.
    GRAVEYARD_CHANGED,
    /// A player played a unit, heard by every card before any card hears [#UNIT_PLAYED] ("whenever you play a unit,
    /// … boost it by 2 first", The Manor's Dark Secret): what its abilities do resolves before the `UNIT_PLAYED`
    /// reactions look at the unit. Subject: the unit. Not for the unit itself.
    UNIT_PLAYED_EARLY
}
