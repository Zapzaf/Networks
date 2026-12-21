package io.github.sefiraat.networks.slimefun.network.advanced;

import io.github.sefiraat.networks.network.NetworkRoot;
import io.github.sefiraat.networks.network.NodeType;
import io.github.sefiraat.networks.utils.StackUtils;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.ItemSetting;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.items.settings.IntRangeSetting;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import io.github.thebusybiscuit.slimefun4.utils.SlimefunUtils;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import me.mrCookieSlime.Slimefun.api.item_transport.ItemTransportFlow;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import java.util.UUID;

/**
 * A Network Vacuum with 18 input slots and a filter: a whitelist or blacklist of up to nine items,
 * matched exactly or by material only.
 */
public class NetworkAdvancedVacuum extends TickingNetworkObject {

    private static final String OWNER_KEY = "uuid";
    private static final String WHITELIST_KEY = "filter_whitelist";
    private static final String MATERIAL_MATCH_KEY = "filter_material_match";

    private static final int[] INPUT_SLOTS = {
        0, 1, 2, 3, 4, 5, 6, 7, 8,
        9, 10, 11, 12, 13, 14, 15, 16, 17
    };
    private static final int[] SPLIT_SLOTS = {18, 19, 20, 21, 22, 23, 24, 25, 26};
    private static final int[] FILTER_SLOTS = {27, 28, 29, 30, 31, 32, 33, 34, 35};
    private static final int FILTER_MODE_SLOT = 36;
    private static final int MATCH_MODE_SLOT = 37;
    private static final int[] BACKGROUND_SLOTS = {38, 39, 40, 41, 42, 43, 44};

    private static final ItemStack FILTER_LABEL = CustomItemStack.create(
        Material.GREEN_STAINED_GLASS_PANE,
        Theme.PASSIVE + "Filter below"
    );

    private final ItemSetting<Integer> vacuumRange;

