package edu.towson.cosc442.halls7800.effect;

import java.util.List;

/** Read-only queries for a creature's active status effects. */
public interface EffectView {

    /** @return {@code true} if the effect is active */
    boolean has(EffectType type);

    /** @return the effect's magnitude, or 0 if inactive */
    int magnitude(EffectType type);

    /** @return turns remaining, or 0 if inactive */
    int remaining(EffectType type);

    /** @return action cost after applying active haste or slow effects */
    int modifyActionCost(int baseCost);

    /** @return change to accuracy from active effects */
    int accuracyModifier();

    /** @return percentage of normal damage dealt */
    int damagePercent();

    /** @return snapshots of active effects, in {@link EffectType} order */
    List<StatusEffect> active();

    /** @return {@code true} if no effects are active */
    boolean isEmpty();
}
