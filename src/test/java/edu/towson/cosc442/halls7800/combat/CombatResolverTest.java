package edu.towson.cosc442.halls7800.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectManager;
import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.entity.Player;
import edu.towson.cosc442.halls7800.util.ScriptedRng;
import edu.towson.cosc442.halls7800.world.Position;
import org.junit.jupiter.api.Test;

class CombatResolverTest {

    private final Player player = new Player("Tester", new Position(1, 1));
    private final Monster goblin = new Monster(MonsterType.OFF_BY_ONE_GOBLIN, new Position(2, 1), false);

    @Test
    void hitDealsRolledDamageMinusArmor() {
        // hit roll 10, no crit (50), damage roll index 3 -> 4, armor roll 1
        ScriptedRng rng = new ScriptedRng(10, 50, 3, 1);

        AttackResult result = CombatResolver.resolve(player, goblin, player.meleeAttack(), rng);

        assertTrue(result.hit());
        assertEquals(3, result.damage());
        assertEquals(MonsterType.OFF_BY_ONE_GOBLIN.maxHp() - 3, goblin.hp());
    }

    @Test
    void fullyAbsorbedAttackDoesNotInflictPoison() {
        goblin.applyEffect(EffectType.SHIELDED, 5, 3);
        AttackProfile poisonAttack = new AttackProfile(
                100, 3, 4, DamageType.ARCANE, 0, EffectType.POISONED, 100, 5, 1, "bite");
        ScriptedRng rng = new ScriptedRng(0, 50, 0, 0);

        AttackResult result = CombatResolver.resolve(player, goblin, poisonAttack, rng);

        assertTrue(result.hit());
        assertEquals(0, result.damage());
        assertEquals(3, result.absorbed());
        assertFalse(goblin.effects().has(EffectType.POISONED));
        assertNull(result.inflicted());
    }

    @Test
    void partiallyAbsorbedAttackInflictsPoisonWhenDamageGetsThrough() {
        goblin.applyEffect(EffectType.SHIELDED, 5, 2);
        AttackProfile poisonAttack = new AttackProfile(
                100, 3, 4, DamageType.ARCANE, 0, EffectType.POISONED, 100, 5, 1, "bite");
        ScriptedRng rng = new ScriptedRng(0, 50, 0, 0);

        AttackResult result = CombatResolver.resolve(player, goblin, poisonAttack, rng);

        assertTrue(result.hit());
        assertEquals(1, result.damage());
        assertEquals(2, result.absorbed());
        assertTrue(goblin.effects().has(EffectType.POISONED));
        assertEquals(EffectType.POISONED, result.inflicted());
    }

    @Test
    void missDoesNotDamageOrApplyEffects() {
        goblin.applyEffect(EffectType.SHIELDED, 5, 3);
        AttackProfile poisonAttack = new AttackProfile(
                100, 3, 4, DamageType.ARCANE, 0, EffectType.POISONED, 100, 5, 1, "bite");
        ScriptedRng rng = new ScriptedRng(99);

        AttackResult result = CombatResolver.resolve(player, goblin, poisonAttack, rng);

        assertFalse(result.hit());
        assertEquals(MonsterType.OFF_BY_ONE_GOBLIN.maxHp(), goblin.hp());
        assertEquals(3, goblin.effects().magnitude(EffectType.SHIELDED));
        assertFalse(goblin.effects().has(EffectType.POISONED));
    }

    @Test
    void immuneDefenderTakesNoDamageOrOnHitEffect() {
        Monster firewall = new Monster(MonsterType.FIREWALL_ELEMENTAL, new Position(2, 1), false);
        AttackProfile fireAttack = new AttackProfile(
                100, 3, 4, DamageType.FIRE, 0, EffectType.BURNING, 100, 5, 1, "burn");
        ScriptedRng rng = new ScriptedRng(0, 50, 0);

        AttackResult result = CombatResolver.resolve(player, firewall, fireAttack, rng);

        assertTrue(result.hit());
        assertTrue(result.immune());
        assertEquals(MonsterType.FIREWALL_ELEMENTAL.maxHp(), firewall.hp());
        assertFalse((Object) firewall.effects() instanceof EffectManager);
        assertFalse(firewall.effects().has(EffectType.BURNING));
        assertNull(result.inflicted());
    }

    @Test
    void creatureEffectsViewCannotBeUsedToBypassImmunity() {
        Monster firewall = new Monster(MonsterType.FIREWALL_ELEMENTAL, new Position(2, 1), false);

        assertFalse(EffectManager.class.isInstance(firewall.effects()));
        assertEquals(EffectManager.Outcome.RESISTED, firewall.applyEffect(EffectType.BURNING, 5, 1));
        assertFalse(firewall.effects().has(EffectType.BURNING));
    }

    @Test
    void criticalHitIgnoresArmor() {
        AttackProfile criticalAttack = new AttackProfile(
                100, 4, 5, DamageType.PHYSICAL, 100, null, 0, 0, 0, "strike");
        ScriptedRng rng = new ScriptedRng(0, 0, 0);

        AttackResult result = CombatResolver.resolve(player, goblin, criticalAttack, rng);

        assertTrue(result.hit());
        assertTrue(result.critical());
        assertEquals(6, result.damage());
        assertEquals(MonsterType.OFF_BY_ONE_GOBLIN.maxHp() - 6, goblin.hp());
    }

    @Test
    void onHitEffectIsNotAppliedWhenEffectRollFails() {
        AttackProfile poisonAttack = new AttackProfile(
                100, 3, 4, DamageType.ARCANE, 0, EffectType.POISONED, 25, 5, 1, "bite");
        ScriptedRng rng = new ScriptedRng(0, 50, 0, 99);

        AttackResult result = CombatResolver.resolve(player, goblin, poisonAttack, rng);

        assertTrue(result.hit());
        assertEquals(3, result.damage());
        assertFalse(goblin.effects().has(EffectType.POISONED));
        assertNull(result.inflicted());
    }

    @Test
    void shieldAbsorbsOnlyItsRemainingStrengthAndBreaks() {
        goblin.applyEffect(EffectType.SHIELDED, 5, 2);
        AttackProfile attack = new AttackProfile(
                100, 3, 4, DamageType.ARCANE, 0, null, 0, 0, 0, "strike");
        ScriptedRng rng = new ScriptedRng(0, 50, 0);

        AttackResult result = CombatResolver.resolve(player, goblin, attack, rng);

        assertEquals(2, result.absorbed());
        assertEquals(1, result.damage());
        assertFalse(goblin.effects().has(EffectType.SHIELDED));
        assertEquals(MonsterType.OFF_BY_ONE_GOBLIN.maxHp() - 1, goblin.hp());
    }
}
