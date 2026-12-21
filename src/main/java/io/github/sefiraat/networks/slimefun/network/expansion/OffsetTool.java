package io.github.sefiraat.networks.slimefun.network.expansion;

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
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.FaceAttachable;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;

/**
 * The Offset Tool (a grindstone). It moves items from the machine behind it into the machine in front of it,
 * putting the item from the source's n-th output slot into the target's (n + offset)-th input slot.
 * The direction comes from how the grindstone is placed: on the floor it moves items upwards, on the
 * ceiling downwards, on a wall away from the wall.
 */
public class OffsetTool extends SlimefunItem {

    public static final String OFFSET_KEY = "offset";
    public static final int MAX_OFFSET = 53;
    private static final int DECREASE_SLOT = 3;
    private static final int SHOW_SLOT = 4;
    private static final int INCREASE_SLOT = 5;

    @ParametersAreNonnullByDefault
    public OffsetTool(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe);
    }

    @Override
    public void preRegister() {
        addItemHandler(new BlockTicker() {
            @Override
            public boolean isSynchronized() {
                return true;
            }

            @Override
            public void tick(Block block, SlimefunItem item, Config data) {
                move(block);
            }
        });
    }

    /**
     * @return the side items are taken from; the target is the opposite side. Null if the block is not a placed grindstone.
     */
    @Nullable
    public static BlockFace getSourceFace(@Nonnull BlockData data) {
        if (!(data instanceof FaceAttachable attachable)) {
            return null;
        }
        return switch (attachable.getAttachedFace()) {
            case FLOOR -> BlockFace.DOWN;
            case CEILING -> BlockFace.UP;
            case WALL -> data instanceof Directional directional ? directional.getFacing().getOppositeFace() : null;
        };
    }

    public static int getOffset(@Nonnull Block block) {
        final String value = BlockStorage.getLocationInfo(block.getLocation(), OFFSET_KEY);
        if (value == null) {
            return 0;
        }
        try {
            return Math.max(-MAX_OFFSET, Math.min(MAX_OFFSET, Integer.parseInt(value)));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static void move(@Nonnull Block block) {
        final BlockFace sourceFace = getSourceFace(block.getBlockData());
        if (sourceFace == null) {
            return;
        }
        final BlockMenu from = BlockStorage.getInventory(block.getRelative(sourceFace));
        final BlockMenu to = BlockStorage.getInventory(block.getRelative(sourceFace.getOppositeFace()));
        if (from == null || to == null || from == to) {
            return;
        }

        final int offset = getOffset(block);
        final int[] fromSlots = from.getPreset().getSlotsAccessedByItemTransport(from, ItemTransportFlow.WITHDRAW, null);
        for (int i = 0; i < fromSlots.length; i++) {
            final ItemStack item = from.getItemInSlot(fromSlots[i]);
            if (item == null || item.getType().isAir()) {
                continue;
            }
            final int[] toSlots = to.getPreset().getSlotsAccessedByItemTransport(to, ItemTransportFlow.INSERT, item);
            final int target = i + offset;
            if (target < 0 || target >= toSlots.length) {
                continue;
            }
            final ItemStack rest = to.pushItem(item.clone(), toSlots[target]);
            final int moved = item.getAmount() - (rest == null ? 0 : rest.getAmount());
            if (moved > 0) {
                from.consumeItem(fromSlots[i], moved);
            }
        }
    }

    private static ItemStack showIcon(int offset) {
        return CustomItemStack.create(Material.COMPARATOR, Theme.CLICK_INFO + "Offset: " + Theme.PASSIVE + offset,
            Theme.PASSIVE + "Source output slot n goes to",
            Theme.PASSIVE + "target input slot n + offset."
        );
    }

    private static void changeOffset(@Nonnull BlockMenu menu, int change) {
        final int offset = Math.max(-MAX_OFFSET, Math.min(MAX_OFFSET, getOffset(menu.getBlock()) + change));
        BlockStorage.addBlockInfo(menu.getBlock(), OFFSET_KEY, String.valueOf(offset));
        menu.replaceExistingItem(SHOW_SLOT, showIcon(offset));
    }

    @Override
    public void postRegister() {
        new BlockMenuPreset(this.getId(), this.getItemName()) {
            @Override
            public void init() {
                setSize(9);
                drawBackground(new int[]{0, 1, 2, 6, 7, 8});
                addItem(DECREASE_SLOT, CustomItemStack.create(Material.RED_STAINED_GLASS_PANE, Theme.CLICK_INFO + "Offset -1",
                    Theme.PASSIVE + "Shift-click: -10"), ChestMenuUtils.getEmptyClickHandler());
                addItem(SHOW_SLOT, showIcon(0), ChestMenuUtils.getEmptyClickHandler());
                addItem(INCREASE_SLOT, CustomItemStack.create(Material.LIME_STAINED_GLASS_PANE, Theme.CLICK_INFO + "Offset +1",
                    Theme.PASSIVE + "Shift-click: +10"), ChestMenuUtils.getEmptyClickHandler());
            }

            @Override
            public void newInstance(@Nonnull BlockMenu menu, @Nonnull Block block) {
                menu.replaceExistingItem(SHOW_SLOT, showIcon(getOffset(block)));
                menu.addMenuClickHandler(DECREASE_SLOT, (player, slot, item, action) -> {
                    changeOffset(menu, action.isShiftClicked() ? -10 : -1);
                    return false;
                });
                menu.addMenuClickHandler(INCREASE_SLOT, (player, slot, item, action) -> {
                    changeOffset(menu, action.isShiftClicked() ? 10 : 1);
                    return false;
                });
            }

            @Override
            public boolean canOpen(@Nonnull Block block, @Nonnull Player player) {
                return player.hasPermission("slimefun.inventory.bypass")
                    || (OffsetTool.this.canUse(player, false)
                    && Slimefun.getProtectionManager().hasPermission(player, block.getLocation(), Interaction.INTERACT_BLOCK));
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                return new int[0];
            }
        };
    }
}
