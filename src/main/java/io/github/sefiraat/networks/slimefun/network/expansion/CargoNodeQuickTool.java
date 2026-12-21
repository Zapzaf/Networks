package io.github.sefiraat.networks.slimefun.network.expansion;

import io.github.sefiraat.networks.utils.Keys;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.events.PlayerRightClickEvent;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.core.handlers.ItemUseHandler;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import me.mrCookieSlime.CSCoreLibPlugin.Configuration.Config;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import javax.annotation.Nonnull;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Copies the settings of a Slimefun cargo node (shift + right-click) and pastes them onto another node of the
 * same kind (right-click): channel, mode, whitelist/blacklist and so on, plus the filter items. Filter items are
 * real items: pasting takes them from your inventory and gives back the ones the node had.
 */
public class CargoNodeQuickTool extends SlimefunItem {

    private static final NamespacedKey NODE_ID = Keys.newKey("quick_tool_node");
    private static final NamespacedKey NODE_DATA = Keys.newKey("quick_tool_data");
    private static final NamespacedKey NODE_FILTER = Keys.newKey("quick_tool_filter");
    private static final int[] FILTER_SLOTS = {19, 20, 21, 28, 29, 30, 37, 38, 39};

    @ParametersAreNonnullByDefault
    public CargoNodeQuickTool(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe);
    }

    @Override
    public void preRegister() {
        addItemHandler((ItemUseHandler) this::onUse);
    }

    private void onUse(@Nonnull PlayerRightClickEvent event) {
        event.cancel();
        final Optional<Block> clicked = event.getClickedBlock();
        if (clicked.isEmpty()) {
            return;
        }
        final Player player = event.getPlayer();
        final ItemStack tool = event.getItem();
        if (tool.getAmount() != 1) {
            player.sendMessage(Theme.ERROR + "Hold a single Cargo Node Quick Tool.");
            return;
        }
        final Block block = clicked.get();
        final SlimefunItem node = BlockStorage.check(block);
        if (node == null || !node.getId().startsWith("CARGO_NODE")) {
            player.sendMessage(Theme.ERROR + "That is not a cargo node.");
            return;
        }
        if (!Slimefun.getProtectionManager().hasPermission(player, block.getLocation(), Interaction.INTERACT_BLOCK)) {
            player.sendMessage(Theme.ERROR + "You cannot change this cargo node.");
            return;
        }
        final BlockMenu menu = BlockStorage.getInventory(block);
        if (player.isSneaking()) {
            copy(player, tool, node, block, menu);
        } else {
            paste(player, tool, node, block, menu);
        }
    }

    private static boolean hasFilter(@Nonnull SlimefunItem node, BlockMenu menu) {
        return menu != null && menu.toInventory().getSize() > 39 && (node.getId().equals("CARGO_NODE_INPUT") || node.getId().contains("OUTPUT_ADVANCED"));
    }

    private void copy(Player player, ItemStack tool, SlimefunItem node, Block block, BlockMenu menu) {
        final Config info = BlockStorage.getLocationInfo(block.getLocation());
        final YamlConfiguration data = new YamlConfiguration();
        for (String key : info.getKeys()) {
            if (!key.equals("id")) {
                data.set(key, info.getString(key));
            }
        }
        final ItemMeta meta = tool.getItemMeta();
        final PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(NODE_ID, PersistentDataType.STRING, node.getId());
        pdc.set(NODE_DATA, PersistentDataType.STRING, data.saveToString());
        if (hasFilter(node, menu)) {
            final ItemStack[] filter = new ItemStack[FILTER_SLOTS.length];
            for (int i = 0; i < FILTER_SLOTS.length; i++) {
                filter[i] = menu.getItemInSlot(FILTER_SLOTS[i]);
            }
            pdc.set(NODE_FILTER, PersistentDataType.STRING, ExpansionToolUtils.saveItems(filter));
        } else {
            pdc.remove(NODE_FILTER);
        }
        final List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        lore.removeIf(line -> line.contains("Copied: "));
        lore.add(Theme.CLICK_INFO + "Copied: " + Theme.PASSIVE + node.getItemName());
        meta.setLore(lore);
        tool.setItemMeta(meta);
        player.sendMessage(Theme.SUCCESS + "Copied the settings of this " + node.getItemName() + Theme.SUCCESS + ".");
    }

    private void paste(Player player, ItemStack tool, SlimefunItem node, Block block, BlockMenu menu) {
        final PersistentDataContainer pdc = tool.getItemMeta().getPersistentDataContainer();
        final String copiedId = pdc.get(NODE_ID, PersistentDataType.STRING);
        if (copiedId == null) {
            player.sendMessage(Theme.ERROR + "Nothing copied yet. Shift + right-click a cargo node first.");
            return;
        }
        if (!copiedId.equals(node.getId())) {
            player.sendMessage(Theme.ERROR + "The copied settings are for a different kind of cargo node.");
            return;
        }

        if (hasFilter(node, menu) && pdc.has(NODE_FILTER, PersistentDataType.STRING)) {
            final ItemStack[] filter = ExpansionToolUtils.loadItems(pdc.get(NODE_FILTER, PersistentDataType.STRING), FILTER_SLOTS.length);
            // Check first that the player has every filter item that is not already in place
            final List<ItemStack> needed = new ArrayList<>();
            for (int i = 0; i < FILTER_SLOTS.length; i++) {
                final ItemStack wanted = filter[i];
                final ItemStack current = menu.getItemInSlot(FILTER_SLOTS[i]);
                if (wanted != null && !(current != null && current.isSimilar(wanted) && current.getAmount() == wanted.getAmount())) {
                    needed.add(wanted);
                }
            }
            for (ItemStack wanted : needed) {
                int total = 0;
                for (ItemStack other : needed) {
                    if (other.isSimilar(wanted)) {
                        total += other.getAmount();
                    }
                }
                if (!ExpansionToolUtils.has(player, wanted, total)) {
                    player.sendMessage(Theme.ERROR + "You need the filter items in your inventory: " + Theme.PASSIVE
                        + wanted.getType().name().toLowerCase() + " x" + total);
                    return;
                }
            }
            for (int i = 0; i < FILTER_SLOTS.length; i++) {
                final ItemStack wanted = filter[i];
                final ItemStack current = menu.getItemInSlot(FILTER_SLOTS[i]);
                if (wanted != null && current != null && current.isSimilar(wanted) && current.getAmount() == wanted.getAmount()) {
                    continue;
                }
                if (current != null) {
                    ExpansionToolUtils.give(player, current.clone());
                }
                if (wanted != null) {
                    ExpansionToolUtils.take(player, wanted, wanted.getAmount());
                }
                menu.replaceExistingItem(FILTER_SLOTS[i], wanted);
            }
        }

        final YamlConfiguration data = new YamlConfiguration();
        try {
            data.loadFromString(pdc.getOrDefault(NODE_DATA, PersistentDataType.STRING, ""));
        } catch (InvalidConfigurationException e) {
            player.sendMessage(Theme.ERROR + "The copied settings are damaged; copy them again.");
            return;
        }
        for (String key : data.getKeys(false)) {
            BlockStorage.addBlockInfo(block, key, data.getString(key));
        }
        if (menu != null) {
            // Redraw the node's buttons with the new settings
            menu.getPreset().newInstance(menu, block);
        }
        player.sendMessage(Theme.SUCCESS + "Pasted the settings onto this " + node.getItemName() + Theme.SUCCESS + ".");
    }
}
