package io.github.sefiraat.networks.slimefun.network.advanced;

import io.github.sefiraat.networks.network.NetworkRoot;
import io.github.sefiraat.networks.network.NodeType;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import me.mrCookieSlime.Slimefun.api.item_transport.ItemTransportFlow;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;

/**
 * A Network Import with a full double chest (54 slots) of input.
 */
public class NetworkAdvancedImport extends TickingNetworkObject {

    private static final int[] INPUT_SLOTS = new int[54];

    static {
        for (int i = 0; i < INPUT_SLOTS.length; i++) {
            INPUT_SLOTS[i] = i;
        }
    }

    public NetworkAdvancedImport(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe, NodeType.IMPORT);
        for (int slot : INPUT_SLOTS) {
            this.getSlotsToDrop().add(slot);
        }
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
    }

    @Override
    public void postRegister() {
        new BlockMenuPreset(this.getId(), this.getItemName()) {

            @Override
            public void init() {
                setSize(54);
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
