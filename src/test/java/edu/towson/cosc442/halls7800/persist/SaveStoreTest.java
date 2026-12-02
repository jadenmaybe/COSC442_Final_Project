package edu.towson.cosc442.halls7800.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.Difficulty;
import edu.towson.cosc442.halls7800.progression.Achievement;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SaveStoreTest {

    @TempDir
    Path directory;

    @Test
    void savingRunAgainReplacesThePreviousRecord() {
        SaveStore store = new SaveStore(directory);
        RunRecord first = new RunRecord(1L, Difficulty.FRESHMAN, "Ada", List.of("W"));
        RunRecord second = new RunRecord(2L, Difficulty.GRADUATE, "Grace", List.of("F", "W"));

        store.saveRun(first);
        store.saveRun(second);

        assertTrue(store.hasSavedRun());
        assertEquals(second, store.loadRun().orElseThrow());
    }

    @Test
    void deletingCurrentRunMakesLoadingEmptyAndIsSafeToRepeat() {
        SaveStore store = new SaveStore(directory);
        store.saveRun(new RunRecord(1L, Difficulty.FRESHMAN, "Ada", List.of("W")));

        store.deleteRun();
        store.deleteRun();

        assertFalse(store.hasSavedRun());
        assertTrue(store.loadRun().isEmpty());
    }

    @Test
    void loadingMalformedRunDataFailsExplicitly() throws IOException {
        SaveStore store = new SaveStore(directory);
        Files.writeString(directory.resolve(SaveStore.CURRENT_RUN), "not a run record");

        assertThrows(IllegalArgumentException.class, () -> store.loadRun());
    }

    @Test
    void recordingSameAchievementTwiceReturnsItOnlyOnce() {
        SaveStore store = new SaveStore(directory);
        Set<Achievement> earned = Set.of(Achievement.REQUIREMENTS_MET);

        assertEquals(earned, store.recordAchievements(earned));
        assertTrue(store.recordAchievements(earned).isEmpty());
        assertEquals(earned, store.loadAchievements());
    }
}
