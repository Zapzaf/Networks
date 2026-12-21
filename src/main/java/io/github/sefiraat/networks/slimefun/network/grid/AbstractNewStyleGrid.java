package io.github.sefiraat.networks.slimefun.network.grid;

import io.github.sefiraat.networks.network.NetworkRoot;
import io.github.sefiraat.networks.network.NodeDefinition;
import io.github.sefiraat.networks.utils.StackUtils;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import io.github.thebusybiscuit.slimefun4.utils.ChatUtils;
import me.mrCookieSlime.CSCoreLibPlugin.general.Inventory.ClickAction;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import me.mrCookieSlime.Slimefun.api.item_transport.ItemTransportFlow;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The new-style grids: four sort orders, a filter that matches Slimefun names and is kept with the block,
 * and a history view of the items most recently taken through the grid.
 */
public abstract class AbstractNewStyleGrid extends AbstractGrid {

    public static final String BS_FILTER = "grid_filter";
    public static final String BS_SORT = "grid_sort";

    public enum Sort {
        NAME("Name (A to Z)"),
        MOST("Amount (most first)"),
        LEAST("Amount (least first)"),
        ADDON("Addon, then name");

        private final String label;

        Sort(String label) {
            this.label = label;
        }

        public Sort next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    private final Map<Location, GridCache> cacheMap = new ConcurrentHashMap<>();

    @ParametersAreNonnullByDefault
    protected AbstractNewStyleGrid(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe);
    }

    protected abstract int getModeSlot();

    /**
     * Extra buttons and handlers for subclasses; called at the end of newInstance.
     */
    protected void onNewInstance(@Nonnull BlockMenu menu, @Nonnull Block block) {
    }

    @Nonnull
    @Override
    protected Map<Location, GridCache> getCacheMap() {
        return cacheMap;
    }

    @Nonnull
    @Override
    protected BlockMenuPreset getPreset() {
        return new BlockMenuPreset(this.getId(), this.getItemName()) {

            @Override
            public void init() {
                drawBackground(getBackgroundSlots());
            }

            @Override
            public boolean canOpen(@Nonnull Block block, @Nonnull Player player) {
                return AbstractNewStyleGrid.this.canUse(player, false)
                    && Slimefun.getProtectionManager().hasPermission(player, block.getLocation(), Interaction.INTERACT_BLOCK);
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                return new int[0];
            }

            @Override
            public void newInstance(@Nonnull BlockMenu menu, @Nonnull Block b) {
                final Location location = menu.getLocation();
                final NewStyleGridCache cache = new NewStyleGridCache(readSort(location));
                cache.setFilter(BlockStorage.getLocationInfo(location, BS_FILTER));
                cacheMap.put(location, cache);

                menu.replaceExistingItem(getPagePrevious(), getPagePreviousStack());
                menu.addMenuClickHandler(getPagePrevious(), (p, slot, item, action) -> {
                    cache.setPage(Math.max(0, cache.getPage() - 1));
                    updateDisplay(menu);
                    return false;
                });

                menu.replaceExistingItem(getPageNext(), getPageNextStack());
                menu.addMenuClickHandler(getPageNext(), (p, slot, item, action) -> {
                    cache.setPage(Math.min(Math.max(0, cache.getMaxPages()), cache.getPage() + 1));
                    updateDisplay(menu);
                    return false;
                });

                menu.replaceExistingItem(getChangeSort(), sortIcon(cache.getSort()));
                menu.addMenuClickHandler(getChangeSort(), (p, slot, item, action) -> {
                    cache.setSort(cache.getSort().next());
                    BlockStorage.addBlockInfo(location, BS_SORT, cache.getSort().name());
                    menu.replaceExistingItem(getChangeSort(), sortIcon(cache.getSort()));
                    updateDisplay(menu);
                    return false;
                });

                menu.replaceExistingItem(getFilterSlot(), filterIcon(cache.getFilter()));
                menu.addMenuClickHandler(getFilterSlot(), (p, slot, item, action) -> setFilter(p, menu, cache, action));

                menu.replaceExistingItem(getModeSlot(), modeIcon(false));
                menu.addMenuClickHandler(getModeSlot(), (p, slot, item, action) -> {
                    cache.setHistoryMode(!cache.isHistoryMode());
                    cache.setPage(0);
                    menu.replaceExistingItem(getModeSlot(), modeIcon(cache.isHistoryMode()));
                    updateDisplay(menu);
                    return false;
                });

                for (int displaySlot : getDisplaySlots()) {
                    menu.replaceExistingItem(displaySlot, null);
                    menu.addMenuClickHandler(displaySlot, (p, slot, item, action) -> false);
                }

                onNewInstance(menu, b);
            }
        };
    }

