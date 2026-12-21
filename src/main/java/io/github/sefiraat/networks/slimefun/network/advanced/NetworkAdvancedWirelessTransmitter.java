package io.github.sefiraat.networks.slimefun.network.advanced;

import io.github.sefiraat.networks.NetworkStorage;
import io.github.sefiraat.networks.Networks;
import io.github.sefiraat.networks.network.NetworkRoot;
import io.github.sefiraat.networks.network.NodeDefinition;
import io.github.sefiraat.networks.network.NodeType;
import io.github.sefiraat.networks.network.stackcaches.ItemRequest;
import io.github.sefiraat.networks.slimefun.network.NetworkWirelessReceiver;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import me.mrCookieSlime.Slimefun.api.item_transport.ItemTransportFlow;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Sends the items matching its four templates from its own network straight into the network
 * of the linked Network Wireless Receiver, up to the set amount of each per work tick.
 * It is linked with the Network Wireless Configurator, the same way as the Network Wireless Transmitter.
 */
public class NetworkAdvancedWirelessTransmitter extends TickingNetworkObject {

    private static final int[] TEMPLATE_SLOTS = {0, 1, 2, 3};
    private static final int[] BACKGROUND_SLOTS = {4, 5};
    private static final int MINUS_SLOT = 6;
    private static final int AMOUNT_SLOT = 7;
    private static final int PLUS_SLOT = 8;

    private static final int MAX_AMOUNT = 3456;
    private static final int REQUIRED_POWER = 500;

    private static final String AMOUNT_KEY = "transfer_amount";
    private static final String LINKED_LOCATION_KEY_X = "linked-location-x";
    private static final String LINKED_LOCATION_KEY_Y = "linked-location-y";
    private static final String LINKED_LOCATION_KEY_Z = "linked-location-z";

    private static final ItemStack MINUS_STACK = CustomItemStack.create(
        Material.RED_STAINED_GLASS_PANE,
        Theme.CLICK_INFO + "Lower amount",
        Theme.PASSIVE + "Left click: -1, right click: -8, shift: -64"
    );
    private static final ItemStack PLUS_STACK = CustomItemStack.create(
        Material.GREEN_STAINED_GLASS_PANE,
        Theme.CLICK_INFO + "Raise amount",
        Theme.PASSIVE + "Left click: +1, right click: +8, shift: +64"
    );

    public NetworkAdvancedWirelessTransmitter(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe, NodeType.WIRELESS_TRANSMITTER);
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

        final Location linkedLocation = getLinkedLocation(block);
        if (linkedLocation == null || !linkedLocation.isChunkLoaded()) {
            return;
        }
        if (!(BlockStorage.check(linkedLocation) instanceof NetworkWirelessReceiver)) {
            return;
        }

        final NodeDefinition targetDefinition = NetworkStorage.getAllNetworkObjects().get(linkedLocation);
        if (targetDefinition == null || targetDefinition.getNode() == null) {
            return;
        }
        final NetworkRoot targetRoot = targetDefinition.getNode().getRoot();
        if (targetRoot == null || targetRoot == root) {
            return;
        }

        final int amount = getAmount(blockMenu.getLocation());
        boolean sent = false;
        for (int slot : TEMPLATE_SLOTS) {
            final ItemStack template = blockMenu.getItemInSlot(slot);
            if (template == null || template.getType() == Material.AIR) {
                continue;
            }
            if (root.getRootPower() < REQUIRED_POWER) {
                break;
            }
            final ItemStack stack = root.getItemStack(new ItemRequest(template.clone(), amount));
            if (stack == null || stack.getType() == Material.AIR) {
                continue;
            }
            root.removeRootPower(REQUIRED_POWER);
            targetRoot.addItemStack(stack);
            if (stack.getAmount() > 0) {
                // The other network is full: give what is left back
                root.addItemStack(stack);
                if (stack.getAmount() > 0) {
                    final ItemStack leftover = stack.clone();
                    final Location dropAt = blockMenu.getLocation().clone().add(0.5, 1.2, 0.5);
                    Bukkit.getScheduler().runTask(
                        Networks.getInstance(),
                        () -> dropAt.getWorld().dropItemNaturally(dropAt, leftover)
                    );
                }
            }
            sent = true;
        }

