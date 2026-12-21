package io.github.sefiraat.networks.slimefun.network.storage;

import io.github.sefiraat.networks.NetworkStorage;
import io.github.sefiraat.networks.Networks;
import io.github.sefiraat.networks.network.NetworkRoot;
import io.github.sefiraat.networks.network.NodeDefinition;
import io.github.sefiraat.networks.network.stackcaches.ItemRequest;
import io.github.sefiraat.networks.utils.Keys;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * An item frame hung on a network block that shows one item and how many the network holds of it.
 * <ul>
 *     <li>Right click with an item (no item set yet), or sneak + right click with another item: set the item.</li>
 *     <li>Right click with an empty hand: take a stack; sneaking: fill your inventory.</li>
 *     <li>Right click holding the item: put the stack in; sneaking: put in every one you carry.</li>
 *     <li>Sneak + hit: take the monitor down.</li>
 * </ul>
 * The item shown is only a picture: the frame never holds a real item.
 */
public class SwitchingMonitor extends SlimefunItem {

    public static final NamespacedKey MONITOR_KEY = Keys.newKey("switching_monitor");
    public static final NamespacedKey TEMPLATE_KEY = Keys.newKey("switching_monitor_item");

    @ParametersAreNonnullByDefault
    public SwitchingMonitor(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe);
    }

    // region Frame helpers

    public static boolean isMonitor(@Nullable Entity entity) {
        return entity instanceof ItemFrame frame && frame.getPersistentDataContainer().has(MONITOR_KEY, PersistentDataType.STRING);
    }

    @Nullable
    public static ItemStack getTemplate(@Nonnull ItemFrame frame) {
        return StorageUnitData.decode(frame.getPersistentDataContainer().get(TEMPLATE_KEY, PersistentDataType.STRING));
    }

    public static void setTemplate(@Nonnull ItemFrame frame, @Nullable ItemStack template) {
        if (template == null) {
            frame.getPersistentDataContainer().remove(TEMPLATE_KEY);
        } else {
            final ItemStack sample = template.clone();
            sample.setAmount(1);
            frame.getPersistentDataContainer().set(TEMPLATE_KEY, PersistentDataType.STRING, StorageUnitData.encode(sample));
        }
    }

    /**
     * The network of the block the frame hangs on, or null.
     */
    @Nullable
    public static NetworkRoot rootOf(@Nonnull ItemFrame frame) {
        final Block attached = frame.getLocation().getBlock().getRelative(frame.getAttachedFace());
        final NodeDefinition definition = NetworkStorage.getAllNetworkObjects().get(attached.getLocation());
        return definition == null || definition.getNode() == null ? null : definition.getNode().getRoot();
    }

    @Nonnull
    public static String compact(long amount) {
        if (amount < 1_000) {
            return String.valueOf(amount);
        }
        final String[] units = {"k", "m", "b", "t"};
        double value = amount;
        int unit = -1;
        while (value >= 1_000 && unit < units.length - 1) {
            value /= 1_000;
            unit++;
        }
        return String.format(Locale.US, value >= 100 ? "%.0f%s" : "%.1f%s", value, units[unit]);
    }

    /**
     * Shows the template with the amount the network holds in its name.
     */
    public static void updateDisplay(@Nonnull ItemFrame frame, @Nullable Map<ItemStack, Integer> networkItems) {
        final ItemStack template = getTemplate(frame);
        if (template == null) {
            if (frame.getItem().getType() != org.bukkit.Material.AIR) {
                frame.setItem(null, false);
            }
            return;
        }
        final int amount = networkItems == null ? 0 : networkItems.getOrDefault(template, 0);
        final ItemStack icon = template.clone();
        final ItemMeta meta = icon.getItemMeta();
        final String name = meta.hasDisplayName() ? meta.getDisplayName() : Theme.PASSIVE + nameOf(template);
        meta.setDisplayName(name + Theme.CLICK_INFO + " - x" + compact(amount));
        icon.setItemMeta(meta);
        frame.setItem(icon, false);
    }

    @Nonnull
    private static String nameOf(@Nonnull ItemStack itemStack) {
        final String name = itemStack.getType().name().replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    // endregion

    // region Moving items

    /**
     * Gives the player up to {@code amount} of the template from the network.
     *
     * @return how many the player got
     */
    public static int withdraw(@Nonnull NetworkRoot root, @Nonnull Player player, @Nonnull ItemStack template, int amount) {
        int given = 0;
        while (given < amount) {
            final int request = Math.min(template.getMaxStackSize(), amount - given);
            final ItemStack taken = root.getItemStack(new ItemRequest(template.clone(), request));
            if (taken == null || taken.getAmount() <= 0) {
                break;
            }
            final int got = taken.getAmount();
            int back = 0;
            for (ItemStack left : player.getInventory().addItem(taken).values()) {
                back += left.getAmount();
                root.addItemStack(left);
                if (left.getAmount() > 0) {
                    player.getWorld().dropItemNaturally(player.getLocation(), left);
                }
            }
            given += got - back;
            if (back > 0 || got < request) {
                break;
            }
        }
        return given;
    }

    /**
     * Free room for the template in the player's inventory.
     */
    public static int roomFor(@Nonnull Player player, @Nonnull ItemStack template) {
        int room = 0;
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (item == null || item.getType().isAir()) {
                room += template.getMaxStackSize();
            } else if (item.isSimilar(template)) {
                room += Math.max(0, template.getMaxStackSize() - item.getAmount());
            }
        }
        return room;
    }

    private static void deposit(@Nonnull NetworkRoot root, @Nonnull Player player, @Nonnull ItemStack template, boolean all) {
        if (!all) {
            final ItemStack hand = player.getInventory().getItemInMainHand();
            root.addItemStack(hand);
            player.getInventory().setItemInMainHand(hand.getAmount() > 0 ? hand : null);
            return;
        }
        final ItemStack[] contents = player.getInventory().getStorageContents();
        for (int slot = 0; slot < contents.length; slot++) {
            final ItemStack item = contents[slot];
            if (item != null && item.isSimilar(template)) {
                root.addItemStack(item);
                player.getInventory().setItem(slot, item.getAmount() > 0 ? item : null);
                if (item.getAmount() > 0) {
                    break;
                }
            }
        }
    }

    // endregion

    /**
     * Placing, using and taking down the monitors, and the display refresh every two seconds.
     */
    public static class FrameListener implements Listener {

        private static FrameListener instance;
        private final Set<UUID> frames = ConcurrentHashMap.newKeySet();

        @Nullable
        public static FrameListener getInstance() {
            return instance;
        }

        public FrameListener() {
            instance = this;
            for (World world : Bukkit.getWorlds()) {
                for (ItemFrame frame : world.getEntitiesByClass(ItemFrame.class)) {
                    if (isMonitor(frame)) {
                        frames.add(frame.getUniqueId());
                    }
                }
            }
            Bukkit.getScheduler().runTaskTimer(Networks.getInstance(), this::refreshAll, 40L, 40L);
        }

        private void refreshAll() {
            final Map<NetworkRoot, Map<ItemStack, Integer>> items = new HashMap<>();
            final Iterator<UUID> iterator = frames.iterator();
            while (iterator.hasNext()) {
                final Entity entity = Bukkit.getEntity(iterator.next());
                if (!(entity instanceof ItemFrame frame) || !frame.isValid() || !isMonitor(frame)) {
                    iterator.remove();
                    continue;
                }
                final NetworkRoot root = rootOf(frame);
                updateDisplay(frame, root == null ? null : items.computeIfAbsent(root, NetworkRoot::getAllNetworkItems));
            }
        }

        @Nonnull
        public Set<UUID> getFrames() {
            return frames;
        }

        @EventHandler
        public void onEntitiesLoad(EntitiesLoadEvent event) {
            for (Entity entity : event.getEntities()) {
                if (isMonitor(entity)) {
                    frames.add(entity.getUniqueId());
                }
            }
        }

        /**
         * Makes a placed frame a monitor; null if it may hang there, else the reason it may not.
         */
        @Nullable
        public String hang(@Nonnull ItemFrame frame, @Nonnull Block attached, @Nullable Player player) {
            if (!NetworkStorage.getAllNetworkObjects().containsKey(attached.getLocation())) {
                return "Hang it on a network block.";
            }
            if (player != null && !Slimefun.getProtectionManager().hasPermission(player, frame.getLocation(), Interaction.PLACE_BLOCK)) {
                return "You cannot build here.";
            }
            frame.getPersistentDataContainer().set(MONITOR_KEY, PersistentDataType.STRING, "1");
            frame.setItem(null, false);
            frames.add(frame.getUniqueId());
            return null;
        }

        @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
        public void onHang(HangingPlaceEvent event) {
            final ItemStack item = event.getItemStack();
            if (item == null || !(SlimefunItem.getByItem(item) instanceof SwitchingMonitor monitor)) {
                return;
            }
            final Player player = event.getPlayer();
            if (!(event.getEntity() instanceof ItemFrame frame) || (player != null && !monitor.canUse(player, true))) {
                event.setCancelled(true);
                return;
            }
            final String problem = hang(frame, event.getBlock(), player);
            if (problem != null) {
                event.setCancelled(true);
                if (player != null) {
                    player.sendMessage(Theme.WARNING + problem);
                }
            }
        }

        @EventHandler(priority = EventPriority.HIGH)
        public void onInteract(PlayerInteractEntityEvent event) {
            if (!isMonitor(event.getRightClicked())) {
                return;
            }
            event.setCancelled(true);
            if (event.getHand() != EquipmentSlot.HAND) {
                return;
            }
            final Player player = event.getPlayer();
            final ItemFrame frame = (ItemFrame) event.getRightClicked();
            if (!Slimefun.getProtectionManager().hasPermission(player, frame.getLocation(), Interaction.INTERACT_BLOCK)) {
                player.sendMessage(Theme.ERROR + "You cannot use this monitor.");
                return;
            }
            final ItemStack hand = player.getInventory().getItemInMainHand();
            final ItemStack template = getTemplate(frame);
            final boolean empty = hand.getType().isAir();
            if (!empty && (template == null || (player.isSneaking() && !hand.isSimilar(template)))) {
                setTemplate(frame, hand);
                final NetworkRoot root = rootOf(frame);
                updateDisplay(frame, root == null ? null : root.getAllNetworkItems());
                return;
            }
            if (template == null) {
                return;
            }
            final NetworkRoot root = rootOf(frame);
            if (root == null) {
                player.sendMessage(Theme.WARNING + "This monitor is not on a network.");
                return;
            }
            if (empty) {
                final int room = roomFor(player, template);
                withdraw(root, player, template, player.isSneaking() ? room : Math.min(room, template.getMaxStackSize()));
            } else if (hand.isSimilar(template)) {
                deposit(root, player, template, player.isSneaking());
            } else {
                player.sendMessage(Theme.PASSIVE + "Sneak + right click to show this item instead.");
                return;
            }
            updateDisplay(frame, root.getAllNetworkItems());
        }

        private static void takeDown(@Nonnull ItemFrame frame) {
            final Location location = frame.getLocation();
            frame.remove();
            final SlimefunItem item = SlimefunItem.getById("NTW_EXPANSION_SWITCHING_MONITOR");
            if (item != null) {
                location.getWorld().dropItemNaturally(location, item.getItem().clone());
            }
        }

        @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
        public void onDamage(EntityDamageEvent event) {
            if (!isMonitor(event.getEntity())) {
                return;
            }
            event.setCancelled(true);
            if (event instanceof org.bukkit.event.entity.EntityDamageByEntityEvent byEntity && byEntity.getDamager() instanceof Player player) {
                tryTakeDown(player, (ItemFrame) event.getEntity());
            }
        }

        private static void tryTakeDown(@Nonnull Player player, @Nonnull ItemFrame frame) {
            if (player.isSneaking() && Slimefun.getProtectionManager().hasPermission(player, frame.getLocation(), Interaction.BREAK_BLOCK)) {
                takeDown(frame);
            }
        }

        @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
        public void onBreak(HangingBreakEvent event) {
            if (!isMonitor(event.getEntity())) {
                return;
            }
            event.setCancelled(true);
            final ItemFrame frame = (ItemFrame) event.getEntity();
            if (event instanceof HangingBreakByEntityEvent byEntity) {
                if (byEntity.getRemover() instanceof Player player) {
                    tryTakeDown(player, frame);
                }
                return;
            }
            // The block behind it went, or an explosion: take it down rather than leave a floating frame
            takeDown(frame);
        }
    }
}
