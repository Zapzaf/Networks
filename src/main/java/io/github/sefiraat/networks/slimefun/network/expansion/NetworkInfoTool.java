package io.github.sefiraat.networks.slimefun.network.expansion;

import io.github.sefiraat.networks.NetworkStorage;
import io.github.sefiraat.networks.network.NetworkRoot;
import io.github.sefiraat.networks.network.NodeDefinition;
import io.github.sefiraat.networks.slimefun.network.NetworkDirectional;
import io.github.sefiraat.networks.slimefun.network.NetworkObject;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.events.PlayerRightClickEvent;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.core.handlers.ItemUseHandler;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.Optional;

/**
 * Right-click a block to see its network status: the Status Viewer (any player, for blocks they may use)
 * and the Information Tool (operators only, also shows internal node details).
 */
public class NetworkInfoTool extends SlimefunItem {

    private final boolean adminOnly;

    @ParametersAreNonnullByDefault
    public NetworkInfoTool(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe, boolean adminOnly) {
        super(itemGroup, item, recipeType, recipe);
        this.adminOnly = adminOnly;
    }

    @Override
    public void preRegister() {
        addItemHandler((ItemUseHandler) this::onUse);
    }

    private void onUse(@Nonnull PlayerRightClickEvent event) {
        event.cancel();
        final Player player = event.getPlayer();
        final Optional<Block> clicked = event.getClickedBlock();
        if (clicked.isEmpty()) {
            return;
        }
        if (adminOnly && !player.isOp()) {
            player.sendMessage(Theme.ERROR + "Only operators can use this tool.");
            return;
        }
        final Block block = clicked.get();
        final Location location = block.getLocation();
        if (!adminOnly && !Slimefun.getProtectionManager().hasPermission(player, location, Interaction.INTERACT_BLOCK)) {
            player.sendMessage(Theme.ERROR + "You cannot inspect this block.");
            return;
        }

        final SlimefunItem item = BlockStorage.check(block);
        if (item == null) {
            player.sendMessage(Theme.WARNING + "This is not a Slimefun block.");
            return;
        }
        player.sendMessage(Theme.CLICK_INFO + "Block: " + Theme.PASSIVE + item.getItemName() + Theme.PASSIVE + " (" + item.getId() + ")");
        if (!(item instanceof NetworkObject networkObject)) {
            player.sendMessage(Theme.PASSIVE + "Not a network block.");
            return;
        }

        final NodeDefinition definition = NetworkStorage.getAllNetworkObjects().get(location);
        if (definition == null || definition.getNode() == null) {
            player.sendMessage(Theme.WARNING + "Not connected to a network.");
            return;
        }
        final NetworkRoot root = definition.getNode().getRoot();
        player.sendMessage(Theme.SUCCESS + "Connected to a network.");
        player.sendMessage(Theme.CLICK_INFO + "Controller: " + Theme.PASSIVE + format(root.getController()));
        player.sendMessage(Theme.CLICK_INFO + "Network blocks: " + Theme.PASSIVE + root.getNodeCount() + " / " + root.getMaxNodes()
            + (root.isOverburdened() ? Theme.ERROR + " (overburdened)" : ""));
        player.sendMessage(Theme.CLICK_INFO + "Network power: " + Theme.PASSIVE + root.getRootPower() + " J");
        if (item instanceof NetworkDirectional) {
            final BlockFace face = NetworkDirectional.getSelectedFace(location);
            player.sendMessage(Theme.CLICK_INFO + "Facing: " + Theme.PASSIVE + (face == null ? "not set" : face.name()));
        }
        if (adminOnly) {
            player.sendMessage(Theme.CLICK_INFO + "Node type: " + Theme.PASSIVE + networkObject.getNodeType()
                + Theme.CLICK_INFO + "  Node charge: " + Theme.PASSIVE + definition.getCharge());
            player.sendMessage(Theme.CLICK_INFO + "Node position: " + Theme.PASSIVE + format(definition.getNode().getNodePosition())
                + Theme.CLICK_INFO + "  Root: " + Theme.PASSIVE + format(root.getNodePosition()));
        }
    }

    @Nonnull
    private static String format(Location location) {
        if (location == null) {
            return "none";
        }
        return location.getWorld().getName() + " " + location.getBlockX() + ", " + location.getBlockY() + ", " + location.getBlockZ();
    }
}
