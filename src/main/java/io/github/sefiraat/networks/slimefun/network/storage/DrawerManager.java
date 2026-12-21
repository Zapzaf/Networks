package io.github.sefiraat.networks.slimefun.network.storage;

import io.github.sefiraat.networks.NetworkStorage;
import io.github.sefiraat.networks.network.NodeDefinition;
import io.github.sefiraat.networks.network.NodeType;
import io.github.sefiraat.networks.slimefun.network.NetworkObject;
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
import javax.annotation.ParametersAreNonnullByDefault;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lists every Cargo Storage Unit the network reaches through its monitors. Click one to open it from here,
 * shift-click to pin it to the top. Opening still needs permission to use the unit's location.
 */
public class DrawerManager extends NetworkObject {

    public static final String PINNED_KEY = "netex-top";
    private static final int[] DISPLAY_SLOTS = {
        0, 1, 2, 3, 4, 5, 6, 7, 9, 10, 11, 12, 13, 14, 15, 16, 18, 19, 20, 21, 22, 23, 24, 25,
        27, 28, 29, 30, 31, 32, 33, 34, 36, 37, 38, 39, 40, 41, 42, 43, 45, 46, 47, 48, 49, 50, 51, 52
    };
    private static final int[] BACKGROUND = {8, 17, 26, 35};
    private static final int PAGE_PREVIOUS = 44;
    private static final int PAGE_NEXT = 53;
    private static final Map<Location, Integer> PAGES = new ConcurrentHashMap<>();

    @ParametersAreNonnullByDefault
    public DrawerManager(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe, NodeType.DRAWER_MANAGER);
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

    /**
     * The units the manager at a location lists, pinned ones first.
     */
    @Nonnull
    public static List<Location> getUnits(@Nonnull Location managerLocation) {
        final NodeDefinition definition = NetworkStorage.getAllNetworkObjects().get(managerLocation);
        if (definition == null || definition.getNode() == null) {
            return List.of();
        }
        final List<Location> found = new ArrayList<>(definition.getNode().getRoot().getStorageUnitLocations());
        found.sort(Comparator.<Location, Boolean>comparing(location -> !isPinned(location)).thenComparing(Location::toString));
        return found;
    }

    private static boolean isPinned(@Nonnull Location location) {
        return "1".equals(BlockStorage.getLocationInfo(location, PINNED_KEY));
    }