        if (sent && root.isDisplayParticles()) {
            final Location from = blockMenu.getLocation().clone().add(0.5, 1.1, 0.5);
            final Location to = linkedLocation.clone().add(0.5, 2.1, 0.5);
            from.getWorld().spawnParticle(Particle.WAX_ON, from, 0, 0, 4, 0);
            to.getWorld().spawnParticle(Particle.WAX_OFF, to, 0, 0, -4, 0);
        }
    }

    @Nullable
    private static Location getLinkedLocation(@Nonnull Block block) {
        final String x = BlockStorage.getLocationInfo(block.getLocation(), LINKED_LOCATION_KEY_X);
        final String y = BlockStorage.getLocationInfo(block.getLocation(), LINKED_LOCATION_KEY_Y);
        final String z = BlockStorage.getLocationInfo(block.getLocation(), LINKED_LOCATION_KEY_Z);
        if (x == null || y == null || z == null) {
            return null;
        }
        try {
            final World world = block.getWorld();
            return new Location(world, Integer.parseInt(x), Integer.parseInt(y), Integer.parseInt(z));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public void addLinkedLocation(@Nonnull Block block, @Nonnull Location linkedLocation) {
        BlockStorage.addBlockInfo(block, LINKED_LOCATION_KEY_X, String.valueOf(linkedLocation.getBlockX()));
        BlockStorage.addBlockInfo(block, LINKED_LOCATION_KEY_Y, String.valueOf(linkedLocation.getBlockY()));
        BlockStorage.addBlockInfo(block, LINKED_LOCATION_KEY_Z, String.valueOf(linkedLocation.getBlockZ()));
    }

    private static int getAmount(@Nonnull Location location) {
        final String value = BlockStorage.getLocationInfo(location, AMOUNT_KEY);
        if (value == null) {
            return 64;
        }
        try {
            return Math.max(1, Math.min(MAX_AMOUNT, Integer.parseInt(value)));
        } catch (NumberFormatException e) {
            return 64;
        }
    }

    private static void changeAmount(@Nonnull BlockMenu menu, int change) {
        final int amount = Math.max(1, Math.min(MAX_AMOUNT, getAmount(menu.getLocation()) + change));
        BlockStorage.addBlockInfo(menu.getLocation(), AMOUNT_KEY, String.valueOf(amount));
        updateAmountIcon(menu);
    }

    private static void updateAmountIcon(@Nonnull BlockMenu menu) {
        final int amount = getAmount(menu.getLocation());
        menu.replaceExistingItem(AMOUNT_SLOT, CustomItemStack.create(
            Material.PAPER,
            Theme.CLICK_INFO + "Amount per item: " + Theme.PASSIVE + amount,
            Theme.PASSIVE + "Up to this many of each template",
            Theme.PASSIVE + "are sent every work tick."
        ));
    }

    private static int step(boolean shift, boolean right) {
        return shift ? 64 : right ? 8 : 1;
    }

    @Override
    public void postRegister() {
        new BlockMenuPreset(this.getId(), this.getItemName()) {

            @Override
            public void init() {
                setSize(9);
                drawBackground(BACKGROUND_SLOTS);
                addItem(MINUS_SLOT, MINUS_STACK, (p, s, i, a) -> false);
                addItem(AMOUNT_SLOT, CustomItemStack.create(Material.PAPER, Theme.CLICK_INFO + "Amount"), (p, s, i, a) -> false);
                addItem(PLUS_SLOT, PLUS_STACK, (p, s, i, a) -> false);
            }

            @Override
            public void newInstance(@Nonnull BlockMenu menu, @Nonnull Block b) {
                menu.addMenuClickHandler(MINUS_SLOT, (p, s, i, a) -> {
                    changeAmount(menu, -step(a.isShiftClicked(), a.isRightClicked()));
                    return false;
                });
                menu.addMenuClickHandler(PLUS_SLOT, (p, s, i, a) -> {
                    changeAmount(menu, step(a.isShiftClicked(), a.isRightClicked()));
                    return false;
                });
                updateAmountIcon(menu);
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
