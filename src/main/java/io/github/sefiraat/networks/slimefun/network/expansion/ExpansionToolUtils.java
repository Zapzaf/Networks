package io.github.sefiraat.networks.slimefun.network.expansion;

import lombok.experimental.UtilityClass;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Map;

/**
 * Small helpers shared by the expansion tools.
 */
@UtilityClass
public class ExpansionToolUtils {

    @Nonnull
    public static String saveItems(@Nonnull ItemStack[] items) {
        final YamlConfiguration yaml = new YamlConfiguration();
        for (int i = 0; i < items.length; i++) {
            if (items[i] != null && !items[i].getType().isAir()) {
                yaml.set(String.valueOf(i), items[i]);
            }
        }
        return yaml.saveToString();
    }

    @Nonnull
    public static ItemStack[] loadItems(@Nullable String data, int size) {
        final ItemStack[] items = new ItemStack[size];
        if (data == null) {
            return items;
        }
        final YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(data);
        } catch (InvalidConfigurationException e) {
            return items;
        }
        for (int i = 0; i < size; i++) {
            items[i] = yaml.getItemStack(String.valueOf(i));
        }
        return items;
    }

    /**
     * Gives the item to the player, dropping what does not fit at their feet.
     */
    public static void give(@Nonnull Player player, @Nullable ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return;
        }
        final Map<Integer, ItemStack> rest = player.getInventory().addItem(item);
        for (ItemStack stack : rest.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), stack);
        }
    }

    /**
     * @return true if the player's main inventory holds at least {@code amount} items similar to {@code item}
     */
    public static boolean has(@Nonnull Player player, @Nonnull ItemStack item, int amount) {
        int found = 0;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (stack != null && stack.isSimilar(item)) {
                found += stack.getAmount();
                if (found >= amount) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Removes {@code amount} items similar to {@code item}; call {@link #has} first.
     */
    public static void take(@Nonnull Player player, @Nonnull ItemStack item, int amount) {
        final ItemStack[] contents = player.getInventory().getStorageContents();
        for (int i = 0; i < contents.length && amount > 0; i++) {
            final ItemStack stack = contents[i];
            if (stack != null && stack.isSimilar(item)) {
                final int taken = Math.min(amount, stack.getAmount());
                stack.setAmount(stack.getAmount() - taken);
                amount -= taken;
            }
        }
        player.getInventory().setStorageContents(contents);
    }
}
