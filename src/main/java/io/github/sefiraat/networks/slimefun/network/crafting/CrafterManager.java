package io.github.sefiraat.networks.slimefun.network.crafting;

import io.github.sefiraat.networks.NetworkStorage;
import io.github.sefiraat.networks.network.NetworkRoot;
import io.github.sefiraat.networks.network.NodeDefinition;
import io.github.sefiraat.networks.network.NodeType;
import io.github.sefiraat.networks.slimefun.network.NetworkObject;
import io.github.sefiraat.networks.slimefun.network.grid.AbstractNewStyleGrid;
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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lists every auto crafter on the network with the item it makes. Click one to open it.
 */
public class CrafterManager extends NetworkObject {

    /**
     * The blueprint slot of the Network Auto Crafter and of the typed auto crafters.
     */
    private static final int CRAFTER_BLUEPRINT_SLOT = 10;

    private static final int[] DISPLAY_SLOTS = {
        0, 1, 2, 3, 4, 5, 6, 7, 9, 10, 11, 12, 13, 14, 15, 16, 18, 19, 20, 21, 22, 23, 24, 25,
        27, 28, 29, 30, 31, 32, 33, 34, 36, 37, 38, 39, 40, 41, 42, 43, 45, 46, 47, 48, 49, 50, 51, 52
    };
    private static final int[] BACKGROUND = {8, 17, 26, 35};
    private static final int PAGE_PREVIOUS = 44;
    private static final int PAGE_NEXT = 53;
    private static final Map<Location, Integer> PAGES = new ConcurrentHashMap<>();

    @ParametersAreNonnullByDefault
    public CrafterManager(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe, NodeType.CRAFTER_MANAGER);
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
     * The crafters on the manager's network, sorted by the name of what they make.
     */
    @Nonnull
    public static List<Location> getCrafters(@Nonnull Location managerLocation) {
        final NodeDefinition definition = NetworkStorage.getAllNetworkObjects().get(managerLocation);
        if (definition == null || definition.getNode() == null) {
            return List.of();
        }
        final NetworkRoot root = definition.getNode().getRoot();
        final List<Location> found = new ArrayList<>(root.getCrafters());
        found.sort(Comparator.<Location, String>comparing(location -> {
            final ItemStack made = madeBy(location);
            return made == null ? "~" : AbstractNewStyleGrid.nameOf(made);
        }).thenComparing(Location::toString));
        return found;
    }

    /**
     * What a crafter makes: its checked blueprint's output, else the blueprint itself. Null if empty.
     */
    @Nullable
    private static ItemStack madeBy(@Nonnull Location crafter) {
        final ItemStack output = TypedAutoCrafter.getLoadedOutput(crafter);
        if (output != null) {
            return output;
        }
        final BlockMenu menu = BlockStorage.getInventory(crafter);
        final ItemStack blueprint = menu == null ? null : menu.getItemInSlot(CRAFTER_BLUEPRINT_SLOT);
        return blueprint == null || blueprint.getType() == Material.AIR ? null : blueprint.clone();
    }

    private static void refresh(@Nonnull BlockMenu menu) {
        final Location location = menu.getLocation();
        final List<Location> crafters = getCrafters(location);
        final int pages = Math.max(1, (crafters.size() + DISPLAY_SLOTS.length - 1) / DISPLAY_SLOTS.length);
        final int page = Math.min(PAGES.getOrDefault(location, 0), pages - 1);
        PAGES.put(location, page);
        for (int i = 0; i < DISPLAY_SLOTS.length; i++) {
            final int index = page * DISPLAY_SLOTS.length + i;
            final int slot = DISPLAY_SLOTS[i];
            if (index >= crafters.size()) {
                menu.replaceExistingItem(slot, null);
                menu.addMenuClickHandler(slot, ChestMenuUtils.getEmptyClickHandler());
                continue;
            }
            final Location crafter = crafters.get(index);
            final ItemStack made = madeBy(crafter);
            final ItemStack icon = made == null ? new ItemStack(Material.BARRIER) : made;
            icon.setAmount(1);
            final ItemMeta meta = icon.getItemMeta();
            if (made == null) {
                meta.setDisplayName(Theme.PASSIVE + "No blueprint");
            }
            final SlimefunItem crafterItem = BlockStorage.check(crafter);
            final List<String> lore = new ArrayList<>();
            lore.add("");
            lore.add(Theme.CLICK_INFO + "Crafter: " + Theme.PASSIVE + (crafterItem == null ? "?" : ChatColor.stripColor(crafterItem.getItemName())));
            lore.add(Theme.CLICK_INFO + "At: " + Theme.PASSIVE + crafter.getBlockX() + ", " + crafter.getBlockY() + ", " + crafter.getBlockZ());
            lore.add(Theme.CLICK_INFO + "Click: " + Theme.PASSIVE + "open this crafter");
            meta.setLore(lore);
            icon.setItemMeta(meta);
            menu.replaceExistingItem(slot, icon);
            menu.addMenuClickHandler(slot, (player, clicked, item, action) -> {
                open(player, crafter);
                return false;
            });
        }
        menu.replaceExistingItem(PAGE_PREVIOUS, CustomItemStack.create(Material.RED_STAINED_GLASS_PANE,
            Theme.CLICK_INFO + "Previous page", Theme.PASSIVE + "Page " + (page + 1) + " of " + pages));
        menu.replaceExistingItem(PAGE_NEXT, CustomItemStack.create(Material.GREEN_STAINED_GLASS_PANE,
            Theme.CLICK_INFO + "Next page", Theme.PASSIVE + "Page " + (page + 1) + " of " + pages));
    }

    private static void open(@Nonnull Player player, @Nonnull Location crafter) {
        final BlockMenu crafterMenu = BlockStorage.getInventory(crafter);
        if (crafterMenu == null) {
            return;
        }
        if (!player.hasPermission("slimefun.inventory.bypass") && !crafterMenu.getPreset().canOpen(crafter.getBlock(), player)) {
            player.sendMessage(Theme.ERROR + "You cannot open that crafter.");
            return;
        }
        crafterMenu.open(player);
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
                // Display only: no items may be moved in from the player inventory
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
                    || (CrafterManager.this.canUse(player, false)
                    && Slimefun.getProtectionManager().hasPermission(player, block.getLocation(), Interaction.INTERACT_BLOCK));
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                return new int[0];
            }
        };
    }
}
