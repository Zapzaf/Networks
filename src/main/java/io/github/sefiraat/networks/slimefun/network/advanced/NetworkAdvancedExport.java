package io.github.sefiraat.networks.slimefun.network.advanced;

import io.github.sefiraat.networks.network.NetworkRoot;
import io.github.sefiraat.networks.network.NodeType;
import io.github.sefiraat.networks.slimefun.network.transfer.TransferLogic;
import io.github.sefiraat.networks.slimefun.network.transfer.TransferTarget;
import io.github.sefiraat.networks.slimefun.network.transfer.TransportMode;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import me.mrCookieSlime.Slimefun.api.item_transport.ItemTransportFlow;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * A Network Export with 18 template slots and 18 output slots. Each template asks for as many
 * items as the template stack holds; cargo can take them from the output slots.
 */
public class NetworkAdvancedExport extends TickingNetworkObject {

    private static final int[] TEMPLATE_SLOTS = {
        0, 1, 2, 3, 4, 5, 6, 7, 8,
        9, 10, 11, 12, 13, 14, 15, 16, 17
    };
    private static final int[] OUTPUT_SLOTS = {
        27, 28, 29, 30, 31, 32, 33, 34, 35,
        36, 37, 38, 39, 40, 41, 42, 43, 44
    };
    private static final int[] BACKGROUND_SLOTS = {18, 19, 20, 21, 23, 24, 25, 26, 45, 46, 47, 48, 50, 51, 52, 53};
    private static final int TEMPLATE_LABEL_SLOT = 22;
    private static final int OUTPUT_LABEL_SLOT = 49;

    private static final ItemStack TEMPLATE_LABEL = CustomItemStack.create(
        Material.BLUE_STAINED_GLASS_PANE,
        Theme.PASSIVE + "Templates above",
        Theme.PASSIVE + "Each asks for as many items as its stack holds."
    );
    private static final ItemStack OUTPUT_LABEL = CustomItemStack.create(
        Material.ORANGE_STAINED_GLASS_PANE,
        Theme.PASSIVE + "Output above"
    );

    public NetworkAdvancedExport(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe, NodeType.EXPORT);
        for (int slot : TEMPLATE_SLOTS) {
            this.getSlotsToDrop().add(slot);
        }
        for (int slot : OUTPUT_SLOTS) {
            this.getSlotsToDrop().add(slot);
        }
    }

    @Override
    protected void onWork(@Nonnull Block block, @Nonnull BlockMenu blockMenu) {
        final NetworkRoot root = getRoot(blockMenu);
        if (root == null) {
            return;
        }

        final TransferTarget outputs = new OutputSlots(blockMenu);
        for (int slot : TEMPLATE_SLOTS) {
            final ItemStack template = blockMenu.getItemInSlot(slot);
            if (template == null || template.getType() == Material.AIR) {
                continue;
            }
            TransferLogic.push(root, outputs, new ItemStack[]{template}, TransportMode.NONE, template.getAmount(), blockMenu.getLocation());
        }
    }

    @Override
    public void postRegister() {
        new BlockMenuPreset(this.getId(), this.getItemName()) {

            @Override
            public void init() {
                setSize(54);
                drawBackground(BACKGROUND_SLOTS);
                drawBackground(TEMPLATE_LABEL, new int[]{TEMPLATE_LABEL_SLOT});
                drawBackground(OUTPUT_LABEL, new int[]{OUTPUT_LABEL_SLOT});
            }

            @Override
            public boolean canOpen(@Nonnull Block block, @Nonnull Player player) {
                return canOpenMenu(block, player);
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                return flow == ItemTransportFlow.WITHDRAW ? OUTPUT_SLOTS : new int[0];
            }
        };
    }

    /** The export's own output slots, as a target for the network to push into. */
    private static final class OutputSlots extends TransferTarget {
        private final BlockMenu menu;

        private OutputSlots(@Nonnull BlockMenu menu) {
            this.menu = menu;
        }

        @Nonnull
        @Override
        public int[] getInsertSlots(@Nonnull ItemStack template) {
            return OUTPUT_SLOTS;
        }

        @Nonnull
        @Override
        public int[] getWithdrawSlots() {
            return new int[0];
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
}
