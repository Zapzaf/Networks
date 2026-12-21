package io.github.sefiraat.networks.slimefun.network.crafting;

import io.github.sefiraat.networks.network.stackcaches.BlueprintInstance;
import io.github.sefiraat.networks.slimefun.tools.CraftingBlueprint;
import io.github.sefiraat.networks.utils.Keys;
import io.github.sefiraat.networks.utils.Theme;
import io.github.sefiraat.networks.utils.datatypes.DataTypeMethods;
import io.github.sefiraat.networks.utils.datatypes.PersistentCraftingBlueprintType;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.core.handlers.BlockBreakHandler;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import io.github.thebusybiscuit.slimefun4.utils.ChestMenuUtils;
import me.mrCookieSlime.CSCoreLibPlugin.Configuration.Config;
import me.mrCookieSlime.Slimefun.Objects.handlers.BlockTicker;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenu;
import me.mrCookieSlime.Slimefun.api.inventory.BlockMenuPreset;
import me.mrCookieSlime.Slimefun.api.item_transport.ItemTransportFlow;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.List;
import java.util.Optional;

/**
 * Shows the recipe stored on a blueprint: the Network Crafting Blueprint or any machine blueprint.
 * Display only; nothing is used up.
 */
public class BlueprintDecoder extends SlimefunItem {

    public static final int BLUEPRINT_SLOT = 10;
    public static final int[] RECIPE_SLOTS = {12, 13, 14, 21, 22, 23, 30, 31, 32};
    public static final int OUTPUT_SLOT = 25;
    private static final int INFO_SLOT = 24;
    private static final int[] BACKGROUND = {
        0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 11, 15, 17, 18, 19, 20, 26, 27, 28, 29, 33, 35, 36, 37, 38, 39, 40, 41, 42, 43, 44
    };
    private static final int[] FRAME = {16, 34};

    private static final ItemStack EMPTY = CustomItemStack.create(Material.LIGHT_GRAY_STAINED_GLASS_PANE, " ");

    @ParametersAreNonnullByDefault
    public BlueprintDecoder(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe);
        addItemHandler(
            new BlockTicker() {
                @Override
                public boolean isSynchronized() {
                    return true;
                }

                @Override
                public void tick(Block block, SlimefunItem item, Config data) {
                    final BlockMenu menu = BlockStorage.getInventory(block);
                    if (menu != null && menu.hasViewer()) {
                        show(menu);
                    }
                }
            },
            new BlockBreakHandler(false, false) {
                @Override
                @ParametersAreNonnullByDefault
                public void onPlayerBreak(BlockBreakEvent event, ItemStack item, List<ItemStack> drops) {
                    final BlockMenu menu = BlockStorage.getInventory(event.getBlock());
                    if (menu != null) {
                        menu.dropItems(event.getBlock().getLocation(), BLUEPRINT_SLOT);
                    }
                }
            }
        );
    }

    /**
     * The 9 recipe items (by slot for shaped recipes, in order for shapeless ones) and the output; null if unreadable.
     */
    @Nullable
    public static ItemStack[] decode(@Nullable ItemStack blueprint) {
        if (blueprint == null || blueprint.getType() == Material.AIR) {
            return null;
        }
        final SlimefunItem item = SlimefunItem.getByItem(blueprint);
        if (item instanceof TypedBlueprint typed) {
            final RecipeKind.MachineRecipe recipe = TypedBlueprint.read(blueprint, typed.getKind());
            if (recipe == null) {
                return null;
            }
            final ItemStack[] shown = new ItemStack[10];
            for (int i = 0; i < 9 && i < recipe.inputs().length; i++) {
                shown[i] = recipe.inputs()[i];
            }
            shown[9] = recipe.output();
            return shown;
        }
        if (item instanceof CraftingBlueprint) {
            final Optional<BlueprintInstance> optional = DataTypeMethods.getOptionalCustom(
                blueprint.getItemMeta(), Keys.BLUEPRINT_INSTANCE, PersistentCraftingBlueprintType.TYPE);
            if (optional.isEmpty()) {
                return null;
            }
            final ItemStack[] shown = new ItemStack[10];
            final ItemStack[] items = optional.get().getRecipeItems();
            for (int i = 0; i < 9 && i < items.length; i++) {
                shown[i] = items[i];
            }
            shown[9] = optional.get().getItemStack();
            return shown;
        }
        return null;
    }

    private static void show(@Nonnull BlockMenu menu) {
        final ItemStack[] shown = decode(menu.getItemInSlot(BLUEPRINT_SLOT));
        for (int i = 0; i < RECIPE_SLOTS.length; i++) {
            final ItemStack item = shown == null ? null : shown[i];
            menu.replaceExistingItem(RECIPE_SLOTS[i], item == null ? EMPTY : item.clone());
        }
        menu.replaceExistingItem(OUTPUT_SLOT, shown == null || shown[9] == null ? EMPTY : shown[9].clone());
    }

    @Override
    public void postRegister() {
        new BlockMenuPreset(this.getId(), this.getItemName()) {
            @Override
            public void init() {
                drawBackground(BACKGROUND);
                drawBackground(CustomItemStack.create(Material.BLUE_STAINED_GLASS_PANE, Theme.PASSIVE + "Blueprint"), FRAME);
                addItem(INFO_SLOT, CustomItemStack.create(Material.SPYGLASS, Theme.CLICK_INFO + "Blueprint Decoder",
                    Theme.PASSIVE + "Put a blueprint in the slot on the left",
                    Theme.PASSIVE + "to see its recipe and what it makes."), ChestMenuUtils.getEmptyClickHandler());
                for (int slot : RECIPE_SLOTS) {
                    addItem(slot, EMPTY, ChestMenuUtils.getEmptyClickHandler());
                }
                addItem(OUTPUT_SLOT, EMPTY, ChestMenuUtils.getEmptyClickHandler());
            }

            @Override
            public void newInstance(@Nonnull BlockMenu menu, @Nonnull Block block) {
                menu.addMenuOpeningHandler(player -> show(menu));
            }

            @Override
            public boolean canOpen(@Nonnull Block block, @Nonnull Player player) {
                return BlueprintDecoder.this.canUse(player, false)
                    && Slimefun.getProtectionManager().hasPermission(player, block.getLocation(), Interaction.INTERACT_BLOCK);
            }

            @Override
            public int[] getSlotsAccessedByItemTransport(ItemTransportFlow flow) {
                return new int[0];
            }
        };
    }
}