    @Nonnull
    private static Sort readSort(@Nonnull Location location) {
        final String value = BlockStorage.getLocationInfo(location, BS_SORT);
        if (value != null) {
            for (Sort sort : Sort.values()) {
                if (sort.name().equals(value)) {
                    return sort;
                }
            }
        }
        return Sort.NAME;
    }

    @Nonnull
    @Override
    protected List<Map.Entry<ItemStack, Integer>> getEntries(@Nonnull NetworkRoot networkRoot, @Nonnull GridCache gridCache) {
        final Map<ItemStack, Integer> all = networkRoot.getAllNetworkItems();
        if (!(gridCache instanceof NewStyleGridCache cache)) {
            return super.getEntries(networkRoot, gridCache);
        }

        if (cache.isHistoryMode()) {
            final List<Map.Entry<ItemStack, Integer>> entries = new ArrayList<>();
            for (ItemStack remembered : cache.getHistory()) {
                for (Map.Entry<ItemStack, Integer> entry : all.entrySet()) {
                    if (StackUtils.itemsMatch(remembered, entry.getKey())) {
                        entries.add(entry);
                        break;
                    }
                }
            }
            return entries;
        }

        final String filter = cache.getFilter();
        final List<Map.Entry<ItemStack, Integer>> entries = new ArrayList<>();
        for (Map.Entry<ItemStack, Integer> entry : all.entrySet()) {
            if (filter == null || matches(entry.getKey(), filter)) {
                entries.add(new AbstractMap.SimpleImmutableEntry<>(entry.getKey(), entry.getValue()));
            }
        }
        entries.sort(comparator(cache.getSort()));
        return entries;
    }

    @Nonnull
    private static Comparator<Map.Entry<ItemStack, Integer>> comparator(@Nonnull Sort sort) {
        final Comparator<Map.Entry<ItemStack, Integer>> byName = Comparator.comparing(entry -> nameOf(entry.getKey()));
        return switch (sort) {
            case NAME -> byName;
            case MOST -> Comparator.<Map.Entry<ItemStack, Integer>>comparingInt(Map.Entry::getValue).reversed().thenComparing(byName);
            case LEAST -> Comparator.<Map.Entry<ItemStack, Integer>>comparingInt(Map.Entry::getValue).thenComparing(byName);
            case ADDON -> Comparator.<Map.Entry<ItemStack, Integer>, String>comparing(entry -> addonOf(entry.getKey())).thenComparing(byName);
        };
    }

