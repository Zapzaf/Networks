package io.github.sefiraat.networks.slimefun.network.transfer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the menu layout of every transfer machine: a broken layout would put two buttons in one slot,
 * leave a direction without a button, or make the menu the wrong size.
 */
class TransferLayoutsTest {

    private static final String ALLOWED = "BTtnsewudpqro";

    /** Each layout, whether it has the amount and mode buttons, and how many template slots it has. */
    private static final Map<String, Object[]> LAYOUTS = new LinkedHashMap<>();

    static {
        LAYOUTS.put("PUSHER", new Object[]{TransferLayouts.PUSHER, false, 3});
        LAYOUTS.put("MORE_PUSHER", new Object[]{TransferLayouts.MORE_PUSHER, false, 9});
        LAYOUTS.put("BEST_PUSHER", new Object[]{TransferLayouts.BEST_PUSHER, false, 12});
        LAYOUTS.put("GRABBER", new Object[]{TransferLayouts.GRABBER, false, 0});
        LAYOUTS.put("TRANSFER", new Object[]{TransferLayouts.TRANSFER, false, 30});
        LAYOUTS.put("ADV_PUSHER", new Object[]{TransferLayouts.ADV_PUSHER, true, 3});
        LAYOUTS.put("ADV_MORE_PUSHER", new Object[]{TransferLayouts.ADV_MORE_PUSHER, true, 9});
        LAYOUTS.put("ADV_BEST_PUSHER", new Object[]{TransferLayouts.ADV_BEST_PUSHER, true, 12});
        LAYOUTS.put("ADV_GRABBER", new Object[]{TransferLayouts.ADV_GRABBER, true, 0});
        LAYOUTS.put("ADV_TRANSFER", new Object[]{TransferLayouts.ADV_TRANSFER, true, 30});
        LAYOUTS.put("VANILLA_PUSHER", new Object[]{TransferLayouts.VANILLA_PUSHER, false, 3});
        LAYOUTS.put("ADV_VANILLA_GRABBER", new Object[]{TransferLayouts.ADV_VANILLA_GRABBER, true, 0});
        LAYOUTS.put("ADV_VANILLA_PUSHER", new Object[]{TransferLayouts.ADV_VANILLA_PUSHER, true, 6});
    }

    private static TransferMachine.Spec spec(String[] layout, boolean advanced) {
        return new TransferMachine.Spec(layout, true, false, false, advanced, false, 1, 0, 0);
    }

    @Test
    @DisplayName("Every row is 9 slots wide and uses only known symbols")
    void rowsAreValid() {
        LAYOUTS.forEach((name, entry) -> {
            final String[] layout = (String[]) entry[0];
            assertTrue(layout.length >= 1 && layout.length <= 6, name + " has " + layout.length + " rows");
            for (String row : layout) {
                assertEquals(9, row.length(), name + " row '" + row + "'");
                for (char c : row.toCharArray()) {
                    assertTrue(ALLOWED.indexOf(c) >= 0, name + " has unknown symbol '" + c + "'");
                }
            }
        });
    }

    @Test
    @DisplayName("Each of the six directions has exactly one button")
    void oneButtonPerDirection() {
        LAYOUTS.forEach((name, entry) -> {
            final TransferMachine.Spec spec = spec((String[]) entry[0], (Boolean) entry[1]);
            for (char direction : "nsewud".toCharArray()) {
                assertEquals(1, spec.select(direction).length, name + " direction '" + direction + "'");
            }
        });
    }

    @Test
    @DisplayName("Advanced layouts have one minus, amount, plus and mode button; basic ones have none")
    void advancedButtons() {
        LAYOUTS.forEach((name, entry) -> {
            final TransferMachine.Spec spec = spec((String[]) entry[0], (Boolean) entry[1]);
            final int expected = (Boolean) entry[1] ? 1 : 0;
            for (char button : "pqro".toCharArray()) {
                assertEquals(expected, spec.select(button).length, name + " button '" + button + "'");
            }
            if (expected == 0) {
                assertEquals(-1, spec.select1('q'), name);
            }
        });
    }

    @Test
    @DisplayName("Each layout has the expected number of template slots")
    void templateCounts() {
        LAYOUTS.forEach((name, entry) -> {
            final TransferMachine.Spec spec = spec((String[]) entry[0], (Boolean) entry[1]);
            assertEquals((Integer) entry[2], spec.select('t').length, name);
        });
    }

    @Test
    @DisplayName("No slot is used twice, and every slot of the menu is used")
    void slotsCoverMenuOnce() {
        LAYOUTS.forEach((name, entry) -> {
            final TransferMachine.Spec spec = spec((String[]) entry[0], (Boolean) entry[1]);
            final Set<Integer> slots = new HashSet<>();
            int total = 0;
            for (char c : ALLOWED.toCharArray()) {
                for (int slot : spec.select(c)) {
                    assertTrue(slot >= 0 && slot < spec.size(), name + " slot " + slot);
                    slots.add(slot);
                    total++;
                }
            }
            assertEquals(spec.size(), total, name + " uses a slot twice or skips one");
            assertEquals(spec.size(), slots.size(), name);
        });
    }

    @Test
    @DisplayName("Slots are numbered row by row, 9 per row")
    void slotNumbering() {
        final TransferMachine.Spec spec = spec(TransferLayouts.PUSHER, false);
        assertEquals(45, spec.size());
        assertArrayEquals(new int[]{24, 25, 26}, spec.select('t'));
        assertEquals(11, spec.select1('n'));
        assertEquals(29, spec.select1('s'));
        assertEquals(19, spec.select1('w'));
        assertEquals(21, spec.select1('e'));
        assertEquals(14, spec.select1('u'));
        assertEquals(32, spec.select1('d'));
    }

    @Test
    @DisplayName("Basic machines move up to 64 items, advanced ones up to 3456")
    void limits() {
        assertEquals(64, spec(TransferLayouts.PUSHER, false).maxLimit());
        assertEquals(3456, spec(TransferLayouts.ADV_PUSHER, true).maxLimit());
    }
}
