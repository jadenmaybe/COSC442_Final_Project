package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.entity.Companion;
import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Food;
import edu.towson.cosc442.halls7800.item.Gold;
import edu.towson.cosc442.halls7800.item.Item;
import edu.towson.cosc442.halls7800.item.Weapon;
import edu.towson.cosc442.halls7800.progression.Perk;
import edu.towson.cosc442.halls7800.quest.Shop;
import edu.towson.cosc442.halls7800.util.RandomStream;
import edu.towson.cosc442.halls7800.world.Direction;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Terrain;
import edu.towson.cosc442.halls7800.world.Trap;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GameSessionTest {

    private GameSession game;

    @BeforeEach
    void setUp() {
        game = newGame("Tester", Difficulty.UNDERGRADUATE);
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
    void recentMessagesReturnsAnImmutableSnapshot() {
        game.message("A message.");

        List<MessageLog.Entry> recent = game.recentMessages(1);

        assertEquals("A message.", recent.get(0).text());
        assertThrows(UnsupportedOperationException.class, recent::clear);
        game.message("Another message.");
        assertEquals(1, recent.size());
        assertEquals("Another message.", game.recentMessages(1).get(0).text());
    }

    @Test
    void statsReturnsAnImmutableSnapshot() {
        game.recordGoldCollected(5);
        RunStats.Snapshot stats = game.stats();

        game.recordGoldCollected(3);

        assertEquals(5, stats.goldCollected());
        assertEquals(8, game.stats().goldCollected());
        assertThrows(UnsupportedOperationException.class, () -> stats.killsByType().clear());
    }

    @Test
    void recordsCommandConsumedBySnareStun() {
        game.contents().addTrap(new Position(2, 1), new Trap(Trap.Type.SNARE, true));

        game.submit(new MoveCommand(Direction.EAST));
        assertTrue(game.player().effects().has(EffectType.STUNNED));
        game.submit(new WaitCommand());

        assertEquals(2, game.turn());
        assertEquals(new Position(2, 1), game.player().position());
        assertEquals(List.of("M:EAST", "W"), game.recording());
    }

    @Test
    void changingFloorsPreservesPreviouslyVisitedFloorContents() {
        game.changeFloor(1);
        Position itemPosition = new Position(3, 1);
        Item item = new Gold(5);
        game.placeItem(itemPosition, item);
        var visitedFloor = game.floor();

        game.changeFloor(0);
        game.changeFloor(1);

        assertSame(visitedFloor, game.floor());
        assertEquals(1, game.depth());
        assertTrue(game.itemsAt(itemPosition).contains(item));
    }

    @Test
    void changingToAnUnavailableFloorIsRejectedWithoutChangingDepth() {
        assertThrows(IllegalArgumentException.class, () -> game.changeFloor(-1));
        assertThrows(IllegalArgumentException.class, () -> game.changeFloor(game.deepestDepth() + 1));
        assertEquals(0, game.depth());
    }

    @Test
    void addingMonsterRejectsOccupiedAndImpassablePositions() {
        Monster onPlayer = new Monster(MonsterType.OFF_BY_ONE_GOBLIN, game.player().position(), false);
        Monster inWall = new Monster(MonsterType.OFF_BY_ONE_GOBLIN, new Position(0, 0), false);

        assertThrows(IllegalArgumentException.class, () -> game.addMonster(onPlayer));
        assertThrows(IllegalArgumentException.class, () -> game.addMonster(inWall));
    }

    @Test
    void killingMonsterRemovesItFromFloorAndScheduler() {
        Monster monster = new Monster(MonsterType.OFF_BY_ONE_GOBLIN, new Position(4, 1), false);
        game.addMonster(monster);
        monster.takeDamage(monster.hp());

        game.killMonster(monster, null);

        assertFalse(game.monsters().contains(monster));
        assertFalse(game.isActorScheduled(monster));
    }

    @Test
    void rejectedMoveDoesNotAdvanceTurn() {
        var result = game.submit(new MoveCommand(Direction.NORTH));

        assertFalse(result.performed());
        assertEquals(0, game.turn());
        assertEquals(new Position(1, 1), game.player().position());
    }

    @Test
    void movingOverGoldCollectsItAndPublishesPickupEvent() {
        Position goldPosition = new Position(2, 1);
        List<GameEvent> events = new ArrayList<>();
        game.events().subscribe(events::add);
        game.placeItem(goldPosition, new Gold(7));

        game.submit(new MoveCommand(Direction.EAST));

        assertEquals(7, game.player().gold());
        assertEquals(7, game.stats().goldCollected());
        assertTrue(game.itemsAt(goldPosition).isEmpty());
        assertTrue(events.stream().anyMatch(event -> event.type() == GameEvent.Type.GOLD_PICKED_UP));
    }

    @Test
    void companionCanBeRecruitedOnlyOnceAndKnockoutSendsItResting() {
        assertTrue(game.recruitCompanion());
        assertFalse(game.recruitCompanion());
        assertNotNull(game.companion());

        game.companionKnockedOut();

        assertNull(game.companion());
        assertTrue(game.isCompanionResting());
    }

    @Test
    void shifuEasterEggIsCaseInsensitiveAndWorksOnUndergraduateAndGraduate() {
        for (Difficulty difficulty : List.of(Difficulty.UNDERGRADUATE, Difficulty.GRADUATE)) {
            GameSession shifu = newGame("sHiFu", difficulty);
            Weapon staff = shifu.player().weapon();

            assertEquals(Weapon.Kind.SPEAR, staff.kind());
            assertEquals(1, staff.upgrade());
            assertEquals("+1 staff", staff.name(shifu.identification()));
            assertEquals(4, staff.profile(shifu.player().accuracy()).minDamage());
            assertEquals(9, staff.profile(shifu.player().accuracy()).maxDamage());

            assertTrue(shifu.recruitCompanion());
            assertEquals("Tigress", shifu.companion().name());
            assertEquals(35, shifu.companion().maxHp());
            assertEquals(5, shifu.companion().meleeAttack().minDamage());
            assertEquals(8, shifu.companion().meleeAttack().maxDamage());
            assertEquals("Tigress", shifu.companion().subject());
            assertEquals("Tigress", shifu.companion().object());
        }
    }

    @Test
    void nonShifuKeepsTheDefaultWeaponAndCompanion() {
        GameSession other = newGame("Shifu2", Difficulty.UNDERGRADUATE);
        Weapon weapon = other.player().weapon();

        assertEquals(Weapon.Kind.DAGGER, weapon.kind());
        assertEquals(0, weapon.upgrade());
        assertEquals("+0 dagger", weapon.name(other.identification()));
        assertTrue(other.recruitCompanion());
        assertEquals(Companion.NAME, other.companion().name());
        assertEquals(Companion.BASE_HP, other.companion().maxHp());
        assertEquals(Companion.BASE_MIN_DAMAGE, other.companion().meleeAttack().minDamage());
        assertEquals(Companion.BASE_MAX_DAMAGE, other.companion().meleeAttack().maxDamage());
    }

    @Test
    void tigressKeepsHerNameAndStatsAfterRestingAndRejoining() {
        GameSession shifu = newGame("SHIFU", Difficulty.UNDERGRADUATE);
        assertTrue(shifu.recruitCompanion());
        shifu.companionKnockedOut();

        shifu.changeFloor(1);
        shifu.changeFloor(0);

        assertEquals("Tigress", shifu.companion().name());
        assertEquals(35, shifu.companion().maxHp());
        assertEquals(5, shifu.companion().meleeAttack().minDamage());
        assertEquals(8, shifu.companion().meleeAttack().maxDamage());
        assertFalse(shifu.isCompanionResting());
    }

    @Test
    void shopPurchasesAndSalesAreRecordedWithoutAdvancingTurns() {
        Item item = game.shop().stock().get(0);
        game.player().addGold(Shop.buyPrice(item));
        Item ration = new Food(Food.Kind.TRAIL_RATION, 1);
        assertTrue(game.player().inventory().add(ration));
        int rationSlot = game.player().inventory().indexOf(ration);
        game.openShop();

        game.sell(rationSlot);
        game.buy(0);
        game.closeShop();

        assertEquals(0, game.turn());
        assertEquals(List.of("SELL:" + rationSlot, "BUY:0", "SHOP:CLOSE"), game.recording());
    }

    @Test
    void perkChoiceIsRecordedWithoutAdvancingTurns() {
        game.player().gainExperience(20, game.rng(RandomStream.EFFECTS));
        Perk chosen = game.player().perkChoices().get(0);

        assertTrue(game.choosePerk(chosen));

        assertTrue(game.player().hasPerk(chosen));
        assertEquals(List.of("PERK:" + chosen.name()), game.recording());
        assertEquals(0, game.turn());
    }

    @Test
    void endingRunPublishesGameOverAndRejectsLaterCommands() {
        List<GameEvent> events = new ArrayList<>();
        game.events().subscribe(events::add);

        game.endGame(GamePhase.VICTORY, "Victory!");
        var result = game.submit(new WaitCommand());

        assertEquals(GamePhase.VICTORY, game.phase());
        assertFalse(result.performed());
        assertEquals(0, game.turn());
        assertTrue(events.stream().anyMatch(event -> event.type() == GameEvent.Type.GAME_OVER));
    }

    private GameSession newGame(String name, Difficulty difficulty) {
        FixedFloorSource source = new FixedFloorSource()
                .add("Hub",
                        "#######",
                        "#@.+.>#",
                        "#######")
                .add("Below",
                        "#####",
                        "#<..#",
                        "#####");
        return new GameSession(1L, source, name, difficulty);
    }
}
