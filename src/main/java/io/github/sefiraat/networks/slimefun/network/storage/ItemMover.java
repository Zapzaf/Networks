package io.github.sefiraat.networks.slimefun.network.storage;

import io.github.sefiraat.networks.network.stackcaches.QuantumCache;
import io.github.sefiraat.networks.slimefun.network.NetworkQuantumStorage;
import io.github.sefiraat.networks.utils.Keys;
import io.github.sefiraat.networks.utils.StackUtils;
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
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * A hand tool that carries one item type in any amount, to move whole contents between Cargo Storage Units
 * and Quantum Storages. Sneak + right click a storage to pull into the mover; right click to put it back.
 */
public class ItemMover extends SlimefunItem {

    public static final NamespacedKey ITEM_KEY = Keys.newKey("mover_item");
    public static final NamespacedKey AMOUNT_KEY = Keys.newKey("mover_amount");

    @ParametersAreNonnullByDefault
    public ItemMover(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe);
    }

    @Override
    public void preRegister() {
        addItemHandler((ItemUseHandler) this::onUse);
    }

    // region Contents

    @Nullable
    public static ItemStack getHeldItem(@Nonnull ItemStack mover) {
        if (!mover.hasItemMeta()) {
            return null;
        }
        return StorageUnitData.decode(mover.getItemMeta().getPersistentDataContainer().get(ITEM_KEY, PersistentDataType.STRING));
    }

    public static long getHeldAmount(@Nonnull ItemStack mover) {
        if (!mover.hasItemMeta()) {
            return 0;
        }
        final Long amount = mover.getItemMeta().getPersistentDataContainer().get(AMOUNT_KEY, PersistentDataType.LONG);
        return amount == null ? 0 : amount;
    }

    private void setContents(@Nonnull ItemStack mover, @Nullable ItemStack held, long amount) {
        final ItemMeta meta = mover.getItemMeta();
        final PersistentDataContainer pdc = meta.getPersistentDataContainer();
        final List<String> lore = getItem().getItemMeta().hasLore() ? new ArrayList<>(getItem().getItemMeta().getLore()) : new ArrayList<>();
        lore.add("");
        if (held == null || amount <= 0) {
            pdc.remove(ITEM_KEY);
            pdc.remove(AMOUNT_KEY);
            lore.add(Theme.CLICK_INFO + "Holds: " + Theme.PASSIVE + "nothing");
        } else {
            final ItemStack sample = held.clone();
            sample.setAmount(1);
            pdc.set(ITEM_KEY, PersistentDataType.STRING, StorageUnitData.encode(sample));
            pdc.set(AMOUNT_KEY, PersistentDataType.LONG, amount);
            lore.add(Theme.CLICK_INFO + "Holds: " + Theme.PASSIVE + nameOf(sample) + " x" + NumberFormat.getIntegerInstance(Locale.US).format(amount));
        }
        meta.setLore(lore);
        mover.setItemMeta(meta);
    }

    @Nonnull
    private static String nameOf(@Nonnull ItemStack itemStack) {
        final ItemMeta meta = itemStack.getItemMeta();
        if (meta != null && meta.hasDisplayName()) {
            return meta.getDisplayName();
        }
        final String name = itemStack.getType().name().replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    // endregion

    // region Moving

    /**
     * Pulls from the storage at a location into the mover: the mover's item type, or when empty
     * the first type the storage holds.
     *
     * @return how many moved, or -1 if the location holds no storage the mover works with
     */
    public long pull(@Nonnull ItemStack mover, @Nonnull Location location) {
        ItemStack held = getHeldItem(mover);
        final long amount = getHeldAmount(mover);
        final long room = Long.MAX_VALUE - amount;
        final SlimefunItem target = BlockStorage.check(location);
        long moved;
        if (target instanceof CargoStorageUnit) {
            final StorageUnitData data = CargoStorageUnit.getData(location);
            if (data == null) {
                return -1;
            }
            if (held == null) {
                for (StorageUnitData.Entry entry : data.getEntries()) {
                    if (entry.amount() > 0) {
                        held = entry.sample();
                        break;
                    }
                }
                if (held == null) {
                    return 0;
                }
            }
            moved = data.withdrawAmount(held, room);
        } else if (target instanceof NetworkQuantumStorage) {
            final QuantumCache cache = NetworkQuantumStorage.getCaches().get(location);
            if (cache == null) {
                return -1;
            }
            synchronized (cache) {
                if (cache.getItemStack() == null || cache.getAmount() <= 0) {
                    return 0;
                }
                if (held != null && !StackUtils.itemsMatch(cache, held, true)) {
                    return 0;
                }
                held = cache.getItemStack().clone();
                moved = Math.min(room, cache.getAmount());
                cache.setAmount(cache.getAmount() - moved);
                NetworkQuantumStorage.syncBlock(location, cache);
            }
        } else {
            return -1;
        }
        if (moved > 0) {
            setContents(mover, held, amount + moved);
        }
        return moved;
    }

    /**
     * Puts the mover's contents into the storage at a location, as many as fit.
     *
     * @return how many moved, or -1 if the location holds no storage the mover works with
     */
    public long push(@Nonnull ItemStack mover, @Nonnull Location location) {
        final ItemStack held = getHeldItem(mover);
        final long amount = getHeldAmount(mover);
        final SlimefunItem target = BlockStorage.check(location);
        if (!(target instanceof CargoStorageUnit) && !(target instanceof NetworkQuantumStorage)) {
            return -1;
        }
        if (held == null || amount <= 0) {
            return 0;
        }
        long moved = 0;
        if (target instanceof CargoStorageUnit) {
            final StorageUnitData data = CargoStorageUnit.getData(location);
            if (data == null) {
                return -1;
            }
            moved = data.depositAmount(held, amount, true);
        } else {
            final QuantumCache cache = NetworkQuantumStorage.getCaches().get(location);
            if (cache == null) {
                return -1;
            }
            synchronized (cache) {
                if (cache.getItemStack() == null || !StackUtils.itemsMatch(cache, held, true)) {
                    return 0;
                }
                final long room = Math.max(0, cache.getLimit() - cache.getAmount());
                final long stored = Math.min(room, amount);
                cache.setAmount(cache.getAmount() + stored);
                moved = cache.isVoidExcess() ? amount : stored;
                NetworkQuantumStorage.syncBlock(location, cache);
            }
        }
        if (moved > 0) {
            setContents(mover, held, amount - moved);
        }
        return moved;
    }

    private void onUse(@Nonnull PlayerRightClickEvent event) {
        event.cancel();
        final Player player = event.getPlayer();
        final ItemStack mover = event.getItem();
        if (mover.getAmount() != 1) {
            player.sendMessage(Theme.WARNING + "Hold a single Item Mover.");
            return;
        }
        final Optional<Block> clicked = event.getClickedBlock();
        if (clicked.isEmpty()) {
            final ItemStack held = getHeldItem(mover);
            player.sendMessage(Theme.CLICK_INFO + "Holds: " + Theme.PASSIVE
                + (held == null ? "nothing" : nameOf(held) + " x" + NumberFormat.getIntegerInstance(Locale.US).format(getHeldAmount(mover))));
            return;
        }
        final Location location = clicked.get().getLocation();
        if (!Slimefun.getProtectionManager().hasPermission(player, location, Interaction.INTERACT_BLOCK)) {
            player.sendMessage(Theme.ERROR + "You cannot use storage here.");
            return;
        }
        final long moved = player.isSneaking() ? pull(mover, location) : push(mover, location);
        if (moved < 0) {
            player.sendMessage(Theme.WARNING + "Use it on a Cargo Storage Unit or a Quantum Storage.");
            return;
        }
        if (event.getHand() == EquipmentSlot.OFF_HAND) {
            player.getInventory().setItemInOffHand(mover);
        } else {
            player.getInventory().setItemInMainHand(mover);
        }
        player.sendMessage(moved == 0
            ? Theme.WARNING + "Nothing moved."
            : Theme.SUCCESS + "Moved " + NumberFormat.getIntegerInstance(Locale.US).format(moved) + (player.isSneaking() ? " into the mover." : " into the storage."));
    }

    // endregion
}
