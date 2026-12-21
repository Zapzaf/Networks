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
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import javax.annotation.Nonnull;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.Optional;

/**
 * Shift + right-click a Dual Machine to copy its nine templates; right-click another to paste them.
 * Templates are real items: pasting takes them from your inventory and gives back the ones the machine had.
 */
public class DualMachineConfigurator extends SlimefunItem {

    private static final NamespacedKey TEMPLATES = Keys.newKey("dual_machine_templates");

    @ParametersAreNonnullByDefault
    public DualMachineConfigurator(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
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
        final Block block = clicked.get();
        if (!(BlockStorage.check(block) instanceof DualMachine)) {
            player.sendMessage(Theme.ERROR + "That is not a Dual Machine.");
            return;
        }
        if (!Slimefun.getProtectionManager().hasPermission(player, block.getLocation(), Interaction.INTERACT_BLOCK)) {
            player.sendMessage(Theme.ERROR + "You cannot change this Dual Machine.");
            return;
        }
        final BlockMenu menu = BlockStorage.getInventory(block);
        if (menu == null) {
            return;
        }
        final ItemStack tool = event.getItem();
        if (player.isSneaking()) {
            final ItemStack[] templates = new ItemStack[DualMachine.TEMPLATE_SLOTS.length];
            for (int i = 0; i < templates.length; i++) {
                templates[i] = menu.getItemInSlot(DualMachine.TEMPLATE_SLOTS[i]);
            }
            final ItemMeta meta = tool.getItemMeta();
            meta.getPersistentDataContainer().set(TEMPLATES, PersistentDataType.STRING, ExpansionToolUtils.saveItems(templates));
            tool.setItemMeta(meta);
            player.sendMessage(Theme.SUCCESS + "Copied the templates.");
            return;
        }

        final String saved = tool.getItemMeta().getPersistentDataContainer().get(TEMPLATES, PersistentDataType.STRING);
        if (saved == null) {
            player.sendMessage(Theme.ERROR + "Nothing copied yet. Shift + right-click a Dual Machine first.");
            return;
        }
        final ItemStack[] templates = ExpansionToolUtils.loadItems(saved, DualMachine.TEMPLATE_SLOTS.length);
        int pasted = 0;
        int missing = 0;
        for (int i = 0; i < templates.length; i++) {
            final int slot = DualMachine.TEMPLATE_SLOTS[i];
            final ItemStack wanted = templates[i];
            final ItemStack current = menu.getItemInSlot(slot);
            if (wanted == null) {
                if (current != null) {
                    ExpansionToolUtils.give(player, current.clone());
                    menu.replaceExistingItem(slot, null);
                }
                continue;
            }
            if (current != null && current.isSimilar(wanted) && current.getAmount() == wanted.getAmount()) {
                continue;
            }
            if (!ExpansionToolUtils.has(player, wanted, wanted.getAmount())) {
                missing++;
                continue;
            }
            if (current != null) {
                ExpansionToolUtils.give(player, current.clone());
            }
            ExpansionToolUtils.take(player, wanted, wanted.getAmount());
            menu.replaceExistingItem(slot, wanted);
            pasted++;
        }
        player.sendMessage(Theme.SUCCESS + "Pasted " + pasted + " template(s)."
            + (missing > 0 ? Theme.WARNING + " " + missing + " skipped: you don't have those items." : ""));
    }
}
