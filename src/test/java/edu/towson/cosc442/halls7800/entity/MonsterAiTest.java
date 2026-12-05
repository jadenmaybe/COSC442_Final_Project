package edu.towson.cosc442.halls7800.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.engine.GameEvent;
import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.util.RandomStream;
import edu.towson.cosc442.halls7800.util.ScriptedRng;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Terrain;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class MonsterAiTest {

    @Test
    void sleepingMonsterAtCloseRangeWakesOnRollJustBelowChance() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 3, true);
        ScriptedRng rng = setAiRolls(game, 59);

        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.HUNTING, monster.state());
        assertEquals(game.player().position(), monster.lastKnownPlayerPosition());
        assertEquals(0, rng.remaining());
    }

    @Test
    void sleepingMonsterAtCloseRangeStaysAsleepAtChanceBoundary() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 3, true);
        ScriptedRng rng = setAiRolls(game, 60);

        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.SLEEPING, monster.state());
        assertEquals(0, rng.remaining());
    }

    @Test
    void sleepingMonsterAtFarRangeWakesOnRollJustBelowChance() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 4, true);
        ScriptedRng rng = setAiRolls(game, 24);

        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.HUNTING, monster.state());
        assertEquals(0, rng.remaining());
    }

    @Test
    void sleepingMonsterAtFarRangeStaysAsleepAtChanceBoundary() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 4, true);
        ScriptedRng rng = setAiRolls(game, 25);

        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.SLEEPING, monster.state());
        assertEquals(0, rng.remaining());
    }

    @Test
    void monsterCanSeePlayerAtPerceptionRangeLimit() {
        GameSession game = corridorGame();
        Monster monster = new Monster(MonsterType.OFF_BY_ONE_GOBLIN, new Position(9, 1), false);

        assertTrue(MonsterAi.canSee(monster, game.player(), game.floor()));
    }

    @Test
    void monsterCannotSeePlayerBeyondPerceptionRange() {
        GameSession game = corridorGame();
        Monster monster = new Monster(MonsterType.OFF_BY_ONE_GOBLIN, new Position(10, 1), false);

        assertFalse(MonsterAi.canSee(monster, game.player(), game.floor()));
    }

    @Test
    void wallBlocksMonsterLineOfSight() {
        GameSession game = wallGame();
        Monster monster = new Monster(MonsterType.OFF_BY_ONE_GOBLIN, new Position(5, 1), false);

        assertFalse(MonsterAi.canSee(monster, game.player(), game.floor()));
    }

    @Test
    void visibleBossWakesWithoutARandomRoll() {
        GameSession game = corridorGame();
        Monster boss = addMonster(game, MonsterType.SPAGHETTI_HYDRA, 3, true);
        List<GameEvent> events = new ArrayList<>();
        game.events().subscribe(events::add);
        ScriptedRng rng = setAiRolls(game);

        MonsterAi.takeTurn(boss, game);

        assertEquals(Monster.State.HUNTING, boss.state());
        assertTrue(events.stream().anyMatch(event -> event.type() == GameEvent.Type.BOSS_AWAKENED));
        assertEquals(0, rng.remaining());
    }

    @Test
    void ambushMonsterWakesWhenPlayerIsAdjacent() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.ROOTKIT_LURKER, 2, true);
        ScriptedRng rng = setAiRolls(game);

        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.HUNTING, monster.state());
        assertEquals(0, rng.remaining());
    }

    @Test
    void ambushMonsterStaysAsleepWhenPlayerIsNotAdjacent() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.ROOTKIT_LURKER, 3, true);
        ScriptedRng rng = setAiRolls(game);

        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.SLEEPING, monster.state());
        assertEquals(0, rng.remaining());
    }

    @Test
    void huntingMonsterForgetsLastKnownPositionWhenItReachesItWithoutSeeingPlayer() {
        GameSession game = wallGame();
        Monster monster = addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 5, false);
        monster.setState(Monster.State.HUNTING);
        monster.setLastKnownPlayerPosition(monster.position());
        setAiRolls(game);

        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.WANDERING, monster.state());
        assertNull(monster.lastKnownPlayerPosition());
        assertEquals(new Position(5, 1), monster.position());
    }

    @Test
    void lowHealthFleeingMonsterEntersFleeingStateAndMovesAway() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.SYNTAX_ERROR_SPRITE, 6, false);
        setHp(monster, 2);
        monster.setState(Monster.State.HUNTING);
        monster.setLastKnownPlayerPosition(game.player().position());
        Position before = monster.position();
        setAiRolls(game);

        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.FLEEING, monster.state());
        assertTrue(monster.position().distanceTo(game.player().position())
                > before.distanceTo(game.player().position()));
    }

    @Test
    void fleeingTraitDoesNotTriggerAboveHealthThreshold() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.SYNTAX_ERROR_SPRITE, 6, false);
        setHp(monster, 3);
        monster.setState(Monster.State.HUNTING);
        monster.setLastKnownPlayerPosition(game.player().position());
        Position before = monster.position();
        setAiRolls(game);

        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.HUNTING, monster.state());
        assertTrue(monster.position().distanceTo(game.player().position())
                < before.distanceTo(game.player().position()));
    }

    @Test
    void fleeingMonsterBelowRecoveryThresholdContinuesFleeing() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.SYNTAX_ERROR_SPRITE, 6, false);
        setHp(monster, 4);
        monster.setState(Monster.State.FLEEING);
        setAiRolls(game);

        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.FLEEING, monster.state());
    }

    @Test
    void fleeingMonsterAtRecoveryBoundaryReturnsToHunting() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.SYNTAX_ERROR_SPRITE, 6, false);
        setHp(monster, 5);
        monster.setState(Monster.State.FLEEING);
        monster.setLastKnownPlayerPosition(game.player().position());
        setAiRolls(game);

        MonsterAi.takeTurn(monster, game);

        assertEquals(Monster.State.HUNTING, monster.state());
    }

    @Test
    void fleeingMonsterKeepsFleeingThroughItsTwelfthTurn() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 6, false);
        setHp(monster, 4);
        monster.setState(Monster.State.FLEEING);
        for (int i = 0; i < MonsterAi.MAX_FLEE_TURNS - 1; i++) {
            monster.countFleeingTurn();
        }
        setAiRolls(game);

        MonsterAi.takeTurn(monster, game);

        assertEquals(MonsterAi.MAX_FLEE_TURNS, monster.turnsFleeing());
        assertEquals(Monster.State.FLEEING, monster.state());
    }

    @Test
    void fleeingMonsterReturnsToHuntingAfterExceedingFleeTurnLimit() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 6, false);
        setHp(monster, 4);
        monster.setState(Monster.State.FLEEING);
        for (int i = 0; i < MonsterAi.MAX_FLEE_TURNS; i++) {
            monster.countFleeingTurn();
        }
        monster.setLastKnownPlayerPosition(game.player().position());
        setAiRolls(game);

        MonsterAi.takeTurn(monster, game);

        assertEquals(0, monster.turnsFleeing());
        assertEquals(Monster.State.HUNTING, monster.state());
    }

    @Test
    void huntingMonsterOpensClosedDoorOnItsPath() {
        GameSession game = closedDoorGame();
        Monster monster = addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 4, false);
        monster.setState(Monster.State.HUNTING);
        monster.setLastKnownPlayerPosition(game.player().position());
        setAiRolls(game);

        MonsterAi.takeTurn(monster, game);

        assertEquals(Terrain.DOOR_OPEN, game.floor().terrainAt(new Position(3, 1)));
        assertEquals(new Position(4, 1), monster.position());
    }

    @Test
    void monsterWithoutDoorTraitCannotOpenClosedDoorOnItsPath() {
        GameSession game = closedDoorGame();
        Monster monster = addMonster(game, MonsterType.MEMORY_LEAK_OOZE, 4, false);
        monster.setState(Monster.State.HUNTING);
        monster.setLastKnownPlayerPosition(game.player().position());
        setAiRolls(game);

        MonsterAi.takeTurn(monster, game);

        assertEquals(Terrain.DOOR_CLOSED, game.floor().terrainAt(new Position(3, 1)));
        assertEquals(new Position(4, 1), monster.position());
    }

    @Test
    void huntingMonsterAttacksAdjacentPlayer() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 2, false);
        monster.setState(Monster.State.HUNTING);
        setAiRolls(game);
        game.setRng(RandomStream.COMBAT, new ScriptedRng(0, 50, 0, 0));
        int hpBefore = game.player().hp();

        MonsterAi.takeTurn(monster, game);

        assertTrue(game.player().hp() < hpBefore);
        assertEquals(new Position(2, 1), monster.position());
    }

    @Test
    void rangedMonsterAttacksVisiblePlayerWithinAttackRange() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.RECURSIVE_BOLTER, 6, false);
        monster.setState(Monster.State.HUNTING);
        setAiRolls(game);
        game.setRng(RandomStream.COMBAT, new ScriptedRng(0, 50, 0, 0));
        int hpBefore = game.player().hp();

        MonsterAi.takeTurn(monster, game);

        assertTrue(game.player().hp() < hpBefore);
        assertEquals(new Position(6, 1), monster.position());
    }

    @Test
    void rangedMonsterMovesTowardVisiblePlayerBeyondAttackRange() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.RECURSIVE_BOLTER, 7, false);
        monster.setState(Monster.State.HUNTING);
        monster.setLastKnownPlayerPosition(game.player().position());
        setAiRolls(game);
        int hpBefore = game.player().hp();

        MonsterAi.takeTurn(monster, game);

        assertEquals(hpBefore, game.player().hp());
        assertEquals(new Position(6, 1), monster.position());
    }

    @Test
    void erraticMonsterMovesRandomlyOnSuccessfulStumbleRoll() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.RACE_CONDITION_WISP, 6, false);
        monster.setState(Monster.State.HUNTING);
        monster.setLastKnownPlayerPosition(game.player().position());
        Position before = monster.position();
        ScriptedRng rng = setAiRolls(game, MonsterAi.ERRATIC_PERCENT - 1, 0);

        MonsterAi.takeTurn(monster, game);

        assertTrue(before.isAdjacentTo(monster.position()));
        assertEquals(0, rng.remaining());
    }

    @Test
    void erraticMonsterHuntsAtStumbleChanceBoundary() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.RACE_CONDITION_WISP, 6, false);
        monster.setState(Monster.State.HUNTING);
        monster.setLastKnownPlayerPosition(game.player().position());
        ScriptedRng rng = setAiRolls(game, MonsterAi.ERRATIC_PERCENT);

        MonsterAi.takeTurn(monster, game);

        assertEquals(new Position(5, 1), monster.position());
        assertEquals(0, rng.remaining());
    }

    @Test
    void regeneratingMonsterHealsOnSuccessfulRegenerationRoll() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.MEMORY_LEAK_OOZE, 10, true);
        setHp(monster, 10);
        ScriptedRng rng = setAiRolls(game, MonsterAi.REGEN_PERCENT - 1);

        MonsterAi.takeTurn(monster, game);

        assertEquals(11, monster.hp());
        assertEquals(0, rng.remaining());
    }

    @Test
    void regeneratingMonsterDoesNotHealAtChanceBoundary() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.MEMORY_LEAK_OOZE, 10, true);
        setHp(monster, 10);
        ScriptedRng rng = setAiRolls(game, MonsterAi.REGEN_PERCENT);

        MonsterAi.takeTurn(monster, game);

        assertEquals(10, monster.hp());
        assertEquals(0, rng.remaining());
    }

    @Test
    void poisonDeathRemovesMonsterFromFloorAndScheduler() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 6, false);
        monster.applyEffect(EffectType.POISONED, 1, monster.hp());
        setAiRolls(game);

        MonsterAi.takeTurn(monster, game);

        assertFalse(monster.isAlive());
        assertFalse(game.monsters().contains(monster));
        assertFalse(game.scheduler().contains(monster));
    }

    @Test
    void fleeingMonsterCountsDownMagicalFear() {
        GameSession game = corridorGame();
        Monster monster = addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 6, false);
        monster.frighten(1);
        setAiRolls(game);

        MonsterAi.takeTurn(monster, game);

        assertEquals(0, monster.fearTurns());
        assertEquals(1, monster.turnsFleeing());
        assertEquals(Monster.State.FLEEING, monster.state());
    }

    @Test
    void corneredFleeingMonsterAttacksAdjacentPlayer() {
        GameSession game = newGame("#########", "#@.######", "#########");
        Monster monster = addMonster(game, MonsterType.OFF_BY_ONE_GOBLIN, 2, false);
        setHp(monster, 4);
        monster.setState(Monster.State.FLEEING);
        setAiRolls(game);
        game.setRng(RandomStream.COMBAT, new ScriptedRng(0, 50, 0, 0));
        int hpBefore = game.player().hp();

        MonsterAi.takeTurn(monster, game);

        assertTrue(game.player().hp() < hpBefore);
        assertEquals(Monster.State.FLEEING, monster.state());
    }

    private GameSession corridorGame() {
        return newGame("###############", "#@...........>#", "###############");
    }

    private GameSession wallGame() {
        return newGame("###############", "#@..#.........#", "###############");
    }

    private GameSession closedDoorGame() {
        return newGame("###############", "#@.+..........#", "###############");
    }

    private GameSession newGame(String... layout) {
        FixedFloorSource floors = new FixedFloorSource().add("Test floor", layout);
        return new GameSession(1L, floors, "Tester");
    }

    private Monster addMonster(GameSession game, MonsterType type, int x, boolean asleep) {
        Monster monster = new Monster(type, new Position(x, 1), asleep);
        game.addMonster(monster);
        return monster;
    }

    private ScriptedRng setAiRolls(GameSession game, int... rolls) {
        ScriptedRng rng = new ScriptedRng(rolls);
        game.setRng(RandomStream.AI, rng);
        return rng;
    }

    private void setHp(Monster monster, int hp) {
        monster.takeDamage(monster.hp() - hp);
    }
}
