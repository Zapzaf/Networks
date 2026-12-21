package io.github.sefiraat.networks.slimefun.network.grid;

import io.github.sefiraat.networks.utils.StackUtils;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Grid state for the new-style grids: the sort order, whether the grid shows its pull history,
 * and the items most recently taken through it.
 */
public class NewStyleGridCache extends GridCache {

    public static final int HISTORY_SIZE = 48;

    @Nonnull
    private AbstractNewStyleGrid.Sort sort;
    private boolean historyMode;
    private final Deque<ItemStack> history = new ArrayDeque<>();

    public NewStyleGridCache(@Nonnull AbstractNewStyleGrid.Sort sort) {
        super(0, 0, SortOrder.ALPHABETICAL);
        this.sort = sort;
    }

    @Nonnull
    public AbstractNewStyleGrid.Sort getSort() {
        return sort;
    }

    public void setSort(@Nonnull AbstractNewStyleGrid.Sort sort) {
        this.sort = sort;
    }

    public boolean isHistoryMode() {
        return historyMode;
    }

    public void setHistoryMode(boolean historyMode) {
        this.historyMode = historyMode;
    }

    public synchronized void remember(@Nonnull ItemStack item) {
        final ItemStack key = StackUtils.getAsQuantity(item, 1);
        history.removeIf(existing -> StackUtils.itemsMatch(existing, key));
        history.addFirst(key);
        while (history.size() > HISTORY_SIZE) {
            history.removeLast();
        }
    }

    @Nonnull
    public synchronized List<ItemStack> getHistory() {
        return new ArrayList<>(history);
    }
}
