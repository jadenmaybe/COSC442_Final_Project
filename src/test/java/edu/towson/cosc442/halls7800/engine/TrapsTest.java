package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Trap;
import org.junit.jupiter.api.Test;

class TrapsTest {

    @Test
    void trapdoorDoesNotBypassLivingGuardian() {
        GameSession game = gameAtDepthThree(5);
        Monster guardian = addGuardian(game);

        Traps.trigger(game, trapdoor());

        assertTrue(guardian.isAlive());
        assertEquals(3, game.depth());
    }

    @Test
    void trapdoorAllowsDescentAfterGuardianIsDefeated() {
        GameSession game = gameAtDepthThree(5);
        Monster guardian = addGuardian(game);
        guardian.takeDamage(guardian.hp());
        game.killMonster(guardian, null);

        Traps.trigger(game, trapdoor());

        assertNull(game.livingBoss());
        assertEquals(4, game.depth());
    }

    @Test
    void trapdoorAllowsDescentOnFloorWithoutGuardian() {
        GameSession game = gameAtDepthThree(5);

        Traps.trigger(game, trapdoor());

        assertEquals(4, game.depth());
    }

    @Test
    void livingNonBossDoesNotBlockTrapdoor() {
        GameSession game = gameAtDepthThree(5);
        Monster monster = new Monster(
                MonsterType.OFF_BY_ONE_GOBLIN, new Position(5, 1), false);
        game.addMonster(monster);

        Traps.trigger(game, trapdoor());

        assertTrue(monster.isAlive());
        assertEquals(4, game.depth());
    }

    @Test
    void lethalTrapdoorDamageDoesNotDescend() {
        GameSession game = gameAtDepthThree(5);
        game.player().takeDamage(game.player().hp() - 3);

        Traps.trigger(game, trapdoor());

        assertFalse(game.player().isAlive());
        assertEquals(GamePhase.DEAD, game.phase());
        assertEquals(3, game.depth());
    }

    @Test
    void trapdoorIsJammedAtLowerBoundary() {
        GameSession game = gameAtDepthThree(4);

        Traps.trigger(game, trapdoor());

        assertEquals(3, game.depth());
    }

    private GameSession gameAtDepthThree(int deepestDepth) {
        FixedFloorSource floors = new FixedFloorSource();
        for (int depth = 0; depth <= deepestDepth; depth++) {
            floors.add("Floor " + depth, "#######", "#@....#", "#######");
        }
        GameSession game = new GameSession(1L, floors, "Tester");
        game.changeFloor(3);
        return game;
    }

    private Monster addGuardian(GameSession game) {
        Monster guardian = new Monster(
                MonsterType.SPAGHETTI_HYDRA, new Position(3, 1), false);
        game.addMonster(guardian);
        return guardian;
    }

    private Trap trapdoor() {
        return new Trap(Trap.Type.TRAPDOOR, true);
    }
}
