package io.github.sefiraat.networks.slimefun.network.expansion;

import io.github.sefiraat.networks.Networks;
import io.github.sefiraat.networks.slimefun.network.NetworkDirectional;
import io.github.sefiraat.networks.slimefun.network.NetworkObject;
import io.github.sefiraat.networks.utils.Keys;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.core.handlers.BlockBreakHandler;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import io.github.thebusybiscuit.slimefun4.utils.ChestMenuUtils;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import me.mrCookieSlime.Slimefun.api.item_transport.ItemTransportFlow;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Facing Preset Tool. Directional network items (pushers, grabbers, transfers, outlets...) put in its
 * 27 slots are stamped with a direction; when such an item is placed, the block starts out facing that way.
 * AUTO picks the block it was placed against, or else the only neighbouring machine it can work with.
 */
public class FacingPresetTool extends SlimefunItem {

    public static final NamespacedKey PRESET_KEY = Keys.newKey("facing_preset");
    private static final String LORE_PREFIX = "Preset facing: ";
    private static final int[] ITEM_SLOTS = {
        0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26
    };
    private static final int[] BACKGROUND = {27, 29, 30, 32, 34, 35, 37, 39, 40, 41, 43, 44};
    private static final int HELP_SLOT = 33;

    public enum Preset {
        NORTH, SOUTH, WEST, EAST, UP, DOWN, AUTO
    }

    private static int slotOf(@Nonnull Preset preset) {
        return switch (preset) {
            case NORTH -> 28;
            case SOUTH -> 46;
            case WEST -> 36;
            case EAST -> 38;
            case UP -> 31;
            case DOWN -> 49;
            case AUTO -> 42;
        };
    }

    @ParametersAreNonnullByDefault
    public FacingPresetTool(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe);
    }

    @Override
    public void preRegister() {
        addItemHandler(new BlockBreakHandler(false, false) {
            @Override
            @ParametersAreNonnullByDefault
            public void onPlayerBreak(BlockBreakEvent event, ItemStack item, List<ItemStack> drops) {
                final BlockMenu menu = BlockStorage.getInventory(event.getBlock());
                if (menu != null) {
                    menu.dropItems(event.getBlock().getLocation(), ITEM_SLOTS);
                }
            }
        });
    }

    @Override
    public void postRegister() {
        new BlockMenuPreset(this.getId(), this.getItemName()) {
            @Override
            public void init() {
                setSize(54);
                drawBackground(BACKGROUND);
                drawBackground(new int[]{45, 47, 48, 50, 51, 52, 53});
                addItem(HELP_SLOT, CustomItemStack.create(Material.BOOK, Theme.CLICK_INFO + "How to use",
                    Theme.PASSIVE + "Put directional network items above,",
                    Theme.PASSIVE + "then click a direction. When placed,",
                    Theme.PASSIVE + "they start out facing that way.",
                    Theme.PASSIVE + "AUTO faces the block you place it against."
                ), ChestMenuUtils.getEmptyClickHandler());
                for (Preset preset : Preset.values()) {
                    addItem(slotOf(preset), button(preset), ChestMenuUtils.getEmptyClickHandler());
                }
            }

            @Override
            public void newInstance(@Nonnull BlockMenu menu, @Nonnull Block block) {
                for (Preset preset : Preset.values()) {
                    menu.addMenuClickHandler(slotOf(preset), (player, slot, item, action) -> {
                        stamp(player, menu, preset);
                        return false;
                    });
                }
            }

            @Override
            public boolean canOpen(@Nonnull Block block, @Nonnull Player player) {
                return player.hasPermission("slimefun.inventory.bypass")
                    || (FacingPresetTool.this.canUse(player, false)
                    && Slimefun.getProtectionManager().hasPermission(player, block.getLocation(), Interaction.INTERACT_BLOCK));
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                return new int[0];
            }
        };
    }

    private static ItemStack button(@Nonnull Preset preset) {
        return CustomItemStack.create(Material.GREEN_STAINED_GLASS_PANE, Theme.CLICK_INFO + "Face " + preset.name());
    }

    private static void stamp(@Nonnull Player player, @Nonnull BlockMenu menu, @Nonnull Preset preset) {
        int stamped = 0;
        for (int slot : ITEM_SLOTS) {
            final ItemStack item = menu.getItemInSlot(slot);
            if (item == null || !(SlimefunItem.getByItem(item) instanceof NetworkDirectional)) {
                continue;
            }
            final ItemMeta meta = item.getItemMeta();
            meta.getPersistentDataContainer().set(PRESET_KEY, PersistentDataType.STRING, preset.name());
            final List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
            lore.removeIf(line -> line.contains(LORE_PREFIX));
            lore.add(Theme.CLICK_INFO + LORE_PREFIX + Theme.PASSIVE + preset.name());
            meta.setLore(lore);
            item.setItemMeta(meta);
            menu.replaceExistingItem(slot, item);
            stamped++;
        }
        player.sendMessage(stamped > 0
            ? Theme.SUCCESS + "Set " + stamped + " stack(s) to face " + preset.name() + " when placed."
            : Theme.ERROR + "Put directional network items in the slots first.");
    }

    @Nullable
    public static Preset getPreset(@Nullable ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }
        final String value = item.getItemMeta().getPersistentDataContainer().get(PRESET_KEY, PersistentDataType.STRING);
        if (value == null) {
            return null;
        }
        try {
            return Preset.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Applies the preset of a placed item once Slimefun has created the block.
     */
    public static class PlaceListener implements Listener {
        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onPlace(BlockPlaceEvent event) {
            final Preset preset = getPreset(event.getItemInHand());
            if (preset == null) {
                return;
            }
            final Block block = event.getBlockPlaced();
            final Block against = event.getBlockAgainst();
            final Player player = event.getPlayer();
            Bukkit.getScheduler().runTask(Networks.getInstance(), () -> {
                if (!(BlockStorage.check(block) instanceof NetworkDirectional directional)) {
                    return;
                }
                final BlockMenu menu = BlockStorage.getInventory(block);
                if (menu == null) {
                    return;
                }
                final BlockFace face = preset == Preset.AUTO ? autoFace(block, against, directional) : BlockFace.valueOf(preset.name());
                if (face == null) {
                    player.sendMessage(Theme.WARNING + "Could not pick a facing automatically; set it in the block's menu.");
                    return;
                }
                directional.setDirection(menu, face);
            });
        }
    }

    @Nullable
    private static BlockFace autoFace(@Nonnull Block block, @Nonnull Block against, @Nonnull NetworkDirectional directional) {
        final boolean vanilla = directional.getId().contains("VANILLA");
        if (!against.equals(block) && works(against, vanilla)) {
            return block.getFace(against);
        }
        BlockFace found = null;
        for (BlockFace face : new BlockFace[]{BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST, BlockFace.UP, BlockFace.DOWN}) {
            if (works(block.getRelative(face), vanilla)) {
                if (found != null) {
                    // More than one candidate: let the player decide
                    return null;
                }
                found = face;
            }
        }
        return found;
    }

    private static boolean works(@Nonnull Block target, boolean vanilla) {
        final Location location = target.getLocation();
        if (vanilla) {
            return !BlockStorage.hasBlockInfo(location) && target.getState() instanceof Container;
        }
        final SlimefunItem item = BlockStorage.check(location);
        return item != null && !(item instanceof NetworkObject) && BlockStorage.getInventory(location) != null;
    }
}
