package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.world.Direction;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Terrain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GameSessionTest {

    private GameSession game;

    @BeforeEach
    void setUp() {
        FixedFloorSource source = new FixedFloorSource()
                .add("Hub",
                        "#######",
                        "#@.+.>#",
                        "#######")
                .add("Below",
                        "#####",
                        "#<..#",
                        "#####");
        game = new GameSession(1L, source, "Tester");
    }

    @Test
    void movingIntoOpenFloorTakesATurn() {
        CommandResult result = game.submit(new MoveCommand(Direction.EAST));

        assertTrue(result.performed());
        assertEquals(new Position(2, 1), game.player().position());
        assertEquals(1, game.turn());
    }

    @Test
    void walkingIntoAClosedDoorOpensIt() {
        game.submit(new MoveCommand(Direction.EAST));
        game.submit(new MoveCommand(Direction.EAST));

        assertEquals(Terrain.DOOR_OPEN, game.floor().terrainAt(new Position(3, 1)));
        assertEquals(new Position(2, 1), game.player().position());
    }

    @Test
    void testAchievements() {

    }

    @Test
    void testAddMonster() {

    }

    @Test
    void testBuy() {

    }

    @Test
    void testChangeFloor() {

    }

    @Test
    void testChoosePerk() {

    }

    @Test
    void testCloseShop() {

    }

    @Test
    void testCompanion() {

    }

    @Test
    void testCompanionKnockedOut() {

    }

    @Test
    void testContents() {

    }

    @Test
    void testCurrentFloor() {

    }

    @Test
    void testDeepestDepth() {

    }

    @Test
    void testDeepestReached() {

    }

    @Test
    void testDepth() {

    }

    @Test
    void testDescribe() {

    }

    @Test
    void testDifficulty() {

    }

    @Test
    void testEndGame() {

    }

    @Test
    void testEvents() {

    }

    @Test
    void testFloor() {

    }

    @Test
    void testIdentification() {

    }

    @Test
    void testIsCompanionResting() {

    }

    @Test
    void testIsOccupied() {

    }

    @Test
    void testIsShopOpen() {

    }

    @Test
    void testIsTutorial() {

    }

    @Test
    void testItemGenerator() {

    }

    @Test
    void testItemsAt() {

    }

    @Test
    void testKillMonster() {

    }

    @Test
    void testLivingBoss() {

    }

    @Test
    void testMessage() {

    }

    @Test
    void testMessageIfVisible() {

    }

    @Test
    void testMessages() {

    }

    @Test
    void testMonsterAt() {

    }

    @Test
    void testMonsters() {

    }

    @Test
    void testMoveCreature() {

    }

    @Test
    void testNpcAt() {

    }

    @Test
    void testOpenShop() {

    }

    @Test
    void testPhase() {

    }

    @Test
    void testPlaceItem() {

    }

    @Test
    void testPlayer() {

    }

    @Test
    void testPlayerKilled() {

    }

    @Test
    void testPublish() {

    }

    @Test
    void testQuests() {

    }

    @Test
    void testRecording() {

    }

    @Test
    void testRecruitCompanion() {

    }

    @Test
    void testRefreshVisibility() {

    }

    @Test
    void testRender() {

    }

    @Test
    void testReportEffects() {

    }

    @Test
    void testRng() {

    }

    @Test
    void testScheduler() {

    }

    @Test
    void testSeed() {

    }

    @Test
    void testSell() {

    }

    @Test
    void testSetRng() {

    }

    @Test
    void testSetSightRadius() {

    }

    @Test
    void testShop() {

    }

    @Test
    void testSightRadius() {

    }

    @Test
    void testSignal() {

    }

    @Test
    void testStats() {

    }

    @Test
    void testSubmit() {

    }

    @Test
    void testTurn() {

    }

    @Test
    void testVisitedDepths() {

    }

    @Test
    void testVisitedFloor() {

    }
}
