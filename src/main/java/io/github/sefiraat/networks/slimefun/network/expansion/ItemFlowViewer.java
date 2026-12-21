package io.github.sefiraat.networks.slimefun.network.expansion;

import io.github.sefiraat.networks.NetworkStorage;
import io.github.sefiraat.networks.network.ItemFlowRecorder;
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
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.text.DateFormat;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * While connected, the network counts every item stored into it and taken out of it; this block shows
 * those totals per item, most recently moved first. Breaking it (or pressing Clear) resets the counts.
 */
public class ItemFlowViewer extends NetworkObject {

    private static final int[] DISPLAY_SLOTS = {
        0, 1, 2, 3, 4, 5, 6, 7, 9, 10, 11, 12, 13, 14, 15, 16, 18, 19, 20, 21, 22, 23, 24, 25,
        27, 28, 29, 30, 31, 32, 33, 34, 36, 37, 38, 39, 40, 41, 42, 43, 45, 46, 47, 48, 49, 50, 51, 52
    };
    private static final int[] BACKGROUND = {8, 26, 35};
    private static final int CLEAR_SLOT = 17;
    private static final int PAGE_PREVIOUS = 44;
    private static final int PAGE_NEXT = 53;
    private static final Map<Location, Integer> PAGES = new ConcurrentHashMap<>();
    private static final DateFormat TIME = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM, Locale.US);

    @ParametersAreNonnullByDefault
    public ItemFlowViewer(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe, NodeType.FLOW_VIEWER);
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

    @Nullable
    private static Location controllerOf(@Nonnull Location location) {
        final NodeDefinition definition = NetworkStorage.getAllNetworkObjects().get(location);
        if (definition == null || definition.getNode() == null) {
            return null;
        }
        return definition.getNode().getRoot().getController();
    }

    @Override
    protected void onBreak(@Nonnull BlockBreakEvent event) {
        ItemFlowRecorder.clear(controllerOf(event.getBlock().getLocation()));
        super.onBreak(event);
    }

    private static void refresh(@Nonnull BlockMenu menu) {
        final Location location = menu.getLocation();
        final Location controller = controllerOf(location);
        final List<ItemFlowRecorder.Entry> entries = ItemFlowRecorder.getEntries(controller);
        final int pages = Math.max(1, (entries.size() + DISPLAY_SLOTS.length - 1) / DISPLAY_SLOTS.length);
        final int page = Math.min(PAGES.getOrDefault(location, 0), pages - 1);
        PAGES.put(location, page);
        final NumberFormat format = NumberFormat.getIntegerInstance(Locale.US);
        for (int i = 0; i < DISPLAY_SLOTS.length; i++) {
            final int index = page * DISPLAY_SLOTS.length + i;
            if (index >= entries.size()) {
                menu.replaceExistingItem(DISPLAY_SLOTS[i], null);
                continue;
            }
            final ItemFlowRecorder.Entry entry = entries.get(index);
            final ItemStack icon = entry.getItem();
            final ItemMeta meta = icon.getItemMeta();
            final List<String> lore = new ArrayList<>();
            lore.add("");
            lore.add(Theme.CLICK_INFO + "Stored into network: " + Theme.SUCCESS + format.format(entry.getIn()));
            lore.add(Theme.CLICK_INFO + "Taken out: " + Theme.ERROR + format.format(entry.getOut()));
            lore.add(Theme.CLICK_INFO + "Net: " + Theme.PASSIVE + format.format(entry.getIn() - entry.getOut()));
            lore.add(Theme.CLICK_INFO + "Last moved: " + Theme.PASSIVE + TIME.format(new Date(entry.getLastMoved())));
            meta.setLore(lore);
            icon.setItemMeta(meta);
            menu.replaceExistingItem(DISPLAY_SLOTS[i], icon);
        }
        menu.replaceExistingItem(CLEAR_SLOT, CustomItemStack.create(Material.LAVA_BUCKET, Theme.CLICK_INFO + "Clear",
            Theme.PASSIVE + (controller == null ? "Not connected to a network." : "Counting since " + TIME.format(new Date(ItemFlowRecorder.getSince(controller)))),
            Theme.PASSIVE + "Click to reset the counts."));
        menu.replaceExistingItem(PAGE_PREVIOUS, CustomItemStack.create(Material.RED_STAINED_GLASS_PANE,
            Theme.CLICK_INFO + "Previous page", Theme.PASSIVE + "Page " + (page + 1) + " of " + pages));
        menu.replaceExistingItem(PAGE_NEXT, CustomItemStack.create(Material.GREEN_STAINED_GLASS_PANE,
            Theme.CLICK_INFO + "Next page", Theme.PASSIVE + "Page " + (page + 1) + " of " + pages));
    }

    @Override
    public void postRegister() {
        new BlockMenuPreset(this.getId(), this.getItemName()) {
            @Override
            public void init() {
                setSize(54);
                drawBackground(BACKGROUND);
                addItem(CLEAR_SLOT, ChestMenuUtils.getBackground(), ChestMenuUtils.getEmptyClickHandler());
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
                for (int slot : DISPLAY_SLOTS) {
                    menu.addMenuClickHandler(slot, ChestMenuUtils.getEmptyClickHandler());
                }
                menu.addMenuClickHandler(CLEAR_SLOT, (player, slot, item, action) -> {
                    ItemFlowRecorder.clear(controllerOf(location));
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
                    || (ItemFlowViewer.this.canUse(player, false)
                    && Slimefun.getProtectionManager().hasPermission(player, block.getLocation(), Interaction.INTERACT_BLOCK));
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                return new int[0];
            }
        };
    }
}
