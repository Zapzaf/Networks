package io.github.sefiraat.networks.slimefun.network.storage;

/**
 * The sizes of the Cargo Storage Units: how many item types each holds and how many of each type.
 */
public enum StorageUnitTier {
    TIER_1(32, 256),
    TIER_2(32, 1_024),
    TIER_3(32, 4_096),
    TIER_4(32, 32_768),
    TIER_5(32, 262_144),
    TIER_6(32, 2_097_152),
    TIER_7(32, 4_194_304),
    TIER_8(32, 8_388_608),
    TIER_9(32, 16_777_216),
    TIER_10(32, 33_554_432),
    TIER_11(32, 134_217_728),
    TIER_12(35, 1_073_741_824),
    TIER_13(35, Integer.MAX_VALUE);

    /**
     * The most types any tier holds: the size of the display area.
     */
    public static final int MOST_TYPES = 35;

    private final int types;
    private final int maxEach;

    StorageUnitTier(int types, int maxEach) {
        this.types = types;
        this.maxEach = maxEach;
    }

    public int getTypes() {
        return types;
    }

    public int getMaxEach() {
        return maxEach;
    }

    public int getNumber() {
        return ordinal() + 1;
    }
}
