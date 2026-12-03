package edu.towson.cosc442.halls7800.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.engine.CommandCodec;
import edu.towson.cosc442.halls7800.engine.Difficulty;
import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.engine.MoveCommand;
import edu.towson.cosc442.halls7800.engine.SearchCommand;
import edu.towson.cosc442.halls7800.engine.WaitCommand;
import edu.towson.cosc442.halls7800.entity.Npc;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.gen.GameFactory;
import edu.towson.cosc442.halls7800.item.Item;
import edu.towson.cosc442.halls7800.world.Direction;
import edu.towson.cosc442.halls7800.world.Pathfinder;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Trap;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReplayRunnerTest {

    @Test
    void savedRecordReplaysToTheSameState() {
        GameSession original = GameFactory.newGame(2024L, "Ada", Difficulty.GRADUATE);
        for (int i = 0; i < 5; i++) {
            original.submit(new MoveCommand(Direction.EAST));
            original.submit(new SearchCommand());
            original.submit(new WaitCommand());
        }

        RunRecord saved = RunRecord.parse(RunRecord.of(original).toText());
        GameSession restored = ReplayRunner.replay(saved);

        assertEquivalentState(original, restored);
    }

    @Test
    void replaysOnlyTheRequestedActionPrefix() {
        long seed = 2025L;
        Difficulty difficulty = Difficulty.GRADUATE;
        List<String> actions = List.of(
                new WaitCommand().encode(),
                new SearchCommand().encode(),
                new WaitCommand().encode());
        RunRecord record = new RunRecord(seed, difficulty, "Ada", actions);

        GameSession expected = GameFactory.newGame(seed, "Ada", difficulty);
        expected.submit(new WaitCommand());
        expected.submit(new SearchCommand());
        GameSession prefix = ReplayRunner.replay(record, 2);

        assertEquivalentState(expected, prefix);
    }

    @Test
    void emptyRecordReplaysTheInitialGameState() {
        RunRecord record = new RunRecord(2025L, Difficulty.GRADUATE, "Ada", List.of());
        GameSession initial = GameFactory.newGame(record.seed(), record.playerName(), record.difficulty());

        assertEquivalentState(initial, ReplayRunner.replay(record));
    }

    @Test
    void zeroAndNegativePrefixesReplayNoActions() {
        RunRecord record = new RunRecord(
                2025L, Difficulty.GRADUATE, "Ada", List.of(new WaitCommand().encode()));
        GameSession initial = GameFactory.newGame(record.seed(), record.playerName(), record.difficulty());

        assertEquivalentState(initial, ReplayRunner.replay(record, 0));
        assertEquivalentState(initial, ReplayRunner.replay(record, -1));
    }

    @Test
    void prefixLongerThanRecordReplaysTheWholeRecord() {
        RunRecord record = new RunRecord(
                2025L, Difficulty.GRADUATE, "Ada",
                List.of(new WaitCommand().encode(), new SearchCommand().encode()));

        assertEquivalentState(ReplayRunner.replay(record),
                ReplayRunner.replay(record, record.actions().size() + 1));
    }

    @Test
    void rejectsUnknownRecordedAction() {
        RunRecord record = new RunRecord(
                2025L, Difficulty.GRADUATE, "Ada",
                List.of(new WaitCommand().encode(), "NOT_A_COMMAND"));

        assertThrows(IllegalArgumentException.class, () -> ReplayRunner.replay(record));
    }

    @Test
    void replaysShopMenuActionsAfterTheRecordedInteraction() {
        GameSession original = GameFactory.newGame(2026L, "Ada", Difficulty.GRADUATE);
        openShop(original);
        int goldBeforeSale = original.player().gold();
        original.sell(2);
        original.closeShop();

        assertTrue(original.player().gold() > goldBeforeSale);
        assertTrue(original.recording().contains("SELL:2"));
        assertTrue(original.recording().contains("SHOP:CLOSE"));

        RunRecord saved = RunRecord.parse(RunRecord.of(original).toText());
        GameSession restored = ReplayRunner.replay(saved);

        assertEquivalentState(original, restored);
        assertEquals(itemSummaries(original, original.shop().stock()),
                itemSummaries(restored, restored.shop().stock()));
        assertFalse(restored.isShopOpen());
    }

    @Test
    void replaysCommandConsumedBySnareStunFromSerializedRun() {
        GameSession original = newSnareGame();
        original.submit(new MoveCommand(Direction.EAST));
        original.submit(new WaitCommand());
        original.submit(new WaitCommand());

        RunRecord saved = RunRecord.parse(RunRecord.of(original).toText());
        GameSession restored = newSnareGame();
        saved.actions().forEach(action -> CommandCodec.apply(restored, action));

        assertEquals(original.turn(), restored.turn());
        assertEquals(original.depth(), restored.depth());
        assertEquals(original.player().position(), restored.player().position());
        assertEquals(original.player().hp(), restored.player().hp());
        assertEquals(original.player().effects().has(EffectType.STUNNED),
                restored.player().effects().has(EffectType.STUNNED));
        assertFalse(restored.player().effects().has(EffectType.STUNNED));
    }

    private static void openShop(GameSession game) {
        Npc shopkeeper = game.contents().npcs().stream()
                .filter(npc -> npc.role() == Npc.Role.TINKERER)
                .findFirst()
                .orElseThrow();
        Position start = game.player().position();
        Position approach = null;
        List<Position> path = List.of();
        for (Direction direction : Direction.values()) {
            Position candidate = shopkeeper.position().step(direction);
            if (!game.floor().isPassable(candidate) || game.isOccupied(candidate)) {
                continue;
            }
            List<Position> candidatePath = Pathfinder.findPath(
                    game.floor(), start, candidate, true, game::isOccupied);
            if (start.equals(candidate) || !candidatePath.isEmpty()) {
                approach = candidate;
                path = candidatePath;
                break;
            }
        }

        assertNotNull(approach, "the Atrium shopkeeper should be reachable");
        for (Position step : path) {
            Direction direction = Direction.toward(game.player().position(), step).orElseThrow();
            assertTrue(game.submit(new MoveCommand(direction)).performed());
            if (!game.player().position().equals(step)) {
                assertTrue(game.submit(new MoveCommand(direction)).performed());
            }
            assertEquals(step, game.player().position());
        }
        assertEquals(approach, game.player().position());
        Direction talkDirection = Direction.toward(approach, shopkeeper.position()).orElseThrow();
        assertTrue(game.submit(new MoveCommand(talkDirection)).performed());
        assertTrue(game.isShopOpen(), "shopkeeper=" + shopkeeper.position()
                + ", player=" + game.player().position() + ", recording=" + game.recording());
    }

    private static void assertEquivalentState(GameSession expected, GameSession actual) {
        assertEquals(expected.seed(), actual.seed());
        assertEquals(expected.difficulty(), actual.difficulty());
        assertEquals(expected.phase(), actual.phase());
        assertEquals(expected.turn(), actual.turn());
        assertEquals(expected.depth(), actual.depth());
        assertEquals(expected.player().position(), actual.player().position());
        assertEquals(expected.player().hp(), actual.player().hp());
        assertEquals(expected.player().maxHp(), actual.player().maxHp());
        assertEquals(expected.player().gold(), actual.player().gold());
        assertEquals(inventorySummary(expected), inventorySummary(actual));
        for (EffectType effect : EffectType.values()) {
            assertEquals(expected.player().effects().has(effect), actual.player().effects().has(effect));
            assertEquals(expected.player().effects().remaining(effect), actual.player().effects().remaining(effect));
            assertEquals(expected.player().effects().magnitude(effect), actual.player().effects().magnitude(effect));
        }
        assertEquals(expected.recording(), actual.recording());
        assertEquals(expected.render(), actual.render());
    }

    private static List<String> inventorySummary(GameSession game) {
        return itemSummaries(game, game.player().inventory().items());
    }

    private static List<String> itemSummaries(GameSession game, List<Item> items) {
        return items.stream()
                .map(item -> item.name(game.identification()) + ":" + item.quantity())
                .toList();
    }

    private GameSession newSnareGame() {
        FixedFloorSource floors = new FixedFloorSource()
                .add("Hub", "#######", "#@....#", "#######");
        GameSession game = new GameSession(7L, floors, "Tester");
        game.contents().addTrap(new Position(2, 1), new Trap(Trap.Type.SNARE, true));
        return game;
    }
}
