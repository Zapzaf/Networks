package io.github.sefiraat.networks.slimefun.network.transfer;

import com.bgsoftware.wildchests.api.WildChestsAPI;
import io.github.sefiraat.networks.Networks;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.item_transport.ItemTransportFlow;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.inventory.BrewerInventory;
import org.bukkit.inventory.FurnaceInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * A machine a transfer works on: a Slimefun block menu, or a vanilla container.
 */
public abstract class TransferTarget {

    private static final int[] NO_SLOTS = new int[0];

    /**
     * @return The slots the template may be put into
     */
    @Nonnull
    public abstract int[] getInsertSlots(@Nonnull ItemStack template);

    /**
     * @return The slots items may be taken out of
     */
    @Nonnull
    public abstract int[] getWithdrawSlots();

    @Nullable
    public abstract ItemStack getItem(int slot);

    public abstract void setItem(int slot, @Nullable ItemStack itemStack);

    public void markDirty() {
    }

    @Nullable
    public static TransferTarget ofSlimefun(@Nonnull Location location) {
        final BlockMenu menu = BlockStorage.getInventory(location);
        return menu == null ? null : new SlimefunTarget(menu);
    }

    /**
     * @return A vanilla container at this block, or null if there is none or it is a WildChests chest
     */
    @Nullable
    public static TransferTarget ofVanilla(@Nonnull Block block) {
        // A Slimefun block is never handled as a vanilla container
        if (BlockStorage.hasBlockInfo(block)) {
            return null;
        }
        final BlockState state = block.getState(false);
        if (!(state instanceof InventoryHolder holder)) {
            return null;
        }
        if (Networks.getSupportedPluginManager().isWildChests()
            && WildChestsAPI.getChest(block.getLocation()) != null) {
            return null;
        }
        return new VanillaTarget(holder.getInventory());
    }

    private static final class SlimefunTarget extends TransferTarget {
        private final BlockMenu menu;

        private SlimefunTarget(@Nonnull BlockMenu menu) {
            this.menu = menu;
        }

        @Nonnull
        @Override
        public int[] getInsertSlots(@Nonnull ItemStack template) {
            final int[] slots = menu.getPreset().getSlotsAccessedByItemTransport(menu, ItemTransportFlow.INSERT, template);
            return slots == null ? NO_SLOTS : slots;
        }

        @Nonnull
        @Override
        public int[] getWithdrawSlots() {
            final int[] slots = menu.getPreset().getSlotsAccessedByItemTransport(menu, ItemTransportFlow.WITHDRAW, null);
            return slots == null ? NO_SLOTS : slots;
        }

        @Nullable
        @Override
        public ItemStack getItem(int slot) {
            return menu.getItemInSlot(slot);
        }

        @Override
        public void setItem(int slot, @Nullable ItemStack itemStack) {
            menu.replaceExistingItem(slot, itemStack);
        }

        @Override
        public void markDirty() {
            menu.markDirty();
        }
    }

    private static final class VanillaTarget extends TransferTarget {
        private static final int[] FURNACE_INPUT = new int[]{0};
        private static final int[] FURNACE_FUEL = new int[]{1};
        private static final int[] FURNACE_OUTPUT = new int[]{2};
        private static final int[] BREWER_BOTTLES = new int[]{0, 1, 2};
        private static final int[] BREWER_INGREDIENT = new int[]{3};
        private static final int[] BREWER_FUEL = new int[]{4};

        private final Inventory inventory;
        private final int[] allSlots;

        private VanillaTarget(@Nonnull Inventory inventory) {
            this.inventory = inventory;
            this.allSlots = new int[inventory.getSize()];
            for (int i = 0; i < allSlots.length; i++) {
                allSlots[i] = i;
            }
        }

        @Nonnull
        @Override
        public int[] getInsertSlots(@Nonnull ItemStack template) {
            if (inventory instanceof FurnaceInventory) {
                return template.getType().isFuel() && !template.getType().isEdible() ? FURNACE_FUEL : FURNACE_INPUT;
            }
            if (inventory instanceof BrewerInventory) {
                final Material type = template.getType();
                if (type == Material.BLAZE_POWDER) {
                    return BREWER_FUEL;
                }
                if (type == Material.POTION || type == Material.SPLASH_POTION || type == Material.LINGERING_POTION
                    || type == Material.GLASS_BOTTLE) {
                    return BREWER_BOTTLES;
                }
                return BREWER_INGREDIENT;
            }
            return allSlots;
        }

        @Nonnull
        @Override
        public int[] getWithdrawSlots() {
            if (inventory instanceof FurnaceInventory furnace) {
                final ItemStack fuel = furnace.getFuel();
                // An empty bucket left by lava fuel is taken out with the result
                return fuel != null && fuel.getType() == Material.BUCKET ? new int[]{2, 1} : FURNACE_OUTPUT;
            }
            if (inventory instanceof BrewerInventory) {
                return finishedPotionSlots();
            }
            return allSlots;
        }

        @Nonnull
        private int[] finishedPotionSlots() {
            int count = 0;
            final int[] found = new int[3];
            for (int slot : BREWER_BOTTLES) {
                final ItemStack stack = inventory.getItem(slot);
                if (stack != null && stack.getItemMeta() instanceof PotionMeta meta
                    && meta.getBasePotionType() != PotionType.WATER) {
                    found[count++] = slot;
                }
            }
            final int[] result = new int[count];
            System.arraycopy(found, 0, result, 0, count);
            return result;
        }

        @Nullable
        @Override
        public ItemStack getItem(int slot) {
            return inventory.getItem(slot);
        }

        @Override
        public void setItem(int slot, @Nullable ItemStack itemStack) {
            inventory.setItem(slot, itemStack == null || itemStack.getAmount() <= 0 ? null : itemStack);
        }
    }
}
