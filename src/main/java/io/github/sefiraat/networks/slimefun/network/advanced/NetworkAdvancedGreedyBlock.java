package io.github.sefiraat.networks.slimefun.network.advanced;

import io.github.sefiraat.networks.network.NodeType;
import io.github.sefiraat.networks.slimefun.network.NetworkObject;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import me.mrCookieSlime.Slimefun.api.item_transport.ItemTransportFlow;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;

/**
 * A Network Greedy Block that holds nine stacks of its item instead of one.
 * Like the Greedy Block, matching items that do not fit are refused by the network.
 */
public class NetworkAdvancedGreedyBlock extends NetworkObject {

    public static final int TEMPLATE_SLOT = 10;
    public static final int[] INPUT_SLOTS = {6, 7, 8, 15, 16, 17, 24, 25, 26};
    private static final int[] BACKGROUND_SLOTS = {3, 4, 12, 13, 21, 22};
    private static final int[] BACKGROUND_SLOTS_TEMPLATE = {0, 1, 2, 9, 11, 18, 19, 20};
    private static final int[] BACKGROUND_SLOTS_INPUT = {5, 14, 23};

    private static final ItemStack TEMPLATE_BACKGROUND_STACK = CustomItemStack.create(
        Material.GREEN_STAINED_GLASS_PANE,
        Theme.SUCCESS + "Store items matching"
    );

    private static final ItemStack STORAGE_BACKGROUND_STACK = CustomItemStack.create(
        Material.ORANGE_STAINED_GLASS_PANE,
        Theme.SUCCESS + "Storage"
    );

    public NetworkAdvancedGreedyBlock(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe, NodeType.ADVANCED_GREEDY_BLOCK);
        for (int slot : INPUT_SLOTS) {
            this.getSlotsToDrop().add(slot);
        }
        this.getSlotsToDrop().add(TEMPLATE_SLOT);
    }

    @Override
    public void postRegister() {
        new BlockMenuPreset(this.getId(), this.getItemName()) {

            @Override
            public void init() {
                setSize(27);
                drawBackground(BACKGROUND_SLOTS);
                drawBackground(TEMPLATE_BACKGROUND_STACK, BACKGROUND_SLOTS_TEMPLATE);
                drawBackground(STORAGE_BACKGROUND_STACK, BACKGROUND_SLOTS_INPUT);
            }

            @Override
            public boolean canOpen(@Nonnull Block block, @Nonnull Player player) {
                return NetworkAdvancedGreedyBlock.this.canUse(player, false)
                    && Slimefun.getProtectionManager().hasPermission(player, block.getLocation(), Interaction.INTERACT_BLOCK);
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                return flow == ItemTransportFlow.INSERT ? INPUT_SLOTS : new int[0];
            }
        };
    }
}
