package io.github.sefiraat.networks.slimefun.network.expansion;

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
import java.util.HashMap;
import java.util.Map;

/**
 * The Network Expansion Workbench: a 3x3 crafting table like the Quantum Workbench, with its own recipes.
 * It also carries the contents of a Quantum Storage into the upgraded one (e.g. the Advanced Quantum Storage).
 */
public class ExpansionWorkbench extends NetworkQuantumWorkbench {

    private static final Map<ItemStack[], ItemStack> RECIPES = new HashMap<>();

    private static final ItemStack CRAFT_BUTTON = CustomItemStack.create(
        Material.BAMBOO_BLOCK,
        Theme.CLICK_INFO + "Click to craft"
    );

    public static final RecipeType TYPE = new RecipeType(
        Keys.newKey("expansion-workbench"),
        Theme.themedItemStack(
            Material.BAMBOO_BLOCK,
            Theme.MACHINE,
            "Network Expansion Workbench",
            "Crafted using the Network Expansion Workbench."
        ),
        ExpansionWorkbench::addExpansionRecipe
    );

    @ParametersAreNonnullByDefault
    public ExpansionWorkbench(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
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
    public static Map<ItemStack[], ItemStack> getExpansionRecipes() {
        return java.util.Collections.unmodifiableMap(RECIPES);
    }

    public static void addExpansionRecipe(ItemStack[] input, ItemStack output) {
        RECIPES.put(input, output);
    }
}
