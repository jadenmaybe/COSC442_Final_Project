package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.code_intelligence.jazzer.junit.FuzzTest;
import java.nio.charset.StandardCharsets;

class CommandCodecFuzzTest {

    @FuzzTest(maxDuration = "5s")
    void arbitraryTokensAreRejectedOrDecodeToStableCommands(byte[] input) {
        String token = new String(input, StandardCharsets.UTF_8);
        Command command;
        try {
            command = CommandCodec.decode(token);
        } catch (IllegalArgumentException expectedForMalformedTokens) {
            return;
        }

        if (command == null) {
            return;
        }
        String canonicalToken = command.encode();
        Command decodedAgain = CommandCodec.decode(canonicalToken);

        assertNotNull(decodedAgain);
        assertEquals(canonicalToken, decodedAgain.encode());
    }
}
