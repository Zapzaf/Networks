package io.github.sefiraat.networks.slimefun.network;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The sizes of the Quantum Storage tiers added from NetworksExpansion. The constants are compile-time
 * constants, so reading them does not load the Slimefun item class.
 */
class QuantumTierTest {

    @Test
    @DisplayName("The small tiers hold 64, 256 and 1024 items, below the old first tier (4096)")
    void smallTiers() {
        assertEquals(64L, NetworkQuantumStorage.SIZE_TIER_0);
        assertEquals(256L, NetworkQuantumStorage.SIZE_TIER_9);
        assertEquals(1024L, NetworkQuantumStorage.SIZE_TIER_10);
        assertTrue(NetworkQuantumStorage.SIZE_TIER_10 < 4096L);
    }

    @Test
    @DisplayName("The big tiers each grow past the old (∞) tier, which held Integer.MAX_VALUE")
    void bigTiersGrow() {
        final long[] tiers = {
            Integer.MAX_VALUE,
            NetworkQuantumStorage.SIZE_TIER_11,
            NetworkQuantumStorage.SIZE_TIER_12,
            NetworkQuantumStorage.SIZE_TIER_13,
            NetworkQuantumStorage.SIZE_TIER_14
        };
        for (int i = 1; i < tiers.length; i++) {
            assertTrue(tiers[i] > tiers[i - 1], "tier " + (i + 10));
            assertEquals(0, tiers[i] % Integer.MAX_VALUE, "tier " + (i + 10) + " is a multiple of the old (∞) tier");
        }
    }

    @Test
    @DisplayName("The big tiers match the sizes in their names: 34B, 550B, 8.8T and 141T")
    void namesMatchSizes() {
        assertAbout(34e9, NetworkQuantumStorage.SIZE_TIER_11);
        assertAbout(550e9, NetworkQuantumStorage.SIZE_TIER_12);
        assertAbout(8.8e12, NetworkQuantumStorage.SIZE_TIER_13);
        assertAbout(141e12, NetworkQuantumStorage.SIZE_TIER_14);
    }

    private static void assertAbout(double named, long size) {
        assertTrue(Math.abs(size - named) / named < 0.02, size + " is not about " + named);
    }
}
