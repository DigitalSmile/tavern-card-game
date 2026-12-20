package io.github.digitalsmile.tavern.rules.script;

/// The body of a Deploy, Order or Deathwish: queues effects through the context.
@FunctionalInterface
public interface Ability {

    void run(EffectContext ctx);
}
