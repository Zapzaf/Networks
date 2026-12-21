package io.github.sefiraat.networks.slimefun.network.expansion;

import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.core.handlers.BlockBreakHandler;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import io.github.thebusybiscuit.slimefun4.utils.ChestMenuUtils;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import me.mrCookieSlime.Slimefun.api.item_transport.ItemTransportFlow;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;

import javax.annotation.Nonnull;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Compares the two items put in it and lists what makes them different (type, name, lore, enchantments,
 * Slimefun ID, hidden data...). Useful to find out why two items don't stack or a filter doesn't match.
 * It only reads the items; nothing is changed.
 */
public class ItemDifferentiator extends SlimefunItem {

    private static final int FIRST_SLOT = 10;
    private static final int COMPARE_SLOT = 13;
    private static final int SECOND_SLOT = 16;
    private static final int RESULT_SLOT = 22;
    private static final int[] BACKGROUND = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 11, 12, 14, 15, 17, 18, 19, 20, 21, 23, 24, 25, 26};

    @ParametersAreNonnullByDefault
    public ItemDifferentiator(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe);
    }

    @Override
    public void preRegister() {
        addItemHandler(new BlockBreakHandler(false, false) {
            @Override
            @ParametersAreNonnullByDefault
            public void onPlayerBreak(BlockBreakEvent event, ItemStack item, List<ItemStack> drops) {
                final BlockMenu menu = BlockStorage.getInventory(event.getBlock());
                if (menu != null) {
                    menu.dropItems(event.getBlock().getLocation(), FIRST_SLOT, SECOND_SLOT);
                }
            }
        });
    }

    @Override
    public void postRegister() {
        new BlockMenuPreset(this.getId(), this.getItemName()) {
            @Override
            public void init() {
                setSize(27);
                drawBackground(BACKGROUND);
                addItem(COMPARE_SLOT, CustomItemStack.create(Material.COMPARATOR, Theme.CLICK_INFO + "Compare",
                    Theme.PASSIVE + "Put an item left and right, then click."), ChestMenuUtils.getEmptyClickHandler());
                addItem(RESULT_SLOT, result(List.of("Nothing compared yet.")), ChestMenuUtils.getEmptyClickHandler());
            }

            @Override
            public void newInstance(@Nonnull BlockMenu menu, @Nonnull Block block) {
                menu.addMenuClickHandler(COMPARE_SLOT, (player, slot, item, action) -> {
                    menu.replaceExistingItem(RESULT_SLOT, result(compare(menu.getItemInSlot(FIRST_SLOT), menu.getItemInSlot(SECOND_SLOT))));
                    return false;
                });
            }

            @Override
            public boolean canOpen(@Nonnull Block block, @Nonnull Player player) {
                return player.hasPermission("slimefun.inventory.bypass")
                    || (ItemDifferentiator.this.canUse(player, false)
                    && Slimefun.getProtectionManager().hasPermission(player, block.getLocation(), Interaction.INTERACT_BLOCK));
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                return new int[0];
            }
        };
    }

    private static ItemStack result(@Nonnull List<String> lines) {
        final List<String> lore = new ArrayList<>();
        for (String line : lines) {
            lore.add(Theme.PASSIVE + line);
        }
        return CustomItemStack.create(Material.PAPER, Theme.CLICK_INFO + "Result", lore.toArray(new String[0]));
    }

    /**
     * @return a human-readable list of the differences, or a single line saying they match
     */
    @Nonnull
    public static List<String> compare(ItemStack first, ItemStack second) {
        final List<String> out = new ArrayList<>();
        if (first == null || first.getType().isAir() || second == null || second.getType().isAir()) {
            out.add("Put an item in both slots.");
            return out;
        }
        final SlimefunItem sfFirst = SlimefunItem.getByItem(first);
        final SlimefunItem sfSecond = SlimefunItem.getByItem(second);
        if (first.getType() != second.getType()) {
            out.add("Different item type: " + first.getType() + " / " + second.getType());
        }
        if (!Objects.equals(sfFirst == null ? null : sfFirst.getId(), sfSecond == null ? null : sfSecond.getId())) {
            out.add("Different Slimefun item: " + (sfFirst == null ? "none" : sfFirst.getId()) + " / " + (sfSecond == null ? "none" : sfSecond.getId()));
        }
        if (first.hasItemMeta() != second.hasItemMeta()) {
            out.add("Only one of them has extra data (name, lore, ...)");
        } else if (first.hasItemMeta()) {
            final ItemMeta a = first.getItemMeta();
            final ItemMeta b = second.getItemMeta();
            if (!Objects.equals(a.hasDisplayName() ? a.getDisplayName() : null, b.hasDisplayName() ? b.getDisplayName() : null)) {
                out.add("Different name");
            }
            if (!Objects.equals(a.hasLore() ? a.getLore() : null, b.hasLore() ? b.getLore() : null)) {
                out.add("Different lore (description)");
            }
            if (!a.getEnchants().equals(b.getEnchants())) {
                out.add("Different enchantments");
            }
            if (!a.getItemFlags().equals(b.getItemFlags())) {
                out.add("Different hidden-tooltip flags");
            }
            if (!Objects.equals(a.getAttributeModifiers(), b.getAttributeModifiers())) {
                out.add("Different attribute modifiers");
            }
            if (a.isUnbreakable() != b.isUnbreakable()) {
                out.add("Only one is unbreakable");
            }
            if (a instanceof Damageable da && b instanceof Damageable db && da.getDamage() != db.getDamage()) {
                out.add("Different durability: " + da.getDamage() + " / " + db.getDamage() + " damage");
            }
            if (!a.getPersistentDataContainer().equals(b.getPersistentDataContainer())) {
                out.add("Different hidden plugin data (e.g. a stored item, owner or settings)");
            }
            if (!a.getClass().equals(b.getClass())) {
                out.add("Different kind of item data");
            }
        }
        final boolean similar = first.isSimilar(second);
        if (out.isEmpty()) {
            out.add(similar ? "They match: these items stack together." : "They differ in data this tool can't name (other item components).");
        } else if (similar) {
            out.add("Minecraft still treats them as the same item.");
        }
        if (similar && first.getAmount() != second.getAmount()) {
            out.add("Amounts differ: " + first.getAmount() + " / " + second.getAmount());
        }
        return out;
    }
}
