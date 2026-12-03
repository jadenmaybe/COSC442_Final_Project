package edu.towson.cosc442.halls7800.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.code_intelligence.jazzer.junit.FuzzTest;
import java.nio.charset.StandardCharsets;

class ReplayRunnerFuzzTest {

    @FuzzTest(maxDuration = "5s")
    void arbitraryRunRecordTextIsRejectedOrRoundTrips(byte[] input) {
        String text = new String(input, StandardCharsets.UTF_8);
        RunRecord record;
        try {
            record = RunRecord.parse(text);
        } catch (IllegalArgumentException expectedForMalformedRecords) {
            return;
        }

        assertEquals(record, RunRecord.parse(record.toText()));
    }
}
