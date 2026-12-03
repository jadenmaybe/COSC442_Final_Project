package edu.towson.cosc442.halls7800.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.code_intelligence.jazzer.junit.FuzzTest;
import edu.towson.cosc442.halls7800.engine.Difficulty;
import edu.towson.cosc442.halls7800.engine.GamePhase;
import java.nio.charset.StandardCharsets;
import java.util.List;

class HighScoreTableFuzzTest {

    @FuzzTest(maxDuration = "5s")
    void arbitraryScoreTableTextPreservesParserInvariants(byte[] input) {
        String text = new String(input, StandardCharsets.UTF_8);
        HighScoreTable table = HighScoreTable.parse(text);
        List<HighScoreTable.Entry> entries = table.entries();

        assertTrue(entries.size() <= HighScoreTable.CAPACITY);
        assertEntriesAreOrdered(entries);
        assertEquals(entries, HighScoreTable.parse(table.toText()).entries());
    }

    @FuzzTest(maxDuration = "5s")
    void arbitraryEntryLineIsRejectedOrCanBeSerializedAgain(byte[] input) {
        String line = new String(input, StandardCharsets.UTF_8);
        HighScoreTable.Entry parsed;
        try {
            parsed = HighScoreTable.Entry.fromLine(line);
        } catch (IllegalArgumentException expectedForMalformedLines) {
            return;
        }

        HighScoreTable.Entry restored = HighScoreTable.Entry.fromLine(parsed.toLine());
        assertEquals(parsed.score(), restored.score());
        assertEquals(parsed.name().replace('\n', ' '), restored.name());
        assertEquals(parsed.depth(), restored.depth());
        assertEquals(parsed.outcome(), restored.outcome());
        assertEquals(parsed.difficulty(), restored.difficulty());
        assertEquals(parsed.turns(), restored.turns());
        assertEquals(parsed.seed(), restored.seed());
        assertEquals(parsed.date().replace('\n', ' '), restored.date());
    }

    private static void assertEntriesAreOrdered(List<HighScoreTable.Entry> entries) {
        for (int i = 1; i < entries.size(); i++) {
            HighScoreTable.Entry previous = entries.get(i - 1);
            HighScoreTable.Entry current = entries.get(i);

            assertTrue(previous.score() >= current.score());
            if (previous.score() == current.score()) {
                assertTrue(previous.depth() >= current.depth());
                if (previous.depth() == current.depth()) {
                    assertTrue(previous.turns() <= current.turns());
                }
            }
        }
    }
}