    public NetworkAdvancedVacuum(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe, NodeType.VACUUM);
        this.vacuumRange = new IntRangeSetting(this, "vacuum_range", 1, 2, 5);
        addItemSetting(this.vacuumRange);
        for (int slot : INPUT_SLOTS) {
            this.getSlotsToDrop().add(slot);
        }
        for (int slot : FILTER_SLOTS) {
            this.getSlotsToDrop().add(slot);
        }
    }

    @Override
    public boolean runSync() {
        // Picks up item entities, which may only be done on the main thread
        return true;
    }

    @Override
    protected void onPlace(@Nonnull BlockPlaceEvent event) {
        BlockStorage.addBlockInfo(event.getBlock(), OWNER_KEY, event.getPlayer().getUniqueId().toString());
    }

    @Override
    protected void onWork(@Nonnull Block block, @Nonnull BlockMenu blockMenu) {
        final NetworkRoot root = getRoot(blockMenu);
        if (root == null) {
            return;
        }

        for (int slot : INPUT_SLOTS) {
            final ItemStack itemStack = blockMenu.getItemInSlot(slot);
            if (itemStack != null && itemStack.getType() != Material.AIR) {
                root.addItemStack(itemStack);
            }
        }

        pickUpItems(blockMenu);
    }

    private void pickUpItems(@Nonnull BlockMenu blockMenu) {
        final String owner = BlockStorage.getLocationInfo(blockMenu.getLocation(), OWNER_KEY);
        if (owner == null) {
            return;
        }
        final OfflinePlayer player;
        try {
            player = Bukkit.getOfflinePlayer(UUID.fromString(owner));
        } catch (IllegalArgumentException e) {
            return;
        }

        final Location center = blockMenu.getLocation().clone().add(0.5, 0.5, 0.5);
        final int range = this.vacuumRange.getValue();

        for (Entity entity : center.getWorld().getNearbyEntities(center, range, range, range, Item.class::isInstance)) {
            final int freeSlot = firstEmptySlot(blockMenu);
            if (freeSlot < 0) {
                return;
            }
            final Item item = (Item) entity;
            if (item.getPickupDelay() > 0 || SlimefunUtils.hasNoPickupFlag(item) || !item.isValid()) {
                continue;
            }
            final ItemStack itemStack = item.getItemStack();
            if (!isAllowed(blockMenu, itemStack)
                || !Slimefun.getProtectionManager().hasPermission(player, item.getLocation(), Interaction.INTERACT_ENTITY)) {
                continue;
            }
            blockMenu.replaceExistingItem(freeSlot, itemStack.clone());
            item.remove();
        }
    }

    private static int firstEmptySlot(@Nonnull BlockMenu blockMenu) {
        for (int slot : INPUT_SLOTS) {
            final ItemStack itemStack = blockMenu.getItemInSlot(slot);
            if (itemStack == null || itemStack.getType() == Material.AIR) {
                return slot;
            }
        }
        return -1;
    }

    private static boolean isAllowed(@Nonnull BlockMenu blockMenu, @Nonnull ItemStack itemStack) {
        final boolean whitelist = isWhitelist(blockMenu.getLocation());
        final boolean materialMatch = isMaterialMatch(blockMenu.getLocation());
        boolean matched = false;
        for (int slot : FILTER_SLOTS) {
            final ItemStack filter = blockMenu.getItemInSlot(slot);
            if (filter == null || filter.getType() == Material.AIR) {
                continue;
            }
            if (materialMatch ? filter.getType() == itemStack.getType() : StackUtils.itemsMatch(filter, itemStack)) {
                matched = true;
                break;
            }
        }
        return whitelist == matched;
    }

    private static boolean isWhitelist(@Nonnull Location location) {
        return "true".equals(BlockStorage.getLocationInfo(location, WHITELIST_KEY));
    }

    private static boolean isMaterialMatch(@Nonnull Location location) {
        return "true".equals(BlockStorage.getLocationInfo(location, MATERIAL_MATCH_KEY));
    }

    private static void updateIcons(@Nonnull BlockMenu menu) {
        final boolean whitelist = isWhitelist(menu.getLocation());
        final boolean materialMatch = isMaterialMatch(menu.getLocation());
        menu.replaceExistingItem(FILTER_MODE_SLOT, CustomItemStack.create(
            whitelist ? Material.WHITE_WOOL : Material.BLACK_WOOL,
            Theme.CLICK_INFO + "Filter: " + Theme.PASSIVE + (whitelist ? "Whitelist" : "Blacklist"),
            Theme.PASSIVE + (whitelist ? "Only items in the filter are picked up." : "Items in the filter are left alone."),
            Theme.CLICK_INFO + "Click to switch"
        ));
        menu.replaceExistingItem(MATCH_MODE_SLOT, CustomItemStack.create(
            materialMatch ? Material.STONE : Material.NAME_TAG,
            Theme.CLICK_INFO + "Match: " + Theme.PASSIVE + (materialMatch ? "Material only" : "Exact item"),
            Theme.CLICK_INFO + "Click to switch"
        ));
    }

    @Override
    public void postRegister() {
        new BlockMenuPreset(this.getId(), this.getItemName()) {

            @Override
            public void init() {
                setSize(45);
                drawBackground(BACKGROUND_SLOTS);
                drawBackground(FILTER_LABEL, SPLIT_SLOTS);
                addItem(FILTER_MODE_SLOT, CustomItemStack.create(Material.BLACK_WOOL, Theme.CLICK_INFO + "Filter"), (p, s, i, a) -> false);
                addItem(MATCH_MODE_SLOT, CustomItemStack.create(Material.NAME_TAG, Theme.CLICK_INFO + "Match"), (p, s, i, a) -> false);
            }

            @Override
            public void newInstance(@Nonnull BlockMenu menu, @Nonnull Block b) {
                menu.addMenuClickHandler(FILTER_MODE_SLOT, (p, s, i, a) -> {
                    BlockStorage.addBlockInfo(menu.getLocation(), WHITELIST_KEY, String.valueOf(!isWhitelist(menu.getLocation())));
                    updateIcons(menu);
                    return false;
                });
                menu.addMenuClickHandler(MATCH_MODE_SLOT, (p, s, i, a) -> {
                    BlockStorage.addBlockInfo(menu.getLocation(), MATERIAL_MATCH_KEY, String.valueOf(!isMaterialMatch(menu.getLocation())));
                    updateIcons(menu);
                    return false;
                });
                updateIcons(menu);
            }

            @Override
            public boolean canOpen(@Nonnull Block block, @Nonnull Player player) {
                return canOpenMenu(block, player);
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                return flow == ItemTransportFlow.INSERT ? INPUT_SLOTS : new int[0];
            }
        };
    }
}
