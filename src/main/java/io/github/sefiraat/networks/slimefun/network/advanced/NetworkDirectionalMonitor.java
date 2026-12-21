package io.github.sefiraat.networks.slimefun.network.advanced;

import io.github.sefiraat.networks.network.NodeType;
import io.github.sefiraat.networks.slimefun.network.NetworkDirectional;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import org.bukkit.inventory.ItemStack;

/**
 * A Network Monitor that only lets items go one way: an Input Only Monitor lets the network
 * store items in the storage it faces, an Output Only Monitor lets the network list and take them.
 */
public class NetworkDirectionalMonitor extends NetworkDirectional {

    public NetworkDirectionalMonitor(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe, boolean inputOnly) {
        super(itemGroup, item, recipeType, recipe, inputOnly ? NodeType.INPUT_ONLY_MONITOR : NodeType.OUTPUT_ONLY_MONITOR);
    }
}
