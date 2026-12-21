package io.github.sefiraat.networks.network;

import lombok.experimental.UtilityClass;
import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Counts the items going into and out of a network while an Item Flow Viewer is connected to it.
 * Per network it keeps one running total per item type, at most {@link #MAX_ITEMS} item types
 * (the least recently moved are dropped first), so it cannot grow without bound.
 */
@UtilityClass
public class ItemFlowRecorder {

    public static final int MAX_ITEMS = 500;

    private static final Map<Location, Log> LOGS = new ConcurrentHashMap<>();

    public static final class Entry {
        private final ItemStack item;
        private long in;
        private long out;
        private long lastMoved;

        private Entry(@Nonnull ItemStack item) {
            this.item = item;
        }

        public ItemStack getItem() {
            return item.clone();
        }

        public long getIn() {
            return in;
        }

        public long getOut() {
            return out;
        }

        public long getLastMoved() {
            return lastMoved;
        }
    }

    private static final class Log {
        private final long since = System.currentTimeMillis();
        private final LinkedHashMap<ItemStack, Entry> entries = new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<ItemStack, ItemFlowRecorder.Entry> eldest) {
                return size() > MAX_ITEMS;
            }
        };
    }

    /**
     * @param amount positive for items stored into the network, negative for items taken out
     */
    public static void record(@Nullable Location controller, @Nonnull ItemStack item, int amount) {
        if (controller == null || amount == 0 || item.getType().isAir()) {
            return;
        }
        final ItemStack key = item.clone();
        key.setAmount(1);
        final Log log = LOGS.computeIfAbsent(controller, l -> new Log());
        synchronized (log) {
            final Entry entry = log.entries.computeIfAbsent(key, Entry::new);
            if (amount > 0) {
                entry.in += amount;
            } else {
                entry.out -= amount;
            }
            entry.lastMoved = System.currentTimeMillis();
        }
    }

    /**
     * @return the recorded items, most recently moved first
     */
    @Nonnull
    public static List<Entry> getEntries(@Nullable Location controller) {
        final Log log = controller == null ? null : LOGS.get(controller);
        if (log == null) {
            return List.of();
        }
        synchronized (log) {
            final List<Entry> list = new ArrayList<>(log.entries.values());
            java.util.Collections.reverse(list);
            return list;
        }
    }

    public static long getSince(@Nullable Location controller) {
        final Log log = controller == null ? null : LOGS.get(controller);
        return log == null ? System.currentTimeMillis() : log.since;
    }

    public static void clear(@Nullable Location controller) {
        if (controller != null) {
            LOGS.remove(controller);
        }
    }
}
