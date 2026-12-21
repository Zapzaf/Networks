package io.github.sefiraat.networks.slimefun.network.crafting;

import io.github.sefiraat.networks.slimefun.network.NetworkQuantumWorkbench;
import io.github.sefiraat.networks.slimefun.network.expansion.ExpansionWorkbench;
import io.github.sefiraat.networks.utils.StackUtils;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.core.multiblocks.MultiBlockMachine;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.implementation.SlimefunItems;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The machines whose recipes the typed blueprints, encoders and auto crafters work with.
 * Shaped kinds match slot by slot; shapeless kinds match the set of ingredients with their amounts.
 * Recipes are read from the live registries on first use, so every addon's recipes are included.
 */
public enum RecipeKind {

    MAGIC_WORKBENCH("Magic Workbench", true, () -> multiblock(SlimefunItems.MAGIC_WORKBENCH.item())),
    ARMOR_FORGE("Armor Forge", true, () -> multiblock(SlimefunItems.ARMOR_FORGE.item())),
    SMELTERY("Smeltery", false, () -> multiblock(SlimefunItems.SMELTERY.item())),
    QUANTUM_WORKBENCH("Quantum Workbench", true, () -> fromMap(NetworkQuantumWorkbench.getQuantumRecipes())),
    ANCIENT_ALTAR("Ancient Altar", true, RecipeKind::altar),
    EXPANSION_WORKBENCH("Expansion Workbench", true, () -> fromMap(ExpansionWorkbench.getExpansionRecipes())),
    COMPRESSOR("Compressor", false, () -> multiblock(SlimefunItems.COMPRESSOR.item())),
    GRIND_STONE("Grind Stone", false, () -> multiblock(SlimefunItems.GRIND_STONE.item())),
    JUICER("Juicer", false, () -> multiblock(SlimefunItems.JUICER.item())),
    ORE_CRUSHER("Ore Crusher", false, () -> multiblock(SlimefunItems.ORE_CRUSHER.item())),
    PRESSURE_CHAMBER("Pressure Chamber", false, () -> multiblock(SlimefunItems.PRESSURE_CHAMBER.item()));

    /**
     * One recipe: for shaped kinds, 9 inputs by slot (null for empty); for shapeless kinds, the ingredients
     * with their amounts. The output keeps its amount.
     */
    public record MachineRecipe(@Nonnull ItemStack[] inputs, @Nonnull ItemStack output) {
    }

    private final String displayName;
    private final boolean shaped;
    private final Supplier<List<MachineRecipe>> loader;
    private volatile List<MachineRecipe> recipes;

    RecipeKind(String displayName, boolean shaped, Supplier<List<MachineRecipe>> loader) {
        this.displayName = displayName;
        this.shaped = shaped;
        this.loader = loader;
    }

    @Nonnull
    public String getDisplayName() {
        return displayName;
    }

    public boolean isShaped() {
        return shaped;
    }

    @Nonnull
    public List<MachineRecipe> getRecipes() {
        List<MachineRecipe> list = recipes;
        if (list == null) {
            list = Collections.unmodifiableList(loader.get());
            recipes = list;
        }
        return list;
    }

    /**
     * Forget the cached recipes, e.g. after addons add recipes late.
     */
    public void reload() {
        recipes = null;
    }

    /**
     * The recipe the given 3x3 grid shows, or null. Shapeless kinds need at least the recipe's amounts.
     */
    @Nullable
    public MachineRecipe match(@Nonnull ItemStack[] grid) {
        for (MachineRecipe recipe : getRecipes()) {
            if (shaped ? matchesShaped(grid, recipe.inputs()) : matchesShapeless(grid, recipe.inputs())) {
                return recipe;
            }
        }
        return null;
    }

    /**
     * True if exactly this recipe (inputs with amounts, and output) is one of this kind's recipes.
     * Used to check blueprints before crafting with them.
     */
    public boolean isValid(@Nonnull ItemStack[] inputs, @Nonnull ItemStack output) {
        for (MachineRecipe recipe : getRecipes()) {
            if (recipe.output().getAmount() == output.getAmount()
                && StackUtils.itemsMatch(recipe.output(), output)
                && sameInputs(recipe.inputs(), inputs)) {
                return true;
            }
        }
        return false;
    }

    private static boolean sameInputs(@Nonnull ItemStack[] a, @Nonnull ItemStack[] b) {
        if (a.length != b.length) {
            return false;
        }
        for (int i = 0; i < a.length; i++) {
            if (a[i] == null || b[i] == null) {
                if (a[i] != b[i]) {
                    return false;
                }
            } else if (a[i].getAmount() != b[i].getAmount() || !StackUtils.itemsMatch(a[i], b[i])) {
                return false;
            }
        }
        return true;
    }

