package io.github.sefiraat.networks.slimefun.network.storage;

import io.github.sefiraat.networks.network.stackcaches.ItemStackCache;
import io.github.sefiraat.networks.utils.StackUtils;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import me.mrCookieSlime.CSCoreLibPlugin.Configuration.Config;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Base64;
import java.util.BitSet;
import java.util.List;

/**
 * What a Cargo Storage Unit holds: up to a number of item types, each with an amount.
 * <p>
 * It lives in Slimefun's own block data (no separate database): one key per type for the item and one for the
 * amount. Changes are kept in memory and written to the block data by {@link #flush()}, which the unit calls
 * every Slimefun tick and the plugin calls when it shuts down. Every method is synchronized, as the network
 * reaches it from async tickers too.
 */
public class StorageUnitData {

    static final String KEY_ITEM = "su_i";
    static final String KEY_AMOUNT = "su_a";
    static final String KEY_LOCKED = "su_lock";
    static final String KEY_VOID = "su_void";

    @Nullable
    private final Location location;
    private final int maxEach;
    private int types;
    private ItemStackCache[] samples;
    private int[] amounts;
    private boolean locked;
    private boolean voidExcess;

    private final BitSet dirtyItems = new BitSet();
    private final BitSet dirtyAmounts = new BitSet();
    private boolean dirtyFlags;

    public StorageUnitData(@Nullable Location location, @Nonnull StorageUnitTier tier) {
        this.location = location;
        this.maxEach = tier.getMaxEach();
        this.types = tier.getTypes();
        this.samples = new ItemStackCache[types];
        this.amounts = new int[types];
    }

    // region Encoding

    @Nonnull
    static String encode(@Nonnull ItemStack itemStack) {
        return Base64.getEncoder().encodeToString(itemStack.serializeAsBytes());
    }

    @Nullable
    static ItemStack decode(@Nullable String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        try {
            return ItemStack.deserializeBytes(Base64.getDecoder().decode(text));
        } catch (RuntimeException e) {
            return null;
        }
    }

    // endregion

    // region Loading and saving

    /**
     * Reads a unit's contents from its block data.
     */
    @Nonnull
    public static StorageUnitData load(@Nonnull Location location, @Nonnull StorageUnitTier tier) {
        final StorageUnitData data = new StorageUnitData(location, tier);
        final Config config = BlockStorage.getLocationInfo(location);
        for (int i = 0; i < StorageUnitTier.MOST_TYPES; i++) {
            final ItemStack item = decode(config.getString(KEY_ITEM + i));
            if (item == null) {
                continue;
            }
            data.ensureSize(i + 1);
            item.setAmount(1);
            data.samples[i] = new ItemStackCache(item);
            data.amounts[i] = parse(config.getString(KEY_AMOUNT + i));
        }
        data.locked = "true".equals(config.getString(KEY_LOCKED));
        data.voidExcess = "true".equals(config.getString(KEY_VOID));
        return data;
    }