    @Nonnull
    public static String nameOf(@Nonnull ItemStack itemStack) {
        final SlimefunItem slimefunItem = SlimefunItem.getByItem(itemStack);
        if (slimefunItem != null) {
            return ChatColor.stripColor(slimefunItem.getItemName()).toLowerCase(Locale.ROOT);
        }
        final ItemMeta meta = itemStack.getItemMeta();
        if (meta != null && meta.hasDisplayName()) {
            return ChatColor.stripColor(meta.getDisplayName()).toLowerCase(Locale.ROOT);
        }
        return itemStack.getType().name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    @Nonnull
    private static String addonOf(@Nonnull ItemStack itemStack) {
        final SlimefunItem slimefunItem = SlimefunItem.getByItem(itemStack);
        // Vanilla items first
        return slimefunItem == null ? "" : slimefunItem.getAddon().getName().toLowerCase(Locale.ROOT);
    }

    /**
     * True if the filter is part of the item's shown name, its Slimefun ID or its material name.
     */
    public static boolean matches(@Nonnull ItemStack itemStack, @Nonnull String filter) {
        if (nameOf(itemStack).contains(filter)) {
            return true;
        }
        final SlimefunItem slimefunItem = SlimefunItem.getByItem(itemStack);
        if (slimefunItem != null && slimefunItem.getId().toLowerCase(Locale.ROOT).contains(filter.replace(' ', '_'))) {
            return true;
        }
        return itemStack.getType().name().toLowerCase(Locale.ROOT).replace('_', ' ').contains(filter);
    }

    @Override
    protected boolean setFilter(@Nonnull Player player, @Nonnull BlockMenu blockMenu, @Nonnull GridCache gridCache, @Nonnull ClickAction action) {
        final Location location = blockMenu.getLocation();
        if (action.isRightClicked()) {
            gridCache.setFilter(null);
            gridCache.setPage(0);
            BlockStorage.addBlockInfo(location, BS_FILTER, null);
            blockMenu.replaceExistingItem(getFilterSlot(), filterIcon(null));
            updateDisplay(blockMenu);
        } else {
            player.closeInventory();
            player.sendMessage(Theme.WARNING + "Type what you would like to filter this grid to");
            ChatUtils.awaitInput(player, s -> {
                if (s.isBlank()) {
                    return;
                }
                final String filter = s.trim().toLowerCase(Locale.ROOT);
                gridCache.setFilter(filter);
                gridCache.setPage(0);
                BlockStorage.addBlockInfo(location, BS_FILTER, filter);
                blockMenu.replaceExistingItem(getFilterSlot(), filterIcon(filter));
                player.sendMessage(Theme.SUCCESS + "Filter applied");
            });
        }
        return false;
    }

    @Override
    @ParametersAreNonnullByDefault
    protected void retrieveItem(Player player, NodeDefinition definition, @Nullable ItemStack itemStack, ClickAction action, BlockMenu blockMenu) {
        super.retrieveItem(player, definition, itemStack, action, blockMenu);
        if (itemStack == null || itemStack.getType() == Material.AIR) {
            return;
        }
        final GridCache gridCache = cacheMap.get(blockMenu.getLocation());
        if (gridCache instanceof NewStyleGridCache cache) {
            cache.remember(stripAmountLore(itemStack));
        }
    }

    /**
     * Removes the two amount lines the grid adds to a displayed item.
     */
    @Nonnull
    protected static ItemStack stripAmountLore(@Nonnull ItemStack displayed) {
        final ItemStack clone = displayed.clone();
        final ItemMeta meta = clone.getItemMeta();
        if (meta != null && meta.hasLore()) {
            final List<String> lore = new ArrayList<>(meta.getLore());
            if (lore.size() >= 2) {
                lore.remove(lore.size() - 1);
                lore.remove(lore.size() - 1);
            }
            meta.setLore(lore.isEmpty() ? null : lore);
            clone.setItemMeta(meta);
        }
        return clone;
    }

    @Nonnull
    private static ItemStack sortIcon(@Nonnull Sort current) {
        final List<String> lore = new ArrayList<>();
        for (Sort sort : Sort.values()) {
            lore.add((sort == current ? Theme.SUCCESS + "> " : Theme.PASSIVE + "  ") + sort.label);
        }
        lore.add("");
        lore.add(Theme.CLICK_INFO + "Click: " + Theme.PASSIVE + "next sort order");
        return CustomItemStack.create(Material.BLUE_STAINED_GLASS_PANE, Theme.CLICK_INFO.getColor() + "Sort Order", lore.toArray(new String[0]));
    }

    @Nonnull
    private static ItemStack filterIcon(@Nullable String filter) {
        return CustomItemStack.create(Material.NAME_TAG, Theme.CLICK_INFO.getColor() + "Filter",
            Theme.PASSIVE + "Current: " + (filter == null ? "none" : Theme.SUCCESS + filter),
            Theme.PASSIVE + "Matches names, Slimefun IDs and materials.",
            "",
            Theme.CLICK_INFO + "Left Click: " + Theme.PASSIVE + "set filter",
            Theme.CLICK_INFO + "Right Click: " + Theme.PASSIVE + "clear filter"
        );
    }

    @Nonnull
    private static ItemStack modeIcon(boolean history) {
        return CustomItemStack.create(history ? Material.CLOCK : Material.CHEST,
            Theme.CLICK_INFO.getColor() + (history ? "Showing: Recently Taken" : "Showing: All Items"),
            Theme.PASSIVE + "Recently taken lists the last " + NewStyleGridCache.HISTORY_SIZE,
            Theme.PASSIVE + "items you took through this grid",
            Theme.PASSIVE + "that are still in the network.",
            "",
            Theme.CLICK_INFO + "Click: " + Theme.PASSIVE + "switch view"
        );
    }
}
