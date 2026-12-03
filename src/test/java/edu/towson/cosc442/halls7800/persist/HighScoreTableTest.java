package edu.towson.cosc442.halls7800.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.Difficulty;
import edu.towson.cosc442.halls7800.engine.GamePhase;
import java.util.List;
import org.junit.jupiter.api.Test;

class HighScoreTableTest {

    private static HighScoreTable.Entry entry(String name, int score, int depth, int turns) {
        return new HighScoreTable.Entry(
                score, name, depth, GamePhase.DEAD, Difficulty.UNDERGRADUATE, turns, 1L, "2026-11-09");
    }

    @Test
    void entriesAreKeptHighestFirst() {
        HighScoreTable table = new HighScoreTable();
        table.add(entry("Low", 100, 3, 500));
        int rank = table.add(entry("High", 900, 3, 500));

        assertEquals(1, rank);
        assertEquals("High", table.entries().get(0).name());
    }

    @Test
    void equalScoresAreOrderedByDepthThenTurns() {
        HighScoreTable table = new HighScoreTable();
        table.add(entry("Shallow", 500, 2, 100));
        table.add(entry("Slow", 500, 4, 200));
        table.add(entry("Fast", 500, 4, 100));

        assertEquals(List.of("Fast", "Slow", "Shallow"),
                table.entries().stream().map(HighScoreTable.Entry::name).toList());
    }

    @Test
    void exactTiesKeepTheirInsertionOrder() {
        HighScoreTable table = new HighScoreTable();
        table.add(entry("First", 500, 4, 100));
        table.add(entry("Second", 500, 4, 100));

        assertEquals(List.of("First", "Second"),
                table.entries().stream().map(HighScoreTable.Entry::name).toList());
    }

    @Test
    void tableKeepsOnlyTenHighestEntriesAndReturnsZeroForAnEntryOutsideTheTopTen() {
        HighScoreTable table = new HighScoreTable();
        for (int score = 100; score < 110; score++) {
            table.add(entry("Run " + score, score, 1, 100));
        }

        int rank = table.add(entry("Too low", 99, 1, 100));

        assertEquals(HighScoreTable.CAPACITY, table.entries().size());
        assertEquals(0, rank);
        assertEquals(109, table.entries().get(0).score());
        assertEquals(100, table.entries().get(HighScoreTable.CAPACITY - 1).score());
    }

    @Test
    void qualificationDependsOnWhetherTheTableIsFullAndTheLowestScore() {
        HighScoreTable table = new HighScoreTable();
        assertTrue(table.qualifies(Integer.MIN_VALUE));

        for (int score = 100; score < 110; score++) {
            table.add(entry("Run " + score, score, 1, 100));
        }

        assertTrue(table.qualifies(101));
        assertFalse(table.qualifies(100));
        assertFalse(table.qualifies(99));
    }

    @Test
    void parseSkipsMalformedLinesAndKeepsValidEntriesAroundThem() {
        HighScoreTable.Entry first = entry("First", 200, 3, 200);
        HighScoreTable.Entry second = entry("Second", 100, 2, 300);
        HighScoreTable table = HighScoreTable.parse(first.toLine() + "\nnot a score\n\n" + second.toLine());

        assertEquals(List.of(first, second), table.entries());
    }

    @Test
    void parsedTableSurvivesATextRoundTrip() {
        HighScoreTable.Entry first = entry("Ada", 900, 6, 250);
        HighScoreTable.Entry second = entry("Grace", 700, 4, 300);
        HighScoreTable original = HighScoreTable.parse(first.toLine() + "\n" + second.toLine());

        assertEquals(original.entries(), HighScoreTable.parse(original.toText()).entries());
    }
}
