package io.github.digitalsmile.tavern.rules.script;

/// How often a unit's Order can be used.
///
/// @param charges  uses in total, `-1` for unlimited (cooldown orders); `0` for "Charges: 0", an
///                 order that is usable only once the card gains charges
/// @param cooldown own turns to wait after a use; `0` = no wait (charges may be spent back to back)
public record OrderSpec(int charges, int cooldown) {

    public OrderSpec {
        if (charges < -1) {
            throw new IllegalArgumentException("charges must be -1 (unlimited) or at least 0, got " + charges);
        }
        if (cooldown < 0) {
            throw new IllegalArgumentException("negative cooldown " + cooldown);
        }
        if (charges == -1 && cooldown == 0) {
            throw new IllegalArgumentException("an unlimited order needs a cooldown");
        }
    }

    /// `Order:` without Charge or Cooldown: a single use (docs/rules.md, to verify against the client).
    public static OrderSpec once() {
        return new OrderSpec(1, 0);
    }

    /// `Charge: n` / `Charges: n` (`n` may be 0: the card must gain charges first).
    public static OrderSpec charges(int n) {
        return new OrderSpec(n, 0);
    }

    /// `Cooldown: n`: unlimited uses, `n` own turns apart.
    public static OrderSpec cooldown(int n) {
        if (n < 1) {
            throw new IllegalArgumentException("cooldown must be at least 1, got " + n);
        }
        return new OrderSpec(-1, n);
    }
}