    private static boolean empty(@Nullable ItemStack item) {
        return item == null || item.getType() == Material.AIR;
    }

    private static boolean matchesShaped(@Nonnull ItemStack[] grid, @Nonnull ItemStack[] recipe) {
        for (int i = 0; i < 9; i++) {
            final ItemStack want = i < recipe.length ? recipe[i] : null;
            final ItemStack have = i < grid.length ? grid[i] : null;
            if (empty(want) != empty(have)) {
                return false;
            }
            if (!empty(want) && !StackUtils.itemsMatch(StackUtils.getAsQuantity(want, 1), StackUtils.getAsQuantity(have, 1))) {
                return false;
            }
        }
        return true;
    }

    private static boolean matchesShapeless(@Nonnull ItemStack[] grid, @Nonnull ItemStack[] recipe) {
        final List<ItemStack> have = new ArrayList<>();
        for (ItemStack item : grid) {
            if (!empty(item)) {
                have.add(item);
            }
        }
        if (have.size() != recipe.length) {
            return false;
        }
        final boolean[] used = new boolean[have.size()];
        for (ItemStack want : recipe) {
            boolean found = false;
            for (int i = 0; i < have.size(); i++) {
                final ItemStack candidate = have.get(i);
                if (!used[i] && candidate.getAmount() >= want.getAmount()
                    && StackUtils.itemsMatch(StackUtils.getAsQuantity(want, 1), StackUtils.getAsQuantity(candidate, 1))) {
                    used[i] = true;
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }
        return true;
    }

    private static boolean usable(@Nullable ItemStack output) {
        if (empty(output)) {
            return false;
        }
        final SlimefunItem item = SlimefunItem.getByItem(output);
        return item == null || !item.isDisabled();
    }

    @Nonnull
    private static List<MachineRecipe> multiblock(@Nonnull ItemStack machineItem) {
        final List<MachineRecipe> list = new ArrayList<>();
        if (!(SlimefunItem.getByItem(machineItem) instanceof MultiBlockMachine machine)) {
            return list;
        }
        final boolean shaped = machine instanceof io.github.thebusybiscuit.slimefun4.implementation.items.multiblocks.MagicWorkbench
            || machine instanceof io.github.thebusybiscuit.slimefun4.implementation.items.multiblocks.ArmorForge;
        final List<ItemStack[]> raw = machine.getRecipes();
        for (int i = 0; i + 1 < raw.size(); i += 2) {
            final ItemStack[] in = raw.get(i);
            final ItemStack[] out = raw.get(i + 1);
            if (in == null || out == null || out.length == 0 || !usable(out[0])) {
                continue;
            }
            final ItemStack[] inputs;
            if (shaped) {
                inputs = new ItemStack[9];
                for (int s = 0; s < 9 && s < in.length; s++) {
                    inputs[s] = empty(in[s]) ? null : in[s].clone();
                }
            } else {
                final List<ItemStack> compact = new ArrayList<>();
                for (ItemStack item : in) {
                    if (!empty(item)) {
                        compact.add(item.clone());
                    }
                }
                if (compact.isEmpty()) {
                    continue;
                }
                inputs = compact.toArray(new ItemStack[0]);
            }
            list.add(new MachineRecipe(inputs, out[0].clone()));
        }
        return list;
    }

    @Nonnull
    private static List<MachineRecipe> fromMap(@Nonnull Map<ItemStack[], ItemStack> map) {
        final List<MachineRecipe> list = new ArrayList<>();
        for (Map.Entry<ItemStack[], ItemStack> entry : map.entrySet()) {
            if (!usable(entry.getValue())) {
                continue;
            }
            final ItemStack[] inputs = new ItemStack[9];
            for (int s = 0; s < 9 && s < entry.getKey().length; s++) {
                final ItemStack item = entry.getKey()[s];
                inputs[s] = empty(item) ? null : item.clone();
            }
            list.add(new MachineRecipe(inputs, entry.getValue().clone()));
        }
        return list;
    }

    @Nonnull
    private static List<MachineRecipe> altar() {
        final List<MachineRecipe> list = new ArrayList<>();
        for (SlimefunItem item : Slimefun.getRegistry().getEnabledSlimefunItems()) {
            if (item.getRecipeType() != RecipeType.ANCIENT_ALTAR || !usable(item.getRecipeOutput())) {
                continue;
            }
            final ItemStack[] inputs = new ItemStack[9];
            final ItemStack[] recipe = item.getRecipe();
            for (int s = 0; s < 9 && s < recipe.length; s++) {
                inputs[s] = empty(recipe[s]) ? null : recipe[s].clone();
            }
            list.add(new MachineRecipe(inputs, item.getRecipeOutput().clone()));
        }
        return list;
    }
}
