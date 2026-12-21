package io.github.sefiraat.networks.slimefun.network.advanced;

import io.github.sefiraat.networks.network.NodeType;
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

/**
 * A trash can for cargo, pushers and transfers: everything put into its slots is deleted
 * the next time it works. Unlike the Purger it does not take anything out of the network.
 */
public class NetworkSuperPurger extends TickingNetworkObject {

    private static final int[] INPUT_SLOTS = {
        9, 10, 11, 12, 13, 14, 15, 16, 17,
        18, 19, 20, 21, 22, 23, 24, 25, 26
    };
    private static final int[] BACKGROUND_SLOTS = {0, 1, 2, 3, 5, 6, 7, 8};
    private static final int INFO_SLOT = 4;

    private static final ItemStack INFO = CustomItemStack.create(
        Material.LAVA_BUCKET,
        Theme.ERROR + "Everything put below is deleted",
        Theme.PASSIVE + "Nothing dropped here can be recovered."
    );

    public NetworkSuperPurger(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe, NodeType.PURGER);
    }

    @Override
    protected void onWork(@Nonnull Block block, @Nonnull BlockMenu blockMenu) {
        for (int slot : INPUT_SLOTS) {
            final ItemStack itemStack = blockMenu.getItemInSlot(slot);
            if (itemStack != null && itemStack.getType() != Material.AIR) {
                blockMenu.replaceExistingItem(slot, null);
            }
        }
    }

    @Override
    public void postRegister() {
        new BlockMenuPreset(this.getId(), this.getItemName()) {

            @Override
            public void init() {
                setSize(27);
                drawBackground(BACKGROUND_SLOTS);
                drawBackground(INFO, new int[]{INFO_SLOT});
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
