package edu.towson.cosc442.halls7800.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.engine.CommandCodec;
import edu.towson.cosc442.halls7800.engine.Difficulty;
import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.engine.MoveCommand;
import edu.towson.cosc442.halls7800.engine.SearchCommand;
import edu.towson.cosc442.halls7800.engine.WaitCommand;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.gen.GameFactory;
import edu.towson.cosc442.halls7800.world.Direction;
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

        assertEquals(original.turn(), restored.turn());
        assertEquals(original.player().position(), restored.player().position());
        assertEquals(original.render(), restored.render());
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

        assertEquals(expected.turn(), prefix.turn());
        assertEquals(expected.depth(), prefix.depth());
        assertEquals(expected.player().position(), prefix.player().position());
        assertEquals(expected.player().hp(), prefix.player().hp());
        assertEquals(expected.render(), prefix.render());
    }

    @Test
    void rejectsUnknownRecordedAction() {
        RunRecord record = new RunRecord(
                2025L, Difficulty.GRADUATE, "Ada", List.of("NOT_A_COMMAND"));

        assertThrows(IllegalArgumentException.class, () -> ReplayRunner.replay(record));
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

    private GameSession newSnareGame() {
        FixedFloorSource floors = new FixedFloorSource()
                .add("Hub", "#######", "#@....#", "#######");
        GameSession game = new GameSession(7L, floors, "Tester");
        game.contents().addTrap(new Position(2, 1), new Trap(Trap.Type.SNARE, true));
        return game;
    }
}
