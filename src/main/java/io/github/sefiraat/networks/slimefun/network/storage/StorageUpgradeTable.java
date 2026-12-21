package io.github.sefiraat.networks.slimefun.network.storage;

import io.github.sefiraat.networks.slimefun.network.NetworkQuantumWorkbench;
import io.github.sefiraat.networks.utils.Keys;
import io.github.sefiraat.networks.utils.Theme;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.libraries.dough.items.CustomItemStack;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * The Storage Upgrade Table: a 3x3 crafting table for the Cargo Storage Units. A unit in the middle of a recipe
 * passes its contents on to the unit crafted from it.
 */
public class StorageUpgradeTable extends NetworkQuantumWorkbench {

    private static final Map<ItemStack[], ItemStack> RECIPES = new HashMap<>();

    private static final ItemStack CRAFT_BUTTON = CustomItemStack.create(
        Material.SMITHING_TABLE,
        Theme.CLICK_INFO + "Click to upgrade"
    );

    public static final RecipeType TYPE = new RecipeType(
        Keys.newKey("storage-upgrade-table"),
        Theme.themedItemStack(
            Material.SMITHING_TABLE,
            Theme.MACHINE,
            "Network Storage Upgrade Table",
            "Crafted using the Network Storage Upgrade Table.",
            "A unit in the middle keeps its contents."
        ),
        StorageUpgradeTable::addUpgradeRecipe
    );

    @ParametersAreNonnullByDefault
    public StorageUpgradeTable(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe);
    }

    @Nonnull
    @Override
    protected Map<ItemStack[], ItemStack> getRecipes() {
        return RECIPES;
    }

    @Nonnull
    @Override
    protected ItemStack getCraftButton() {
        return CRAFT_BUTTON;
    }

    @Nonnull
    public static Map<ItemStack[], ItemStack> getUpgradeRecipes() {
        return Collections.unmodifiableMap(RECIPES);
    }

    public static void addUpgradeRecipe(ItemStack[] input, ItemStack output) {
        RECIPES.put(input, output);
    }
}
