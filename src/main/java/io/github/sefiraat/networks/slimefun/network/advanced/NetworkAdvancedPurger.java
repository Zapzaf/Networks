package io.github.sefiraat.networks.slimefun.network.advanced;

import io.github.sefiraat.networks.network.NetworkRoot;
import io.github.sefiraat.networks.network.NodeType;
import io.github.sefiraat.networks.network.stackcaches.ItemRequest;
import io.github.sefiraat.networks.utils.StackUtils;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import me.mrCookieSlime.Slimefun.api.item_transport.ItemTransportFlow;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;

/**
 * A Network Purger with 48 template slots. It deletes a stack of each matching item from the network
 * every time it works.
 */
public class NetworkAdvancedPurger extends TickingNetworkObject {

    private static final int[] TEMPLATE_SLOTS = {
        0, 1, 2, 3, 4, 5, 6, 7,
        9, 10, 11, 12, 13, 14, 15, 16,
        18, 19, 20, 21, 22, 23, 24, 25,
        27, 28, 29, 30, 31, 32, 33, 34,
        36, 37, 38, 39, 40, 41, 42, 43,
        45, 46, 47, 48, 49, 50, 51, 52
    };
    private static final int[] TEMPLATE_BACKDROP = {8, 17, 26, 35, 44, 53};

    private static final ItemStack TEMPLATE_BACKGROUND = CustomItemStack.create(
        Material.RED_STAINED_GLASS_PANE,
        Theme.PASSIVE + "Items matching the templates",
        Theme.PASSIVE + "are deleted from the network."
    );

    public NetworkAdvancedPurger(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe, NodeType.PURGER);
        for (int slot : TEMPLATE_SLOTS) {
            this.getSlotsToDrop().add(slot);
        }
    }

    @Override
    protected void onWork(@Nonnull Block block, @Nonnull BlockMenu blockMenu) {
        final NetworkRoot root = getRoot(blockMenu);
        if (root == null) {
            return;
        }

        boolean purged = false;
        for (int slot : TEMPLATE_SLOTS) {
            final ItemStack template = blockMenu.getItemInSlot(slot);
            if (template == null || template.getType() == Material.AIR) {
                continue;
            }
            final ItemStack single = StackUtils.getAsQuantity(template, 1);
            final ItemStack retrieved = root.getItemStack(new ItemRequest(single, single.getMaxStackSize()));
            if (retrieved != null) {
                retrieved.setAmount(0);
                purged = true;
            }
        }

        if (purged && root.isDisplayParticles()) {
            final Location location = blockMenu.getLocation().clone().add(0.5, 1.2, 0.5);
            location.getWorld().spawnParticle(Particle.SMOKE, location, 0, 0, 0.05, 0);
        }
    }

    @Override
    public void postRegister() {
        new BlockMenuPreset(this.getId(), this.getItemName()) {

            @Override
            public void init() {
                setSize(54);
                drawBackground(TEMPLATE_BACKGROUND, TEMPLATE_BACKDROP);
            }

            @Override
            public boolean canOpen(@Nonnull Block block, @Nonnull Player player) {
                return canOpenMenu(block, player);
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                return new int[0];
            }
        };
    }
}
