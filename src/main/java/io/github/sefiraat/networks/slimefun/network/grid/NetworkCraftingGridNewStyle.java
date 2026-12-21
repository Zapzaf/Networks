package io.github.sefiraat.networks.slimefun.network.grid;

import io.github.sefiraat.networks.NetworkStorage;
import io.github.sefiraat.networks.network.GridItemRequest;
import io.github.sefiraat.networks.network.NetworkRoot;
import io.github.sefiraat.networks.network.NodeDefinition;
import io.github.sefiraat.networks.network.SupportedRecipes;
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
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.Map;

/**
 * The Network Crafting Grid with the new-style features. The 3x3 grid holds real items, as in the
 * Network Crafting Grid; slots emptied by crafting are refilled from the network.
 */
public class NetworkCraftingGridNewStyle extends AbstractNewStyleGrid {

    protected static final int[] BACKGROUND_SLOTS = {
        0, 1, 3, 4, 5, 14, 23, 32, 33, 35, 41, 42, 44, 50, 51, 52, 53
    };

    protected static final int[] DISPLAY_SLOTS = {
        9, 10, 11, 12, 13,
        18, 19, 20, 21, 22,
        27, 28, 29, 30, 31,
        36, 37, 38, 39, 40
    };

    protected static final int[] CRAFT_ITEMS = {
        6, 7, 8,
        15, 16, 17,
        24, 25, 26
    };

    protected static final int INPUT_SLOT = 2;
    protected static final int FILTER = 45;
    protected static final int PAGE_PREVIOUS = 46;
    protected static final int CHANGE_SORT = 47;
    protected static final int PAGE_NEXT = 48;
    protected static final int MODE_SLOT = 49;
    protected static final int CRAFT_BUTTON_SLOT = 34;
    protected static final int CRAFT_OUTPUT_SLOT = 43;

    private static final ItemStack CRAFT_BUTTON_STACK = CustomItemStack.create(
        Material.CRAFTING_TABLE,
        Theme.CLICK_INFO.getColor() + "Craft",
        Theme.CLICK_INFO + "Left Click: " + Theme.PASSIVE + "craft once",
        Theme.CLICK_INFO + "Right Click: " + Theme.PASSIVE + "craft until the output is full",
        Theme.CLICK_INFO + "Shift Left Click: " + Theme.PASSIVE + "return the items to the network"
    );

    @ParametersAreNonnullByDefault
    public NetworkCraftingGridNewStyle(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe);
        for (int craftItem : CRAFT_ITEMS) {
            this.getSlotsToDrop().add(craftItem);
        }
        this.getSlotsToDrop().add(CRAFT_OUTPUT_SLOT);
    }

    @Override
    protected void onNewInstance(@Nonnull BlockMenu menu, @Nonnull Block block) {
        menu.replaceExistingItem(CRAFT_BUTTON_SLOT, CRAFT_BUTTON_STACK);
        menu.addMenuClickHandler(CRAFT_BUTTON_SLOT, (player, slot, item, action) -> {
            if (action.isShiftClicked()) {
                returnItems(menu);
            } else {
                final int times = action.isRightClicked() ? 64 : 1;
                for (int i = 0; i < times; i++) {
                    if (!craftOnce(menu, player)) {
                        break;
                    }
                }
            }
            return false;
        });
    }

    @Nullable
    protected static NetworkRoot rootOf(@Nonnull BlockMenu menu) {
        final NodeDefinition definition = NetworkStorage.getAllNetworkObjects().get(menu.getLocation());
        return definition == null || definition.getNode() == null ? null : definition.getNode().getRoot();
    }

    /**
     * The item the given 3x3 makes: a supported Slimefun recipe first, then vanilla. Null if none.
     */
    @Nullable
    protected static ItemStack resultOf(@Nonnull ItemStack[] inputs, @Nonnull Player player) {
        for (Map.Entry<ItemStack[], ItemStack> entry : SupportedRecipes.getRecipes().entrySet()) {
            if (SupportedRecipes.testRecipe(inputs, entry.getKey())) {
                return entry.getValue().clone();
            }
        }
        final ItemStack[] copy = new ItemStack[inputs.length];
        for (int i = 0; i < inputs.length; i++) {
            copy[i] = inputs[i] == null ? null : inputs[i].clone();
        }
        final ItemStack crafted = Bukkit.craftItem(copy, player.getWorld(), player);
        return crafted == null || crafted.getType() == Material.AIR ? null : crafted;
    }

    private boolean craftOnce(@Nonnull BlockMenu menu, @Nonnull Player player) {
        final NetworkRoot root = rootOf(menu);
        if (root == null) {
            return false;
        }

        final ItemStack[] inputs = new ItemStack[CRAFT_ITEMS.length];
        boolean any = false;
        for (int i = 0; i < CRAFT_ITEMS.length; i++) {
            inputs[i] = menu.getItemInSlot(CRAFT_ITEMS[i]);
            any |= inputs[i] != null;
        }
        if (!any) {
            return false;
        }

        final ItemStack crafted = resultOf(inputs, player);
        if (crafted == null || !menu.fits(crafted, CRAFT_OUTPUT_SLOT)) {
            return false;
        }
        menu.pushItem(crafted, CRAFT_OUTPUT_SLOT);

        for (int recipeSlot : CRAFT_ITEMS) {
            final ItemStack itemInSlot = menu.getItemInSlot(recipeSlot);
            if (itemInSlot == null) {
                continue;
            }
            final ItemStack single = itemInSlot.clone();
            single.setAmount(1);
            menu.consumeItem(recipeSlot, 1, true);
            if (menu.getItemInSlot(recipeSlot) == null) {
                final ItemStack refill = root.getItemStack(new GridItemRequest(single, 1, player));
                if (refill != null) {
                    menu.replaceExistingItem(recipeSlot, refill);
                }
            }
        }
        return true;
    }

    private void returnItems(@Nonnull BlockMenu menu) {
        final NetworkRoot root = rootOf(menu);
        if (root == null) {
            return;
        }
        for (int recipeSlot : CRAFT_ITEMS) {
            final ItemStack stack = menu.getItemInSlot(recipeSlot);
            if (stack == null || stack.getType() == Material.AIR) {
                continue;
            }
            root.addItemStack(stack);
            // addItemStack lowers the stack's amount by what the network took
            menu.replaceExistingItem(recipeSlot, stack.getAmount() <= 0 ? null : stack);
        }
    }

    @Override
    protected int getModeSlot() {
        return MODE_SLOT;
    }

    @Override
    public int[] getBackgroundSlots() {
        return BACKGROUND_SLOTS;
    }

    @Override
    public int[] getDisplaySlots() {
        return DISPLAY_SLOTS;
    }

    @Override
    public int getInputSlot() {
        return INPUT_SLOT;
    }

    @Override
    public int getChangeSort() {
        return CHANGE_SORT;
    }

    @Override
    public int getPagePrevious() {
        return PAGE_PREVIOUS;
    }

    @Override
    public int getPageNext() {
        return PAGE_NEXT;
    }

    @Override
    protected int getFilterSlot() {
        return FILTER;
    }
}
