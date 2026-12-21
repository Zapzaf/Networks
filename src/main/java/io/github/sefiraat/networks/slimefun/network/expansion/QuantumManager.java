package io.github.sefiraat.networks.slimefun.network.expansion;

import io.github.sefiraat.networks.NetworkStorage;
import io.github.sefiraat.networks.network.NetworkRoot;
import io.github.sefiraat.networks.network.NodeDefinition;
import io.github.sefiraat.networks.network.NodeType;
import io.github.sefiraat.networks.network.stackcaches.BarrelIdentity;
import io.github.sefiraat.networks.network.stackcaches.QuantumCache;
import io.github.sefiraat.networks.slimefun.network.NetworkObject;
import io.github.sefiraat.networks.slimefun.network.NetworkQuantumStorage;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import io.github.thebusybiscuit.slimefun4.utils.ChestMenuUtils;
import me.mrCookieSlime.CSCoreLibPlugin.Configuration.Config;
import me.mrCookieSlime.Slimefun.Objects.handlers.BlockTicker;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import me.mrCookieSlime.Slimefun.api.item_transport.ItemTransportFlow;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lists every Quantum Storage the network reaches (through its monitors). Click one to open it from here,
 * shift-click to pin it to the top. Opening still needs permission to use the storage's location.
 */
public class QuantumManager extends NetworkObject {

    public static final String PINNED_KEY = "netex-top";
    private static final int[] DISPLAY_SLOTS = {
        0, 1, 2, 3, 4, 5, 6, 7, 9, 10, 11, 12, 13, 14, 15, 16, 18, 19, 20, 21, 22, 23, 24, 25,
        27, 28, 29, 30, 31, 32, 33, 34, 36, 37, 38, 39, 40, 41, 42, 43, 45, 46, 47, 48, 49, 50, 51, 52
    };
    private static final int[] BACKGROUND = {8, 17, 26};
    private static final int SORT_SLOT = 35;
    private static final int PAGE_PREVIOUS = 44;
    private static final int PAGE_NEXT = 53;
    private static final Map<Location, Integer> PAGES = new ConcurrentHashMap<>();
    private static final Map<Location, Boolean> SORT_BY_NAME = new ConcurrentHashMap<>();

