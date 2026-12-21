package io.github.sefiraat.networks.network.stackcaches;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The amount math of Quantum Storage. Since the NetworksExpansion tiers, amounts and limits are longs,
 * while items still come in and go out as int stacks.
 */
class QuantumCacheTest {

    private static final long TIER_14 = Integer.MAX_VALUE * 256L * 256L;

    private static QuantumCache cache(long amount, long limit, boolean voidExcess) {
        return new QuantumCache(null, amount, limit, voidExcess);
    }

    @Test
    @DisplayName("Items that fit are all stored")
    void storesWithinLimit() {
        final QuantumCache cache = cache(10, 100, false);
        assertEquals(0, cache.increaseAmount(64));
        assertEquals(74, cache.getAmount());
    }

    @Test
    @DisplayName("Filling up exactly leaves nothing over")
    void fillsExactly() {
        final QuantumCache cache = cache(36, 100, false);
        assertEquals(0, cache.increaseAmount(64));
        assertEquals(100, cache.getAmount());
    }

    @Test
    @DisplayName("Without void excess, what does not fit is handed back")
    void returnsExcess() {
        final QuantumCache cache = cache(90, 100, false);
        assertEquals(54, cache.increaseAmount(64));
        assertEquals(100, cache.getAmount());
    }

    @Test
    @DisplayName("With void excess, what does not fit is deleted")
    void voidsExcess() {
        final QuantumCache cache = cache(90, 100, true);
        assertEquals(0, cache.increaseAmount(64));
        assertEquals(100, cache.getAmount());
    }

    @Test
    @DisplayName("A full storage hands the whole stack back")
    void fullReturnsEverything() {
        final QuantumCache cache = cache(100, 100, false);
        assertEquals(64, cache.increaseAmount(64));
        assertEquals(100, cache.getAmount());
    }

    @Test
    @DisplayName("Amounts above 2,147,483,647 are kept exactly")
    void storesBeyondIntRange() {
        final QuantumCache cache = cache(Integer.MAX_VALUE, TIER_14, false);
        assertEquals(0, cache.increaseAmount(64));
        assertEquals(Integer.MAX_VALUE + 64L, cache.getAmount());

        cache.setAmount(3_000_000_000L);
        assertEquals(0, cache.increaseAmount(Integer.MAX_VALUE));
        assertEquals(3_000_000_000L + Integer.MAX_VALUE, cache.getAmount());
    }

    @Test
    @DisplayName("The excess of a huge storage near its limit still fits in an int")
    void excessNearHugeLimit() {
        final QuantumCache cache = cache(TIER_14 - 10, TIER_14, false);
        assertEquals(54, cache.increaseAmount(64));
        assertEquals(TIER_14, cache.getAmount());
    }

    @Test
    @DisplayName("Adding never wraps around past Long.MAX_VALUE")
    void neverOverflows() {
        final QuantumCache cache = cache(Long.MAX_VALUE - 5, Long.MAX_VALUE, false);
        assertEquals(59, cache.increaseAmount(64));
        assertEquals(Long.MAX_VALUE, cache.getAmount());
    }

    @Test
    @DisplayName("An old Integer.MAX_VALUE tier still behaves as before")
    void oldInfinityTier() {
        final QuantumCache cache = cache(Integer.MAX_VALUE - 1L, Integer.MAX_VALUE, false);
        assertEquals(63, cache.increaseAmount(64));
        assertEquals(Integer.MAX_VALUE, cache.getAmount());
    }

    @Test
    @DisplayName("Reducing works on long amounts")
    void reducesLongAmount() {
        final QuantumCache cache = cache(5_000_000_000L, TIER_14, false);
        cache.reduceAmount(64);
        assertEquals(4_999_999_936L, cache.getAmount());
    }

    @Test
    @DisplayName("The limit is kept as given")
    void keepsLimit() {
        assertEquals(TIER_14, cache(0, TIER_14, true).getLimit());
    }
}
