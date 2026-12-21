package io.github.sefiraat.networks.slimefun.network.expansion;

import io.github.sefiraat.networks.NetworkStorage;
import io.github.sefiraat.networks.network.NetworkRoot;
import io.github.sefiraat.networks.network.NodeDefinition;
import io.github.sefiraat.networks.network.NodeType;
import io.github.sefiraat.networks.slimefun.network.NetworkDirectional;
import io.github.sefiraat.networks.slimefun.network.NetworkObject;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.core.attributes.EnergyNetComponent;
import lombok.Getter;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Sends network power to every EnergyNet machine in a line in front of it, up to {@code maxDistance} blocks.
 * Each machine gets up to {@code rate} J per tick; network power is used 1:1.
 */
public class LinePowerOutlet extends NetworkDirectional {

    @Getter
    private final int rate;
    @Getter
    private final int maxDistance;

    public LinePowerOutlet(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe, int rate, int maxDistance) {
        super(itemGroup, item, recipeType, recipe, NodeType.POWER_OUTLET);
        this.rate = rate;
        this.maxDistance = maxDistance;
    }

    @Override
    protected void onTick(@Nullable BlockMenu blockMenu, @Nonnull Block block) {
        super.onTick(blockMenu, block);
        if (blockMenu == null) {
            return;
        }

        final NodeDefinition definition = NetworkStorage.getAllNetworkObjects().get(block.getLocation());
        if (definition == null || definition.getNode() == null) {
            return;
        }

        final BlockFace face = getCurrentDirection(blockMenu);
        if (face == BlockFace.SELF) {
            return;
        }

        final NetworkRoot root = definition.getNode().getRoot();
        Block target = block;
        for (int i = 0; i < maxDistance; i++) {
            target = target.getRelative(face);
            if (root.getRootPower() <= 0) {
                return;
            }
            charge(root, target.getLocation());
        }
    }

    private void charge(@Nonnull NetworkRoot root, @Nonnull Location location) {
        final SlimefunItem item = BlockStorage.check(location);
        if (!(item instanceof EnergyNetComponent component) || item instanceof NetworkObject || component.getCapacity() <= 0) {
            return;
        }
        final int space = component.getCapacity() - component.getCharge(location);
        if (space <= 0) {
            return;
        }
        final int amount = (int) Math.min(Math.min(rate, space), root.getRootPower());
        if (amount <= 0) {
            return;
        }
        component.addCharge(location, amount);
        root.removeRootPower(amount);
    }
}