    private static int parse(@Nullable String text) {
        if (text == null) {
            return 0;
        }
        try {
            return Math.max(0, Integer.parseInt(text));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void ensureSize(int size) {
        if (size > samples.length) {
            final ItemStackCache[] grownSamples = new ItemStackCache[size];
            final int[] grownAmounts = new int[size];
            System.arraycopy(samples, 0, grownSamples, 0, samples.length);
            System.arraycopy(amounts, 0, grownAmounts, 0, amounts.length);
            samples = grownSamples;
            amounts = grownAmounts;
            types = Math.max(types, size);
        }
    }

    public synchronized boolean isDirty() {
        return dirtyFlags || !dirtyItems.isEmpty() || !dirtyAmounts.isEmpty();
    }

    /**
     * Writes the changes into the block data. Call it on the main thread.
     */
    public synchronized void flush() {
        if (location == null || !isDirty() || !BlockStorage.hasBlockInfo(location)) {
            return;
        }
        for (int i = dirtyItems.nextSetBit(0); i >= 0; i = dirtyItems.nextSetBit(i + 1)) {
            BlockStorage.addBlockInfo(location, KEY_ITEM + i, samples[i] == null ? null : encode(samples[i].getItemStack()));
        }
        for (int i = dirtyAmounts.nextSetBit(0); i >= 0; i = dirtyAmounts.nextSetBit(i + 1)) {
            BlockStorage.addBlockInfo(location, KEY_AMOUNT + i, samples[i] == null ? null : String.valueOf(amounts[i]));
        }
        if (dirtyFlags) {
            BlockStorage.addBlockInfo(location, KEY_LOCKED, locked ? "true" : null);
            BlockStorage.addBlockInfo(location, KEY_VOID, voidExcess ? "true" : null);
        }
        dirtyItems.clear();
        dirtyAmounts.clear();
        dirtyFlags = false;
    }

    /**
     * Marks everything as changed, so the next {@link #flush()} writes all of it (after a placed unit
     * takes over the contents of its item).
     */
    synchronized void markAllDirty() {
        dirtyItems.set(0, samples.length);
        dirtyAmounts.set(0, samples.length);
        dirtyFlags = true;
    }

    /**
     * The contents as one line of text, kept on the item when the unit is broken.
     * Format: flags, then one {@code index:amount:item} entry per line.
     */
    @Nonnull
    public synchronized String toText() {
        final StringBuilder builder = new StringBuilder();
        builder.append(locked ? 'L' : '-').append(voidExcess ? 'V' : '-');
        for (int i = 0; i < samples.length; i++) {
            if (samples[i] != null) {
                builder.append('\n').append(i).append(':').append(amounts[i]).append(':').append(encode(samples[i].getItemStack()));
            }
        }
        return builder.toString();
    }

    /**
     * Takes over contents written by {@link #toText()}.
     */
    public synchronized void loadText(@Nonnull String text) {
        final String[] lines = text.split("\n");
        if (lines.length == 0) {
            return;
        }
        locked = lines[0].indexOf('L') >= 0;
        voidExcess = lines[0].indexOf('V') >= 0;
        for (int line = 1; line < lines.length; line++) {
            final String[] parts = lines[line].split(":", 3);
            if (parts.length != 3) {
                continue;
            }
            final int index;
            try {
                index = Integer.parseInt(parts[0]);
            } catch (NumberFormatException e) {
                continue;
            }
            final ItemStack item = decode(parts[2]);
            if (index < 0 || index >= StorageUnitTier.MOST_TYPES || item == null) {
                continue;
            }
            ensureSize(index + 1);
            item.setAmount(1);
            samples[index] = new ItemStackCache(item);
            amounts[index] = Math.min(parse(parts[1]), maxEach);
        }
        markAllDirty();
    }

    // endregion

    // region Contents

    /**
     * Items that cannot go into a unit: other storage that holds items, so storage never nests.
     */
    public static boolean isBlacklisted(@Nonnull ItemStack itemStack) {
        final Material type = itemStack.getType();
        if (type.isAir() || Tag.SHULKER_BOXES.isTagged(type) || type == Material.BUNDLE || Tag.ITEMS_BUNDLES.isTagged(type)) {
            return true;
        }
        final SlimefunItem item = SlimefunItem.getByItem(itemStack);
        return item instanceof CargoStorageUnit || item instanceof ItemMover
            || item instanceof io.github.sefiraat.networks.slimefun.network.NetworkQuantumStorage;
    }

    private int find(@Nonnull ItemStack itemStack) {
        for (int i = 0; i < samples.length; i++) {
            if (samples[i] != null && StackUtils.itemsMatch(samples[i], itemStack, true)) {
                return i;
            }
        }
        return -1;
    }

    private int firstFree() {
        for (int i = 0; i < samples.length; i++) {
            if (samples[i] == null) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Puts in as many as fit, taking them off the given stack.
     *
     * @param allowNewType whether an item type not yet held may take a free type slot
     * @return how many were taken off the stack (with void excess on, the overflow too)
     */
    public synchronized int deposit(@Nullable ItemStack itemStack, boolean allowNewType) {
        if (itemStack == null || itemStack.getAmount() <= 0) {
            return 0;
        }
        final int taken = (int) depositAmount(itemStack, itemStack.getAmount(), allowNewType);
        itemStack.setAmount(itemStack.getAmount() - taken);
        return taken;
    }

    /**
     * Puts in up to {@code amount} of the given item.
     *
     * @return how many were accepted (with void excess on, the overflow counts as accepted)
     */
    public synchronized long depositAmount(@Nonnull ItemStack like, long amount, boolean allowNewType) {
        if (amount <= 0 || isBlacklisted(like)) {
            return 0;
        }
        int index = find(like);
        if (index < 0) {
            if (!allowNewType) {
                return 0;
            }
            index = firstFree();
            if (index < 0) {
                return 0;
            }
            final ItemStack sample = like.clone();
            sample.setAmount(1);
            samples[index] = new ItemStackCache(sample);
            amounts[index] = 0;
            dirtyItems.set(index);
        }
        final long room = (long) maxEach - amounts[index];
        final long added = Math.min(room, amount);
        if (added > 0) {
            amounts[index] += (int) added;
            dirtyAmounts.set(index);
        }
        return voidExcess ? amount : added;
    }

    /**
     * Takes up to {@code amount} of the given item out.
     *
     * @return the items taken, or null if none
     */
    @Nullable
    public synchronized ItemStack withdraw(@Nonnull ItemStack like, int amount) {
        final int index = find(like);
        if (index < 0) {
            return null;
        }
        final ItemStack sample = samples[index].getItemStack();
        final int taken = (int) withdrawAt(index, amount);
        if (taken <= 0) {
            return null;
        }
        final ItemStack result = sample.clone();
        result.setAmount(taken);
        return result;
    }

    /**
     * Takes up to {@code amount} of the given item out, as a count.
     */
    public synchronized long withdrawAmount(@Nonnull ItemStack like, long amount) {
        final int index = find(like);
        return index < 0 ? 0 : withdrawAt(index, amount);
    }

    private long withdrawAt(int index, long amount) {
        final long taken = Math.min(amount, amounts[index]);
        if (taken <= 0) {
            return 0;
        }
        amounts[index] -= (int) taken;
        dirtyAmounts.set(index);
        if (amounts[index] == 0 && !locked) {
            samples[index] = null;
            dirtyItems.set(index);
        }
        return taken;
    }

    public synchronized int getAmount(@Nonnull ItemStack like) {
        final int index = find(like);
        return index < 0 ? 0 : amounts[index];
    }

    /**
     * A copy of the item at a type slot, or null if the slot is free.
     */
    @Nullable
    public synchronized ItemStack getSample(int index) {
        return index < samples.length && samples[index] != null ? samples[index].getItemStack().clone() : null;
    }

    public synchronized int getAmountAt(int index) {
        return index < amounts.length ? amounts[index] : 0;
    }

    /**
     * Every type held with its amount (types reserved by the lock included, at 0).
     */
    @Nonnull
    public synchronized List<Entry> getEntries() {
        final List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < samples.length; i++) {
            if (samples[i] != null) {
                entries.add(new Entry(i, samples[i].getItemStack().clone(), amounts[i]));
            }
        }
        return entries;
    }

    public synchronized int getUsedTypes() {
        int used = 0;
        for (ItemStackCache sample : samples) {
            if (sample != null) {
                used++;
            }
        }
        return used;
    }

    public synchronized long getTotal() {
        long total = 0;
        for (int i = 0; i < samples.length; i++) {
            if (samples[i] != null) {
                total += amounts[i];
            }
        }
        return total;
    }

    public synchronized boolean isEmpty() {
        return getUsedTypes() == 0;
    }

    public synchronized int getTypes() {
        return types;
    }

    public int getMaxEach() {
        return maxEach;
    }

    public synchronized boolean isLocked() {
        return locked;
    }

    public synchronized void setLocked(boolean locked) {
        this.locked = locked;
        this.dirtyFlags = true;
        if (!locked) {
            // Forget the types that were only kept by the lock
            for (int i = 0; i < samples.length; i++) {
                if (samples[i] != null && amounts[i] == 0) {
                    samples[i] = null;
                    dirtyItems.set(i);
                    dirtyAmounts.set(i);
                }
            }
        }
    }

    public synchronized boolean isVoidExcess() {
        return voidExcess;
    }

    public synchronized void setVoidExcess(boolean voidExcess) {
        this.voidExcess = voidExcess;
        this.dirtyFlags = true;
    }

    @Nullable
    public Location getLocation() {
        return location;
    }

    // endregion

    public record Entry(int index, @Nonnull ItemStack sample, int amount) {
    }
}