    private static void refresh(@Nonnull BlockMenu menu) {
        final Location location = menu.getLocation();
        final List<Location> units = getUnits(location);
        final int pages = Math.max(1, (units.size() + DISPLAY_SLOTS.length - 1) / DISPLAY_SLOTS.length);
        final int page = Math.min(PAGES.getOrDefault(location, 0), pages - 1);
        PAGES.put(location, page);
        final NumberFormat format = NumberFormat.getIntegerInstance(Locale.US);
        for (int i = 0; i < DISPLAY_SLOTS.length; i++) {
            final int index = page * DISPLAY_SLOTS.length + i;
            final int slot = DISPLAY_SLOTS[i];
            if (index >= units.size()) {
                menu.replaceExistingItem(slot, null);
                menu.addMenuClickHandler(slot, ChestMenuUtils.getEmptyClickHandler());
                continue;
            }
            final Location unit = units.get(index);
            final StorageUnitData data = CargoStorageUnit.getData(unit);
            final SlimefunItem item = BlockStorage.check(unit);
            final ItemStack icon = item == null ? new ItemStack(Material.BARRIER) : item.getItem().clone();
            final ItemMeta meta = icon.getItemMeta();
            final List<String> lore = new ArrayList<>();
            if (data != null) {
                lore.add(Theme.CLICK_INFO + "Item types: " + Theme.PASSIVE + data.getUsedTypes() + " / " + data.getTypes());
                lore.add(Theme.CLICK_INFO + "Total: " + Theme.PASSIVE + format.format(data.getTotal()));
                final List<StorageUnitData.Entry> entries = new ArrayList<>(data.getEntries());
                entries.sort(Comparator.comparingInt(entry -> -entry.amount()));
                for (int shown = 0; shown < Math.min(5, entries.size()); shown++) {
                    final StorageUnitData.Entry entry = entries.get(shown);
                    lore.add(Theme.PASSIVE + "  " + nameOf(entry.sample()) + " x" + format.format(entry.amount()));
                }
            }
            lore.add(Theme.CLICK_INFO + "At: " + Theme.PASSIVE + unit.getBlockX() + ", " + unit.getBlockY() + ", " + unit.getBlockZ());
            if (isPinned(unit)) {
                lore.add(Theme.SUCCESS + "Pinned to the top");
            }
            lore.add(Theme.CLICK_INFO + "Click: " + Theme.PASSIVE + "open this unit");
            lore.add(Theme.CLICK_INFO + "Shift-click: " + Theme.PASSIVE + "pin / unpin");
            meta.setLore(lore);
            icon.setItemMeta(meta);
            menu.replaceExistingItem(slot, icon);
            menu.addMenuClickHandler(slot, (player, clicked, clickedItem, action) -> {
                if (action.isShiftClicked()) {
                    BlockStorage.addBlockInfo(unit, PINNED_KEY, isPinned(unit) ? null : "1");
                    refresh(menu);
                } else {
                    open(player, unit);
                }
                return false;
            });
        }
        menu.replaceExistingItem(PAGE_PREVIOUS, CustomItemStack.create(Material.RED_STAINED_GLASS_PANE,
            Theme.CLICK_INFO + "Previous page", Theme.PASSIVE + "Page " + (page + 1) + " of " + pages));
        menu.replaceExistingItem(PAGE_NEXT, CustomItemStack.create(Material.GREEN_STAINED_GLASS_PANE,
            Theme.CLICK_INFO + "Next page", Theme.PASSIVE + "Page " + (page + 1) + " of " + pages));
    }

    @Nonnull
    private static String nameOf(@Nonnull ItemStack itemStack) {
        final ItemMeta meta = itemStack.getItemMeta();
        if (meta != null && meta.hasDisplayName()) {
            return meta.getDisplayName();
        }
        final String name = itemStack.getType().name().replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private static void open(@Nonnull Player player, @Nonnull Location unitLocation) {
        final BlockMenu unitMenu = BlockStorage.getInventory(unitLocation);
        if (unitMenu == null || !(BlockStorage.check(unitLocation) instanceof CargoStorageUnit unit)) {
            return;
        }
        if (!player.hasPermission("slimefun.inventory.bypass")
            && !(unit.canUse(player, false) && Slimefun.getProtectionManager().hasPermission(player, unitLocation, Interaction.INTERACT_BLOCK))) {
            player.sendMessage(Theme.ERROR + "You cannot open that unit.");
            return;
        }
        unitMenu.open(player);
    }

    @Override
    public void postRegister() {
        new BlockMenuPreset(this.getId(), this.getItemName()) {
            @Override
            public void init() {
                setSize(54);
                drawBackground(BACKGROUND);
                addItem(PAGE_PREVIOUS, ChestMenuUtils.getBackground(), ChestMenuUtils.getEmptyClickHandler());
                addItem(PAGE_NEXT, ChestMenuUtils.getBackground(), ChestMenuUtils.getEmptyClickHandler());
                for (int slot : DISPLAY_SLOTS) {
                    addMenuClickHandler(slot, ChestMenuUtils.getEmptyClickHandler());
                }
            }

            @Override
            public void newInstance(@Nonnull BlockMenu menu, @Nonnull Block block) {
                final Location location = block.getLocation();
                menu.setPlayerInventoryClickable(false);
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
                    || (DrawerManager.this.canUse(player, false)
                    && Slimefun.getProtectionManager().hasPermission(player, block.getLocation(), Interaction.INTERACT_BLOCK));
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                return new int[0];
            }
        };
    }
}
