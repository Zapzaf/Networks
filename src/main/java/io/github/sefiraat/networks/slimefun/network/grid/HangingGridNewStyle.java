package io.github.sefiraat.networks.slimefun.network.grid;

import io.github.sefiraat.networks.NetworkStorage;
import io.github.sefiraat.networks.network.NodeDefinition;
import io.github.sefiraat.networks.utils.Keys;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

/**
 * A new-style grid in an item frame. Hang it on a network block: it joins that network without taking
 * a block of its own. Its data lives in Slimefun's block storage at the space the frame occupies.
 * Right click to open, sneak + right click to take it down.
 * <p>
 * Slimefun only ticks items that are blocks, so the frame item itself is a plain item; the grid that
 * runs in the frame's space is the hidden {@link FrameGrid}.
 */
public class HangingGridNewStyle extends SlimefunItem {

    public static final NamespacedKey FRAME_KEY = Keys.newKey("hanging_grid");

    private final FrameGrid frameGrid;

    @ParametersAreNonnullByDefault
    public HangingGridNewStyle(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe, FrameGrid frameGrid) {
        super(itemGroup, item, recipeType, recipe);
        this.frameGrid = frameGrid;
    }

    @Nonnull
    public FrameGrid getFrameGrid() {
        return frameGrid;
    }

    /**
     * The grid stored at the space a hanging grid's frame occupies.
     */
    public static class FrameGrid extends NetworkGridNewStyle {
        @ParametersAreNonnullByDefault
        public FrameGrid(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
            super(itemGroup, item, recipeType, recipe);
        }
    }

    @Nullable
    private static HangingGridNewStyle gridOf(@Nonnull Entity entity) {
        if (!(entity instanceof ItemFrame frame)) {
            return null;
        }
        final String id = frame.getPersistentDataContainer().get(FRAME_KEY, PersistentDataType.STRING);
        return id != null && SlimefunItem.getById(id) instanceof HangingGridNewStyle grid ? grid : null;
    }

    @Nonnull
    private static Location spaceOf(@Nonnull Entity frame) {
        return frame.getLocation().getBlock().getLocation();
    }

    /**
     * Takes the grid down: drops the grid and the item in its input slot, clears its data, removes the frame.
     */
    public void takeDown(@Nonnull ItemFrame frame) {
        final Location location = spaceOf(frame);
        final BlockMenu menu = BlockStorage.getInventory(location);
        if (menu != null) {
            for (int slot : frameGrid.getSlotsToDrop()) {
                menu.dropItems(location, slot);
            }
            menu.close();
        }
        BlockStorage.clearBlockInfo(location);
        frame.remove();
        location.getWorld().dropItemNaturally(location.clone().add(0.5, 0.5, 0.5), getItem().clone());
    }

    public static class FrameListener implements Listener {

        private static boolean connectsTwoControllers(@Nonnull Location space) {
            Location controller = null;
            for (org.bukkit.block.BlockFace face : new org.bukkit.block.BlockFace[]{org.bukkit.block.BlockFace.UP, org.bukkit.block.BlockFace.DOWN,
                org.bukkit.block.BlockFace.NORTH, org.bukkit.block.BlockFace.SOUTH, org.bukkit.block.BlockFace.EAST, org.bukkit.block.BlockFace.WEST}) {
                final NodeDefinition definition = NetworkStorage.getAllNetworkObjects().get(space.getBlock().getRelative(face).getLocation());
                if (definition == null || definition.getNode() == null) {
                    continue;
                }
                final Location found = definition.getNode().getRoot().getController();
                if (controller == null) {
                    controller = found;
                } else if (found != null && !controller.equals(found)) {
                    return true;
                }
            }
            return false;
        }

        @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
        public void onHang(HangingPlaceEvent event) {
            final ItemStack item = event.getItemStack();
            if (item == null || !(SlimefunItem.getByItem(item) instanceof HangingGridNewStyle grid)) {
                return;
            }
            final Player player = event.getPlayer();
            if (!(event.getEntity() instanceof ItemFrame frame)) {
                event.setCancelled(true);
                return;
            }
            final Block attached = event.getBlock();
            final Location space = attached.getRelative(event.getBlockFace()).getLocation();
            String problem = null;
            if (!NetworkStorage.getAllNetworkObjects().containsKey(attached.getLocation())) {
                problem = "Hang it on a network block.";
            } else if (BlockStorage.hasBlockInfo(space)) {
                problem = "Something already uses that space.";
            } else if (player != null && !Slimefun.getProtectionManager().hasPermission(player, space, Interaction.PLACE_BLOCK)) {
                problem = "You cannot build here.";
            } else if (player != null && !grid.canUse(player, true)) {
                problem = "";
            } else if (connectsTwoControllers(space)) {
                problem = "This placement would connect two controllers!";
            }
            if (problem != null) {
                event.setCancelled(true);
                if (player != null && !problem.isEmpty()) {
                    player.sendMessage(Theme.WARNING + problem);
                }
                return;
            }

            frame.getPersistentDataContainer().set(FRAME_KEY, PersistentDataType.STRING, grid.getId());
            frame.setItem(new ItemStack(Material.CRAFTER), false);
            frame.setFixed(true);
            BlockStorage.store(space.getBlock(), grid.getFrameGrid().getId());
            if (player != null) {
                BlockStorage.addBlockInfo(space, "owner", player.getUniqueId().toString());
            }
        }

        @EventHandler(priority = EventPriority.HIGH)
        public void onInteract(PlayerInteractEntityEvent event) {
            final HangingGridNewStyle grid = gridOf(event.getRightClicked());
            if (grid == null) {
                return;
            }
            event.setCancelled(true);
            final Player player = event.getPlayer();
            final ItemFrame frame = (ItemFrame) event.getRightClicked();
            final Location space = spaceOf(frame);
            if (player.isSneaking()) {
                if (Slimefun.getProtectionManager().hasPermission(player, space, Interaction.BREAK_BLOCK)) {
                    grid.takeDown(frame);
                }
                return;
            }
            final BlockMenu menu = BlockStorage.getInventory(space);
            if (menu != null && menu.getPreset().canOpen(space.getBlock(), player)) {
                menu.open(player);
            }
        }

        @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
        public void onDamage(EntityDamageEvent event) {
            if (gridOf(event.getEntity()) != null) {
                event.setCancelled(true);
            }
        }

        @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
        public void onBreak(HangingBreakEvent event) {
            final HangingGridNewStyle grid = gridOf(event.getEntity());
            if (grid == null) {
                return;
            }
            // Explosions or a removed support block: take the grid down properly instead of losing its data
            event.setCancelled(true);
            if (event.getCause() != HangingBreakEvent.RemoveCause.ENTITY) {
                grid.takeDown((ItemFrame) event.getEntity());
            }
        }

        @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
        public void onBlockPlace(BlockPlaceEvent event) {
            if (BlockStorage.check(event.getBlock()) instanceof FrameGrid) {
                event.setCancelled(true);
            }
        }
    }
}
