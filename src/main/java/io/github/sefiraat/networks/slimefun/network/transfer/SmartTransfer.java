package io.github.sefiraat.networks.slimefun.network.transfer;

import io.github.sefiraat.networks.NetworkStorage;
import io.github.sefiraat.networks.network.NetworkRoot;
import io.github.sefiraat.networks.network.NodeDefinition;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.core.handlers.BlockBreakHandler;
import io.github.thebusybiscuit.slimefun4.core.handlers.BlockPlaceHandler;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import me.mrCookieSlime.CSCoreLibPlugin.Configuration.Config;
import me.mrCookieSlime.Slimefun.Objects.handlers.BlockTicker;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import me.mrCookieSlime.Slimefun.api.item_transport.ItemTransportFlow;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.List;
import java.util.UUID;

/**
 * A rod that is not part of a network itself. Its tip touches a network block (a bridge, for example)
 * and its base touches a container: the Smart Pusher fills the container with items matching its
 * template, the Smart Grabber empties the container into the network.
 * The way it points is the way it was placed.
 */
public class SmartTransfer extends SlimefunItem {

    private static final String OWNER_KEY = "uuid";
    private static final int TEMPLATE_SLOT = 4;
    private static final int[] BACKGROUND_SLOTS = {0, 1, 2, 3, 5, 6, 7, 8};

    private final boolean push;

    public SmartTransfer(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe, boolean push) {
        super(itemGroup, item, recipeType, recipe);
        this.push = push;

        addItemHandler(
            new BlockTicker() {
                @Override
                public boolean isSynchronized() {
                    // Works on vanilla containers too
                    return true;
                }

                @Override
                public void tick(Block block, SlimefunItem item, Config data) {
                    final BlockMenu blockMenu = BlockStorage.getInventory(block);
                    if (blockMenu != null) {
                        onTick(block, blockMenu);
                    }
                }
            },
            new BlockPlaceHandler(false) {
                @Override
                public void onPlayerPlace(@Nonnull BlockPlaceEvent event) {
                    BlockStorage.addBlockInfo(event.getBlock(), OWNER_KEY, event.getPlayer().getUniqueId().toString());
                }
            },
            new BlockBreakHandler(false, false) {
                @Override
                @ParametersAreNonnullByDefault
                public void onPlayerBreak(BlockBreakEvent event, ItemStack item, List<ItemStack> drops) {
                    final BlockMenu blockMenu = BlockStorage.getInventory(event.getBlock());
                    if (blockMenu != null) {
                        blockMenu.dropItems(event.getBlock().getLocation(), TEMPLATE_SLOT);
                    }
                }
            }
        );
    }

    private void onTick(@Nonnull Block block, @Nonnull BlockMenu blockMenu) {
        if (!(block.getBlockData() instanceof Directional directional)) {
            return;
        }
        final BlockFace facing = directional.getFacing();
        final NetworkRoot root = getRoot(block.getRelative(facing));
        if (root == null) {
            return;
        }

        final Block containerBlock = block.getRelative(facing.getOppositeFace());
        TransferTarget target = TransferTarget.ofSlimefun(containerBlock.getLocation());
        if (target == null) {
            target = TransferTarget.ofVanilla(containerBlock);
        }
        if (target == null || !canAccess(block, containerBlock)) {
            return;
        }

        if (push) {
            final ItemStack template = blockMenu.getItemInSlot(TEMPLATE_SLOT);
            if (template == null || template.getType() == Material.AIR) {
                return;
            }
            final ItemStack[] templates = {template};
            TransferLogic.push(root, target, templates, TransportMode.NONE, template.getMaxStackSize(), block.getLocation());
        } else {
            final ItemStack template = blockMenu.getItemInSlot(TEMPLATE_SLOT);
            final List<ItemStack> whitelist = template == null || template.getType() == Material.AIR ? null : List.of(template);
            TransferLogic.grab(root, target, TransportMode.NONE, 64, whitelist);
        }
        target.markDirty();
    }

    @Nullable
    private static NetworkRoot getRoot(@Nonnull Block networkBlock) {
        final NodeDefinition definition = NetworkStorage.getAllNetworkObjects().get(networkBlock.getLocation());
        if (definition == null || definition.getNode() == null) {
            return null;
        }
        return definition.getNode().getRoot();
    }

    private static boolean canAccess(@Nonnull Block block, @Nonnull Block target) {
        final String owner = BlockStorage.getLocationInfo(block.getLocation(), OWNER_KEY);
        if (owner == null) {
            return false;
        }
        final OfflinePlayer player;
        try {
            player = Bukkit.getOfflinePlayer(UUID.fromString(owner));
        } catch (IllegalArgumentException e) {
            return false;
        }
        return Slimefun.getProtectionManager().hasPermission(player, target, Interaction.INTERACT_BLOCK);
    }

    @Override
    public void postRegister() {
        final ItemStack background = CustomItemStack.create(
            push ? Material.GREEN_STAINED_GLASS_PANE : Material.YELLOW_STAINED_GLASS_PANE,
            push ? Theme.SUCCESS + "Push items matching the middle slot" : Theme.SUCCESS + "Grab only items matching the middle slot",
            push ? Theme.PASSIVE + "into the container behind the rod." : Theme.PASSIVE + "Leave it empty to grab everything."
        );
        new BlockMenuPreset(this.getId(), this.getItemName()) {

            @Override
            public void init() {
                setSize(9);
                drawBackground(background, BACKGROUND_SLOTS);
            }

            @Override
            public boolean canOpen(@Nonnull Block block, @Nonnull Player player) {
                return SmartTransfer.this.canUse(player, false)
                    && Slimefun.getProtectionManager().hasPermission(player, block.getLocation(), Interaction.INTERACT_BLOCK);
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                return new int[0];
            }
        };
    }
}
