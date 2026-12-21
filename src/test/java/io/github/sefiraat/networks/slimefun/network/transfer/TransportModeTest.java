package io.github.sefiraat.networks.slimefun.network.transfer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class TransportModeTest {

    @Test
    @DisplayName("Clicking next goes through every mode and back to the start")
    void nextVisitsEveryMode() {
        final Set<TransportMode> seen = new HashSet<>();
        TransportMode mode = TransportMode.NONE;
        for (int i = 0; i < TransportMode.values().length; i++) {
            seen.add(mode);
            mode = mode.next();
        }
        assertEquals(TransportMode.values().length, seen.size());
        assertEquals(TransportMode.NONE, mode);
    }

    @Test
    @DisplayName("Previous undoes next, also across the ends")
    void previousUndoesNext() {
        for (TransportMode mode : TransportMode.values()) {
            assertEquals(mode, mode.next().previous());
            assertEquals(mode, mode.previous().next());
        }
        assertEquals(TransportMode.values()[TransportMode.values().length - 1], TransportMode.NONE.previous());
    }

    @Test
    @DisplayName("A saved mode is read back; a missing or unknown one falls back")
    void parse() {
        for (TransportMode mode : TransportMode.values()) {
            assertEquals(mode, TransportMode.parse(mode.name(), TransportMode.NONE));
        }
        assertEquals(TransportMode.FIRST_STOP, TransportMode.parse(null, TransportMode.FIRST_STOP));
        assertEquals(TransportMode.FIRST_STOP, TransportMode.parse("", TransportMode.FIRST_STOP));
        assertEquals(TransportMode.LAZY, TransportMode.parse("not_a_mode", TransportMode.LAZY));
    }

    @Test
    @DisplayName("Every mode has a name and a description for its button")
    void hasTexts() {
        for (TransportMode mode : TransportMode.values()) {
            assertFalse(mode.getDisplayName().isBlank(), mode.name());
            assertFalse(mode.getDescription().isBlank(), mode.name());
        }
    }
}
