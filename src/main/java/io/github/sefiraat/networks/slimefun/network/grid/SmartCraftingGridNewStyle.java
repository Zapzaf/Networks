package io.github.sefiraat.networks.slimefun.network.grid;

import io.github.sefiraat.networks.network.NetworkRoot;
import io.github.sefiraat.networks.network.stackcaches.ItemRequest;
import io.github.sefiraat.networks.network.SupportedRecipes;
import io.github.sefiraat.networks.utils.StackUtils;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemCraftResult;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The smart crafting grid: the 3x3 holds templates (copies, never real items). Crafting takes the
 * ingredients straight from the network and puts the result in the output slot.
 */
public class SmartCraftingGridNewStyle extends NetworkCraftingGridNewStyle {

    private static final ItemStack EMPTY_TEMPLATE = CustomItemStack.create(
        Material.LIGHT_GRAY_STAINED_GLASS_PANE,
        Theme.PASSIVE + "Empty template",
        Theme.CLICK_INFO + "Click with an item: " + Theme.PASSIVE + "use it as a template",
        Theme.PASSIVE + "(the item stays on your cursor)"
    );

    private static final ItemStack CRAFT_BUTTON_STACK = CustomItemStack.create(
        Material.CRAFTING_TABLE,
        Theme.CLICK_INFO.getColor() + "Craft from the network",
        Theme.CLICK_INFO + "Left Click: " + Theme.PASSIVE + "craft once",
        Theme.CLICK_INFO + "Right Click: " + Theme.PASSIVE + "craft up to 64 times",
        Theme.CLICK_INFO + "Shift Click: " + Theme.PASSIVE + "clear the templates"
    );

    @ParametersAreNonnullByDefault
    public SmartCraftingGridNewStyle(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe);
        // Templates are copies: never drop them
        for (int craftItem : CRAFT_ITEMS) {
            this.getSlotsToDrop().remove(Integer.valueOf(craftItem));
        }
    }

    @Override
    protected void onNewInstance(@Nonnull BlockMenu menu, @Nonnull Block block) {
        for (int slot : CRAFT_ITEMS) {
            if (template(menu.getItemInSlot(slot)) == null) {
                menu.replaceExistingItem(slot, EMPTY_TEMPLATE);
            }
            menu.addMenuClickHandler(slot, (player, s, item, action) -> {
                final ItemStack cursor = player.getItemOnCursor();
                if (cursor.getType() == Material.AIR) {
                    menu.replaceExistingItem(s, EMPTY_TEMPLATE);
                } else {
                    menu.replaceExistingItem(s, StackUtils.getAsQuantity(cursor, 1));
                }
                return false;
            });
        }

        menu.replaceExistingItem(CRAFT_BUTTON_SLOT, CRAFT_BUTTON_STACK);
        menu.addMenuClickHandler(CRAFT_BUTTON_SLOT, (player, slot, item, action) -> {
            if (action.isShiftClicked()) {
                for (int s : CRAFT_ITEMS) {
                    menu.replaceExistingItem(s, EMPTY_TEMPLATE);
                }
                return false;
            }
            final int times = action.isRightClicked() ? 64 : 1;
            int made = 0;
            for (int i = 0; i < times; i++) {
                if (!craftFromNetwork(menu, player)) {
                    break;
                }
                made++;
            }
            if (made == 0) {
                player.sendMessage(Theme.WARNING + "Nothing crafted: check the recipe, the network's items and the output slot.");
            }
            return false;
        });
    }

    @Nullable
    private static ItemStack template(@Nullable ItemStack inSlot) {
        if (inSlot == null || inSlot.getType() == Material.AIR || StackUtils.itemsMatch(inSlot, EMPTY_TEMPLATE)) {
            return null;
        }
        return inSlot;
    }

    @Nonnull
    public static ItemStack[] templates(@Nonnull BlockMenu menu) {
        final ItemStack[] templates = new ItemStack[CRAFT_ITEMS.length];
        for (int i = 0; i < CRAFT_ITEMS.length; i++) {
            final ItemStack template = template(menu.getItemInSlot(CRAFT_ITEMS[i]));
            templates[i] = template == null ? null : StackUtils.getAsQuantity(template, 1);
        }
        return templates;
    }

    /**
     * Crafts once with ingredients taken from the network. Takes nothing unless everything is there.
     */
    public static boolean craftFromNetwork(@Nonnull BlockMenu menu, @Nullable Player player) {
        final NetworkRoot root = rootOf(menu);
        if (root == null) {
            return false;
        }
        final ItemStack[] templates = templates(menu);

        boolean slimefunRecipe = false;
        ItemStack crafted = null;
        for (Map.Entry<ItemStack[], ItemStack> entry : SupportedRecipes.getRecipes().entrySet()) {
            if (SupportedRecipes.testRecipe(templates, entry.getKey())) {
                crafted = entry.getValue().clone();
                slimefunRecipe = true;
                break;
            }
        }
        // Vanilla: craftItemResult reports what stays in the grid (empty buckets, bottles) explicitly
        ItemStack[] leftovers = new ItemStack[0];
        if (crafted == null) {
            final ItemCraftResult result = player == null
                ? Bukkit.craftItemResult(copy(templates), menu.getLocation().getWorld())
                : Bukkit.craftItemResult(copy(templates), player.getWorld(), player);
            crafted = result.getResult();
            leftovers = result.getResultingMatrix();
        }
        if (crafted == null || crafted.getType() == Material.AIR || !menu.fits(crafted, CRAFT_OUTPUT_SLOT)) {
            return false;
        }

        // What the recipe needs, merged by item
        final List<ItemStack> needed = new ArrayList<>();
        for (ItemStack template : templates) {
            if (template == null) {
                continue;
            }
            boolean merged = false;
            for (ItemStack need : needed) {
                if (StackUtils.itemsMatch(need, template)) {
                    need.setAmount(need.getAmount() + 1);
                    merged = true;
                    break;
                }
            }
            if (!merged) {
                needed.add(template.clone());
            }
        }
        for (ItemStack need : needed) {
            if (!root.contains(new ItemRequest(need, need.getAmount()))) {
                return false;
            }
        }

        final List<ItemStack> taken = new ArrayList<>();
        for (ItemStack need : needed) {
            final ItemStack got = root.getItemStack(new ItemRequest(need, need.getAmount()));
            if (got != null) {
                taken.add(got);
            }
            if (got == null || got.getAmount() < need.getAmount()) {
                // Should not happen after contains(); put back what was taken
                for (ItemStack back : taken) {
                    root.addItemStack(back);
                }
                return false;
            }
        }

        menu.pushItem(crafted, CRAFT_OUTPUT_SLOT);

        // Vanilla recipes can leave items behind (empty buckets, bottles): store them in the network
        if (!slimefunRecipe) {
            for (ItemStack left : leftovers) {
                if (left != null && left.getType() != Material.AIR && left.getAmount() > 0) {
                    root.addItemStack(left);
                    if (left.getAmount() > 0) {
                        final org.bukkit.Location at = player == null ? menu.getLocation().clone().add(0.5, 1, 0.5) : player.getLocation();
                        at.getWorld().dropItemNaturally(at, left);
                    }
                }
            }
        }
        return true;
    }

    @Nonnull
    private static ItemStack[] copy(@Nonnull ItemStack[] items) {
        final ItemStack[] copy = new ItemStack[items.length];
        for (int i = 0; i < items.length; i++) {
            copy[i] = items[i] == null ? null : items[i].clone();
        }
        return copy;
    }
}
