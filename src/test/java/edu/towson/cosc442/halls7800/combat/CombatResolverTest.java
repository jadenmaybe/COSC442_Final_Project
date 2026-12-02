package edu.towson.cosc442.halls7800.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
}
