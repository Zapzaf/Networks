package io.github.sefiraat.networks.slimefun.network.transfer;

import javax.annotation.Nonnull;

/**
 * How an Advanced transfer machine fills or empties the machines it works on.
 * Basic transfer machines always use {@link #FIRST_STOP}.
 */
public enum TransportMode {
    NONE("All Slots", "Push into, or grab from, every slot."),
    NULL_ONLY("Empty Slots Only", "Push only into empty slots. Does not grab."),
    NONNULL_ONLY("Partial Stacks Only", "Push only onto existing stacks; grab from every slot."),
    FIRST_ONLY("First Slot Only", "Use only the first slot."),
    LAST_ONLY("Last Slot Only", "Use only the last slot."),
    FIRST_STOP("First Free Slot", "Use the first slot that is not full (push) or not empty (grab)."),
    LAZY("Only When First Slot Ready", "Push only while the first slot is empty; grab only while it is filled."),
    VOID("Void", "Push or grab the amount; whatever does not fit is deleted."),
    SPECIFIED_QUANTITY("Keep Amount", "Keep exactly the set amount of each item in the machine."),
    P2P("Slot to Slot", "Template N goes only into slot N. Does not grab."),
    P2P_SPECIFIED_QUANTITY("Slot to Slot, Template Amount", "Keep slot N stocked to the size of template N. Does not grab.");

    private final String displayName;
    private final String description;

    TransportMode(@Nonnull String displayName, @Nonnull String description) {
        this.displayName = displayName;
        this.description = description;
    }

    @Nonnull
    public String getDisplayName() {
        return displayName;
    }

    @Nonnull
    public String getDescription() {
        return description;
    }

    @Nonnull
    public TransportMode next() {
        final TransportMode[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    @Nonnull
    public TransportMode previous() {
        final TransportMode[] values = values();
        return values[(ordinal() - 1 + values.length) % values.length];
    }

    @Nonnull
    public static TransportMode parse(@javax.annotation.Nullable String value, @Nonnull TransportMode fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return valueOf(value);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