    @ParametersAreNonnullByDefault
    public QuantumManager(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe, NodeType.QUANTUM_MANAGER);
        addItemHandler(new BlockTicker() {
            @Override
            public boolean isSynchronized() {
                return true;
            }

            @Override
            public void tick(Block block, SlimefunItem item, Config data) {
                addToRegistry(block);
                final BlockMenu menu = BlockStorage.getInventory(block);
                if (menu != null && menu.hasViewer()) {
                    refresh(menu);
                }
            }
        });
    }

    @Nonnull
    private static List<Location> getStorages(@Nonnull Location managerLocation, boolean byName) {
        final NodeDefinition definition = NetworkStorage.getAllNetworkObjects().get(managerLocation);
        if (definition == null || definition.getNode() == null) {
            return List.of();
        }
        final NetworkRoot root = definition.getNode().getRoot();
        final Map<Location, QuantumCache> caches = NetworkQuantumStorage.getCaches();
        final List<Location> found = new ArrayList<>();
        for (BarrelIdentity barrel : root.getBarrels()) {
            if (caches.containsKey(barrel.getLocation())) {
                found.add(barrel.getLocation());
            }
        }
        Comparator<Location> order = Comparator.comparing(location -> !isPinned(location));
        if (byName) {
            order = order.thenComparing(location -> name(caches.get(location)));
        } else {
            order = order.thenComparing(location -> -caches.get(location).getAmount());
        }
        found.sort(order.thenComparing(Location::toString));
        return found;
    }

    private static boolean isPinned(@Nonnull Location location) {
        return "1".equals(BlockStorage.getLocationInfo(location, PINNED_KEY));
    }

    @Nonnull
    private static String name(@Nullable QuantumCache cache) {
        if (cache == null || cache.getItemStack() == null) {
            return "~";
        }
        final ItemMeta meta = cache.getItemStack().getItemMeta();
        return (meta != null && meta.hasDisplayName() ? meta.getDisplayName() : cache.getItemStack().getType().name()).toLowerCase(Locale.ROOT);
    }

    private static void refresh(@Nonnull BlockMenu menu) {
        final Location location = menu.getLocation();
        final List<Location> storages = getStorages(location, SORT_BY_NAME.getOrDefault(location, false));
        final int pages = Math.max(1, (storages.size() + DISPLAY_SLOTS.length - 1) / DISPLAY_SLOTS.length);
        final int page = Math.min(PAGES.getOrDefault(location, 0), pages - 1);
        PAGES.put(location, page);
        final NumberFormat format = NumberFormat.getIntegerInstance(Locale.US);
        for (int i = 0; i < DISPLAY_SLOTS.length; i++) {
            final int index = page * DISPLAY_SLOTS.length + i;
            final int slot = DISPLAY_SLOTS[i];
            if (index >= storages.size()) {
                menu.replaceExistingItem(slot, null);
                menu.addMenuClickHandler(slot, ChestMenuUtils.getEmptyClickHandler());
                continue;
            }
            final Location storage = storages.get(index);
            final QuantumCache cache = NetworkQuantumStorage.getCaches().get(storage);
            final ItemStack stored = cache == null ? null : cache.getItemStack();
            final ItemStack icon = stored == null ? new ItemStack(Material.BARRIER) : stored.clone();
            icon.setAmount(1);
            final ItemMeta meta = icon.getItemMeta();
            if (stored == null) {
                meta.setDisplayName(Theme.PASSIVE + "Empty Quantum Storage");
            }
            final List<String> lore = new ArrayList<>();
            lore.add("");
            lore.add(Theme.CLICK_INFO + "Stored: " + Theme.PASSIVE + (cache == null ? 0 : format.format(cache.getAmount()))
                + " / " + (cache == null ? "?" : format.format(cache.getLimit())));
            lore.add(Theme.CLICK_INFO + "At: " + Theme.PASSIVE + storage.getBlockX() + ", " + storage.getBlockY() + ", " + storage.getBlockZ());
            if (isPinned(storage)) {
                lore.add(Theme.SUCCESS + "Pinned to the top");
            }
            lore.add(Theme.CLICK_INFO + "Click: " + Theme.PASSIVE + "open this storage");
            lore.add(Theme.CLICK_INFO + "Shift-click: " + Theme.PASSIVE + "pin / unpin");
            meta.setLore(lore);
            icon.setItemMeta(meta);
            menu.replaceExistingItem(slot, icon);
            menu.addMenuClickHandler(slot, (player, clicked, item, action) -> {
                if (action.isShiftClicked()) {
                    BlockStorage.addBlockInfo(storage, PINNED_KEY, isPinned(storage) ? null : "1");
                    refresh(menu);
                } else {
                    open(player, storage);
                }
                return false;
            });
        }
        menu.replaceExistingItem(PAGE_PREVIOUS, CustomItemStack.create(Material.RED_STAINED_GLASS_PANE,
            Theme.CLICK_INFO + "Previous page", Theme.PASSIVE + "Page " + (page + 1) + " of " + pages));
        menu.replaceExistingItem(PAGE_NEXT, CustomItemStack.create(Material.GREEN_STAINED_GLASS_PANE,
            Theme.CLICK_INFO + "Next page", Theme.PASSIVE + "Page " + (page + 1) + " of " + pages));
    }

    private static void open(@Nonnull Player player, @Nonnull Location storage) {
        final BlockMenu storageMenu = BlockStorage.getInventory(storage);
        if (storageMenu == null || !(BlockStorage.check(storage) instanceof NetworkQuantumStorage quantum)) {
            return;
        }
        if (!player.hasPermission("slimefun.inventory.bypass")
            && !(quantum.canUse(player, false) && Slimefun.getProtectionManager().hasPermission(player, storage, Interaction.INTERACT_BLOCK))) {
            player.sendMessage(Theme.ERROR + "You cannot open that storage.");
            return;
        }
        storageMenu.open(player);
    }

    @Override
    public void postRegister() {
        new BlockMenuPreset(this.getId(), this.getItemName()) {
            @Override
            public void init() {
                setSize(54);
                drawBackground(BACKGROUND);
                addItem(SORT_SLOT, CustomItemStack.create(Material.HOPPER, Theme.CLICK_INFO + "Change sorting",
                    Theme.PASSIVE + "By amount or by name"), ChestMenuUtils.getEmptyClickHandler());
                addItem(PAGE_PREVIOUS, ChestMenuUtils.getBackground(), ChestMenuUtils.getEmptyClickHandler());
                addItem(PAGE_NEXT, ChestMenuUtils.getBackground(), ChestMenuUtils.getEmptyClickHandler());
                for (int slot : DISPLAY_SLOTS) {
                    addMenuClickHandler(slot, ChestMenuUtils.getEmptyClickHandler());
                }
            }

            @Override
            public void newInstance(@Nonnull BlockMenu menu, @Nonnull Block block) {
                final Location location = block.getLocation();
                // Display only: no items may be moved in from the player inventory
                menu.setPlayerInventoryClickable(false);
                menu.addMenuClickHandler(SORT_SLOT, (player, slot, item, action) -> {
                    SORT_BY_NAME.put(location, !SORT_BY_NAME.getOrDefault(location, false));
                    refresh(menu);
                    return false;
                });
                menu.addMenuClickHandler(PAGE_PREVIOUS, (player, slot, item, action) -> {
                    PAGES.put(location, Math.max(0, PAGES.getOrDefault(location, 0) - 1));
                    refresh(menu);
                    return false;
                });
                menu.addMenuClickHandler(PAGE_NEXT, (player, slot, item, action) -> {
                    PAGES.put(location, PAGES.getOrDefault(location, 0) + 1);
                    refresh(menu);
                    return false;
                });
                menu.addMenuOpeningHandler(player -> refresh(menu));
            }

            @Override
            public boolean canOpen(@Nonnull Block block, @Nonnull Player player) {
                return player.hasPermission("slimefun.inventory.bypass")
                    || (QuantumManager.this.canUse(player, false)
                    && Slimefun.getProtectionManager().hasPermission(player, block.getLocation(), Interaction.INTERACT_BLOCK));
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                return new int[0];
            }
        };
    }
}
